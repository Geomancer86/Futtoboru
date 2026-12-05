# R-811: births for the 1965-66 squads (1965-66 start season, roadmap item 4)

Scripted list: men in `seasons/1965-66/squads.json` whose staged record has a bare-year birth or the 1865 placeholder = 67: R-810's 55 (ardwick 13, huddersfield-town 21, small-heath 21) plus 12 others (11 foreign-club men with a bare 1865, and Everton's Jim Gabriel, who has a full date but confidence placeholder). Source: the English Wikipedia API (batched, `prop=revisions` section 0 = the infobox, up to 21 titles per request, one request at a time; no Wikidata). A row is written only when the article title is the exact name (a "(footballer...)" disambiguator counts) AND its career box has the staged club with a range covering 1965-66 (both ends printed). The printed full date becomes `born`; confidence placeholder becomes unverified.

## Written: 56 births (`proposed/staging_corrections.json`, 104 rows: 56 born + 48 confidence)
- Manchester City (ardwick) 12: Ogley, Bacuzzi, Sear, Cheetham, Horne, Kennedy, Brand, Crossan, Gray, Murray, Wood, Gomersall.
- Huddersfield 19: Atkins, Cattlin, Coddington, Dinsdale, Gilliver, Joy, Legg, Leighton, Lynn, Massie, McHale, McNab, Meagan, Nicholson, Oldfield, Quigley, Stokes, Veall, Weston.
- Birmingham (small-heath) 17: Herriot, Schofield, Fraser, R. Martin, Beard, Foster, Page, Sharples, Wylie, Bullock, Darrell, Fenton, Hockey, A. Jackson (b. 1937), Thwaites, Vowden, S. Lynn.
- Foreign clubs 8 (staged `unverified` 1865, so only `born` changes): Sanchis (Real Madrid 1965-71), Bedin (Inter 1964-74), Savoy and R. Navarro (Independiente), Pais and Santamaria (Zaragoza), Rojo and Larrauri (Athletic).
- Ranges ending 1966 count as covering 1965-66 (Gilliver 1962-66, Alf Wood 1963-66, McNab 1963-66, Gomersall 1961-66, S. Lynn 1961-66, Schofield 1950-66, Massie 1956-66, Stokes 1960-66); Quigley, Weston, Joy and Fraser are printed 1965-66.

## Conflicts
None: every staged value was the 1865 placeholder, so no printed year disagrees with a non-placeholder year.

## Not written (listed)
- Terry Hennessey (small-heath): "Terry Hennessey" has Birmingham 1959-1965, Nottingham Forest 1965-70, so the box does not put him at the staged club in 1965-66 (the season page does). Staged `terry-hennessey-1942` (1942-09-01) matches the article date; no pair listed.
- Eric Barber (Irish, b. 1942-01-18): Birmingham City 1966-1967 only. Bobby Thomson (b. 1943-12-05, staged `bobby-thomson-1943`): Wolves 1961-69, Birmingham 1969-72. Mike O'Grady: Huddersfield 1959-1965, Leeds from 1965, and the article name is "Mike", not Michael.
- David Connor: "David Connor (footballer)" has no infobox; its prose prints born 27 Oct 1945 and Manchester City 1964-1971, so a later pass may take it (not written: no career box).
- Johnny Vincent: "Johnny Vincent" is an American record producer; no footballer article found. Steve Smith (Huddersfield): "Steven Smith" disambiguation, no tied footballer found. Ramon Senarriaga, Tomas Rolan, Tomas Barrios (Independiente): no article under those names (Tomas Barrios is a tennis player); not written.
- Jim Gabriel (everton): staged 1940-10-10, confidence placeholder; "Jimmy Gabriel" (Wikipedia; Jim Gabriel redirects to it) prints 1940-10-10 and Everton 1960-67. The page does not print "Jim", so no tie by the rule; left as is.

## Dedupe pairs (`proposed/dedupe_R-811.json`, 9, all probable)
Same name, the article prints the birth of the staged dated man, and its career box holds his staged club and the 1965-66 club: Bobby Kennedy, Ralph Brand, Matt Gray (1936), Jimmy Murray (1935), Mick Meagan, Jimmy Nicholson, Jim Herriot, Malcolm Page, Trevor Hockey. Keep = the dated man, drop = the new placeholder man, 1965-66 squad entry moved.
Named as possible duplicates but not listed (the staged note names no club to check in the career box): Bob McNab, Johnny Quigley, Stan Lynn (their born rows are written; the dates equal the staged ones). Same name and date but not named in the notes: Manuel Sanchis (`manuel-sanchis-1938`) and Raul Savoy (`raul-savoy-1940`).
Hennessey and Thomson: see above, not tied.

## Fold (R-811, 2026-12-05)
- `incoming/R-811/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 104 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
