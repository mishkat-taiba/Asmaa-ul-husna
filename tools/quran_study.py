"""Builds app/src/main/assets/quran.json: how often each name appears in the Qur'an referring to Allah,
the names that come together, and descriptive phrases. Run after combos.py/counts.py data checks.

Rule for counts: only where the word refers to Allah; with and without al- together; no verbs; the
exact form of the name (a pronoun attached, as in rabbuka, is not counted). Each decision below was
made by reading the verse. Teacher review is welcome.
"""
import sys, json, collections, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from combos import skel, match, N, Q

# Names whose every occurrence in the form refers to Allah, except these verses.
EXCLUDE = {
    'rahim': ['9:128'], 'rauf': ['9:128'],
    'aziz': ['9:128', '11:91', '12:30', '12:51', '12:78', '12:88', '14:20', '35:17', '41:41', '48:3', '44:49'],
    'alim': ['7:109', '7:112', '10:79', '15:53', '26:34', '26:37', '51:28', '12:55'],
    'sami': ['11:24', '76:2'],
    'basir': ['6:50', '12:93', '12:96', '13:16', '20:125', '35:19', '40:58', '11:24', '76:2'],
    'hakim': ['3:58', '10:1', '31:2', '36:2', '43:4', '44:4'],
    'halim': ['9:114', '11:75', '37:101', '11:87'],
    'qawi': ['27:39', '28:26'], 'ghani': ['4:6', '4:135'],
    'rahman': [], 'ghafur': [], 'latif': [], 'wasi': [], 'hamid': [], 'tawwab': [], 'afuww': [],
    'khabir': [], 'quddus': [], 'qahhar': [], 'wahhab': [], 'razzaq': [], 'fattah': [], 'ghaffar': [],
    'khaliq': [], 'bari': [], 'musawwir': [], 'qayyum': [], 'wadud': [], 'mujib': [], 'muqit': [],
    'samad': [], 'qadir': [], 'muqtadir': [], 'fatir': [], 'aalim': [], 'qahir': [], 'badi': [],
    'rabb': [], 'khallaq': [], 'qadir_q': [],
    'muhit': ['11:84'], 'maalik': [], 'mustaan': [], 'ghafir': [], 'kafil': [], 'rafi2': [], 'maleek': [], 'akram': [],
}
# Names used mostly of others: only these verses refer to Allah.
INCLUDE = {
    'malik': ['20:114', '23:116', '59:23', '62:1', '114:2'], 'salam': ['59:23'], 'mumin': ['59:23'],
    'muhaymin': ['59:23'], 'jabbar': ['59:23'], 'mutakabbir': ['59:23'], 'hakam': ['6:114'],
    'shakur': ['35:30', '35:34', '42:23', '64:17'], 'hafiz': ['11:57', '34:21', '42:6'],
    'hafiz2': ['12:64'], 'hasib': ['4:6', '4:86', '33:39'], 'karim': ['27:40', '82:6'],
    'raqib': ['4:1', '5:117', '33:52'], 'majid': ['11:73', '85:15'],
    'shahid': ['3:98', '4:33', '4:79', '4:166', '5:117', '6:19', '10:29', '10:46', '13:43', '17:96', '22:17',
               '29:52', '33:55', '34:47', '41:53', '46:8', '48:28', '58:6', '85:9'],
    'wakil': ['3:173', '4:81', '4:132', '4:171', '6:102', '11:12', '12:66', '17:65', '28:28', '33:3', '33:48',
              '39:62', '73:9'],
    'matin': ['51:58'], 'hayy': ['2:255', '3:2', '20:111', '25:58', '40:65'],
    'wahid': ['2:133', '2:163', '4:171', '5:73', '6:19', '9:31', '12:39', '13:16', '14:48', '14:52', '16:22',
              '16:51', '18:110', '21:108', '22:34', '29:46', '37:4', '38:5', '38:65', '39:4', '40:16', '41:6'],
    'ahad': ['112:1'], 'awwal': ['57:3'], 'akhir': ['57:3'], 'zahir': ['57:3'], 'batin': ['57:3'],
    'barr': ['52:28'], 'jami': ['3:9', '4:140'], 'nur': ['24:35'], 'hadi': ['25:31'],
    'qarib': ['2:186', '11:61', '34:50'], 'mubin': ['24:25'],
    'waliyy': ['2:257', '3:68', '4:45', '6:14', '12:101', '42:9', '42:28', '45:19'],
    'ali': ['2:255', '4:34', '22:62', '31:30', '34:23', '40:12', '42:4', '42:51'],
    'kabir': ['4:34', '13:9', '22:62', '31:30', '34:23', '40:12'],
    'azim': ['2:255', '42:4', '56:74', '56:96', '69:33', '69:52'],
    'haqq': ['10:32', '18:44', '20:114', '22:6', '22:62', '23:116', '24:25', '31:30'],
    'shadid': ['2:196', '2:211', '3:11', '5:2', '5:98', '8:13', '8:25', '8:48', '8:52', '13:6', '13:13', '40:3',
               '40:22', '59:4', '59:7'],
    'mawla': ['8:40', '22:78'], 'nasir': ['4:45', '8:40', '22:78', '25:31'], 'shakir': ['2:158', '4:147'],
    'ghalib': ['12:21'], 'ala': ['87:1', '92:20'], 'hafi': ['19:47'],
}
# Forms the word matcher does not reach (other spelling or two words), checked by hand.
ADD = {
    'haqq': ['6:62', '10:30'], 'hadi': ['22:54'], 'mutaali': ['13:9'], 'waali': ['13:11'],
    'malikmulk': ['3:26'], 'dhuljalal': ['55:27', '55:78'], 'muhyi': ['30:50', '41:39'],
    'kafi': ['39:36'], 'qaim': ['3:18', '13:33'], 'dhulquwwa': ['51:58'],
}
NOTES = {
    'shadid': 'In the phrases Shadid al-\'Iqab and Shadid al-Mihal.',
    'wahid': 'Mostly in "ilahun wahid", One God.',
    'nur': '"Allah is the Light of the heavens and the earth."',
    'qadir': 'The Qur\'an more often uses the form Qadir (with ya), 45 times.',
    'khaliq': 'The Qur\'an also uses al-Khallaq, 2 times.',
}
EXTRA = {}   # al-Khallaq and al-Qadeer were extra forms here; they are names in Ibn Hajar's list now
NOTES['ilah'] = ('Counted where the word itself refers to Allah: "ilahun wahid", One God, and 43:84 and 114:3. '
                 'Not counted: "la ilaha", there is no god, forms with a pronoun such as ilahukum, and false gods.')
