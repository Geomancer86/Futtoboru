"""Add certain dedupe rows for -1865 placeholder ids whose (corrected) full birth date equals a dated namesake's."""
import json
import re
import unicodedata
from collections import defaultdict

pp = json.load(open('docs/data/staging/people.json', encoding='utf-8'))
dp = 'docs/data/staging/proposed/dedupe.json'
rows = json.load(open(dp, encoding='utf-8'))
seen = {(r.get('keep'), r.get('drop')) for r in rows}
stem = lambda pid: re.sub(r'-\d{4}(-\d+)?$', '', pid)
dated = defaultdict(list)
for p in pp:
    if not re.search(r'-1865(-\d+)?$', p['id']) and len(str(p.get('born') or '')) == 10:
        dated[(stem(p['id']), p['born'])].append(p['id'])
n = 0
for p in pp:
    b = str(p.get('born') or '')
    if re.search(r'-1865(-\d+)?$', p['id']) and len(b) == 10 and not b.startswith('1865'):
        hits = dated.get((stem(p['id']), b), [])
        if len(hits) == 1 and (hits[0], p['id']) not in seen:
            rows.append({'keep': hits[0], 'drop': p['id'], 'confidence': 'certain',
                         'sources': (p.get('sources') or [])[:2],
                         'notes': f'PM scan: same name stem and same full birth date {b} (placeholder id whose birth was corrected later).'})
            n += 1
            print(hits[0], '<-', p['id'])
# Pass 2: placeholder ids often carry a club suffix (`ronaldinho-fc-barcelona-1865`), so the id stem misses them.
# Key on (folded last name, full birth date) and require compatible first names (one empty, or equal first token).
def fold(s):
    s = unicodedata.normalize('NFKD', s or '').encode('ascii', 'ignore').decode().lower()
    return re.sub(r'[^a-z ]', '', s).strip()


def first_ok(a, b):
    a, b = fold(a).split(), fold(b).split()
    return not a or not b or a[0] == b[0]


by_born = defaultdict(list)
for p in pp:
    b = str(p.get('born') or '')
    if len(b) == 10 and not b.startswith('1865') and fold(p.get('lastName')):
        by_born[(fold(p.get('lastName')), b)].append(p)
dropped = {r.get('drop') for r in rows}
for (_ln, b), group in by_born.items():
    phs = [p for p in group if re.search(r'-1865(-\d+)?$', p['id']) and p['id'] not in dropped]
    if not phs or len(group) < 2:
        continue
    dated_ids = [p for p in group if not re.search(r'-1865(-\d+)?$', p['id'])]
    # keep the single dated record, else (two placeholders with the same real date) the shortest id
    if len(dated_ids) > 1:
        continue
    keep = dated_ids[0] if dated_ids else min(phs, key=lambda p: (len(p['id']), p['id']))
    for p in phs:
        if p is keep or not first_ok(p.get('firstName'), keep.get('firstName')) or (keep['id'], p['id']) in seen:
            continue
        rows.append({'keep': keep['id'], 'drop': p['id'], 'confidence': 'certain',
                     'sources': (p.get('sources') or [])[:2],
                     'notes': f'PM scan: same last name and same full birth date {b} (placeholder id with a club suffix whose birth was set later).'})
        dropped.add(p['id'])
        n += 1
        print(keep['id'], '<-', p['id'])
open(dp, 'w', encoding='utf-8', newline='\n').write(json.dumps(rows, indent=2, ensure_ascii=False) + '\n')
print('rows added', n)
