# R-365: South America Aug-Dec 2026 (today is 2026-12-03)

Model: Sonnet 5.5. Pages read through the fetch tool (en/es.wikipedia.org); a small model summarised each page, so everything is `unverified`. Nothing from memory. `python tools/data/staging.py validate --incoming R-365` is run before each commit.

## Staged
- 13 news-only press events in `era/events.json`, 6 clubs, 5 grounds, en + es histories for the 6 clubs.
- Copa Libertadores 2026: round of 16 (8 ties, both legs, dates, venues, scorers, referees, VARs; es page), quarter-finals (3 ties in full, Fluminense v Platense leg scores only), final 28 Nov (Palmeiras 1-0 Estudiantes, XIs, subs, cards, officials; en + es final pages). Semi-finals: leg scores and penalties only (inside the final event).
- Copa Sudamericana 2026: round of 16 (four ties in full from the es page, four with leg scores only from the en page), final 21 Nov (Atlético Mineiro 0-2 Boca Juniors, XIs, subs, cards, officials) with quarter-finals and semi-finals as leg scores.
- League events: Brasileirão Série A (finished 2 Dec, Flamengo, full table), Uruguay Clausura (finished 23 Nov, Liverpool, full table), Venezuela Clausura (final 29 Nov, Táchira; Clausura and accumulated tables), Ecuador Serie A (finished, Independiente del Valle; tables), and four marked unfinished as of the page: Paraguay Clausura (127/132), Colombia Finalización (finals not played), Chile (232/240, Colo-Colo marked champions), Bolivia (no champion).
- Every aggregate was recomputed in code from the leg scores and agrees with the en tables. Every table was checked in code (W+D+L = P, 3W+D = Pts, sum GF = sum GA, sum W = sum L where the table is closed): all agree except Peñarol (26 points with a printed one-point deduction), the Venezuela Clausura table (sum GF 242 v GA 241, unresolved, noted in the event). Partial tables (Ecuador top six, top four and descent group, Bolivia with unequal games played) are staged unchecked on the sums.
- Clubs (new ids, alias check done): `recoleta-football-club` (Paraguay), `san-antonio-bulo-bulo` (Bolivia), `universitario-de-vinto`, `real-tomayapo` (Bolivia), `llaneros-fc-villavicencio`, `alianza-valledupar` (Colombia).

## Gaps and honesty notes
- The es Libertadores page text returned by the fetch tool ends inside the Palmeiras v LDU Quito quarter-final and the es Sudamericana page inside the Olimpia v Vasco second leg of the round of 16: dates, scorers, referees of the Fluminense v Platense quarter-final, the two Libertadores semi-finals, four Sudamericana round-of-16 ties, all Sudamericana quarter-finals and semi-finals could not be read (leg scores come from the en pages). The en pages print no dates for these rounds; the semi-final calendars differ (en 14-15 and 21-22 Oct, es 13-14 and 20-21 Oct).
- Libertadores round of 16 Tolima v Independiente del Valle second leg is printed 25 August (outside the 18-20 August calendar window). The Olimpia v Vasco da Gama second leg prints four scorer names for five goals.
- The 60,236 figure of the Libertadores final is the stadium figure in the venue section (the match box says no data), not staged as a crowd. Half-time 0-0 of the final is from the es page only.
- Sudamericana final: Boca's Leandro Lozano and Lautaro Blanco are both printed as LB (one position mislabelled on the page).
- Copa do Brasil 2026: the final is on 6 December 2026 (Brasília), not played yet, and the semi-finals were not read (the page text returned stops in the second round): nothing staged. Other domestic cups of Aug-Dec 2026 (Copa Argentina, Copa Chile, Copa Colombia, Copa Paraguay, Copa Uruguay) not read.
- Argentina Clausura 2026 runs to 12 December: the page text returned shows only first places after the group stage (Instituto 34, Rosario Central 34), no tables: not staged. Peru Liga 1 2026 (307 of 310 matches, champion "por definir"): no tables printed in the text read: not staged. Chile page: the text read stops before the scorers and the Copa de la Liga. Ecuador: the finals (dates, scores) and the Fase final I results were not reached. Uruguay: no final or annual table printed. Colombia: scorers list unreadable.
- Dead pages (404): en `2026_Campeonato_Uruguayo`, `2026_Chilean_Primera_División`, `2026_Chilean_Primera_División_season`, `2026_Bolivian_Primera_División`, `2026_Campeonato_Nacional`, `2026_Copa_Libertadores_knockout_stage`; es `Campeonato_Uruguayo_2026`, `Torneo_Clausura_2026_(Argentina)`, `Campeonato_Peruano_de_Fútbol_2026`, `Campeonato_Nacional_2026(_(Chile))`, `Campeonato_Boliviano_de_Fútbol_2026`, `Club_Recoleta`, `Real_Oruro`, `Club_Real_Oruro`; en `Club_Recoleta`, `San_Antonio_Bulo_Bulo`. The pages that worked are in each event's sources.
- Clubs with no record: Real Oruro (Bolivia, no page found). Internacional de Bogotá is the successor of La Equidad (`club-deportivo-la-equidad`, no new record; the page names no earlier name of its own). Alias results: Peñarol = `curcc`, Palmeiras = `palestra-italia-sao-paulo`, Cusco/Cienciano `club-cienciano-cusco`, Barcelona SC `barcelona-sc`, Estudiantes `estudiantes-la-plata`, Nacional (Uruguay) `nacional-uruguay`, Nacional (Paraguay) `nacional-asuncion`, Libertad (Paraguay) `libertad-asuncion`, GV San José `club-san-jose-oruro` (check), ABB `club-academia-del-balompie-boliviano`, Anzoátegui `deportivo-anzoategui`, Manta `manta-fc`, Central Español `central-football-club-montevideo`, Defensor Sporting `defensor-montevideo`, Everton `everton-vina-del-mar`, Montevideo City Torque `montevideo-city-torque`, LDU Quito `ldu-quito`.
- `alianza-valledupar` is staged apart from `alianza-petrolera` because the page gives a new foundation date (16 January 2024); the PM may merge or link them. `real-tomayapo` founding year: the page gives 1965 (history) and 1999 (infobox); 1965 staged.
- Existing ground `estadio-iv-centenario-tarija` has capacity 20000; the Real Tomayapo page prints 22,000 and an opening of 11 January 1950 (no correction written; economy-neutral).

## Next
1. Libertadores/Sudamericana quarter-finals and semi-finals in full (Fluminense v Platense, the semis, Sudamericana R16 rest and QF/SF) from another page layout (the club pages or match pages), and the Copa do Brasil 2026 final after 6 December.
2. Argentina Clausura 2026 and Peru Liga 1 2026 once finished (12-13 December), Colombia Finalización finals, Ecuador finals, Paraguay/Chile/Bolivia closing rounds.
3. People for the two finals' XIs (names are in the event notes).

## Fold (R-365, 2026-12-03)
- `incoming/R-365/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
