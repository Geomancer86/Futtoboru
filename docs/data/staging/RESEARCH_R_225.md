# R-225 research: Scotland, Wales and Ireland 1990-91 to 1993-94 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-225`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (season, cup final, European competition, Euro 1992 qualifying group, national results and cup list pages), londonhearts.com Scotland match pages (20 matches with both XIs), query.wikidata.org (births).

## Counts
- `era/events.json` 147: Scottish Premier Division (Rangers 1991-94) and First Division champions, each with the full table checked in code (W+D+L, points, wins = losses, GF = GA, order); League of Wales founded (1992), Cwmbran Town 1993 and Bangor City 1994 with tables; Irish League and League of Ireland champions 1991-94 with tables; 4 Scottish Cup and 4 League Cup finals with XIs; Welsh Cup, FAI Cup and Irish Cup finals (results only); Rangers' 1992-93 European Cup (10 matches, unbeaten Group A, group table); 36 European ties of Scottish, Welsh and Irish clubs; 20 Scotland matches with both XIs (Euro 1992 qualifying, the finals v Netherlands, Germany and CIS, friendlies to May 1994); Scotland v Northern Ireland 1992 (no XI); Wales (6 Euro 1992 qualifiers incl. the 1991 win v Germany, 3 v Republic of Ireland), Republic of Ireland (12) and Northern Ireland (8) matches without XIs.
- `people.json` 74: 72 with a Wikidata birth (exact label, a club in his Wikidata list that a staged event places him at), 2 placeholders (Alex Cleland: no match; Stevie Clarke: printed first name differs from Wikidata label Steve Clarke Q379535).
- `seasons/1990-91..1993-94/squads.json` 13 entries (cup-final clubs, `ground`), only men with a staged id.

## Flags (as printed, not corrected)
- First Division 1992-93 goals 711 v 712 and 1993-94 636 v 648; League of Ireland 1992-93 and 1993-94 tables are not in points order on the page (1993-94 Monaghan United 47 below Bohemians 41); 1992-93 title decided by a play-off (play-off score not read).
- Rangers v Lyngby second leg: season page 1-0 to Rangers v competition page text 1-0 Lyngby (aggregate 3-0 fits the season page). 1990 League Cup final substitution minutes (1', 2') conflict with goals.
- Attendance conflicts between londonhearts and Wikipedia (Romania 1990, USSR 1991, Switzerland 1991, Romania 1991, Norway 1992); the Ireland results and Group 7 pages disagree on minutes and attendances. Scotland v Romania 16 Oct 1991: the page's starting and replaced-man columns disagree, XI not settled. 1991 Scottish Cup final: XI headings out of order on the page; sides assigned from the narrative.
- Hearts v Atletico 1993 and Dundee United v Brondby 1993: leg order not clear from the summary.

## Gaps
- Scotland v Northern Ireland 18 Feb 1992 (londonhearts URL 404) has no XI. No XIs for Wales, Republic of Ireland, Northern Ireland (the pages print none); Wales and Ireland matches Sep 1993 to May 1994 not read (Wales results page 404).
- European ties: second round on not read for most 1990-93 competitions and after the first round in 1993-94; dates, venues and scorers missing for many first-round legs (month placeholders).
- Scottish Second Division tables; scorers, dates and XIs of the Welsh, Irish and FAI Cup finals; Euro 1992 Group B table.
- Foreign players are not staged as people (as R-217). Unsure id pairs: Gary Stevens (two ids), Walter Kidd and Gus Caesar (single staged id used by name only), Owen Coyle (placeholder `owen-coyle-1865` v new 1966), Billy Davies, Willie Miller.

## Next batch ideas
1. Later rounds of the 1990-94 European competitions for Scottish, Welsh and Irish clubs (read each page past offset 100000).
2. Welsh, Northern Irish and Republic of Ireland XIs and the Sep 1993 to May 1994 matches from other sources; Scottish Second Division tables.
3. Scotland squads 1990-94 for Rangers, Aberdeen, Celtic, Hearts, Dundee United from club-season pages.

## Fold (R-225, 2026-12-02)
- `incoming/R-225/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 147 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 74 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1990-91/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1991-92/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1992-93/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1993-94/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
