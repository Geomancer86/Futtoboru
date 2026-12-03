# R-296: Continental Europe 2014-15 to 2017-18 (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met (en.wikipedia.org, query.wikidata.org); text on fetched pages treated as data. English Wikipedia pages and Wikidata SPARQL rows came through the fetch tool's small summariser, so every figure is `unverified`. Scratch builders stayed in `.scratch/` (untracked). Tables recomputed in code (P = W+D+L, pts = 3W+D less printed deductions, GF = GA, wins = losses, order). Model: R-287 / R-290.

## Counts (incoming/R-296)
- `era/events.json` 119, all `press`, news-only, effects empty:
  - Champions League 2014-15 to 2017-18: 32 group events (the 17 groups with no English or Scottish club carry the 12 matches and the table recomputed in code, equal to the printed one for every row; 2015-16 group E differs only in the order of Roma and Leverkusen, which the page orders by head-to-head; the 15 groups with a British club carry only the matches between the others, no table) and knockout events per round with every non-British tie (leg sums checked in code against the printed aggregate).
  - Finals with both XIs, managers, captains, substitutes used and unused: Champions League 2015 (Juventus 1-3 Barcelona, Berlin), 2016 (Real Madrid 1-1 Atlético, 5-3 on penalties, Milan), 2017 (Juventus 1-4 Real Madrid, Cardiff); Europa League 2015 (Dnipro 2-3 Sevilla, Warsaw) and 2018 (Marseille 0-3 Atlético, Lyon); Super Cups 2015 (Barcelona 5-4 Sevilla a.e.t.) and 2016 (Real Madrid 3-2 Sevilla a.e.t.); Euro 2016 final (Portugal 1-0 France a.e.t., Éder, both XIs and the three substitutes each; the page prints no unused substitutes). Super Cup 2014 was staged in R-287; Super Cup 2017 (Real Madrid v Manchester United) skipped.
  - Euro 2016 finals: groups A, D, F complete with tables recomputed (equal), groups B, C, E only the matches without England, Wales, Northern Ireland and the Republic of Ireland; round of 16 (five ties without a British or Irish side), quarter-finals (Poland-Portugal, Germany-Italy, France-Iceland), semi-final Germany-France. Qualifying groups A, C, G, H, I complete with tables recomputed (equal, with the printed deductions: Croatia 1 point in group H, Serbia 3 points in group I), groups B, D, E, F without the British and Irish sides' matches, and the play-offs without Bosnia v Ireland. Qualifying dates are not printed on the page: placeholder 31 Dec 2015 (year certainty).
  - 44 league events (Serie A, La Liga, Bundesliga, Ligue 1, Eredivisie, Primeira Liga, Belgian Pro League with regular season + play-off table, Super League Greece, Süper Lig, Russian Premier League, Ukrainian Premier League): champion, relegated, top scorer, dates, deductions as printed, full table and the code check in the note.
- `people.json` 70 new men: 66 with Wikidata births (exact label, full club statements p:P54/ps:P54, a club the match page places him at; Portuguese and French men cross-checked with the printed Euro 2016 squads page where it was readable) and 4 placeholders (Dnipro men without a usable Wikidata row or only a wrong-era namesake); about 100 men already staged were reused by id. Same-name men of another era were rejected (Sandro 1989, Marcelo placeholders, Raphaël Guerreiro 1968, Yevhen Shakhov 1962, Matheus of Royal Antwerp, Stefan Savić of Partizan/Salzburg).
- `seasons/2014-15 .. 2017-18/squads.json`: 13 club-season entries for the club finals and Super Cups (national sides are events only).

