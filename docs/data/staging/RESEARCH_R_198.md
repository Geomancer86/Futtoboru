# R-198 research: England 1974-75 to 1977-78 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-198`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1974-75 to 1977-78; FA Cup final pages 1975-78; League Cup final pages 1975-78; 1975 and 1977 European Cup final pages; 1976 UEFA Cup final page; Don Revie, Ron Greenwood and the England managers list), rsssf.org `tablese/eng-intres70.html` and the Wikidata SPARQL endpoint (exact en label, footballer, birth, club list as a GROUP_CONCAT, batches of 22 labels). No curl. Fetch summaries are a small model's read of each page; every table was typed from the read and checked in code (`.scratch`, untracked).

## Counts
- `era/events.json` 66: 16 champion events (four divisions x four seasons, each with the FULL table: Derby 1975, Liverpool 1976 and 1977, Nottingham Forest 1978; Man United, Sunderland, Wolves, Bolton Second; Blackburn, Hereford, Mansfield, Wrexham Third; Mansfield, Lincoln, Cambridge, Watford Fourth); FA Cup finals 1975-78 with XIs and routes (the 1977 page prints no route); League Cup finals 1975 and 1976, the 1977 final plus first and second replay (Villa 3-2 Everton at Old Trafford), the 1978 final and replay (Forest 1-0 Liverpool, Robertson penalty); Leeds 0-2 Bayern (1975, with the riot and four-year UEFA ban reduced to two in one line), Liverpool 4-3 Club Brugge (1976 UEFA Cup, both legs in one event), Liverpool 3-1 Moenchengladbach (1977, Rome); Revie's appointment (July 1974, month only), resignation (11/12 July 1977), Greenwood as caretaker (17 Aug 1977); 33 England internationals 30 Oct 1974 to 24 May 1978 with the XI from RSSSF (Euro 1976 qualifiers included; all six 1978 World Cup qualifiers (Finland x2, Italy x2, Luxembourg x2) skipped).
- `people.json` 155 new (144 Wikidata births, 11 placeholders: John McDowell, Chico Hamilton, Billy Steele, Micky Burns, Hugo Robl, Eddie Krieger, Daniel De Cubber, Hugo Pieters, Norbert De Naeghel, Konrad Holenstein, Dirk Hinderyckx).
- `seasons/1974-75..1977-78/squads.json` 22 squads (with `ground` where staged): the XIs and named substitutes of every final above, both sides; staged club ids `newton-heath` = Manchester United, `ardwick` = Manchester City, `royal-arsenal` = Arsenal, `fc-bayern-muenchen`, `club-brugge`, `borussia-monchengladbach`.

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds and Fourths), 2W+D = points, goals for = goals against, wins = losses, points descending. No exceptions or deductions on these pages. Southport 1977-78 etc. rows are as printed. The 1977-78 Fourth Division table was found in the second read of the season page (offset 100000).

## Conflicts and flags
- Swapped or missing final headings (assigned by managers, captains, goalkeepers, scorers): FA Cup 1975, 1976, 1977, 1978; League Cup 1975, 1977 (all three matches); UEFA Cup 1976 (both legs).
- England XIs: RSSSF prints 11-13 names per match with substitution markers (`>NN'`); the XI is the unmarked names (checked: 11 unmarked in all 33), flagged uncertain. The 1976 Bicentennial match v Team America is not an official international (RSSSF) and is staged as such. The 1977 summer tour is credited to Les Cocker (Revie not present).
- Rummenigge: Wikidata Q152871 returned two birth dates (1955-09-25 and 1955-11-25), so only the year is staged.
- Names: Dave Watson = `david-watson-1946` (R-191), Jim Conway = `jimmy-conway-1946`; new ids for namesakes of staged men: `andy-gray-1955`, `gordon-smith-1954`, `tommy-taylor-1951`, `david-stewart-1947`, `jimmy-nicholl-1956`, `john-fraser-1953`, `john-mitchell-1952`, `john-robertson-1953` (the staged 1865/1924/1932 records are other men). Wikidata namesakes were told apart by club list (e.g. two Peter Taylors, three Dave Thomases).
- Leeds 1975: the page names Jimmy Armfield as manager; the crowd trouble and ban are one neutral line with no ban date. Hoeness' injury 37' (summary) vs 42' (line-up table).
- Revie: appointment day not printed (event dated 31 July 1974 with month certainty); the managerial table gives 11 July 1977 as his last day and the page 12 July 1977 for the Daily Mail story; the 1978 FA ban and High Court ruling years are not on the pages read. Greenwood: caretaker from 17 Aug 1977 (table), permanent in December 1977.
- Fetch-read caveats: the League Cup 1976 page leaves several early-round scores out; the 1977 FA Cup page has no route; the 1977 League Cup route has missing scores.
- No staged ground for Carrow Road (Norwich), Bayern, Brugge, Moenchengladbach (field omitted).
- Country for each man is the nation of his club or national side (nationality not read), as in R-191.

## Gaps
- Substitution minutes (League Cup 1975-77, Everton/Villa subs), FA Cup 1977 route, clinch dates of the champions (season-only, 30 April), opponents' XIs of the England matches, Brazilian/Argentine/Dutch players of the internationals, the Wikidata-less placeholders above.

## Next batch ideas
1. England 1978-79 to 1981-82 (Liverpool 1979-80-82, Forest's European Cups 1979-80, Villa 1981, Ipswich UEFA Cup 1981, Euro 1980 and the 1982 World Cup squad under Greenwood).
2. Scotland 1974-78 (Celtic, Rangers' 1975-78 titles, Scottish Cup finals, Scotland at the 1974 and 1978 World Cups).
3. Clubs and grounds: Carrow Road, Parc des Princes, Stadio Olimpico, Bokelberg, Jan Breydel and the squads of Bayern, Brugge and Moenchengladbach of the 1970s.

## Fold (R-198, 2026-12-02)
- `incoming/R-198/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 66 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 153 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/1974-75/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1975-76/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1976-77/squads.json`: 5 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1977-78/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `bjorn-andersson-1951` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `uli-hoene-1952` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1976-77/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
