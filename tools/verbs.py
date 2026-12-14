"""Counts verbs whose doer is Allah, for each name's root, using the Quranic Arabic Corpus morphology
(data/quran-morphology.txt, from github.com/mustafa0x/quran-morphology, GNU GPL, from corpus.quran.com).

The doer is decided by rules, not by hand, so a scholar should review the results:
- He (3rd person singular): the subject named after the verb is Allah or Lord; or, with no subject
  named, Allah, Lord, ar-Rahman or a pronoun for Him comes earlier in the verse (or the verse before).
- We (1st person plural): Allah speaking, unless the verse quotes people (they said, our Lord ...).
- I (1st person singular): when the verse has Allah speaking (My servants, My signs, I am Allah ...).
- You (2nd person singular): when the verse, or the one before, calls on Allah (Lord, O Allah).
Passive verbs are not counted.
"""
import collections, os, re

HERE = os.path.dirname(os.path.abspath(__file__))
verses = collections.OrderedDict()   # (s,a) -> list of words; word = list of (form, pos, feats dict)
for line in open(os.path.join(HERE, 'data', 'quran-morphology.txt'), encoding='utf-8'):
    parts = line.rstrip('\n').split('\t')
    if len(parts) < 4: continue
    s, a, w, _ = map(int, parts[0].split(':'))
    feats = parts[3].split('|')
    d = {'_tags': set(feats)}
    for f in feats:
        if ':' in f:
            k, v = f.split(':', 1); d[k] = v
    words = verses.setdefault((s, a), [])
    while len(words) < w: words.append([])
    words[w - 1].append((parts[1], parts[2], d))

import unicodedata
def _n(t): return ''.join(c for c in unicodedata.normalize('NFD', t) if not unicodedata.combining(c))
def lem(seg): return seg[2].get('LEM', '')
def blem(seg): return _n(lem(seg))   # lemma without vowel marks
def is_allah(seg):
    l = blem(seg); r = seg[2].get('ROOT', '')
    return (r == 'أله' and l in ('الله', 'اللهم')) or (r == 'ربب' and l == 'رب') or (r == 'رحم' and l in ('رحمن', 'رحمٰن'))
def word_has_allah(word):
    # Allah as subject or after inna, not inside a phrase such as "min duni llahi" or "bi-llahi"
    return any(is_allah(g) and not ('GEN' in g[2]['_tags']) for g in word)
def is_nom_noun(seg): return seg[1] == 'N' and 'NOM' in seg[2]['_tags'] and 'PRON' not in seg[2]['_tags']

DIVINE_1S = re.compile('يَٰٓإِبْلِيسُ|عِبَادِى|عِبَادِي|ءَايَٰتِى|ءَايَٰتِي|رَحْمَتِى|رَحْمَتِي|عَذَابِى|عَذَابِي|رُسُلِى|رُسُلِي|أَنَا۠ ٱللَّهُ|أَنَا ٱللَّهُ|لَآ إِلَٰهَ إِلَّآ أَنَا۠|إِنِّى أَنَا۠ رَبُّكَ|ذِكْرِى')
def text(key): return ' '.join(''.join(g[0] for g in w) for w in verses[key])
def has_people_speech(key, upto):
    """True when, before this word, the verse quotes someone other than Allah."""
    ws = verses[key]
    for i, w in enumerate(ws[:upto]):
        for g in w:
            if g[2].get('ROOT') == 'قول' and g[1] == 'V':
                if person(g) == '1P': continue          # "We said": Allah
                nxt = ws[i + 1] if i + 1 < len(ws) else []
                if any(is_allah(h) and 'NOM' in h[2]['_tags'] for h in nxt): continue   # "Allah said"
                return True
            if g[2].get('ROOT') == 'ربب' and blem(g) == 'رب' and any('PRON' in h[2]['_tags'] and h[2]['_tags'] & {'1P', '1S'} for h in w):
                return True
    return False
def calls_allah(key):
    for w in verses.get(key, []):
        if any(blem(g) == 'اللهم' for g in w): return True
        if any(g[2].get('ROOT') == 'ربب' and blem(g) == 'رب' for g in w) and (any('VOC' in g[2]['_tags'] for g in w)
                                                          or any('PRON' in g[2]['_tags'] and g[2]['_tags'] & {'1P', '1S'} for g in w)):
            return True
    return False

def person(seg):
    return next((t for t in seg[2]['_tags'] if re.fullmatch(r'[123][MF]?[SDP]', t)), '')

