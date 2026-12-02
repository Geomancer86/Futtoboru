# R-191 research: England 1970-71 to 1973-74 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-191`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1970-71 to 1973-74; FA Cup final pages 1971-74; League Cup final pages 1971-74; 1971 Cup Winners' Cup final, 1971 Fairs Cup final, 1972-74 UEFA Cup final pages; Arsenal 1970-71 and Derby County 1971-72 season pages; Alf Ramsey), rsssf.org `tablese/eng-intres70.html` and the Wikidata SPARQL endpoint (exact en label, footballer, birth, club list). No curl. Fetch summaries are a small model's read of each page; every table was typed from the read and checked in code.

## Counts
- `era/events.json` 67: 16 champion events (four divisions x four seasons, each with the FULL table); 4 FA Cup finals and 4 League Cup finals with both XIs and the printed routes; Chelsea's 1971 Cup Winners' Cup final (v Real Madrid, both matches), Leeds' 1971 Fairs Cup final (v Juventus, both legs), Spurs' 1972 UEFA Cup final (v Wolves), Liverpool's 1973 (v Borussia Moenchengladbach) and Spurs' 1974 (v Feyenoord) with XIs; 37 England internationals 25 Nov 1970 to 5 Jun 1974 with the England XI (RSSSF); Alf Ramsey's dismissal (1 May 1974). The 1974 World Cup finals were skipped (England did not qualify); both Poland qualifiers (6 Jun 1973 Chorzow 0-2, 17 Oct 1973 Wembley 1-1) are staged.
- `people.json` 145 new (Wikidata births; 7 placeholders: Trevor Howard (Norwich 1973: no Norwich in his Wikidata club list), Henk Wery, Jose Luis, Jose Luis Borja, Manuel Bueno, Miguel Perez, Toni Grande (Real Madrid / Feyenoord: no Wikidata match)).
- `seasons/1970-71..1973-74/squads.json` 26 squads (with `ground` where staged): the XIs and named substitutes of every final above; both sides of each final.

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds and Fourths), 2W+D = points, goals for = goals against, wins = losses, points descending. Printed exceptions kept as printed: Preston North End 1973-74 (31 points where 2W+D = 32, cause not printed), Newport County 1973-74 (45, one point deducted), Scunthorpe United 1973-74 (42 with 45 games: Exeter City v Scunthorpe never played, two points awarded; Exeter 45 games). The Third/Fourth Division tables of 1970-71 and 1971-72 were found further into the season pages (offset reads).

## Conflicts and flags
- Arsenal 1971: the FA Cup final page credits George Graham with the 101' goal (TV footage), the Arsenal season page credits Eddie Kelly. Arsenal clinched the title on 3 May 1971 (1-0 at Tottenham, Ray Kennedy) per the season page.
- Derby County 1972: title date not printed (last match 1 May 1972; Wolves 2-1 Leeds and Liverpool 0-0 at Arsenal settled it); event dated 1 May 1972 with `season` certainty. Liverpool's points: 56 in the Derby page's text, 57 in the table.
- Swapped or missing final headings (assigned by managers, goalkeepers, scorers): FA Cup 1972, 1973 and 1974; League Cup 1971, 1972 and 1974; both Cup Winners' Cup matches; Fairs Cup 1971 second leg; UEFA Cup 1972, 1973 second leg and 1974.
- England XIs: RSSSF prints 12-14 names in 17 matches (substitution marker `>NN'`); the XI is taken as the unmarked names and flagged uncertain in each event. Printed names that differ from the staged man: Alex Lindsay = Alec Lindsay, Anthony Brown = Tony Brown, MacDonald = Malcolm Macdonald. A summary read of the match list gave home-first scores that were wrong for away games (e.g. Malta 0-1 England printed as Malta v England with England's scorers); orientation was fixed from the scorer lists and checked in code (goals per side = scorers, venue = home side).
- Wikidata: two men named Phil Parkes (QPR 1950 and Wolves 1947, separate ids), Dave Watson of the 1970s printed as David Watson (Sunderland, 1946); Wikidata clubs for Frank Worthington were read truncated to 8 and Leicester City was not visible (accepted: the one footballer of that label, a Leicester player in 1974); birth place not recorded.
- Staged ids not reused for the wrong man: billy-hughes-1918 (another Billy Hughes; the Sunderland man is born 1948-12-30), john-smith-*, pirri-madrid-fc-1865 reused (placeholder). Staged club ids used: `royal-arsenal` = Arsenal, `ardwick` = Manchester City, `madrid-fc` = Real Madrid; core ids `aston-villa`, `stoke`, `wolverhampton-wanderers`.
- No staged ground for Norwich City (Carrow Road), Real Madrid, Juventus, Borussia Moenchengladbach or Feyenoord (field omitted). Foreign clubs' routes (Chelsea's CWC route, Leeds' Fairs Cup route, Spurs' 1974 route) are printed in interleaved tables and are not assigned.
- Country for each man is the nation of his club or national side (nationality not read), as in R-182; opponents' scope uses `ireland` for Northern Ireland, `russia` for the USSR, `germany` for both Germanys, `czech-republic` for Czechoslovakia, `serbia` for Yugoslavia.

## Gaps
- Joe Mercer's caretaker spell and Don Revie's appointment (not printed in the part of the Ramsey page read); the 1971 and 1973 Cup Winners' / UEFA Cup earlier rounds for Leeds, Chelsea and Spurs 1974; clinch dates for the other champions (season-only, 30 April); FA Cup 1971 route and semi-finals; opponents' XIs of the England matches; substitutes who did not play (League Cup 1971-74 minutes); QPR/Swindon/Carrow Road/Continental grounds.

## Next batch ideas
1. England 1974-75 to 1977-78 (Derby 1975, Liverpool 1976-77, Nottingham Forest 1978 under Clough, Revie's England and the 1976-78 qualifiers).
2. Scotland 1970-74 (Celtic's nine-in-a-row, Scottish Cup finals, the 1974 World Cup squad) - the Scotland 1966-70 batch from R-182's list is the model.
3. Clubs and grounds: Carrow Road, Santiago Bernabeu, Stadio Comunale (Turin), Bokelbergstadion, De Kuip, and clubs Real Madrid (staged as madrid-fc), Borussia Moenchengladbach squads of the 1970s.

## Fold (R-191, 2026-12-02)
- `incoming/R-191/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 67 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 139 new, 0 identical, 6 differing, 0 squads unioned
- `seasons/1970-71/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1971-72/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1972-73/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1973-74/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `pat-rice-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `terry-yorath-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-cassidy-1950` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-mahoney-1946` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `willie-donachie-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `hugh-curran-1943` differs from the top-level record (top-level kept, sources/notes merged)
