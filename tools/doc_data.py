"""Writes the data file for the sources document (tools/sources_doc.js) from the catalogue and quran.json.
Run after quran_study.py, which also writes /tmp/quran_record.json. Usage: python3 doc_data.py OUT.json"""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from catalogue import N, LISTS
Q = json.load(open(os.path.join(HERE, '../app/src/main/assets/quran.json'), encoding='utf-8'))
R = json.load(open('/tmp/quran_record.json', encoding='utf-8'))
rows = []
for k, e in N.items():
    if k == 'allah': continue
    q = Q['names'].get(k, {})
    lists = [L['short'] for L in LISTS if k in L['names'] and L['id'] in ('tirmidhi', 'ibnmajah', 'ibnhajar')]
    nr, vr = R['nouns'].get(k, {}), R['verbs'].get(k, {})
    used = nr.get('used', [])
    ign = nr.get('ignored', [])
    if k == 'rabb':
        used = ['counted in all forms with the Quranic Arabic Corpus; see section 2.1']
        ign = ['12:23', '12:41', '12:42', '12:42', '12:50', '79:24']
    rows.append({'key': k, 'ar': e['arabic'], 'tr': e['translit'], 'en': e['meaning'], 'lists': ', '.join(lists),
                 'noun': q.get('count', 0), 'verb': q.get('verbs', {}).get('count', 0), 'nounUsed': used,
                 'nounIgnored': ign, 'verbUsed': vr.get('used', []), 'verbIgnored': vr.get('ignored', []),
                 'note': q.get('note', '')})
tr = {k: e['translit'] for k, e in N.items()}
json.dump({'rows': rows, 'pairs': Q['pairs'], 'desc': Q['descriptions'], 'tr': tr},
          open(sys.argv[1], 'w', encoding='utf-8'), ensure_ascii=False)
print('rows', len(rows))
