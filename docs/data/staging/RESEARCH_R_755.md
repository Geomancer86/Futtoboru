# R-755 research: positions by exact title, 1925-26 (D61 G2), men with no own-article source in staging

Branch `ws/R-R-755`, 2026-12-04. Output: `proposed/positions_R-755.json` (R-749 row shape, season 1925-26). In progress; see the end.

## Method
- List rebuilt by script from origin/research plus the unmerged R-752 rows (origin/ws/R-R-752): pack_gate members of 1925-26, staged squads, core + staging people, certain dedupe drops removed, no position on the person or in any positions sidecar, no own en.wikipedia article among the staged sources, names two staged men share at a club removed: 941 men, 519 with a full staged birth (full birth first, club order).
- Per man: exact title "First Last (footballer[, born YYYY])" / "First Last"; a disambiguation entry followed only when the article held the staged club years and the exact birth. Wikidata not used; no site was dead. The Wikipedia search API returned only unrelated hits for the tried names and was dropped.
- Row only where the infobox (or lead, marked "(lead)") prints one position that maps to one group, the article holds the staged club with a year RANGE covering 1925-26 (range ending 1926 covers it, starting 1926 does not), the title ties the name and the exact birth agrees with the staged one (checked by script). R-749 mapping. Confidence low.

## Result (stopped on the time box)
- 67 rows for 1925-26: burslem-port-vale 6, huddersfield-town 5, wolverhampton-wanderers 4, southampton 4, royal-arsenal 3, sunderland 3, sheffield-united 3, west-bromwich-albion 3, west-ham-united 3, middlesbrough 3, stoke 3, newcastle-united 2, cardiff-city 2, derby-county 2, blackpool 2, oldham-athletic 2, portsmouth 2, preston-north-end 2, darlington 2, grimsby-town 2, and 1 each aston-villa, leicester-fosse, leeds-united, notts-county, sheffield-wednesday, swansea-town, hull-city, nottingham-forest, fulham.
- About 190 titles tried (list order to index ~230 of the 519 full-birth men, skipping names R-752 reported read; a 404 on a guessed title was not retried by search). About 290 full-birth men and all 422 without a full birth were not tried.
- Read and not written: defender / centre back / midfielder only; two groups in the infobox (Blyth, Bob John, Wake, Sid Binks, Elkes, Ashman, Hough, Woodhouse, Hughie Dickson, Armitage, Stephen Dearn); years not covering 1925-26 or not printed for the staged club (Devlin 1926-27, Alex Kane, Willie Wilson, Slicer, Walter Buckley, Skitt, Greaves, Liddell, Cringan); birth disagrees (Crosbie, Dale, Forster, George Carr, Jackie Carr, Joyce, Percy Whipp, Tom Watson, Clough); no infobox in the fetched text (Death, Bowen, Baron, Hannaford, Eric Sweeney, Harold Miller); wrong person (Mackie, Fred Hilton, Dickie Dale motorcyclist); redirect to a differently named page (Rawlings); the rest 404 or disambiguation without a matching entry.
- Pairing note: for flattened infoboxes (years unlabelled) no row was written.
- Gate (pack_gate.measure on a scratch copy, with the unmerged R-752 rows): 1925-26 men with a position 31.2% -> 35.6%.

## Fold (R-755, 2026-12-04)
- `incoming/R-755/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-755.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
