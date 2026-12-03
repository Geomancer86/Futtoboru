# R-294 research: England 2014-15 to 2017-18 (lane, 2026-12-02/03)

`python tools/data/staging.py validate --incoming R-294`: 0 errors. `python tools/data/squad_age_check.py`: 0 implausible. Model: Sonnet.
Sources through the fetch tool only (a small model summarised each page, so every figure is unverified): en.wikipedia.org (Premier League, Championship, League One, League Two 2014-15 to 2017-18; Football League / EFL play-offs 2015-18; FA Cup and League Cup finals 2015-18; Europa League finals 2016 and 2017, Champions League final 2018; Champions League and Europa League knockout-phase pages; London Stadium, King Power Stadium, Wembley Stadium, Gareth Southgate, List of England managers), englandstats.com (match pages mid 935-976) and the Wikidata SPARQL endpoint (exact English label, footballer, full club statements `p:P54/ps:P54`, batches of 14 labels, club list filtered to the clubs in the briefs).

## Counts
- `era/events.json` 80: 16 league champion events (Premier League and the three divisions) with the FULL table, every table checked in code (W+D+L = 38 or 46, 3W+D less printed deductions = points, goals for = goals against, wins = losses, points descending); deductions as printed: Rotherham United 3 (2014-15 Championship; "ineligible player"), Bury 3 (2015-16 League One; unregistered player). Leicester City 2015-16 is the one neutral champion event (5000/1 as printed, Ranieri, title confirmed by Chelsea 2-2 Tottenham on 2 May 2016, trophy lifted 7 May v Everton 3-1 per the King Power Stadium page). 12 play-off events (every leg, scorers, venues, attendances, referees as printed; two finals and a few legs flagged where the page is unclear); 8 FA Cup and League Cup finals with both XIs, subs, unused subs and routes; the 2016 and 2017 Europa League finals and the 2018 Champions League final with XIs; 8 season summaries of English clubs in Europe (knockout legs with scorers; group stages not read); 32 England internationals 3 Sep 2014 to 27 Mar 2018 with englandstats XIs (Euro 2016 qualifying, the four Euro 2016 finals matches incl. Iceland 2-1 England, friendlies; no World Cup qualifiers or matches); Southgate's permanent appointment (30 Nov 2016 as printed on the managers list).
- `people.json` 128 new (119 with a Wikidata birth, 9 placeholders at 1865). Reused staged men: Javier Hernandez `javier-hernandez-1988` (already staged with birth 1988-06-01), the Coke placeholder `coke-sevilla-fc-1865`, and every man already staged.
- `grounds.json` 2: `london-stadium`, `king-power-stadium`. Tottenham's Wembley tenancy (2016-17 European games, 2017-18 league) is in `proposed/ground_notes_R-294.json` (the Wembley ground is already staged as `wembley-stadium-2007`).
- `seasons/*/squads.json`: 2014-15 (4), 2015-16 (5), 2016-17 (5), 2017-18 (6) finals squads with `ground` where a ground is staged; plus the three squad_age_review fixes: `javier-hernandez-1988` in newton-heath 2010-11, new `ben-davies-1993` in swansea-town 2012-13, new `marcos-alonso-1990` in sunderland 2013-14 (Wikidata births 1993-04-24 and 1990-12-28, club lists hold Swansea City / Sunderland). The same-name men ben-davies-1888, marcos-alonso-1959, javier-hernandez-1961 are other men.
- No new club: reused `newton-heath`, `ardwick`, `royal-arsenal`, `chelsea`, `tottenham-hotspur`, `liverpool`, `aston-villa`, `crystal-palace`, `southampton`, `sevilla-fc`, `ajax-amsterdam`, `madrid-fc`.