NOTES['qadir_q'] = 'Always of Allah, most often in "Allah has power over all things".'

occ = collections.defaultdict(list)
for su in Q:
    for v in su['verses']:
        toks = v['text'].split()
        for i, t in enumerate(toks):
            mt = match(t)
            if mt: occ[mt[0][0]].append((f"{su['id']}:{v['id']}", i))

accepted = collections.defaultdict(list)   # key -> list of (ref, token index)
for k, ex in EXCLUDE.items():
    accepted[k] = [o for o in occ.get(k, []) if o[0] not in ex]
for k, inc in INCLUDE.items():
    seen = set()
    for o in occ.get(k, []):
        if o[0] in inc and o[0] not in seen:
            accepted[k].append(o); seen.add(o[0])
    missing = [r for r in inc if r not in seen]
    assert not missing, (k, missing)
for k, refs in ADD.items():
    accepted[k] += [(r, -1) for r in refs]
_V = {f"{su['id']}:{v['id']}": v['text'].split() for su in Q for v in su['verses']}
accepted['ilah'] = [(r, i) for r, i in occ.get('ilah', [])
                    if (i + 1 < len(_V[r]) and skel(_V[r][i + 1]).startswith('واحد')) or r in ('43:84', '114:3')]

def sortkey(r):
    s, a = r.split(':'); return int(s), int(a)

