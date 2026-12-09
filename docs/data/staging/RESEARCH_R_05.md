# R-05 governing bodies (research notes)

Added: 8 people (Kinnaird, Alcock, Marindin, Crump, Clegg, C. J. Hughes, John Holmes and Harry Mitchell of the Alliance),
18 rows in `proposed/officials.json` (field `club` holds the body slug: football-league, fa, football-alliance; same shape
as R-04), 4 era events (1888 Anderton's and Royal Hotel meetings, Kinnaird succeeds Marindin 1890, 1892 League offices),
`proposed/core_corrections.json` (IFAB dates, vote tables for existing events). McGregor, Sudell, Lockett reuse R-04 ids.

Sources: Wikipedia (League, McGregor, Sudell, Lockett, FA men, finals pages, IFAB), footballsite.co.uk, playupliverpool.com
(Nottingham Evening Post 18 Apr 1888).

Findings: Sources disagree on 22 vs 23 March 1888 (Anderton's; 23 used). Officers: McGregor chair/president, Lockett
secretary, Sudell treasurer (to 1892, then Lockett). 1890 election was by agreement, no vote. 1891 vote table is in
staging events notes via corrections. IFAB: 1889 1 Jun Belfast, 1890 2 Jun London, 1891 2 Jun Glasgow, 1892 13 Jun Llandudno
(core has 3 Jun 1889 and 1 Jun 1892). FA Cup final referees: 1888-90 Marindin, 1891 C. J. Hughes, 1892 Clegg.

Gaps (no online source found): League management committee members 1888-92, delegates at the two 1888 meetings, AGM
dates (all month-only), League umpires/referees beyond the finals, Football Alliance secretary/committee, IFAB delegates,
FA council lists. Unsure: Kinnaird's nationality field (scotland, family) ; Crump's League committee years unsourced.

Next: (1) newspaper-archive pass (British Newspaper Archive snippets, Lancashire Evening Post) for League AGM minutes 1889-92;
(2) Cup final umpires and League referees (e.g. Hughes, Clegg, Crump matches) from englandfootballonline; (3) county FA presidents.

## Fold (R-05, 2026-12-01)
- `incoming/R-05/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/officials.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