def allah_does(key, wi, seg):
    tags = seg[2]['_tags']
    if 'PASS' in tags: return False
    p = person(seg)
    ws = verses[key]
    if p == '3MS':
        # a subject named straight after the verb (stop at the next verb or a new clause)
        for w in ws[wi + 1: wi + 3]:
            if any(g[1] == 'V' for g in w) or any('CONJ' in g[2]['_tags'] or 'REM' in g[2]['_tags'] for g in w):
                break
            for g in w:
                if is_allah(g) and 'NOM' in g[2]['_tags']: return True
                if is_nom_noun(g) and not is_allah(g): return False
        prev_word = ws[wi - 1] if wi > 0 else []
        near = [g for w in ws[max(0, wi - 2): wi] for g in w]
        if any(blem(g) in ('من', 'ما') and g[1] == 'N' for g in near): return False
        # "huwa alladhi ...", "bi-lladhi ...", "subhana lladhi ...": in the Qur'an these refer to Allah
        if any(blem(g) == 'الذي' for g in prev_word): return True
        back = ws[max(0, wi - 10): wi]
        if any(word_has_allah(w) for w in back): return True
        if any(any(blem(g) == 'هو' for g in w) for w in back) and any(word_has_allah(w) for w in ws): return True
        if wi < 3 and not any(is_nom_noun(g) for w in ws[:wi] for g in w):
            for d in (1, 2):
                prev = verses.get((key[0], key[1] - d))
                if prev and any(word_has_allah(w) for w in prev): return True
        return False
    if p == '1P':
        return not has_people_speech(key, wi)
    if p == '1S':
        if DIVINE_1S.search(text(key)): return True
        # "qala rabbuka ..." / "qala Allahu ...": Allah is the speaker
        for i, w in enumerate(ws[:wi]):
            if any(g[1] == 'V' and g[2].get('ROOT') == 'قول' and person(g) == '3MS' for g in w):
                nxt = ws[i + 1] if i + 1 < len(ws) else []
                if any(is_allah(g) and 'NOM' in g[2]['_tags'] for g in nxt): return True
        return False
    if p == '2MS':
        if calls_allah(key): return True
        # a du'a carried on from the verse before (not a command, which is said to a person)
        return 'IMPV' not in tags and calls_allah((key[0], key[1] - 1)) and wi < 3
    return False

