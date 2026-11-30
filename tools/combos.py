"""Finds names of Allah that come together in the Qur'an (adjacent, same state), for study."""
import sys, collections, json, unicodedata
sys.path.insert(0, '.')
from catalogue import N, Q

SH = 'ّ'
def skel(t):
    """Letters plus shadda only; the small (dagger) alif counts as alif."""
    t = unicodedata.normalize('NFC', t)
    out = []
    for c in t:
        if c == SH: out.append(c); continue
        if c == '\u0670': out.append('ا'); continue      # dagger alif counts as alif
        if unicodedata.category(c) == 'Mn' or c in '\u0640': continue
        c = {'ٱ': 'ا', 'أ': 'ء', 'إ': 'ء', 'آ': 'ء', 'ة': 'ه', 'ؤ': 'ء', 'ئ': 'ء', 'ۥ': '', 'ۦ': ''}.get(c, c)
        out.append(c)
    s = ''.join(out).replace('ءو', 'ءو')
    return s

def core(s):
    """Drop shadda on the first letter (from the article or from tanween joining)."""
    return s[0] + s[2:] if len(s) > 1 and s[1] == SH else s

base = {}
for k, e in N.items():
    a = skel(e['arabic'])
    if ' ' in a or k == 'allah': continue
    if a.startswith('ال'): a = a[2:]
    base.setdefault(core(a), []).append(k)

EXTRA = {'خلّاق': 'khallaq', 'قدير': 'qadir_q'}
for f, k in EXTRA.items(): base.setdefault(f, []).append(k)
NAME = {k: e['translit'] for k, e in N.items()}
NAME.update({'khallaq': 'Al-Khallaq', 'qadir_q': 'Al-Qadir (qadir)'})

def match(tok):
    t = skel(tok)
    for wa in ('', 'و', 'ف', 'ل', 'ول', 'فل', 'ب', 'وب', 'فب', 'ك'):
        if wa and not t.startswith(wa): continue
        r = t[len(wa):]
        for art, d in (('ال', True), ('لل', True), ('', False)):
            if art and not r.startswith(art): continue
            s = core(r[len(art):].lstrip(SH))   # a shadda can follow the prefix (la-khabirun)
            for cand in (s, s[:-1] if s.endswith('ا') else ''):
                if len(cand) >= 3 and cand in base:
                    return base[cand], d, bool(wa)
    return None

if __name__ == '__main__':
    pairs = collections.defaultdict(list)
    runs = collections.defaultdict(list)
    for su in Q:
        for v in su['verses']:
            toks = v['text'].split()
            m = [match(t) for t in toks]
            i = 0
            while i < len(toks):
                j = i
                while j < len(toks) and m[j]: j += 1
                run = [(m[x][0], m[x][2], m[x][1]) for x in range(i, j)]
                for a in range(len(run) - 1):
                    x, y = run[a], run[a + 1]
                    if x[2] == y[2]:
                        pairs[(x[0][0], y[0][0], y[1], x[2])].append(f"{su['id']}:{v['id']}")
                if len(run) >= 3: runs[tuple(r[0][0] for r in run)].append(f"{su['id']}:{v['id']}")
                i = max(j, i + 1)
    out = sorted(pairs.items(), key=lambda kv: -len(kv[1]))
    json.dump([[a, b, wa, d, refs] for (a, b, wa, d), refs in out], open('/tmp/pairs.json', 'w'), ensure_ascii=False)
    print('distinct', len(out), 'occurrences', sum(len(v) for _, v in out))
    for (a, b, wa, d), refs in out:
        print(f"{len(refs):3d} {'al ' if d else '-- '}{NAME[a]} {'wa-' if wa else ''}{NAME[b]}  {' '.join(refs[:6])}")
    print('--- runs of 3+')
    for k, v in sorted(runs.items(), key=lambda kv: -len(kv[1])):
        print(len(v), ' '.join(NAME[x] for x in k), v[:4])
    amb = {s: ks for s, ks in base.items() if len(ks) > 1}
    print('ambiguous skeletons', {s: ks for s, ks in amb.items()})
