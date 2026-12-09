# R-253 research: England 2002-03 to 2005-06 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-253`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (FA Premier League and Football League division pages 2002-03 to 2005-06, Football League play-offs 2003-06, FA Cup finals 2003-06, League Cup finals 2003-06, 2005 and 2006 Champions League finals, 2006 UEFA Cup final, 2005 UEFA Super Cup, club-in-European-football pages of Manchester United, Chelsea, Arsenal, Newcastle United, the Liverpool matches list, the 2002-03 to 2005-06 Champions League pages (too long: only the head of each page was read, nothing staged from them except the GAK tie flag), Roman Abramovich, Chelsea F.C., English Football League, Wigan Athletic F.C.), rsssf.org `tablese/eng-intres00.html` and `eng-intres05.html` (England line-ups) and the Wikidata SPARQL endpoint (exact English label, footballer, birth, club list filtered to the clubs of the pages; batches of 22-40 labels, URLs under 2000 characters). No curl. No dead site met. Fetch summaries are a small model's read, not a transcription: every score, scorer and attendance is unverified. Only the first 100,000 characters of each long page were read (the second half of the RSSSF files was read with an offset).

## Counts
- `era/events.json` 94: 16 champion events with the FULL table each (4 Premier League, Football League First/Second/Third Division 2002-03 and 2003-04, Championship/League One/League Two 2004-05 and 2005-06; every total checked in code; printed deductions Boston United 4 (2002-03), Wrexham 10 and Cambridge United 10 (2004-05), Bury 1 (2005-06)); 12 play-off events (every leg, scorers, venues, attendances, referees as printed); 4 FA Cup and 4 League Cup finals with both XIs, subs and routes; the 2005 Champions League final (Milan 3-3 Liverpool, Istanbul, penalties, both XIs, takers in order), the 2006 Champions League final (Barcelona 2-1 Arsenal, Stade de France, both XIs), the 2006 UEFA Cup final (Middlesbrough 0-4 Sevilla, both XIs) and the 2005 Super Cup (Liverpool 3-1 CSKA Moscow, both XIs); 20 club-in-Europe summary events (Manchester United, Chelsea, Arsenal, Liverpool, Newcastle United, 2002-03 to 2005-06, per-leg scores as printed); 31 England internationals (7 Sep 2002 to 31 May 2006) with the RSSSF XI, captain, substitutions with who they replaced, scorers, referee, attendance: Euro 2004 qualifiers, friendlies and the four Euro 2004 finals matches (France, Switzerland, Croatia, Portugal on penalties); the Abramovich takeover (2003), the 2004 rebranding to Championship/League One/League Two and Wimbledon becoming Milton Keynes Dons.
- `people.json` 197 new (169 with a Wikidata birth, 13 placeholders, 4 year-only births where Wikidata gave two conflicting dates: Castedo, Puerta, Marti, Sweeney). About 110 existing men reused (one man = one id).
- `clubs.json` 1: `wigan-athletic` (new; a staged `wigan-borough` is another club).
- `seasons/2002-03..2005-06/squads.json`: 20 squad entries (finals' XIs, subs and unused subs; one entry per club per season, finals merged; `ground` set where the ground was already staged).

## Tables checked in code
All 16 tables: W+D+L = 38 (Premier League) or 46; points = 3W+D less printed deductions; goals for = goals against over the division; wins = losses; points descending.

## Conflicts and flags
- `frank-lampard-1948` is Lampard Sr (West Ham); R-242 put him in the Chelsea 2001-02 squad. The Chelsea man is staged here as `frank-lampard-1978` (Wikidata 1978-06-20, Chelsea in the club list). The R-242 squad entry should be corrected by the PM. Same shape of error avoided here for Alan Smith (`alan-smith-1962` is another man; the Manchester United/Newcastle man is `alan-smith-1980`), Neil Harris (`neil-harris-1894` vs `neil-harris-1977`), Luis Garcia (`luis-garcia-1969` vs `luis-garcia-1978`), James Morrison (1865 placeholder vs `james-morrison-1986`).
- Match by name + birth: Danny Murphy `danny-murphy-1977`, Dida `dida-1865` (born 1973-10-07), Edu `edu-1978`, Lauren `lauren-1977`, Solskjaer `ole-gunnar-solskjaer-1973` (three duplicate ids exist already: dedupe candidates `ole-gunnar-solskj-r-1865`, `ole-gunnar-solskjr-1973`).
- Placeholders (no usable exact-label Wikidata row with a club a page places him at): Alexander Hleb, Dani Alves, Cristiano Ronaldo (one exact-label row, 1985-02-05, no club returned), Eric Djemba-Djemba, Park Ji-sung, Matt Lawrence, Matthew Oakley (Wikidata label is "Matt Oakley", b. 1977-08-17, Southampton: a PM may promote it), Oleguer, Kepa, Renato, Adriano, Tiago (printed with one name), Enzo Maresca (two conflicting birth years).
- Division pages vs play-off pages: the 2003 Second Division final date (25 vs 28 May), the 2006 League One final (27 vs 28 May); the first divisional-page read gave the 2003 play-off legs scrambled, the play-off pages are staged. 2004 Third Division final shoot-out: the match text names no winner, the infobox lists Huddersfield.
- 2004 First Division semi-final shoot-out printed 5-4 on the play-off page (the division page prints 4 and 5 in the aggregate columns).
- Cup finals: 2005 League Cup attendance printed 71,622 and 78,000; 2006 UEFA Cup final 32,100 and 36,500; 2006 Champions League final 79,610 and 79,500; 2004 League Cup route Bolton v Liverpool printed 2-3 where the text says Bolton won; 2003 FA Cup page says Arsenal had a third-round bye but lists Oxford United; the FA Cup 2005 and League Cup 2004 pages place line-up headings under the wrong team (assigned by names, captain, manager). Shoot-out order in 2005 FA Cup is the page read's inference.
- 2005 UEFA Super Cup: staged (not in R-242). 2005 Champions League final route: Milan's semi-final opponent was past the part of the page read.
- England: the 6 Sep 2003 Macedonia match is printed with its half-time line oddly (as printed); Euro 2004 and friendlies from RSSSF, spellings of opponents' scorers are surnames as printed; 17 Aug 2005 Denmark: the referee's name is garbled in the source (Norwegian Tom Henning Ovrebo as the page's characters suggest, kept as printed with a flag). Attendances typed from the RSSSF dotted figures (40.705 = 40,705).
- Wikidata: same-label rows resolved by the club list (Carl Fletcher b. 1980 West Ham, Darren Ward b. 1978 Millwall, Anders Svensson b. 1976 Southampton, Paul Robinson b. 1979-10-15 Tottenham/England, Paul Jones b. 1967 Southampton, Paul Williams b. 1971 Southampton, James Collins b. 1983 West Ham, Alan Smith b. 1980). The Wikidata club filter (a regex of 27 club names) returned a short list per man; country = nation of the club (England for England-only men).

## Gaps
- English clubs' European ties other than Manchester United, Chelsea, Arsenal, Liverpool, Newcastle United: Leeds United 2002-03, Everton 2005-06 (qualifier v Villarreal), Middlesbrough, Bolton, Blackburn, Tottenham, Southampton, Manchester City, Birmingham, West Ham UEFA Cup (the finals' routes list Middlesbrough's 2005-06 path only), the UEFA Cup and Intertoto of Liverpool 2005-06 beyond the list page, Arsenal's 2002-03 dates and venues; per-leg home/away labels for Arsenal and Manchester United 2005-06.
- Champion clinch dates (placeholders) except none: no day printed on the pages read for any of the four titles.
- Grounds of the period (not staged: St Mary's, Reebok/Macron, JJB Stadium, New Den, Millennium Stadium, Atatürk Olympic Stadium, Philips Stadion, Stadium of Light, Madejski, Pride Park, Withdean, Sixfields, Galpharm, Whaddon Road); squads of Southampton, Millwall, Bolton, Wigan and CSKA carry no `ground`.
- England opponents' XIs; national-team squads (no squad shape for internationals); World Cup 2006 qualifiers and finals skipped as briefed; Euro 2004 matches not involving England skipped.

## Next batch ideas
1. English clubs' remaining European ties 2002-06 (Leeds, Everton, Middlesbrough, Bolton, Blackburn, Tottenham, Southampton, Manchester City) with per-leg scores, from the club season pages.
2. Grounds of the period (Millennium Stadium, St Mary's, Reebok, Pride Park, Stadium of Light, JJB, Madejski, Atatürk, Philips Stadion) with capacities and openings from pages read, then `ground` for the squads that lack it.
3. Scotland, Wales and Ireland 2002-06 (Old Firm, Scottish Cup finals, internationals), or England 2006-07 onward.

## Fold (R-253, 2026-12-02)
- `incoming/R-253/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 94 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 153 new, 0 identical, 44 differing, 0 squads unioned
- `seasons/2002-03/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2003-04/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2004-05/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2005-06/squads.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `aleksei-berezutski-1982` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `anders-svensson-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andrea-pirlo-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andres-palop-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andriy-shevchenko-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `chidi-odiah-1983` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `christian-abbiati-1977` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `cristiano-ronaldo-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `daniel-carvalho-1983` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `deco-1977` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `deividas-semberas-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `didier-drogba-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `djibril-cisse-1981` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `edmilson-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `el-hadji-diouf-1981` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `elvir-rahimic-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `evgeni-aldonin-1980` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fabio-rochemback-1981` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gennaro-gattuso-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gilberto-silva-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `henri-camara-1977` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `igor-akinfeev-1986` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jerzy-dudek-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `juliano-belletti-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `kaka-1982` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `kakha-kaladze-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ludovic-giuly-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mathieu-flamini-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `michael-svensson-1975` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `milos-krasic-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mohamed-sissoko-1985` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `patrice-evra-1981` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `paulo-ferreira-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rafael-marquez-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ricardo-carvalho-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rolan-gusev-1977` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ronaldinho-1980` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rui-costa-1972` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sergei-ignashevich-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `steve-finnan-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `vagner-love-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `vasili-berezutski-1982` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `veniamin-mandrykin-1981` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `yuri-zhirkov-1983` differs from the top-level record (top-level kept, sources/notes merged)
