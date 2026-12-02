# R-236: Continental Europe 1994-95 to 1997-98 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-236`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met; the 1996 and 1997 Cup Winners' Cup final pages were first tried under `European_Cup_Winners'_Cup_final` (404) and then found under `UEFA_Cup_Winners%27_Cup_final`. Pages came through the fetch tool's small summariser, so scores are `unverified`; the summariser sometimes swapped line-up headings, which each event says.

## Counts (incoming/R-236)
- `era/events.json` 174 (all `press`, news-only):
  - Champions League 1994-95 to 1997-98: every non-British qualifying tie (legs, aggregates checked in code against the page), every group (matches home-away as printed; tables recomputed in code and equal to the printed tables for all 14 full groups; the groups with a British club carry only the matches between the other clubs, no table), quarter- and semi-finals, and the four finals with both XIs, substitutes and managers (Ajax-Milan 1995, Ajax-Juventus 1996 with penalties, Dortmund-Juventus 1997, Juventus-Real Madrid 1998; headings swapped on the 1996-98 pages, assigned by scorers and managers).
  - Cup Winners' Cup finals 1996 (PSG-Rapid Wien) and 1997 (Barcelona-PSG); UEFA Cup finals 1995 (both legs), 1996 (both legs), 1997 (both legs with penalties, surnames only), 1998 (Inter-Lazio); Super Cups 1995 (Zaragoza v Ajax), 1996 (Juventus-PSG, surnames only), 1997 (Barcelona-Dortmund), all with XIs where printed.
  - Euro 96: qualifying groups 1-5 in full (tables recomputed in code, equal to the printed ones), groups 6-8 only without the Irish, Welsh and Scottish matches (no tables); the finals matches without England or Scotland (Switzerland-Netherlands, groups B, C and D with tables, three quarter-finals, the France-Czech Republic semi-final); the final Germany 2-1 Czech Republic (golden goal, Bierhoff 95') with both XIs.
  - League tables checked in code: Serie A, La Liga, Bundesliga, French Division 1, Eredivisie, Primeira Divisao and the Belgian First Division 1994-95 to 1997-98 (28), with champions, relegated clubs, top scorers and season-end dates where printed.
  - National cup finals 1995-98: Copa del Rey, DFB-Pokal (XIs), Coupe de France, Coppa Italia (both legs), KNVB Cup, Taca de Portugal, Belgian Cup (20 events; XIs only where the page prints them).
- `people.json` 103 men: 89 with a Wikidata birth (exact label, footballer, a club or national-team list holding the club the page places him at; 10 SPARQL batches under 1,700 characters, the Y/N club check done on the query result), 14 placeholders (1865) for men printed with a full name but no unambiguous Wikidata row (Taribo West; Francis Llacer, two rows; Jose Aurelio Gay; Xavi Aguado; Jaime Sanchez; and others).
- `seasons/1994-95` to `1997-98/squads.json`: 21 club-season entries: the XI and used substitutes of every final with full names (not the surnames-only ones, not the national sides of Euro 96).

## Left as printed
- Primeira Divisao 1994-95 and 1995-96: goals for do not equal goals against; Belgian First Division 1995-96: goals for and wins do not equal goals against and losses (a page misprint or a summariser slip; the events say so).
- Champions League 1994-95 qualifying PSG v Vac Samsung: the two printed legs add to 4-2, the page's aggregate says 5-1.
- 1996 DFB-Pokal final: the side of the scorer Wagner is unclear on the page; the two XIs are in the event, not assigned to clubs.
- 1997 Coupe de France final: the shoot-out takers printed give 4-3, not 5-4.
- 1996 Copa del Rey final lists four Barcelona substitutes; 1998 UEFA Cup final four Inter substitutes.
- Euro 96 qualifying dates are not printed: season-level events.

## Gaps
- 1995-96 Champions League qualifier Grasshopper v Maccabi Tel Aviv (the summary contradicted itself), the matches of every tie or group with a British club, Rangers' ties; Grasshopper/Maccabi not staged.
- Eastern European, Scandinavian, Greek and Turkish league tables 1994-98; Euro 96 squads and group-stage XIs other than the final; per-match scorers for Champions League group matches; knockout second-leg dates 1996-97; UEFA Cup and Cup Winners' Cup rounds before the finals; the two Super Cups with British clubs.
- Squads for cup-final XIs (full names are in the events), 1996 DFB-Pokal; surnames-only XIs (UEFA Cup 1997, Super Cup 1996, Copa 1998).
- Existing 1865 placeholders reused by id for about 45 men of the finals (Davids, Kluivert, Zidane, Del Piero...): their births were not corrected here.

## Next
1. UEFA Cup and Cup Winners' Cup 1994-95 to 1997-98 round by round (non-British ties); Eastern European, Scandinavian, Greek and Turkish tables.
2. Euro 96 squads (Wikidata births for the national-team men) and the group-match XIs; the Euro 96 semi-final and quarter-final XIs.
3. Wikidata births for the existing 1865 placeholders of the 1990s finals (Ajax 1995, Juventus 1996-98, Dortmund 1997, Real Madrid 1998).

## Fold (R-236, 2026-12-02)
- `incoming/R-236/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 174 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 103 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1994-95/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1995-96/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1996-97/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1997-98/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
