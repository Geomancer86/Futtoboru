# R-744: StatsCrew roster births for 1925-26 and 1919-20 First Division (D61 G2)

Branch ws/R-R-744. Source: statscrew.com worldfootball rosters (t-<code>/y-1925, y-1919). 22 clubs fetched for 1925-26 (Tottenham, no candidates, skipped); 1919-20: Aston Villa, Blackburn, Bolton, Burnley, Everton, Liverpool, Man City, Man Utd, Newcastle, Notts County, Arsenal, Sunderland, WBA, Sheffield Utd (empty), Bury, Cardiff, Huddersfield, West Ham, Leicester, Birmingham (the last six empty).
Rule: exact printed name = staged name, only staged man of that name at that club-season; written only for 1865 placeholder or year-only/year-month staged births with an agreeing printed full date; ages 15-45 in every season of the id. No short/long-form ties written (no page prints both). Core births: none (all these ids are staged).
Births (47 men, 93 rows): 1925-26 royal-arsenal 1, aston-villa 1, blackburn 3, bolton 2, burnley 1, bury 3, cardiff 3, everton 2, huddersfield 2, leeds 1, leicester 1, liverpool 2, ardwick 1 (Cookson refinement), newton-heath 1, newcastle 3, sheffield-united 1, sunderland 5, wba 4, west-ham 3; 1919-20 blackburn 2, everton 2, newcastle 1, royal-arsenal 1, wba 1.
Conflicts (listed, not written): Huddersfield Billy Mercer printed 1888-05-27 v staged 1892; Newcastle Billy Hampson printed 1882-08-26 v staged 1884.
Gate (scratch copy): 1925-26 placeholder men 26.7% -> 24.2%, exact births 67.6% -> 70.2%; 1919-20 placeholder men 24.3% -> 23.3%, exact births 65.5% -> 66.5%.

## Fold (R-744, 2026-12-04)
- `incoming/R-744/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_births_R-744.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 91 new, 0 identical, 2 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'fred-pagnam-1865', 'born', '"1891-09-04"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'fred-pagnam-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