import verbs as _verbs
VERBS, VERBS_IGNORED = _verbs.verb_hits(with_ignored=True)
names = {}
for k in list(N.keys()) + list(EXTRA.keys()):
    if k == 'allah': continue
    refs = sorted((r for r, _ in accepted.get(k, [])), key=sortkey)
    names[k] = {'count': len(refs), 'refs': refs}
    if k in NOTES: names[k]['note'] = NOTES[k]
    vh = VERBS.get(k, [])
    if vh:
        words = []
        for r, w in vh:
            if w not in [x[1] for x in words]: words.append((r, w))
        names[k]['verbs'] = {'count': len(vh), 'refs': sorted({r for r, _ in vh}, key=sortkey),
                             'examples': [{'ref': r, 'word': w} for r, w in words[:3]]}

# Forms the rule above leaves out, found by checking every name against the Quranic Arabic Corpus,
# where the word still refers to Allah. Each verse was read.
PLURAL = {   # the plural of majesty: Allah speaking as "We"
    'qadir': ['23:18', '23:95', '70:40', '75:4', '77:23'], 'muqtadir': ['43:42'], 'khaliq': ['56:59'],
    'hafiz2': ['15:9', '21:82'], 'aalim': ['21:51', '21:81'], 'warith': ['15:23', '28:58'],
    'muntaqim': ['32:22', '43:41', '44:16'], 'mujib': ['37:75'], 'sadiq': ['6:146'],
}
PRONOUN = {  # the name with a pronoun joined, referring to Allah
    'bari': ['2:54', '2:54'], 'rafi': ['3:55'],
    'waliyy': ['3:122', '5:55', '6:127', '7:155', '7:196', '34:41'],
}
EXAMPLE_WORD = {'bari': "bari'ikum, your Maker, 2:54", 'rafi': "rafi'uka, I will raise you, 3:55", 'waliyy': 'waliyyuna, our Protector, 7:155'}
for k in set(PLURAL) | set(PRONOUN):
    pl, pr = PLURAL.get(k, []), PRONOUN.get(k, [])
    n = names[k]
    base = n['count']
    n['refs'] = sorted(n['refs'] + pl + pr, key=sortkey)
    n['count'] = len(n['refs'])
    bits = []
    if pl: bits.append(f"{len(pl)} in the plural of majesty, where Allah says \"We\" (for example {pl[0]})")
    if pr: bits.append(f"{len(pr)} with a pronoun joined ({EXAMPLE_WORD[k]})")
    extra = ('Includes ' if base else 'All of them ') + ' and '.join(bits) + '.'
    if not base and len(bits) == 1: extra = 'All ' + bits[0].split(' ', 1)[1].replace(' (for example', ' (for example', 1) + '.'
    n['note'] = (n.get('note', '') + ' ' + extra).strip()

# Rabb: counted in all its forms with the Quranic Arabic Corpus, since it is nearly always joined to a
# pronoun (rabbuka, rabbi, rabbuna). Left out: a human master or king (12:23, 12:41, 12:42 twice, 12:50
# the first) and Pharaoh's claim (79:24). Plural arbab (false lords) is not counted.
_rabb_human = [('12:23', 0), ('12:41', 0), ('12:42', 0), ('12:42', 1), ('12:50', 0), ('79:24', 0)]
_seen = collections.Counter(); _rabb = 0; _rabb_plain = 0
for (s_, a_), ws in _verbs.verses.items():
    for w in ws:
        for g in w:
            if g[1] == 'N' and g[2].get('ROOT') == 'ربب' and _verbs.blem(g) == 'رب' and not (g[2]['_tags'] & {'MP', 'P', 'FP'}):
                ref = f'{s_}:{a_}'
                i = _seen[ref]; _seen[ref] += 1
                if (ref, i) in _rabb_human: break
                _rabb += 1
                if not any('PRON' in x[2]['_tags'] for x in w): _rabb_plain += 1
                break
