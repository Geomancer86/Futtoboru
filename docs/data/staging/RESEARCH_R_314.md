# R-314 research: England 2022-23 to 2024-25 (lane, 2026-12-03)

`python tools/data/staging.py validate --incoming R-314`: 0 errors. Model: Sonnet. An equivalent of `squad_age_check.py` on the incoming squads (staged + incoming births): 0 implausible ages; run the real one after the fold.
Sources through the fetch tool only (a small model summarised each page, so every figure is unverified): en.wikipedia.org (Premier League, Championship, League One, League Two 2022-23 to 2024-25 incl. play-offs; FA Cup and EFL Cup finals 2023-25; UEFA Champions League, Europa League and Conference League finals and knockout-phase pages; Gareth Southgate, Thomas Tuchel and Lee Carsley articles), englandstats.com (match pages mid 1035-1068 and 1072) and the Wikidata SPARQL endpoint (exact English label, footballer, full club statements `p:P54/ps:P54`, citizenship P27, batches of about 20 labels).

## Counts
- `era/events.json` 100: 12 league champion events (all four divisions, full tables checked in code: W+D+L = 38 or 46, 3W+D less printed deductions = points, goals for = goals against, wins = losses, points descending); 9 play-off events (every leg, scorers, venues, attendances, referees as printed); 6 FA Cup and EFL Cup finals with both XIs, subs, named unused subs, routes; 4 European finals with XIs (2023 Champions League Manchester City 1-0 Inter, Istanbul; 2023 Conference League Fiorentina 1-2 West Ham United, Prague; 2025 Europa League Tottenham Hotspur 1-0 Manchester United, Bilbao; 2025 Conference League Real Betis 1-4 Chelsea, Wroclaw); 39 events for English clubs' Champions League, Europa League and Conference League knockout ties (both legs with scores, the Conference League ones one event per club run); 27 England internationals 23 Sep 2022 to 10 Jun 2025 with englandstats XIs (Nations League 2022-23 and 2024-25, Euro 2024 qualifying, friendlies, the seven Euro 2024 finals matches incl. the final v Spain in Berlin); 3 manager events (Southgate's resignation 16 Jul 2024, Carsley interim from 9 Aug 2024, Tuchel named 16 Oct 2024 effective 1 Jan 2025).
- Printed deductions: Everton 8 (10 reduced to 6, plus 2) and Nottingham Forest 4 (2023-24 Premier League); Reading 6 and Wigan Athletic 6 (2022-23 Championship); Sheffield United 2 (2024-25 Championship); Wigan Athletic 8 and Reading 6 (2023-24 League One); Morecambe 3 (2023-24 League Two). Each table row checks with the deduction applied.
- `people.json` 158 new (119 with a Wikidata birth, 39 placeholders at 1865). 157 men reused from staged/core people (same name, born 1960 or later, exactly one candidate; Fred = `fred-1993`, "Emerson" of West Ham 2023 = `emerson-palmieri-1994`, the same man as R-304's Chelsea Emerson; `emerson-1976` and `pablo-garcia-1977` were rejected as other men and Pablo Garcia of Real Betis gets 2006-06-13).
- `seasons/2022-23` (6 squads), `2023-24` (4), `2024-25` (8): finals squads (XI, subs used, named unused subs) for Manchester United (`newton-heath`), Newcastle United, Manchester City (`ardwick`), Chelsea, Liverpool, Crystal Palace, Internazionale (`internazionale-milano`), Fiorentina (`acf-fiorentina`), West Ham United, Tottenham Hotspur, Real Betis, with `ground` where a ground is staged (old-trafford, st-james-park-newcastle, etihad-stadium, stamford-bridge, anfield, selhurst-park, stadio-san-siro-milan, london-stadium, benito-villamarin-sevilla).
- No new club, no new ground.

## Conflicts and flags
- Line-up headings swapped on the Wikipedia pages (2023 FA Cup, 2024 EFL Cup, 2025 EFL Cup, 2025 FA Cup, 2023 Conference League, 2025 Europa League, 2025 Conference League finals): assigned by players and managers, stated in each event.
- Country rule: a new man's country is his single Wikidata citizenship when it is one (not "United Kingdom"); otherwise England when his club list holds the England men's national team, else his national team in the club list, else the nation of the club a page places him at (the notes say which).
- Wikidata rows rejected for club mismatch (placeholder): Christian Kouame, Pietro Terracciano, Rolando Mandragora, Romain Perraud, Aleksa Terzic, Alessandro Bianco, Alfie Whiteman, Will Hughes, Dorde Petrovic (club list showed New England Revolution only), Flynn Downes, Brandon Austin, Jesus Rodriguez, Dodo (three same-name men). No Wikidata row returned for Alfie Gilchrist, Arthur Cabral, Billy Gee, Damola Ajayi, Freddie Potts, Harry Amass, Igor, James McConnell, Jimi Tauriainen, Justin Devenny, Lewis Koumas, Manu Gonzalez, Marc Guiu, Mateo Flores, Mathis Amougou, Maximo Perrone, Mikey Moore, Natan, Nico Gonzalez, Oscar Bobb, Romain Esse, Sven Botman, Toby Collyer, Tyrique George, Vitor Reis, Angel Ortiz (the summariser of the SPARQL output may have dropped rows).
- `will-hughes-1865` is an already staged placeholder (R-304) reused for the Crystal Palace Will Hughes; `sam-johnstone-1993` (new, Wikidata) is the same man as the staged `sam-johnstone-1865` (corrections pass).
- The Wikipedia pages' scorer lists for some play-off legs were ambiguous or inconsistent (2023-24 League One Bolton-Barnsley second leg, 2023-24 League Two Milton Keynes Dons-Crawley second leg, 2024-25 League One Stockport-Leyton Orient second leg, 2023-24 Championship Southampton-West Bromwich Albion): the events print them as read and say where the sides are unclear. The 2023-24 Champions League Arsenal-Porto second leg score did not match the printed aggregate and is flagged, not resolved.
- Euro 2024 round of 16 (Slovakia 1-2 England): the englandstats extra-time substitution line printed Harry Kane and Jude Bellingham as the players off for Konsa and Gallagher at 106', which looks doubtful; kept as printed and said so.
- The Premier League 2022-23 and 2024-25 title dates print the day and month only (20 May, 27 April); the year follows from the season.
- Fetch summaries of the Wikipedia knockout pages were cut at 100,000 characters; later sections were read with offset 100000.
- Tuchel's first match as printed (Albania, 21 Mar 2025) and the 2026 qualifiers were skipped as briefed; the Senegal friendly of 10 Jun 2025 is staged. No 2022 World Cup match staged.

## Gaps
- Europa League and Conference League group/league phases, qualifying ties and the Champions League league phases are not staged; Newcastle United (2023-24 Champions League group stage) has no knockout tie, so no event. No Super Cup or Club World Cup matches.
- No England squad entry (the national team has no staged club id); XIs live in the events. England unused substitutes are not listed on englandstats.
- FA Cup and EFL Cup routes only for the finals; no semi-final line-ups. Grounds of Tottenham Hotspur (new stadium) and Fiorentina are not staged, so those squads carry no `ground`.
- Title-clinch dates for the Championship and the two lower divisions are not printed (dated to the season end).

## Next batch ideas
1. English clubs in Europe 2022-25: league-phase and group-stage tables and results, qualifying ties, UEFA Super Cup 2023 and 2025, Club World Cup.
2. The 39 placeholder men of this batch, resolved through Wikipedia player pages; FA Cup and EFL Cup semi-finals 2023-25 with line-ups.
3. England 2025-26 (World Cup qualifiers and friendlies after the brief's cut) and the FA Community Shield finals 2022-25.

## Fold (R-314, 2026-12-03)
- `incoming/R-314/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 100 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 155 new, 0 identical, 3 differing, 0 squads unioned
- `seasons/2022-23/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2023-24/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2024-25/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `dodo-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-mcconnell-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `will-hughes-1865` differs from the top-level record (top-level kept, sources/notes merged)
