# R-304 research: England 2018-19 to 2021-22 (lane, 2026-12-03)

`python tools/data/staging.py validate --incoming R-304`: 0 errors. Model: Sonnet. Not run before hand-back: `squad_age_check.py` on the folded tree (an equivalent check of the incoming squads was run in the lane: 0 implausible ages after two fixes, see below).
Sources through the fetch tool only (a small model summarised each page, so every figure is unverified): en.wikipedia.org (Premier League, Championship, League One, League Two 2018-19 to 2021-22; EFL play-offs 2019-22; FA Cup and EFL Cup finals 2019-22; Champions League finals 2019, 2021, 2022; Europa League finals 2019, 2021), englandstats.com (match pages mid 986-1034) and the Wikidata SPARQL endpoint (exact English label, footballer, full club statements `p:P54/ps:P54`, batches of 14 labels).

## Counts
- `era/events.json` 82: 16 league champion events (all four divisions, full tables, every table checked in code: W+D+L = 38 or 46, 3W+D less printed deductions = points, goals for = goals against, wins = losses, points descending; the two points-per-game seasons checked on points, goals and wins/losses with the games played as printed); 12 play-off events (every leg, scorers, venues, attendances, referees as printed); the Bury expulsion (27 Aug 2019) and the COVID-19 suspension and restart (13 Mar 2020 onward, one neutral event each); 8 FA Cup and EFL Cup finals with both XIs, subs, unused subs and routes; 5 European finals with XIs (2019 CL Tottenham 0-2 Liverpool, 2019 EL Chelsea 4-1 Arsenal, 2021 CL Manchester City 0-1 Chelsea, 2021 EL Villarreal 1-1 Manchester United on penalties, 2022 CL Liverpool 0-1 Real Madrid); 39 England internationals 8 Sep 2018 to 14 Jun 2022 with englandstats XIs (Nations League incl. the 2019 finals, Euro 2020 qualifying, friendlies, Euro 2020 played in 2021 incl. the final v Italy).
- Printed deductions: Birmingham City 9 (2018-19 Championship), Wigan Athletic 12 (2019-20 Championship), Sheffield Wednesday 6 (2020-21 Championship; printed 12, reduced to 6 on arbitration), Reading 6 and Derby County 21 = 12 + 9 (2021-22 Championship), Bolton Wanderers 12 (2019-20 League One), Macclesfield Town 17 (2019-20 League Two). The pages print no deduction for Derby 2019-20 (nor for Premier League clubs).
- `people.json` 143 new (123 with a Wikidata birth, 20 placeholders at 1865). 170 men reused from staged/core people (same name, born 1960 or later, exactly one candidate).
- `seasons/2018-19`, `2019-20`, `2020-21`, `2021-22` `squads.json`: finals squads (XI, subs used and named unused subs) for Chelsea, Arsenal (`royal-arsenal`), Manchester City (`ardwick`), Manchester United (`newton-heath`), Liverpool, Tottenham Hotspur, Watford, Leicester City (`leicester-fosse`), Aston Villa, Villarreal, Real Madrid (`madrid-fc`) with `ground` where a ground is staged (stamford-bridge, emirates-stadium, etihad-stadium, villa-park, king-power-stadium).
- No new club, no new ground.