names['rabb'] = {'count': _rabb, 'refs': ['1:2', '2:21', '17:24', '55:13', '114:1'], 'sample': True,
                 'note': f'In all its forms: {_rabb_plain} as Rabb on its own and {_rabb - _rabb_plain} joined to a pronoun '
                         '(rabbuka, Your Lord; rabbi, my Lord). Counted with the Quranic Arabic Corpus. '
                         'Not counted: a human master or king in Surah Yusuf and Pharaoh\'s claim (79:24). A few of the verses are shown.'}

# The Name Allah: counted from the word analysis (lemma Allah), with a few verses as examples
import collections as _c
_allah = sum(1 for ws in _verbs.verses.values() for w in ws for g in w
             if g[2].get('ROOT') == 'أله' and _verbs.blem(g) == 'الله')
_allahumma = sum(1 for ws in _verbs.verses.values() for w in ws for g in w
                 if g[2].get('ROOT') == 'أله' and _verbs.blem(g) == 'اللهم')
names['allah'] = {'count': _allah + _allahumma, 'refs': ['1:1', '2:255', '3:26', '20:14', '59:22', '112:1'], 'sample': True,
                  'note': f'{_allah:,} as Allah and {_allahumma} as Allahumma, the Name used in calling on Him (3:26). '
                          'Counted with the Quranic Arabic Corpus. A few of the verses are shown.'}

# Record of what was counted and what was left out, for the sources document
record = {'nouns': {}, 'verbs': {}}
for k in names:
    if k in ('allah', 'rabb'): continue
    used = names[k]['refs'] if not names[k].get('sample') else sorted((r for r, _ in accepted.get(k, [])), key=sortkey)
    acc_set = set(accepted.get(k, []))
    left = sorted((r for r, i in occ.get(k, []) if (r, i) not in acc_set), key=sortkey)
    record['nouns'][k] = {'used': used, 'ignored': left}
    record['verbs'][k] = {'used': [list(x) for x in VERBS.get(k, [])], 'ignored': [list(x) for x in VERBS_IGNORED.get(k, [])]}
json.dump(record, open('/tmp/quran_record.json', 'w', encoding='utf-8'), ensure_ascii=False)

# Pairs: two accepted occurrences side by side in the same state (both with al- or both without)
ok = {(k, r, i) for k, lst in accepted.items() for r, i in lst}
pairs = collections.defaultdict(list)
for su in Q:
    for v in su['verses']:
        ref = f"{su['id']}:{v['id']}"
        toks = v['text'].split()
        m = [match(t) for t in toks]
        for i in range(len(toks) - 1):
            a, b = m[i], m[i + 1]
            if not a or not b or a[1] != b[1]: continue
            ka, kb = a[0][0], b[0][0]
            if (ka, ref, i) in ok and (kb, ref, i + 1) in ok:
                pairs[(ka, kb)].append(ref)

MERCY = {'rahman', 'rahim', 'ghafur', 'ghaffar', 'tawwab', 'rauf', 'afuww', 'wadud', 'barr', 'halim', 'shakur',
         'shakir', 'ghafir'}
HEAR = {'sami', 'basir', 'qarib', 'mujib'}
KNOW = {'alim', 'khabir', 'latif', 'wasi', 'fattah', 'khallaq', 'hafiz', 'muhit'}
PRAISE = {'ghani', 'hamid', 'majid', 'karim', 'waliyy', 'mawla', 'nasir', 'akram', 'hafi', 'kafil'}
MAJESTY = {'wahid', 'hayy', 'qayyum', 'ali', 'azim', 'kabir', 'malik', 'haqq', 'mubin', 'quddus', 'salam', 'mumin',
           'muhaymin', 'awwal', 'akhir', 'zahir', 'batin', 'khaliq', 'bari', 'musawwir', 'maalik', 'maleek', 'ala',
           'ilah', 'rafi2'}
