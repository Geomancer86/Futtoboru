"""Add certain dedupe rows for -1865 placeholder ids whose (corrected) full birth date equals a dated namesake's."""
import json
import re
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
open(dp, 'w', encoding='utf-8', newline='\n').write(json.dumps(rows, indent=2, ensure_ascii=False) + '\n')
print('rows added', n)