# name key -> (root, set of verb forms or None for all, optional lemma filter)
ROOTS = {
    'rahman': ('رحم', None), 'rahim': ('رحم', None), 'malik': ('ملك', None), 'quddus': ('قدس', None),
    'salam': ('سلم', {'2'}), 'mumin': ('أمن', {'4'}), 'aziz': ('عزز', {'2'}), 'jabbar': ('جبر', None),
    'mutakabbir': ('كبر', {'5'}), 'khaliq': ('خلق', {'1'}), 'bari': ('برأ', {'1'}), 'musawwir': ('صور', {'2'}),
    'ghaffar': ('غفر', {'1'}), 'qahhar': ('قهر', None), 'wahhab': ('وهب', {'1'}), 'razzaq': ('رزق', {'1'}),
    'fattah': ('فتح', {'1'}), 'alim': ('علم', {'1'}), 'qabid': ('قبض', {'1'}), 'basit': ('بسط', {'1'}),
    'khafid': ('خفض', None), 'rafi': ('رفع', {'1'}), 'muizz': ('عزز', {'4'}), 'mudhill': ('ذلل', {'4'}),
    'sami': ('سمع', {'1'}), 'basir': ('بصر', None), 'hakam': ('حكم', {'1'}), 'adl': ('عدل', {'1'}),
    'latif': ('لطف', None), 'khabir': ('خبر', None), 'halim': ('حلم', None), 'azim': ('عظم', {'4'}),
    'ghafur': ('غفر', {'1'}), 'shakur': ('شكر', {'1'}), 'ali': ('علو', {'6'}), 'kabir': ('كبر', {'1'}),
    'hafiz': ('حفظ', {'1'}), 'muqit': ('قوت', None), 'hasib': ('حسب', {'3'}), 'jalil': ('جلل', None),
    'karim': ('كرم', {'2', '4'}), 'raqib': ('رقب', None), 'mujib': ('جوب', {'4', '10'}), 'wasi': ('وسع', {'1'}),
    'hakim': ('حكم', {'4'}), 'wadud': ('ودد', None), 'majid': ('مجد', None), 'baith': ('بعث', {'1'}),
    'shahid': ('شهد', {'1'}), 'haqq': ('حقق', {'1', '4'}), 'wakil': ('وكل', {'2'}), 'qawi': ('قوي', None),
    'matin': ('متن', None), 'waliyy': ('ولي', {'5'}), 'hamid': ('حمد', None), 'muhsi': ('حصي', {'4'}),
    'mubdi': ('بدأ', {'1', '4'}), 'muid': ('عود', {'4'}), 'muhyi': ('حيي', {'4'}), 'mumit': ('موت', {'4'}),
    'hayy': ('حيي', {'1'}), 'qayyum': ('قوم', None), 'wajid': ('وجد', {'1'}), 'maajid': ('مجد', None),
    'wahid': ('وحد', None), 'ahad': ('أحد', None), 'samad': ('صمد', None), 'qadir': ('قدر', {'1'}),
    'muqtadir': ('قدر', {'8'}), 'muqaddim': ('قدم', {'2'}), 'muakhkhir': ('أخر', {'2'}), 'awwal': ('أول', None),
    'akhir': ('أخر', None), 'zahir': ('ظهر', {'4'}), 'batin': ('بطن', None), 'waali': ('ولي', {'5'}),
    'mutaali': ('علو', {'6'}), 'barr': ('برر', None), 'tawwab': ('توب', {'1'}), 'muntaqim': ('نقم', {'8'}),
    'afuww': ('عفو', {'1'}), 'rauf': ('رأف', None), 'malikmulk': ('ملك', None), 'dhuljalal': ('جلل', None),
    'muqsit': ('قسط', None), 'jami': ('جمع', {'1'}), 'ghani': ('غني', None), 'mughni': ('غني', {'4'}),
    'mani': ('منع', None), 'darr': ('ضرر', None), 'nafi': ('نفع', None), 'nur': ('نور', None),
    'hadi': ('هدي', {'1'}), 'badi': ('بدع', None), 'baqi': ('بقي', None), 'warith': ('ورث', {'1'}),
    'rashid': ('رشد', None), 'sabur': ('صبر', None),
    'jamil': ('جمل', None), 'qahir': ('قهر', None), 'qarib': ('قرب', None), 'rashid2': ('رشد', None),
    'baarr': ('برر', None), 'rabb': ('ربب', None), 'mubin': ('بين', {'2'}), 'burhan': ('بره', None),
    'shadid': ('شدد', None), 'waqi': ('وقي', {'1'}), 'dhulquwwa': ('قوي', None), 'qaim': ('قوم', None),
    'daim': ('دوم', None), 'hafiz2': ('حفظ', {'1'}), 'fatir': ('فطر', {'1'}), 'sami2': ('سمع', {'1'}),
    'muti': ('عطو', {'4'}), 'kafi': ('كفي', {'1'}), 'abad': ('أبد', None), 'aalim': ('علم', {'1'}),
    'sadiq': ('صدق', {'1'}), 'munir': ('نور', None), 'tamm': ('تمم', {'4'}), 'qadim': ('قدم', None),
    'witr': ('وتر', None), 'khallaq': ('خلق', {'1'}), 'qadir_q': ('قدر', {'1'}),
    'muhit': ('حوط', {'4'}), 'mawla': ('ولي', {'5'}), 'nasir': ('نصر', {'1'}), 'maalik': ('ملك', None),
    'shakir': ('شكر', {'1'}), 'ghafir': ('غفر', {'1'}), 'kafil': ('كفل', {'1'}),
    'ghalib': ('غلب', {'1'}), 'rafi2': ('رفع', {'1'}), 'maleek': ('ملك', None), 'akram': ('كرم', {'2', '4'}),
    'ala': ('علو', {'6'}), 'hafi': ('حفو', None), 'ilah': ('أله', None),
}
# Verbs with this lemma are a different meaning and are left out.
SKIP_LEMMA = {'mumin': {'آمَنَ'}}   # 'to believe'; Allah's 'aamanahum' (106:4) is added below
ADD = {'mumin': [('106:4', 'ءَامَنَهُم')], 'adl': [('82:7', 'فَعَدَلَكَ')], 'muqaddim': [('50:28', 'قَدَّمْتُ')]}

def verb_hits(with_ignored=False):
    res = {}
    ignored = {}
    for key, (root, forms) in ROOTS.items():
        hits = []
        miss = []
        for (s, a), ws in verses.items():
            for wi, w in enumerate(ws):
                for g in w:
                    if g[1] != 'V' or g[2].get('ROOT') != root: continue
                    if forms is not None and g[2].get('VF') not in forms: continue
                    if blem(g) in {_n(x) for x in SKIP_LEMMA.get(key, set())}: continue
                    word = ''.join(x[0] for x in w)
                    if allah_does((s, a), wi, g): hits.append((f'{s}:{a}', word))
                    else: miss.append((f'{s}:{a}', word, person(g) + (' passive' if 'PASS' in g[2]['_tags'] else '')))
                    break
        hits += ADD.get(key, [])
        res[key] = hits
        ignored[key] = miss
    return (res, ignored) if with_ignored else res

if __name__ == '__main__':
    r = verb_hits()
    for k, h in r.items():
        print(f'{k:12s} {len(h):4d}  ' + '  '.join(f'{ref} {w}' for ref, w in h[:5]))
