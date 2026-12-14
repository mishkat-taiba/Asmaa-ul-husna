"""al-Ghazali's own Arabic explanation of each name, for the app's Arabic mode.
Text: al-Maqsad al-Asna, OpenITI 0505Ghazali.MaqsadAsna (ed. Bassam al-Jabi, 1987). For each name the paragraphs
that explain its meaning are taken, stopping where he turns to the believer's share (tanbih / hazz al-'abd).
Usage: python3 ghazali_ar.py MAQSAD.txt OUT.json"""
import json, re, sys

def paragraphs(path):
    lines = open(path, encoding='utf-8').read().split('\n')
    paras = []
    for ln in lines[752:]:
        ln = re.sub(r'ms\d+|PageV\d+P\d+', ' ', ln)
        if ln.startswith('# '):
            paras.append(ln[2:].strip())
        elif ln.startswith('~~') and paras:
            paras[-1] += ' ' + ln[2:].strip()
    return [re.sub(r'\s+', ' ', p).strip() for p in paras]

STOP = ('تنبيه', 'والعبد', 'العبد', 'فالعبد', 'حظ العبد', 'وحظ العبد', 'وحظه', 'فائدة', 'لعلك', 'ومن همته', 'قدس العبد', 'العبد لا يتصور', 'وإنما حظ', 'وحظ')

# key: (paragraph it starts with, how many paragraphs at most)
START = {
    'allah': ('فأما قوله الله', 2), 'rahman': ('اسمان مشتقان من الرحمة', 1), 'rahim': ('اسمان مشتقان من الرحمة', 1),
    'malik': ('الملك هو الذي', 1), 'quddus': ('هو المنزه عن كل وصف', 2),
}

HEAD = {  # catalogue key -> section heading in the book
    'salam': 'السلام', 'mumin': 'المؤمن', 'muhaymin': 'المهيمن', 'aziz': 'العزيز', 'jabbar': 'الجبار',
    'mutakabbir': 'المتكبر', 'khaliq': 'الخالق البارئ المصور', 'bari': 'الخالق البارئ المصور',
    'musawwir': 'الخالق البارئ المصور', 'ghaffar': 'الغفار', 'qahhar': 'القهار', 'wahhab': 'الوهاب',
    'razzaq': 'الرزاق', 'fattah': 'الفتاح', 'alim': 'العليم', 'qabid': 'القابض الباسط', 'basit': 'القابض الباسط',
    'khafid': 'الخافض الرافع', 'rafi': 'الخافض الرافع', 'muizz': 'المعز المذل', 'mudhill': 'المعز المذل',
    'sami': 'السميع', 'basir': 'البصير', 'hakam': 'الحكم', 'adl': 'العدل', 'latif': 'اللطيف', 'khabir': 'الخبير',
    'halim': 'الحليم', 'azim': 'العظيم', 'ghafur': 'الغفور', 'shakur': 'الشكور', 'ali': 'العلي', 'kabir': 'الكبير',
    'hafiz': 'الحفيظ', 'muqit': 'المقيت', 'hasib': 'الحسيب', 'jalil': 'الجليل', 'karim': 'الكريم', 'raqib': 'الرقيب',
    'mujib': 'المجيب', 'wasi': 'الواسع', 'hakim': 'الحكيم', 'wadud': 'الودود', 'majid': 'المجيد', 'baith': 'الباعث',
    'shahid': 'الشهيد', 'haqq': 'الحق', 'wakil': 'الوكيل', 'qawi': 'القوي المتين', 'matin': 'القوي المتين',
    'waliyy': 'الولي', 'hamid': 'الحميد', 'muhsi': 'المحصي', 'mubdi': 'المبدئ المعيد', 'muid': 'المبدئ المعيد',
    'muhyi': 'المحيي المميت', 'mumit': 'المحيي المميت', 'hayy': 'الحي', 'qayyum': 'القيوم', 'wajid': 'الواجد',
    'maajid': 'الماجد', 'wahid': 'الواحد', 'samad': 'الصمد', 'qadir': 'القادر المقتدر', 'muqtadir': 'القادر المقتدر',
    'muqaddim': 'المقدم والمؤخر', 'muakhkhir': 'المقدم والمؤخر', 'awwal': 'الأول والآخر', 'akhir': 'الأول والآخر',
    'zahir': 'الظاهر الباطن', 'batin': 'الظاهر الباطن', 'barr': 'البر', 'tawwab': 'التواب', 'muntaqim': 'المنتقم',
    'afuww': 'العفو', 'rauf': 'الرؤوف', 'malikmulk': 'مالك الملك', 'dhuljalal': 'ذو الجلال والإكرام',
    'waali': 'الوالي', 'mutaali': 'المتعالي', 'muqsit': 'المقسط', 'jami': 'الجامع', 'ghani': 'الغني المغني',
    'mughni': 'الغني المغني', 'mani': 'المانع', 'darr': 'الضار النافع', 'nafi': 'الضار النافع', 'nur': 'النور',
    'hadi': 'الهادي', 'badi': 'البديع', 'baqi': 'الباقي', 'warith': 'الوارث', 'rashid': 'الرشيد', 'sabur': 'الصبور',
}
# Names explained from another name's section (shown with "From his explanation of ...")
FROM = {
    'qadim': 'baqi', 'kafi': 'hasib', 'jamil': 'jalil', 'qadir_q': 'qadir', 'khallaq': 'khaliq', 'maalik': 'malikmulk',
    'maleek': 'malik', 'ala': 'ali', 'ghafir': 'ghaffar', 'shakir': 'shakur', 'mawla': 'waliyy', 'nasir': 'waliyy',
}
LIMIT = 1100   # characters; whole paragraphs are kept, so a long first paragraph is kept whole

