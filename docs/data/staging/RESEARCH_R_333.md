# R-333: rest of the world and South America, 2025-06 to 2026-07

Model: Sonnet 5.5. Every page read through the fetch tool (en/es.wikipedia.org; a small model summarised each page, so everything is `unverified`). Nothing from memory. Output: 34 news events in `era/events.json`, no people, clubs, grounds or squads (the line-ups sit in the event notes, as R-318/R-319 did). `python tools/data/staging.py validate --incoming R-333` -> 0 errors. League tables were parsed from the printed rows and checked in code (W+D+L = played, 3W+D = points, sum GF = sum GA, sum W = sum L); each note says the result.

## Staged
1. South America: Recopa Sudamericana 2026 (both legs, XIs); Copa Argentina 2025 final + semi-finals (no XIs on the page); Copa do Brasil 2025 final (both legs, XIs); Copa Chile 2025, Copa Colombia 2025 and Copa Paraguay 2025 finals (no XIs); Supercopa do Brasil 2026 (XIs). 2026 Apertura champions with tables: Argentina (Belgrano; two zones), Colombia (Junior; first-stage table, finals), Paraguay (Olimpia), Uruguay (Racing).
2. FIFA: Club World Cup 2025 final (XIs), round of 16 (all eight matches, XIs where printed) and the two quarter-finals the page printed; Intercontinental Cup 2025 final (XIs) and the route matches (no XIs on the page).
3. Confederations: CAF Champions League 2025-26 final (both legs, XIs), CAF Confederation Cup 2025-26 final (both legs, XIs, shoot-out), AFC Champions League Elite 2025-26 final (XIs), AFC Champions League Two 2025-26 final (result only), CONCACAF Champions Cup 2026 final (XIs, shoot-out), Leagues Cup 2025 final (XIs).
4. Domestic: Liga MX Apertura 2025 (final + table) and Clausura 2026 (final, liguilla + table), A-League Men 2025-26 (premiers, Grand Final with XIs, table), Saudi Pro League 2025-26 (table).

## Already staged, skipped
Libertadores 2025 and Sudamericana 2025 finals, the 2025 league champions of Argentina (both), Brazil, Uruguay, Chile, Colombia (both), Ecuador, Paraguay (both), Peru, Bolivia and Venezuela, the J1 / K League 1 / Chinese Super League 2025 tables, MLS Cup 2025 and the MLS 2025 conference tables, the CONCACAF Champions Cup 2025 final, the club-level Club World Cup 2025 summaries (R-318). Skipped by the brief: the 2026 World Cup and qualifiers, European competitions.

## Gaps
- **Club World Cup 2025**: the fetch tool returned no usable text for the quarter-finals Real Madrid v Borussia Dortmund and Paris Saint-Germain v Bayern Munich, both semi-finals and the 48 group matches (the bracket text came back scrambled with contradicting scores, so none of it is staged; the club-level R-318 events hold the group results of the South American clubs). Dortmund v Monterrey and Real Madrid v Juventus have partial XIs only; Palmeiras v Chelsea's Chelsea substitutes are cut off.
- **Intercontinental Cup 2025**: the two pages print XIs only for the final.
- **No XIs printed** (pages read): Copa Argentina, Copa Chile, Copa Colombia, Copa Paraguay, both Liga MX finals, the AFC Champions League Two final.
- **2026 Apertura**: Ecuador, Peru, Bolivia, Venezuela, Chile and Brazil have no finished 2026 stage by July 2026 or no page was read; the en/es page titles for Paraguay and Uruguay 2026 under the English title returned 404 (the es titles worked). Argentine Apertura 2026: only the per-zone tables were printed (no combined table), the bracket text is partly garbled; combined sums check, per-zone sums differ because of the inter-zone matches (noted in the event).
- **Supercopa Argentina 2025** (Estudiantes LP 3-2 Independiente Rivadavia after extra time): the page prints the date 12 November 2026, outside the window, so it is not staged. Printed facts for a later batch: Estadio Julio César Villagra, Córdoba; Estudiantes goals Carrillo 54', Villalba o.g. 67', Alario 95'; Independiente Rivadavia Florentín 88', Villalba 90+5'; referee Yael Falcón Pérez; coaches Alexander Medina and Alfredo Berti; XIs printed.
- Not read: J1/K League 2026 (the J1 2026 transition season), CSL 2026, Copa Uruguay, Copa Ecuador, Copa Venezuela, Copa de la Liga, 2026 Libertadores/Sudamericana (unfinished by July 2026), Japanese Emperor's Cup, Saudi King Cup, CAF Super Cup, ACL Two group stages. A-League Men 2025-26 finals series before the Grand Final were not read.
- Pages are long: all were read to the first 100,000 characters (or the offset shown in each event's note).

## Clubs with no staged id (not added, brief says no new clubs)
- Machida Zelvia (Japan; AFC Champions League Elite 2025-26 finalist).
- General Caballero JLM (Paraguay; Copa Paraguay 2025 winners, Apertura 2026 relegated): `general-caballero-zeballos-cue` is a different club (not matched).
Matched to staged ids by name/alias check: Belgrano `club-atletico-belgrano` (check: R-325 says the Córdoba club is a new id, so verify this is the right Belgrano), Independiente Rivadavia `club-sportivo-independiente-rivadavia`, Lanús `club-atletico-lanus`, Racing Montevideo `racing-club-montevideo`, Deportivo Maldonado `cd-maldonado`, Albion `albion-uruguay`, Huachipato `huachipato-talcahuano`, Deportes Limache `deportes-limache`, Junior `junior-barranquilla`, Toluca `deportivo-toluca`, Olimpia `cd-olimpia` (check against `olimpia-asuncion` of R-325: two ids for the Paraguayan club may exist), Bayern `fc-bayern-muenchen`, Inter Milan `internazionale-milano`, Seattle `seattle-sounders-apsl` (the APSL club; MLS `seattle-sounders-fc` exists per R-324), Real Madrid `madrid-fc`, Manchester City `ardwick`, Palmeiras `palestra-italia-sao-paulo`, Peñarol `curcc`.

## Unsure
- Club World Cup R16 PSG v Inter Miami: the Inter Miami XI and the PSG XI come from two separate passes of the page; Flamengo v Bayern is staged as Bayern 4-2 (goal list), while the bracket pass read the score the other way (garbled).
- Liga MX Apertura 2025 final second leg: the page prints "a.e.t." beside the 2-1 although the tie was level on aggregate 2-2 (penalties 9-8).
- Several finals pages put team headings above the wrong XI block (CAF 2026, A-League Grand Final, Intercontinental, MLS-style layout); assignment was by managers/nationalities and is noted in each event.

## Next
1. The missing Club World Cup 2025 matches (quarter-finals Real Madrid-Dortmund, PSG-Bayern, semi-finals Fluminense-Chelsea, Real Madrid-PSG, groups) via the group-stage pages (`2025_FIFA_Club_World_Cup_Group_A` ...) and the knockout page from character 200,000.
2. Domestic cups and 2026 leagues finished by July 2026: Copa Uruguay, J1 2026 East/West, K League 1 2026 to date, Emperor's Cup 2025, Saudi King Cup 2026, Egyptian/Moroccan/South African league champions 2025-26.
3. Club records for Machida Zelvia and General Caballero JLM, then people for the line-ups staged here (names are in the event notes).

## Fold (R-333, 2026-12-03)
- `incoming/R-333/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 34 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
