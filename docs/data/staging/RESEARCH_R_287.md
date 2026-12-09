# R-287: Continental Europe 2010-11 to 2013-14 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-287`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met; text on fetched pages treated as data. English Wikipedia pages and Wikidata SPARQL rows came through the fetch tool's small summariser, so every figure is `unverified`. Scratch builders stayed in `.scratch/` (untracked). Tables recomputed in code.

## Counts (incoming/R-287)
- `era/events.json` 113, all `press`, news-only, effects empty:
  - Champions League 2010-11 to 2013-14: 32 group events (groups with an English or Scottish club carry only the matches between the others, no table; the 16 complete groups carry the 12 matches and the table recomputed in code, equal to the printed one for every row) and 12 knockout-round events with the non-British ties (leg scores, aggregate checked in code).
  - Finals with both XIs, managers, captains, substitutes used and unused: Champions League 2013 (Dortmund 1-2 Bayern, Wembley) and 2014 (Real Madrid 4-1 Atlético after extra time, Lisbon); Europa League 2011 (Porto 1-0 Braga), 2012 (Atlético 3-0 Athletic), 2014 (Sevilla 0-0 Benfica, 4-2 penalties); Super Cups 2010 (Atlético 2-0 Internazionale), 2011 (Barcelona 2-0 Porto), 2014 (Real Madrid 2-0 Sevilla); Euro 2012 final (Spain 4-0 Italy, Kyiv, both XIs and the substitutes used).
  - Euro 2012 finals: groups A, B, C with tables (recomputed, equal), group D only the three matches without England, quarter-finals and semi-finals without England v Italy; qualifying groups A-I (A, D, E, F, H complete with tables recomputed and equal; B, C, G, I without the British or Irish sides' matches) and the play-offs without Estonia v Republic of Ireland. Qualifying dates are not printed on the page read, so those events carry the placeholder date 31 Dec 2011 (year certainty).
  - 44 league events (champion, relegated, top scorer, dates, deductions as printed, full table, code check): Serie A, La Liga, Bundesliga, Ligue 1, Eredivisie, Primeira Liga, Super League Greece, Süper Lig, Russian Premier League (2010 calendar year, 2011-12 transitional 44-match season, 2012-13, 2013-14), Ukrainian Premier League, Belgian Pro League (regular season plus championship, Europa League and relegation play-offs) for 2010-11 to 2013-14.
- `people.json` 114 new men (86 Wikidata births with the full club statements p:P54/ps:P54, 5 births from the printed Euro 2012 squads page [Alba, Abate, Cassano, Balzaretti, Juanfran 1985-01-09], 23 placeholders); about 130 men already staged were reused by id (name + a single plausible birth; same-name men of another era were rejected: Juanfran 1976, Alberto Rodríguez 1974, Kaká 1982, Walter 1912, Djalma 1918, Fernando 1965, Júlio César 1963, Raúl 1977 for Athletic's Raúl).
- `seasons/2010-11 .. 2014-15/squads.json`: 16 club-season entries for the club finals and Super Cups; national sides are events only.

## Left as printed / defects
- Footnote deductions equal the printed differences: Serie A (Bologna 3; Atalanta 6; Sampdoria 1, Torino 1, Atalanta 2, Siena 6), Ligue 1 2012-13 Ajaccio 2, Eredivisie 2010-11 NAC Breda 1, Greece (Panathinaikos 3 and Aris 3 in 2011-12; Panathinaikos 2 and AEK 3 in 2012-13), Ukraine (Tavriya 3 in 2012-13, Volyn 3 in 2013-14). Ukraine 2011-12: a footnote prints "deducted nine points each" for Metalist and Karpaty but the rows show no difference (left as printed).
- Greece 2010-11: Iraklis is printed 16th with 35 points (above its points position); Olympiacos Volos and Kavala footnote is about 2011-12. Russia 2011-12: championship and relegation group tables are merged in one 16-club list (points not monotonic at the join) and goals for 837 vs against 835 (page rows, not resolved). Ukraine 2013-14: 28 matches per club; Arsenal Kyiv's all-zero row not staged.
- Page conflicts left open: Serie A 2011-12 start (9 vs 3 Sept 2011), Bundesliga 2010-11 dates (21 vs 20 Aug 2010, 15 vs 14 May 2011), Eredivisie 2010-11 end (15 vs 29 May 2011) and 2012-13 end (5 vs 26 May 2013), Primeira Liga start dates (2010-11, 2011-12, 2012-13, 2013-14), Greece 2012-13 end (21 Apr vs 2 Jun 2013), La Liga 2010-11 Pichichi (41 vs 40), the 2014 Champions League final's printed substitutions (Arbeloa marked on at 59' with Marcelo and Isco, a fourth change: Arbeloa not staged).
- Group and tie dates: CL dates come from the group and knockout pages; the knockout leg orientation of a second leg was fixed by the printed aggregate. Champions League 2011-12 group C/E/F details were read in two blocks; every complete group matches its printed table.
- The page for Euro 2012 qualifying did not print dates, Turkey 2013-14, Belgium 2010-11 and Ukraine 2010-11 / 2013-14 print no last-matchday date (31 May placeholders, year certainty).
- Wikidata exact-label rows were missing or ambiguous for 23 men (made placeholders): Jakub Błaszczykowski, Iker Muniain, Marcelo, Coke, Diogo Figueiras (two births), Denis Suárez, Lima (two births), Diego, Fernando, Souza, Maicon, Paulão, Alberto Rodríguez, Sílvio, Custódio, Vandinho, Alan, Paulo César, Cristiano, Djalma, Kléber, Raúl, Thiago. Possible same men as existing placeholders (not merged): Sílvio (Braga) and silvio-atletico-madrid-1865; Diego and the Atlético placeholder family.
- Wikidata Pepe returned two Real Madrid rows (1983-02-26, 1984-02-26): the staged pepe-1983 was kept. Wikidata Juanfran returned only a Real Madrid man born 1988; the Atlético man comes from the Euro 2012 squads page (1985-01-09).

## Not done (time)
- National cup finals 2010-11 to 2013-14 (no pages read); Champions League qualifying rounds; Europa League rounds before the finals; leagues of Switzerland, Austria, Denmark, Sweden, Norway, Poland, Czech Republic, Slovakia, Croatia, Serbia, Romania, Hungary, Bulgaria and the Super Cup 2012 and 2013 (Chelsea).
- Euro 2012 squads beyond the final XIs; Euro 2012 qualifying British/Irish matches.

## Next
1. National cup finals and the smaller leagues 2010-11 to 2013-14 (the R-266 countries), with Svenska Cupen from a readable source.
2. Champions League and Europa League qualifying rounds and Europa League knockout rounds 2010-11 to 2013-14.
3. Club records for champions and finalists of these countries after a real alias check.

## Sources (fetch tool)
en.wikipedia.org season pages (UEFA Champions League group stage and knockout phase pages, final pages, Super Cup pages, UEFA Euro 2012 group, knockout, qualifying, play-off and squads pages, league season pages: URLs in each event's `sources`); query.wikidata.org SPARQL (batches under 2000 characters).

## Fold (R-287, 2026-12-02)
- `incoming/R-287/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 113 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 114 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2010-11/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2011-12/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2012-13/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2013-14/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2014-15/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