THEMES = ['Mercy and forgiveness', 'Hearing and seeing', 'Knowledge and awareness', 'Self-sufficiency and praise',
          'Oneness and majesty', 'Might and wisdom']
def theme(a, b):
    s = {a, b}
    for t, g in zip(THEMES, (MERCY, HEAR, KNOW, PRAISE, MAJESTY)):
        if s & g: return t
    return THEMES[-1]

pair_list = [{'a': a, 'b': b, 'refs': sorted(set(r), key=sortkey), 'count': len(r), 'theme': theme(a, b)}
             for (a, b), r in pairs.items()]
pair_list.sort(key=lambda p: (-p['count'], N.get(p['a'], {}).get('translit', p['a'])))

passages = [
    {'ref': '59:22–24', 'title': 'The end of Surah al-Hashr',
     'keys': ['aalim', 'rahman', 'rahim', 'malik', 'quddus', 'salam', 'mumin', 'muhaymin', 'aziz', 'jabbar',
              'mutakabbir', 'khaliq', 'bari', 'musawwir', 'aziz', 'hakim']},
    {'ref': '57:3', 'title': 'Surah al-Hadid', 'keys': ['awwal', 'akhir', 'zahir', 'batin', 'alim']},
    {'ref': '62:1', 'title': 'Surah al-Jumu\'ah', 'keys': ['malik', 'quddus', 'aziz', 'hakim']},
    {'ref': '2:255', 'title': 'Ayat al-Kursi', 'keys': ['hayy', 'qayyum', 'ali', 'azim']},
    {'ref': '112:1–2', 'title': 'Surah al-Ikhlas', 'keys': ['ahad', 'samad']},
]

