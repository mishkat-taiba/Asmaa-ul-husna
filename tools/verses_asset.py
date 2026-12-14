"""Writes app/src/main/assets/verses.json: the Arabic text (quran-json 3.1.2, Uthmani) and the English
translation of Marmaduke Pickthall (1930, public domain; tools/data/pickthall.json from
github.com/fawazahmed0/quran-api, source tanzil.net) for every verse the app refers to."""
import json, os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from catalogue import Q, N
q = json.load(open(os.path.join(HERE, '..', 'app', 'src', 'main', 'assets', 'quran.json'), encoding='utf-8'))
pk = {(v['chapter'], v['verse']): v['text'] for v in json.load(open(os.path.join(HERE, 'data', 'pickthall.json'), encoding='utf-8'))['quran']}
ar = {(s['id'], v['id']): v['text'] for s in Q for v in s['verses']}
refs = set()
def add(r):
    m = re.fullmatch(r'(\d+):(\d+)(?:[–-](\d+))?', r)
    if not m: return
    s, a, b = int(m[1]), int(m[2]), int(m[3] or m[2])
    for x in range(a, b + 1): refs.add((s, x))
for n in q['names'].values():
    for r in n['refs']: add(r)
    for r in n.get('verbs', {}).get('refs', []): add(r)
for p in q['pairs']:
    for r in p['refs']: add(r)
for d in q['descriptions']:
    for r in d['refs']: add(r)
for p in q['passages']: add(p['ref'])
for e in N.values():
    for su, a, _ in e['quran']: add(f'{su}:{a}')
out = {'_source': "Arabic: quran-json 3.1.2 (Uthmani). English: Marmaduke Pickthall, The Meaning of the Glorious Koran (1930), public domain.",
       'surahs': [s['transliteration'] for s in Q],
       'surahs_ar': [s['name'] for s in Q],
       'verses': {f'{s}:{a}': [ar[(s, a)], pk[(s, a)]] for s, a in sorted(refs)}}
json.dump(out, open(os.path.join(HERE, '..', 'app', 'src', 'main', 'assets', 'verses.json'), 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print(len(refs))
