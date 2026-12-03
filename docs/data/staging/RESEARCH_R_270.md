# R-270 research: England 2010-11 to 2013-14 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-270`: 0 errors. `python tools/data/squad_age_check.py`: 0 implausible. Model: Sonnet. Sources through the fetch tool only (a small model summarised each page, so every figure is unverified): en.wikipedia.org (Premier League, Football League Championship, League One, League Two 2010-11 to 2013-14; Football League play-offs 2011-14; FA Cup and League Cup finals 2011-14; Champions League finals 2011 and 2012, Europa League final 2013, Super Cups 2012 and 2013, 2012 Club World Cup; Champions League and Europa League knockout-phase pages; Chelsea, Manchester City, Liverpool, Arsenal, Manchester United and Tottenham "in international/European football"; Alex Ferguson, Roy Hodgson, Fabio Capello; City of Manchester Stadium, Liberty Stadium, DW Stadium, Britannia Stadium), englandstats.com (match pages mid 886-929: England XIs, substitutes, scorers, referees; RSSSF eng-intres has no page after 2009) and the Wikidata SPARQL endpoint (exact English label, footballer, full club statements `p:P54/ps:P54`, batches under 2000 characters).

## Counts
- `era/events.json` 83: 16 league champion events (Premier League and the three Football League divisions, 2010-11 to 2013-14) with the FULL table in the notes, every table checked in code (W+D+L = 38 or 46, 3W+D less printed deductions = points, goals for = goals against, wins = losses, points descending): deductions as printed Plymouth Argyle 10 (2010-11), Torquay United 1 and Hereford United 3 (2010-11), Portsmouth 10 (2011-12 Championship), Port Vale 10 (2011-12), Coventry City 10 (2012-13 and 2013-14), Portsmouth 10 (2012-13 League One), AFC Wimbledon 3 (2013-14); the 2011-12 Premier League event carries the last-day Manchester City 3-2 QPR line (Zabaleta, Dzeko 92', Aguero 94') as printed; 12 play-off events (every leg, scorers, venues, attendances, referees); Ferguson's retirement (8 May 2013) and Hodgson's appointment (1 May 2012; Capello resigned 8 Feb 2012); 4 FA Cup finals and 4 League Cup finals with both XIs, subs, unused subs and routes; the 2011 and 2012 Champions League finals, the 2013 Europa League final, the 2012 and 2013 Super Cups; the 2012 Club World Cup (Chelsea only, no XIs printed); 8 season summaries of English clubs in Europe (Champions League and Europa League, dated legs where the page prints them); 32 England internationals 11 Aug 2010 to 30 May 2014 (Euro 2012 qualifying, the four Euro 2012 finals matches, friendlies; no World Cup qualifiers) with XIs and substitutions as englandstats prints them.
- `people.json` 206 new (189 with a Wikidata birth, 17 placeholders at 1865, see below).
- `grounds.json` 4: `etihad-stadium`, `liberty-stadium`, `dw-stadium`, `britannia-stadium` (capacities as printed, flagged where they are current rather than 2011-14 figures).
- `seasons/2010-11..2013-14/squads.json`: 23 squad entries (finals XIs, subs and unused subs; `ground` set for Chelsea, Manchester United, Arsenal, Birmingham, Bayern, Manchester City, Swansea, Wigan, Stoke).
- No new club: all clubs reused (`ardwick`, `newton-heath`, `royal-arsenal`, `small-heath`, `swansea-town`, `sport-lisboa-e-benfica`, `athletic-club-de-madrid`, ...).

