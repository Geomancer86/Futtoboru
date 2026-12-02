# R-66 research: Scottish club records, their Hearts-page men, dedupe pass (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-66`: 0 errors. Normal fetch tool only (en.wikipedia.org, londonhearts.com); no bot checks met.

## Counts
- clubs.json: 7 new (aberdeen, cowdenbeath, dunfermline-athletic, lochgelly-united, west-calder, wishaw-thistle, inverness-caledonian). `airdrieonians` was already staged by R-64 (not recreated; its record is complete). en and es history for all 8 (text/*/history.json). 8 grounds (Pittodrie, Broomfield Park, North End Park, East End Park, Recreation Park Lochgelly, Burngrange Park, Old Public Park Wishaw, Telford Street Park); opening dates and capacities are not on the pages. No places added.
- people.json: 30 new men at the 1865 placeholder (full names only). seasons/1901-02: Aberdeen 5 (the old Aberdeen FC of 5 May 1902), Cowdenbeath 3. seasons/1903-04: Aberdeen 10, Airdrieonians 13 (26 Dec 1903 and 27 Feb 1904). Not full squads.
- proposed/dedupe.json: 15 entries (12 certain, 3 probable).

## Matches read with no XI printed (nothing staged)
Lochgelly 4 Mar 1899, West Calder 11 May 1899, Wishaw Thistle 15 May 1899, Dunfermline 2 Oct 1899 and 1 Mar 1902, Inverness Caledonian 15 May 1900 (scorers only), Airdrieonians 15 May 1900 and 14 May 1902, Cowdenbeath 25 Aug 1902. The 1902 Aberdeen XI is surname-only apart from five names; McHardy (1903) skipped. Births not looked up for the 30 men.

## Dedupe decisions
Certain: Fairgrieve (3 ids into -2), Christie, Begbie, Hugh Morgan (-2, -3 into -1865), Harry Marshall, Mark Bell / Mark Dickson Bell, Atherton, Arridge, Robert Houston. Probable: George Philip (his page has Dundee only from 1908, so the 1897-98 Dundee line is unproven), William Blair (second Morton spell undated), Hood (no page found). Left unmerged: John Campbell (the -1865 England man, the Hibernian b. 1877 man and the Celtic b. 1872 man look like three men; the Rangers 1899 Campbell another), William Thomson (-1865 Dumbarton, -2 Third Lanark, -3 Dundee b. 1874, -4 to -7 unknown: no page links any two), Boyd (robert-boyd-1865 Leith vs -1867 Mossend/Hearts/Third Lanark: the Wikipedia page was not found; undecided).

## Next
1. Boyd, Thomson and Campbell pairs need club player lists (Leith Athletic, Third Lanark).
2. Births for the 30 new men; Aberdeen 1904-06 men via londonhearts.

## Fold (R-66, 2026-12-01)
- `incoming/R-66/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 30 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 13 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1901-02/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1903-04/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/dedupe.json: `('dedupe', 'harry-marshall-1865', 'harry-marshall-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
