"""Count staged squad rows per season (default starting years 1910 to 1929) and per club country; list the
thinnest country-seasons. A season is counted by its starting year: the folders `1913` (calendar-year
seasons: Spain, Argentina, Uruguay...) and `1913-14` both count to 1913; the two columns are also printed
apart in the "calendar" / "split" totals.

Usage: python tools/data/squad_thin_report.py [first_year] [last_year] [--thin N] [--incoming ID]
"""
import json
import os
import re
import sys
from collections import defaultdict

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
S = os.path.join(ROOT, 'docs', 'data', 'staging')
TARGETS = ['spain', 'italy', 'germany', 'france', 'netherlands', 'belgium', 'switzerland', 'austria',
           'hungary', 'czechoslovakia', 'uruguay', 'argentina', 'england', 'scotland']


def load(p):
    with open(p, encoding='utf8') as f:
        return json.load(f)


def main():
    argv = list(sys.argv[1:])
    thin = 40
    if '--thin' in argv:
        i = argv.index('--thin')
        thin = int(argv[i + 1])
        del argv[i:i + 2]
    inc = None
    if '--incoming' in argv:
        i = argv.index('--incoming')
        inc = argv[i + 1]
        del argv[i:i + 2]
    args = argv
    y0 = int(args[0]) if args else 1910
    y1 = int(args[1]) if len(args) > 1 else 1929
    clubs = {c['id']: c.get('country', '?') for c in load(os.path.join(S, 'clubs.json'))}
    core = os.path.join(ROOT, 'futtoboru-core', 'src', 'main', 'resources', 'gamedata', 'core', 'clubs.json')
    if os.path.exists(core):
        for c in load(core):
            clubs.setdefault(c['id'], c.get('country', '?'))
    years = list(range(y0, y1 + 1))
    tab = defaultdict(int)
    men = defaultdict(int)
    dirs = [os.path.join(S, 'seasons')]
    if inc:
        dirs.append(os.path.join(S, 'incoming', inc, 'seasons'))
        ic = os.path.join(S, 'incoming', inc, 'clubs.json')
        if os.path.exists(ic):
            for c in load(ic):
                clubs.setdefault(c['id'], c.get('country', '?'))
    for sdir, d in [(sd, d) for sd in dirs if os.path.isdir(sd) for d in sorted(os.listdir(sd))]:
        m = re.match(r'^(\d{4})(?:-\d{2,4})?$', d)
        p = os.path.join(sdir, d, 'squads.json')
        if not m or not os.path.exists(p) or not (y0 <= int(m.group(1)) <= y1):
            continue
        for r in load(p):
            k = (clubs.get(r['club'], 'unknown'), int(m.group(1)))
            tab[k] += 1
            men[k] += len(r.get('players', []))
    countries = sorted({k[0] for k in tab})
    print('Squad rows per starting year (calendar-year and split-season folders merged)\n')
    print('| Country | Rows | ' + ' | '.join(str(y)[2:] for y in years) + ' |')
    print('|---|---|' + '---|' * len(years))
    out = [(sum(tab[(c, y)] for y in years), c) for c in countries]
    for t, c in sorted(out, reverse=True):
        print('| %s | %d | ' % (c, t) + ' | '.join(str(tab[(c, y)]) for y in years) + ' |')
    print('| all | %d | ' % sum(o[0] for o in out) + ' | '.join(
        str(sum(tab[(c, y)] for c in countries)) for y in years) + ' |')
    print('\nThinnest country-seasons (target countries plus any with rows; rows/men; max %d shown):' % thin)
    cells = sorted((tab[(c, y)], c, y) for c in sorted(set(countries) | set(TARGETS)) for y in years
                   if c in TARGETS)
    print(', '.join('%s %d=%d/%d' % (c, y, n, men[(c, y)]) for n, c, y in cells[:thin]))
    print('\nTarget-country rows per country (all years): ' + ', '.join(
        '%s=%d' % (c, sum(tab[(c, y)] for y in years)) for c in TARGETS))


main()