## Conflicts and flags
- Line-up headings swapped on the Wikipedia final pages (2011 FA Cup, 2012 FA Cup, 2013 FA Cup, 2014 FA Cup, 2011 League Cup, 2014 League Cup, 2011 and 2012 Champions League, 2013 Europa League, 2012 Super Cup): assigned by managers and scorers; stated in each event.
- Wikipedia/englandstats print some names as surnames (Sanogo, Rosicky, McShane, Aluko, Boyd, Schurrle, Lukaku...): forenames resolved from staged men or Wikidata exact labels. England XIs are shirt-order lists from englandstats; the page names the substituted man in only some cases (the event says which).
- 2014 League Cup final: two Sunderland substitutions at 60' unpaired; the summary read them as Craig Gardner and Steven Fletcher, pairing not printed; semi-final shoot-out printed 1-2 while the text says Sunderland won (kept as printed). 2013 Europa League final: Benfica's 66' double substitution unpaired. 2013 Super Cup venue conflict (Fortuna Arena or Eden Arena, Prague). 2012 League Cup final: Anthony Gerrard on 99' (text 98'). The 2011-12 Champions League semi-final legs: only scores printed.
- englandstats prints Hungary's 11 Aug 2010 goal as a Jagielka own goal credited by the assistant referee; the Euro 2012 Sweden match prints "Glen Johnson (og) 49'" in the scorers list; kept as printed.
- Same-name men of another era avoided: `luis-suarez-1987` (the staged luis-suarez-* are other men), `oscar-chelsea-1865`, `lima-benfica-1865`, `andrew-davies-bradford-city-1865`. Reused staged ids: `fernandinho-athletico-paranaense-1865` (Wikidata: Fernandinho b. 1985-05-04 with Athletico Paranaense and Manchester City, the staged record carries no birth), `dani-alves-1865`, `adriano-1865`, `carlos-tevez-1865`, `ramires-1865`, `doni-1865`, `fabio-1865`, `enzo-perez-1865`, `claudio-pizarro-1865`. Wikidata gave two rows for Dean Whitehead (1982-01-12 / 01-21), Andy Wilkinson (1984-08-06 / 08-08) and Jay Bothroyd (1982-05-05 / 05-07): placeholders, not chosen. The only Pablo Hernandez row was a Chilean club man: Swansea's stays a placeholder. Michu is `miguel-perez-cuesta-1986` (Wikidata label).
- Placeholders (17): the five conflicting or mismatched Wikidata cases above, Andrew Davies (Bradford) and the single-name men not queried (Oscar, Dante, Miranda, Gabi, Koke, Adrian, Silvio, Oier, Artur, Rodrigo, Lima, Jardel).
- Club-list rule: country = nation of the club at which the man appears (Welsh clubs: Cardiff, Swansea men recorded as wales).

## Gaps
- Europa League knockout pages were read only to the round of 32 (the fetch cut the pages off): round of 16 onward for 2010-11 to 2013-14 missing, except Chelsea's 2013 route from the final. Tottenham 2010-11 to 2012-13 group stages, Manchester United's 2011-12 Champions League group and 2012-13 Europa League, Liverpool 2010-11 group scores, Newcastle, Stoke, Fulham, Aston Villa, Birmingham and Swansea group matches not staged. The Manchester United, Arsenal, Liverpool and Tottenham club pages were truncated before 2010-14.
- The 2011-12 Champions League semi-final (Chelsea v Barcelona) legs lack dates and scorers; the 2012 Club World Cup final and semi-final have no XIs on the page; the 2011 Community Shield was not staged.
- Championship/League One/League Two title-clinch dates are not printed except Championship 2010-11 (30 April 2011) and 2011-12 (21 April 2012); the others are dated to 31 May as placeholders. Capacities for Liberty, DW and Britannia are current figures, not 2011-14 ones.
- England: RSSSF has no page after 2009, so XIs come from englandstats; unused substitutes are not listed there. The 2014 World Cup squad and the World Cup qualifiers are skipped as briefed.
- Wikidata births not run for single-name Brazilians/Spaniards or for the men whose Wikidata rows conflicted.

## Next batch ideas
1. English clubs in Europe 2010-14, round of 16 onward in the Europa League and the missing group stages (Wikipedia season pages read past offset 100000, UEFA group pages).
2. Single-name men of this batch (Oscar, Dante, Miranda, Gabi, Koke, Adrian, Silvio, Rodrigo, Jardel) and the conflicting Wikidata rows resolved by their Wikipedia pages.
3. 2014-15 to 2016-17 England (Leicester 2016) in the same shape.

## Fold (R-270, 2026-12-02)
- `incoming/R-270/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 83 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 206 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2010-11/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2011-12/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2012-13/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2013-14/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
