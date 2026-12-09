# R-362: Copa Libertadores and Copa Sudamericana 2026 (Feb-Jul 2026)

Model: Sonnet 5.5. Pages read through the fetch tool (en.wikipedia.org `2026_Copa_Libertadores`, `2026_Copa_Libertadores_group_stage`, `2026_Copa_Sudamericana`, `2026_Copa_Sudamericana_group_stage`; es.wikipedia.org `Copa_Libertadores_2026`, `Copa_Sudamericana_2026`). A small model summarised each page, so everything is `unverified`. Nothing from memory. `python tools/data/staging.py validate --incoming R-362` -> 0 errors.

## Staged (21 news-only press events in `era/events.json`, no people/clubs/grounds)
- Libertadores qualifying: 3 events (first stage 3 ties, second stage 8, third stage 4), both legs per tie, dates from the es page; aggregates, penalties and the advancing team checked in code against the leg scores (all agree).
- Libertadores group stage: 8 events (groups A-H), 12 matches each (date, venue, referee, scorers, attendance where printed); each final table checked in code against the twelve scores (P, W, D, L, GF, GA, Pts; GF = GA; every ordered pair once): all eight agree. Group A includes the 7 May Medellín v Flamengo match awarded 3-0 after the abandonment (page footnotes quoted).
- Sudamericana first stage: 1 event, 16 single-leg ties with per-tie dates (es page).
- Sudamericana group stage: 8 events, same method; all eight tables agree with the scores.
- Sudamericana knockout round play-offs (21-30 July 2026): 1 event, 8 ties both legs (dates, venues, scorers, referees from the es page; aggregates from the en page, checked in code).

## Not staged, by the brief
Libertadores round of 16 (11-20 August 2026) and later, Sudamericana round of 16 (August) and later: outside the 31 July window. The Libertadores has no knockout play-offs.

## Gaps and honesty notes
- Attendance is printed for only a few matches (listed in the events); the qualifying stages print no venue, attendance or scorers, the Sudamericana first stage prints scores and dates only. The three Racing home matches of Sudamericana group E show attendance 0 (page note 9, text not printed).
- Scorers whose side the fetch could not tell are listed as "sides not printed". Libertadores group E (four matches), F (five), G (seven), H (eight) and Sudamericana C-H (a handful) are affected. The en pages' footnote text for several venue changes (Mendoza, Santa Cruz, Riestra, Montevideo City Torque, Racing, Asunción) came back as markers only.
- Libertadores group stage referee countries are printed only for groups A-F.
- Sudamericana play-offs: attendance and several VARs not printed; Universidad Central v Santos scorers have no side. Universidad Central v Santos second leg: Santos 4-2 (leg totals on the en page agree, 8-3 aggregate).
- Source conflict for the play-offs: the es page prints the Nacional-Tigre first leg at Gran Parque Central (Montevideo), the en page lists the club as Nacional (Libertadores group B, Uruguay); scope uses uruguay.
- Group tables: the page lists the tied pairs with head-to-head footnotes (Libertadores B, H; Sudamericana A, B); noted in the events.

## Clubs with no staged id (no records added)
Club Recoleta (Paraguay; `deportes-recoleta` is the Chilean club), San Antonio Bulo Bulo (Bolivia; `san-antonio-futbol-club` is the Ecuadorian club). Alias checks: Cusco FC = `real-garcilaso` (R-291 page title Cusco Fútbol Club); Peñarol `curcc`; Palmeiras `palestra-italia-sao-paulo`; Estudiantes `estudiantes-la-plata`; Universitario `universitario-de-deportes`; Nacional (Uruguay) `nacional-uruguay`; Defensor Sporting `defensor-montevideo`; Red Bull Bragantino `red-bull-bragantino`; Juventud `juventud-las-piedras`; every other club of the two competitions matched a staged id with `remaining_clubs.py --check` (Barcelona SC, LDU Quito, Audax Italiano, Deportivo Cuenca, Montevideo City Torque matched by the long-name check).

## Next
1. Libertadores and Sudamericana round of 16 to final (Aug-Nov 2026, not by July), with the quarter-finals and finals.
2. Club records for Recoleta (Paraguay) and San Antonio Bulo Bulo; people for the line-ups (the pages read print no XIs).
3. The 2026 Copa Libertadores / Sudamericana scorer-side fixes from the group pages if a later lane reads them with a page-order extract.

## Fold (R-362, 2026-12-03)
- `incoming/R-362/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
