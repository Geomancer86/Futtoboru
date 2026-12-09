# R-17: Uruguay 1891-1900 (research for a later 1.x Uruguay pack)

Sources: English and Spanish Wikipedia (1900 Uruguayan Primera Division, Campeonato Uruguayo 1900, Uruguayan Football Association / AUF es, Club Nacional de Football en/es, CURCC en, Club Atletico Penarol es, Albion es, Deutscher es, Uruguay Athletic es, Montevideo Wanderers en, William Leslie Poole es, History of football in Uruguay en, Montevideo en). Not read or 404 here: en Albion page, es Wanderers, es first-international page, Argentina-Uruguay rivalry pages, RSSSF (not tried), any Montevideo census page.

## League format (for a later competitions.json entry)
Authority: Uruguay Association Football League (later Liga Uruguaya de Football 1905, AUF 1915), founded 30 March 1900 (es Albion page says February) on the initiative of Henry (Enrique Candido) Lichtenberger of Albion, who invited CURCC, Uruguay Athletic and Deutscher. First president Pedro Charter (CURCC); Poole 1901; Carlos Rowland 1902. Core has no Uruguayan authority: events use `press`, scope countries `uruguay`.
- **1900** (debut 10 June, CURCC 2-1 Albion; end date unknown): 4 clubs, double round-robin, 6 games each, 12 matches, 64 goals, no relegation, calendar-year season. Points 2 win / 0 loss (draws 0 in the table; points = 2 x wins). Table (en, from RSSSF): CURCC 6-6-0-0 36-2 12; Albion 6-4-0-2 22-6 8; Uruguay Athletic 6-1-0-5 3-25 2; Deutscher 6-1-0-5 3-31 2. Top scorer James Buchanan (CURCC) 6. Grounds: CURCC Villa Penarol, Albion Paso Molino, Deutscher Parque Central, Uruguay Athletic Punta Carretas. A 1900 newspaper gives Albion 22-8, not 22-6 (AUF table errors, es page). Third/fourth place order of Athletic and Deutscher is not stated (both 2 points; es says third and last).
- Nacional barred in 1900, admitted 22 March 1901 (runner-up; CURCC champion 1901; Nacional champion 1902).

## Gaps and decisions
- No full 1900 line-up for any club: only Buchanan, Davies (CURCC) and Lichtenberger (Albion) staged; Nacional's first XI of 25 June 1899 is in season folder `1899`. Albion's Poole/Cespedes/Sardeson men have no 1900 dates.
- Montevideo census 1889 / 1908 populations and barrio coordinates not found; places have no population or lat/lon. Place `area` omitted (core has no Uruguay area; `country` used).
- Men known by surname/first name only: 1865 placeholder, country `uruguay` assumed unless the name suggests otherwise (Buchanan scotland, Henderson/Davies/Poole england, all assumed except Poole who was born in Bromley).
- Conflicts: Albion founding 1 June 1891 (es) vs a 1882 claim (en history); CURCC founding 28 Sept vs 28 Dec; first international: Poole page says 1901, another source 20 July 1902 (Argentina 6-0), Nacional en page says Sept 1903 3-2 for a Nacional-based side; Nacional en page says Uruguay Athletic merged into it, but Uruguay Athletic es page says that was a different club (La Union) and the Punta Carretas club played to 1903; Henry Lichtenberger is not named in the en AUF page (only Pedro Charter).
- CURCC's Penarol name (1914) is only in notes: nameHistory has no open-ended `to`.
- Henry Lichtenberger: es says age 18 in 1891; placeholder born year kept.
- Not staged: Montevideo Football Club, Universitario, Defensa clubs (no founding years); the Hurlingham-style lists of founding committee men of CURCC (Hudson, Lucy, Moor, Davenport, Hopkins, Davies, Penny: surnames only, in this note only); Abelardo Vescoli, Pedro Sedgfield, Jorge Clulow (1914 era); Miguel Nebel; Jose Maria Delgado; Abdon Porte (post-1900).
- Spanish texts cover the 6 clubs plus Poole.

## Next ideas
1. RSSSF Uruguay 1900-02 plus Spanish club histories (Penarol, Nacional, Wanderers) for line-ups, match results and the 1901 first international line-ups; Montevideo census 1889/1908 (INE).
2. Uruguay 1901-1905 (Nacional's 1902 title, Wanderers, Cousenier Cup, Liga Uruguaya).
3. Montevideo British sport before 1891 (Montevideo Cricket Club, Rowing Club 1881 first match).

## Fold (R-17, 2026-12-01)
- `incoming/R-17/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1899/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