## Left as printed / defects
- Greece 2014-15: Kerkyra is printed 18th with 44 points (administratively placed last), so points are not in order and wins 233 != losses 235; Greece 2016-17: Iraklis printed 15th with 29 points above Levadiakos (26). Ukraine 2014-15: Metalist Kharkiv and Chornomorets Odesa printed with 25 matches. Ukraine 2016-17 and 2017-18: championship and relegation rounds merged in one list, so points are not in order at the join.
- Deductions equal the printed difference: Parma 7 (Serie A 2014-15), Almería 3 (La Liga 2014-15), Twente 6 and 3 (Eredivisie 2014-15, 2015-16), Greece (Panathinaikos, OFI 29, Niki Volos 13; 2015-16 Panathinaikos, AEK, PAOK, Atromitos 3 each; PAOK 3 in 2016-17; PAOK 3, Olympiacos 3, Panathinaikos 8 in 2017-18), Ukraine (Metalurh Donetsk 6, Volyn 9, Karpaty 9 in 2014-15; Volyn 18, Hoverla 9 in 2015-16; Karpaty 6, Dnipro 24, Volyn 6 in 2016-17), Belgium 2016-17 (Standard Liège zero points for the abandoned match at Charleroi).
- Page conflicts left open: Serie A 2014-15 Toni's goals (22 vs 3 in the scorers table); La Liga 2014-15 last match (23 vs 24 May), La Liga 2016-17 first match (19 vs 20 Aug); Greece 2014-15 end (10 vs 11 May); Perbet 22 vs 20 (Belgium 2015-16); the 2018 Europa League final's page; Super Cup 2015 Pedro's entry minute (93' vs start of extra time); the Euro 2016 final goal minute (108 vs 109); the 2017 Champions League final's line-ups printed under swapped headings (assigned by names and managers: unsure); Euro 2016 shoot-out tallies come from the summariser's count of the page's marks.
- Dates with no printed last-match date use a month-certainty placeholder (31 May): Süper Lig 2014-15, 2015-16; Russia 2015-16, 2016-17; Ukraine 2014-15; Belgium 2014-15 (latest date shown). Süper Lig 2016-17 is dated by the clinch date (28 May 2017), Russia 2017-18 by the "updated to" day (13 May 2018, month certainty).
- Not staged (source or time): Champions League qualifying rounds and Europa League rounds before the finals; Euro 2016 group and knockout line-ups other than the final (the pages' line-up sections were not read); Euro 2016 qualifying dates and scorers; Wikidata rows were missing for Léo Matos, Douglas Bacelar and Matheus (Dnipro); Yevhen Shakhov and Matheus had only wrong-era namesakes (placeholders); Super League Greece 2016-17 play-off table; Belgium 2014-15 relegation stated from the first read only (not cross-checked); Eredivisie/Primeira/Süper Lig dates are season dates from the infobox where no match date is printed.
- Unsure id pairs: José Giménez (2016 final line-up, printed so) and José María Giménez (2018 final line-up) treated as one man (same club and shirt 24); Saúl / Saúl Ñíguez the same; Munir (2015 Super Cup bench) matched to Wikidata label Munir El Haddadi; Sandro (2015 Super Cup bench) to Sandro Ramírez; Mariano (Sevilla 2016) reuses the staged placeholder `mariano-sevilla-1865`; Cédric is a new dated man `cedric-soares-1991` next to the staged placeholder `cedric-1865` (same man, birth from Wikidata); Marcelo reuses `marcelo-1988` while R-287 staged `marcelo-real-madrid-1865`.

## Next
1. Champions League and Europa League qualifying and knockout rounds 2014-18, Europa League finals 2016 and 2017 (English clubs, skipped here except by the brief), Euro 2016 line-ups from the match pages.
2. Smaller leagues 2014-15 to 2017-18 (the R-290 countries) and national cup finals.
3. Club records for the champions and finalists after a real alias check; the unresolved placeholder births (Fedetskyi-type spelling variants between Wikipedia and Wikidata: Artem Fedetskiy).

## Sources (fetch tool)
en.wikipedia.org season, group-stage, knockout-phase, final, Super Cup and Euro 2016 pages (URLs in each event's `sources`); query.wikidata.org SPARQL (batches under 2000 characters, exact English labels, full statements `p:P54/ps:P54`).

## Fold (R-296, 2026-12-03)
- `incoming/R-296/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 119 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 55 new, 0 identical, 15 differing, 0 squads unioned
- `seasons/2014-15/squads.json`: 3 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2015-16/squads.json`: 3 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2016-17/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2017-18/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `marc-andre-ter-stegen-1992` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `yannick-carrasco-1993` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `lucas-hernandez-1996` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `paulo-dybala-1993` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `medhi-benatia-1987` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `nikola-kalinic-1988` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `florian-thauvin-1993` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `michael-krohn-dehli-1983` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `matias-kranevitter-1993` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `cedric-1991` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-fonte-1983` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `raphael-guerreiro-1993` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `adrien-silva-1989` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joao-mario-1993` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `samuel-umtiti-1993` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2014-15/squads.json: `sevilla-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2015-16/squads.json: `sevilla-fc` differs from the top-level record (top-level kept, sources/notes merged)