## Conflicts and flags
- Line-up headings swapped on the Wikipedia pages (2019, 2020, 2022 FA Cup finals; 2019, 2020, 2021 EFL Cup finals; 2019 CL final; 2019 and 2021 EL finals; 2022 CL ambiguous): assigned by managers, captains and scorers, stated in each event. The 2021 FA Cup and 2021 CL pages looked consistent with the titles.
- Prompt-injection text was found at the end of the 2021 FA Cup final page (it asked for a structured summary with formatting rules); treated as data, not followed.
- Subs: where the pages print only minutes, the pairing (who went off) is given only where the page prints it; englandstats sometimes pairs by minute (kept as printed in the substitutions text). Chelsea's "Emerson" (2019 EFL Cup, FA Cup finals) is mapped to Emerson Palmieri (same club, same season, shirt 33 on both pages); the older `emerson-1976` and `jorginho-1964` first matched by name and were removed after the age check (Jorginho of Chelsea gets 1991-12-20 from Wikidata).
- Duplicates of the same man already staged under another id: `kelechi-iheanacho-1996` / `kelechi-iheanacho-nigeria-1996` and `simon-mignolet-1988` / `simon-mignolet-belgium-1988` (first id used); new dated ids `alfonso-pedraza-1996`, `luis-diaz-1997` have a staged 1865 placeholder namesake (`alfonso-pedraza-1865` is the same man; `luis-diaz-valencia-1865` another) for the corrections pass.
- The Premier League 2018-19 champion event is dated to the season end because the page prints no match date; 2019-20 Premier League (25 June 2020) and 2020-21 (12 May 2021) have day dates as printed; Championship 2018-19 final day 5 May 2019 as listed. League events whose page prints no title-clinch date are dated to the season end (`dateCertainty` season).
- 2019-20 League One page: the fetched summary lists rows 3-8 not strictly by points per game (Wycombe 1.74 above Oxford 1.71); kept as printed. 2019-20 League Two likewise; Stevenage reprieved (note b as printed).
- 2022-03-29 England v Côte d'Ivoire: the page prints half-time 2-0 although the second goal is at 45+4'; the event says the printed half-time score is doubtful.
- Wikidata rows rejected for club mismatch (placeholder instead): Alisson (empty club lists), Andre Gray, Gerard Deulofeu, Frédéric Guilbert (no club a page places him at), Lee Grant (neither row lists Manchester United), Luke Thomas, Matt Smith (Arsenal), Dani Raba, Federico Valverde, Fer Niño, Mario Gaspar, Matteo Guendouzi, Will Hughes, Rubén Peña (two rows), Nathaniel Chalobah, Naby Keïta, Rodri, Sergio Reguilón, Sam Johnstone (lists truncated by the summary: England or Liverpool not visible), Mariano (Real Madrid). Same-name rows of other men rejected for Callum Wilson, Curtis Jones, Harvey Elliott, Emiliano Martínez, Alisson, Fabinho (four other men), Fred, Matt Smith, Rodri, Reece James, Luis Díaz.
- Country rule: club nation (Villarreal and Real Madrid spain, English clubs and England-only men england).

## Gaps
- English clubs' Champions League and Europa League ties with scores for 2018-19 to 2021-22 (group stages and knockout legs other than the five finals' routes printed in the finals events) are NOT staged: not reached.
- No 2022 European final involving an English club other than the Champions League final (Europa League 2022 Eintracht Frankfurt v Rangers and Conference League 2022 Roma v Feyenoord have no English club).
- No England squads (the national team has no staged club id); XIs live in the events. World Cup and World Cup qualifying matches skipped as briefed (englandstats mid 1010-1012 and 1022-1028).
- FA Cup and EFL Cup routes only for the finals; no semi-final line-ups. Capacities and grounds of Tottenham (new stadium), Liverpool, Manchester United, Watford not staged (no ground in squads).
- Play-off side labels not printed for some scorers (2019 League One final; 2020 Oxford-Portsmouth second leg; 2021 League One semi-finals; 2022 Mansfield-Northampton) kept as printed.

## Next batch ideas
1. English clubs in the Champions League and Europa League 2018-19 to 2021-22: group tables and knockout legs (Wikipedia group-stage and knockout pages), plus the UEFA Super Cup and Club World Cup matches.
2. The 20 placeholder men of this batch and the surname-only men, resolved through Wikipedia player pages; semi-final line-ups of the FA Cup and EFL Cup 2019-22.
3. England 2022-23 and 2023-24 (Nations League 2023, Euro 2024) in the same shape, and the 2018 World Cup / qualifying run if the brief changes.

## Fold (R-304, 2026-12-03)
- `incoming/R-304/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 143 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2018-19/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2019-20/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2020-21/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2021-22/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