# Where al-Ghazali turns from the Name to the servant's share inside a paragraph: the rest is left out.
CUT = ('وكل عبد', 'ومدخل العبد', 'وأما صبر العبد', 'وأما العبد', 'والعبد إنما', 'وقد فهمت من هذا مقدار',
       'ومملكة كل عبد', 'ورشد كل عبد', 'وقد أشرنا إلى ذلك في أول كتاب')
DROP = ('روي أن موسى', 'والهداة من العباد')
# Pointers to other parts of the book, which mean nothing inside the app
TRAIL = ('وقد سبق بيان ذلك في الفن الأول', 'والكلام عليه قد سبق', 'وقد سبق الكلام فيها', 'وسيأتي ذلك',
         'وقد سبق الكلام عليه', 'وقد سبق معناه')

import json as _json, os as _os
SURAHS = set()
try:
    _q = _json.load(open(_os.environ.get('QJ', '/home/claude/quran/pkg/package/dist/quran.json'), encoding='utf-8'))
    SURAHS = {x['name'] for x in _q}
except Exception:
    pass

def tidy(t):
    paras = []
    for p in t.split('\n\n'):
        for c in CUT:
            i = p.find(c)
            if i >= 0: p = p[:i].rstrip()
        for c in TRAIL:
            if p.endswith(c): p = p[:-len(c)].rstrip()
        p = p.replace('ومن جعله الله تعالى مقصد عباده في مهمات دينهم ودنياهم وأجرى على يده ولسانه حوائج خلقه فقد أنعم عليه بحظ من معنى هذا الوصف لكن ', 'و')
        if p: paras.append(p)
    t = '\n\n'.join(paras)
    # Verses the edition marks: @QB@ ... @QE@ -> ﴿ ... ﴾
    t = re.sub(r'@QB@\s*(.*?)\s*@QE@', r'﴿\1﴾', t)
    # The editor's verse references "16 سورة النحل الآية 61" -> "[النحل: 61]"
    def ref(m):
        ay = m.group(3).replace(' ', '')
        if re.fullmatch(r'\d{4}', ay) and int(ay[:2]) > int(ay[2:]): ay = ay[2:] + '-' + ay[:2]
        ay = ay.replace('و', '-')
        return ' [' + m.group(2) + ': ' + ay + ']'
    t = re.sub(r'\s*(\d+) سورة (.+?) الآي(?:ة|ات) (\d+(?: ?و ?\d+)?)', ref, t)
    t = re.sub(r'\s+(\S+) الآية (\d+)', lambda m: ' [' + m.group(1) + ': ' + m.group(2) + ']' if m.group(1) in SURAHS else m.group(0), t)
    return re.sub(r'[ \t]+', ' ', t).strip()

def norm(s):
    return re.sub('[ً-ْٰ]', '', s).replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه')

def ends_share(p):
    return p.rstrip().endswith('تنبيه')

def clean(p):
    p = p.rstrip()
    for w in ('تنبيه', 'فائدة', 'دقيقة'):
        if p.endswith(' ' + w): p = p[:-len(w)].rstrip()
    return p

def take(paras, i, most=4):
    out = [clean(paras[i])]
    if ends_share(paras[i]): return out
    j = i + 1
    while j < len(paras) and len(out) < most and not paras[j].startswith('|'):
        p = paras[j]
        if any(p.startswith(s) for s in STOP) or sum(map(len, out)) + len(p) > LIMIT: break
        out.append(clean(p)); j += 1
        if ends_share(p): break
    return out

def build(path):
    paras = paragraphs(path)
    heads = {}
    for i, p in enumerate(paras):
        if p.startswith('| '):
            h = norm(p[2:].strip().replace(' و', ' '))
            heads.setdefault(h, i)
    res = {}
    for k, (start, most) in START.items():
        i = next(i for i, p in enumerate(paras) if p.startswith(start))
        res[k] = take(paras, i, most)
    for k, h in HEAD.items():
        hn = norm(h.replace(' و', ' '))
        i = heads.get(hn)
        if i is None:   # a heading written a little differently
            i = next((j for hh, j in heads.items() if hn.split()[0] in hh.split()), None)
        if i is None:
            print('missing', k, h); continue
        # the first paragraph after the heading; skip a paragraph that is only the name itself
        j = i + 1
        while j < len(paras) and len(paras[j]) < 25: j += 1
        res[k] = take(paras, j)
    # al-Khafid and ar-Rafi' are explained inside the second al-Qabid al-Basit section
    i = next((i for i, p in enumerate(paras) if p.startswith('الخافض') or 'الخافض هو' in p[:40]), None)
    if i is not None: res['khafid'] = res['rafi'] = take(paras, i)
    # al-Qahhar's explanation sits at the end of al-Ghaffar's section
    i = next((i for i, p in enumerate(paras) if p.startswith('القهار') or p.startswith('هو الذي يقصم')), None)
    if i is not None: res['qahhar'] = take(paras, i)
    res['jalil'] = res['jalil'][:1]
    i = next(i for i, p in enumerate(paras) if p.startswith('ثم صفات الجلال إذا نسبت'))
    res['jamil'] = [clean(paras[i]), clean(paras[i + 2])]
    for k in ('khafid', 'rafi'):
        res[k] = [p for p in res[k] if p.strip() != 'الخافض الرافع']
    out = {k: tidy('\n\n'.join(p for p in v if not p.startswith(DROP))) for k, v in res.items()}
    for k, src in FROM.items():
        if k in out: continue
        if src in out: out[k] = out[src]
    return out, {k: v for k, v in FROM.items()}

if __name__ == '__main__':
    out, frm = build(sys.argv[1])
    json.dump({'text': out, 'from': frm}, open(sys.argv[2], 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    for k, v in out.items(): print(k, len(v), '|', v[:70])