# Descriptive phrases: a name joined to another word. Each is matched word by word on the letters.
PHRASES = [
    ('ذو الفضل العظيم', 'Dhu al-Fadl al-\'Azim', 'Possessor of great bounty', [['ذو', 'ذي', 'ذا'], ['الفضل'], ['العظيم']]),
    ('شديد العقاب', 'Shadid al-\'Iqab', 'Severe in punishment', [['شديد'], ['العقاب']]),
    ('سريع الحساب', 'Sari\' al-Hisab', 'Swift in reckoning', [['سريع'], ['الحساب']]),
    ('أرحم الراحمين', 'Arham ar-Rahimin', 'The Most Merciful of those who show mercy', [['ارحم'], ['الرحمين', 'الراحمين']]),
    ('خير الرازقين', 'Khayr ar-Raziqin', 'The Best of providers', [['خير'], ['الرزقين', 'الرازقين']]),
    ('أحكم الحاكمين', 'Ahkam al-Hakimin', 'The Most Just of judges', [['احكم'], ['الحكمين', 'الحاكمين']]),
    ('خير الحاكمين', 'Khayr al-Hakimin', 'The Best of judges', [['خير'], ['الحكمين', 'الحاكمين']]),
    ('خير الغافرين', 'Khayr al-Ghafirin', 'The Best of those who forgive', [['خير'], ['الغفرين', 'الغافرين']]),
    ('خير الفاتحين', 'Khayr al-Fatihin', 'The Best of those who judge', [['خير'], ['الفتحين', 'الفاتحين']]),
    ('خير الوارثين', 'Khayr al-Warithin', 'The Best of inheritors', [['خير'], ['الورثين', 'الوارثين']]),
    ('خير الراحمين', 'Khayr ar-Rahimin', 'The Best of those who show mercy', [['خير'], ['الرحمين', 'الراحمين']]),
    ('أحسن الخالقين', 'Ahsan al-Khaliqin', 'The Best of creators', [['احسن'], ['الخلقين', 'الخالقين']]),
    ('أسرع الحاسبين', 'Asra\' al-Hasibin', 'The Swiftest of reckoners', [['اسرع'], ['الحسبين', 'الحاسبين']]),
    ('رب العالمين', 'Rabb al-\'Alamin', 'Lord of all the worlds', [['رب'], ['العلمين', 'العالمين']]),
    ('عالم الغيب والشهادة', '\'Alim al-Ghayb wa-sh-Shahada', 'Knower of the unseen and the seen', [['عالم'], ['الغيب'], ['والشهده', 'والشهاده']]),
    ('علام الغيوب', '\'Allam al-Ghuyub', 'Knower of all that is hidden', [['علام'], ['الغيوب']]),
    ('ذو الرحمة', 'Dhu ar-Rahma', 'Possessor of mercy', [['ذو', 'ذي', 'ذا'], ['الرحمه']]),
    ('ذو انتقام', 'Dhu Intiqam', 'Owner of retribution', [['ذو', 'ذي', 'ذا'], ['انتقام', 'انتقم']]),
    ('ذو العرش', 'Dhu al-\'Arsh', 'Lord of the Throne', [['ذو', 'ذي', 'ذا'], ['العرش']]),
    ('ذو الجلال والإكرام', 'Dhu al-Jalal wa-l-Ikram', 'Owner of majesty and honour', [['ذو', 'ذي', 'ذا'], ['الجلل', 'الجلال'], ['والاكرام', 'والكرام', 'والءكرام', 'والءكرم', 'والاكرم']]),
    ('غافر الذنب', 'Ghafir adh-Dhanb', 'Forgiver of sin', [['غافر'], ['الذنب']]),
    ('قابل التوب', 'Qabil at-Tawb', 'Accepter of repentance', [['قابل'], ['التوب']]),
    ('رفيع الدرجات', 'Rafi\' ad-Darajat', 'Exalted in ranks', [['رفيع'], ['الدرجت', 'الدرجات']]),
    ('فاطر السماوات والأرض', 'Fatir as-Samawat wa-l-Ard', 'Originator of the heavens and the earth', [['فاطر'], ['السموت', 'السماوات', 'السموات']]),
    ('بديع السماوات والأرض', 'Badi\' as-Samawat wa-l-Ard', 'Originator of the heavens and the earth', [['بديع'], ['السموت', 'السماوات', 'السموات']]),
    ('مالك يوم الدين', 'Malik Yawm ad-Din', 'Master of the Day of Judgement', [['مالك'], ['يوم'], ['الدين']]),
    ('نعم المولى ونعم النصير', 'Ni\'ma al-Mawla wa Ni\'ma an-Nasir', 'An excellent Protector and an excellent Helper', [['نعم'], ['المولى', 'المولا', 'المولىا'], ['ونعم'], ['النصير']]),
    ('واسع المغفرة', 'Wasi\' al-Maghfira', 'Vast in forgiveness', [['واسع'], ['المغفره']]),
    ('شديد المحال', 'Shadid al-Mihal', 'Severe in strength', [['شديد'], ['المحال', 'المحل']]),
    ('ذو المعارج', 'Dhu al-Ma\'arij', 'Lord of the ways of ascent', [['ذو', 'ذي', 'ذا'], ['المعارج', 'المعرج']]),
]

def plain(t):
    s = skel(t).replace('ّ', '').replace('ـ', '')
    return s.replace('ء', 'ا')

def plain_noalif(s):
    return s.replace('ا', '')