## Conflicts and flags
- Line-up headings swapped on the Wikipedia pages (2015, 2016, 2018 FA Cup finals; 2015, 2016 League Cup finals; 2018 EFL Cup final; 2017 Europa League final looked ambiguous): assigned by managers and scorers, stated in each event. 2018 FA Cup final Hazard penalty 22' (text 21'); 2017 FA Cup final Ramsey's timing is inconsistent on the page (table 79').
- 2018 FA Cup final: Martial and Lukaku on at 73' for Lingard and Rashford, pairing not printed. 2016 League Cup final: Navas' 90' replacement is not named in words (Fernando marked off). 2016 League Cup final route: away scores on the page are listed opponent first and a few were kept only where the prose confirmed them.
- Play-offs: the 2014-15 League Two final lists Pigott 120+2' and Bentley 95' (own goal) without sides, penalties 7-6; the 2016-17 Championship final 0-0 penalties 4-3 (winner from the league table). Swindon 5-5 Sheffield United: Thompson 19' printed among Sheffield United's scorers as an own goal.
- Sevilla's 2016 substitutes Kolodziejczak, Iborra and Cristoforo are printed by surname only; likewise England's Cresswell, Cork, Tarkowski, Cook and Solanke (englandstats), and the scorers Pelle, Janssen, Narsingh, Aspas, Isco, Umtiti, Sidibe, Dembele, Bale, Novakovic, Pecnik, Brolli: kept as printed, those men are not staged (no man's forename was inferred).
- englandstats unused substitutes are not listed; the fetch summaries paired subs and the men off only where the page did (935 Norway and the 2016 Australia match carry minutes without pairs).
- Wikidata rows: Danny Rose (1988 Manchester United/England C team row rejected, 1990 Tottenham taken), Ashley Westwood (1976 row rejected, 1990 Aston Villa taken), Joe Allen (1909 row rejected, 1990 Liverpool taken). `Mariano Diaz` (not the Sevilla right-back of 2016) was rejected. The sources for the new men cite the SPARQL endpoint and the match page, not each man's Wikipedia article (article titles were not fetched). For England-only men the club-list check was the England team statement (or a Premier League club), because englandstats prints no club.
- Placeholders (9, birth 1865): Harry Maguire, Tiemoue Bakayoko, Sergio Escudero, Mariano (Sevilla), Andre Onana, Davinson Sanchez, Theo Hernandez, Cedric, Fernando (Manchester City 2016): Wikidata returned no row for the exact label.
- Country rule: club nation (Sevilla and Real Madrid spain, Ajax netherlands, English clubs and England-only men england, Swansea wales).

## Gaps
- Europe: group stages for 2014-15 to 2017-18 not staged; Liverpool v Besiktas and Tottenham v Fiorentina 2015 (dates, scorers), Gent v Tottenham 2017 (scorers), Roma v Liverpool 2018 second leg detail, Southampton and Hull qualifying ties not read. The Euro finals' routes are in the season summaries.
- No England squads: the national team has no staged club id, the XIs live in the events. England's World Cup squad, Allardyce's single match and the whole World Cup qualifying run are skipped as briefed. 2018 Nigeria friendly (2 June) is after the window.
- Title-clinch dates not printed (Championship, League One, League Two except Burton 2 May 2015, Manchester City 2018): dated to 31 May with `dateCertainty` season. The Tottenham Wembley note is a proposal, not a core edit.
- Capacities for London Stadium and King Power are the page figures (current), not season figures. Squads were staged for finals only, not full club squads.

## Next batch ideas
1. English clubs in Europe 2014-18 group stages and the missing legs (Wikipedia group-stage pages, UEFA).
2. Placeholder men of this batch (Maguire, Bakayoko, Escudero, Mariano, Onana, Sanchez, Theo Hernandez, Cedric, Fernando) and the surname-only men, resolved through their Wikipedia pages.
3. 2018-19 to 2020-21 England (Southgate's World Cup 2018 squad and run, Nations League, Euro 2020) in the same shape.

## Fold (R-294, 2026-12-03)
- `incoming/R-294/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 80 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 128 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/ground_notes_R-294.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2010-11/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2012-13/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2013-14/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2014-15/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2015-16/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2016-17/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2017-18/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2010-11/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2012-13/squads.json: `swansea-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2013-14/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