VOWELLED = {'ذو الفضل العظيم': 'ذُو الْفَضْلِ الْعَظِيمِ', 'شديد العقاب': 'شَدِيدُ الْعِقَابِ', 'سريع الحساب': 'سَرِيعُ الْحِسَابِ', 'أرحم الراحمين': 'أَرْحَمُ الرَّاحِمِينَ', 'خير الرازقين': 'خَيْرُ الرَّازِقِينَ', 'أحكم الحاكمين': 'أَحْكَمُ الْحَاكِمِينَ', 'خير الحاكمين': 'خَيْرُ الْحَاكِمِينَ', 'خير الغافرين': 'خَيْرُ الْغَافِرِينَ', 'خير الفاتحين': 'خَيْرُ الْفَاتِحِينَ', 'خير الوارثين': 'خَيْرُ الْوَارِثِينَ', 'خير الراحمين': 'خَيْرُ الرَّاحِمِينَ', 'أحسن الخالقين': 'أَحْسَنُ الْخَالِقِينَ', 'أسرع الحاسبين': 'أَسْرَعُ الْحَاسِبِينَ', 'رب العالمين': 'رَبُّ الْعَالَمِينَ', 'عالم الغيب والشهادة': 'عَالِمُ الْغَيْبِ وَالشَّهَادَةِ', 'علام الغيوب': 'عَلَّامُ الْغُيُوبِ', 'ذو الرحمة': 'ذُو الرَّحْمَةِ', 'ذو انتقام': 'ذُو انْتِقَامٍ', 'ذو العرش': 'ذُو الْعَرْشِ', 'ذو الجلال والإكرام': 'ذُو الْجَلَالِ وَالْإِكْرَامِ', 'غافر الذنب': 'غَافِرُ الذَّنْبِ', 'قابل التوب': 'قَابِلُ التَّوْبِ', 'رفيع الدرجات': 'رَفِيعُ الدَّرَجَاتِ', 'فاطر السماوات والأرض': 'فَاطِرُ السَّمَاوَاتِ وَالْأَرْضِ', 'بديع السماوات والأرض': 'بَدِيعُ السَّمَاوَاتِ وَالْأَرْضِ', 'مالك يوم الدين': 'مَالِكِ يَوْمِ الدِّينِ', 'نعم المولى ونعم النصير': 'نِعْمَ الْمَوْلَىٰ وَنِعْمَ النَّصِيرُ', 'واسع المغفرة': 'وَاسِعُ الْمَغْفِرَةِ', 'شديد المحال': 'شَدِيدُ الْمِحَالِ', 'ذو المعارج': 'ذِي الْمَعَارِجِ'}
desc = []
for ar, tr, en, pat in PHRASES:
    refs = []
    for su in Q:
        for v in su['verses']:
            toks = [plain(t) for t in v['text'].split()]
            for i in range(len(toks) - len(pat) + 1):
                okp = True
                for j, alts in enumerate(pat):
                    t = toks[i + j]
                    cands = {t}
                    if j == 0:
                        for p in ('و', 'ف', 'ل', 'ب'):
                            if t.startswith(p): cands.add(t[1:])
                    if not any(c in alts for c in cands):
                        okp = False; break
                if okp: refs.append(f"{su['id']}:{v['id']}")
    desc.append({'arabic': VOWELLED.get(ar, ar), 'translit': tr, 'meaning': en, 'refs': refs, 'count': len(refs)})
desc.sort(key=lambda d: -d['count'])

extra = {k: {'arabic': a, 'translit': t, 'meaning': m} for k, (a, t, m) in EXTRA.items()}
import arabic as _AR
for _k, _n in names.items():
    if _n.get('note'):
        if _k in _AR.QNOTE_AR: _n['note_ar'] = _AR.QNOTE_AR[_k]
        else: print('no Arabic note for', _k)
for _p in passages: _p['title_ar'] = _AR.PASSAGES_AR.get(_p['title'], _p['title'])
out = {'version': 1,
       '_about': 'Generated by tools/quran_study.py. Counts: only where the word refers to Allah, with and without al-, no verbs, no attached pronouns.',
       'themes': THEMES, 'themes_ar': [_AR.THEMES_AR[t] for t in THEMES], 'names': names, 'extra': extra, 'pairs': pair_list, 'passages': passages, 'descriptions': desc}
dest = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main', 'assets', 'quran.json')
if len(sys.argv) > 1: dest = sys.argv[1]
json.dump(out, open(dest, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print('pairs', len(pair_list), sum(p['count'] for p in pair_list))
for p in pair_list[:12]: print(p['count'], p['a'], p['b'], p['theme'])
print('desc', [(d['translit'], d['count']) for d in desc])
print('zero names', [k for k, v in names.items() if v['count'] == 0])
print({k: v['count'] for k, v in names.items() if v['count']})
