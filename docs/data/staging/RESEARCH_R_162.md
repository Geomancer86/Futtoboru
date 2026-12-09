# R-162 research: England 1954-55 to 1957-58 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-162`: 0 errors (114 new warnings, the usual no-position / XI-only / placeholder kinds). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1954-55 to 1957-58, FA Cup final pages 1955-58, European Cup 1956-57 and 1957-58, Munich air disaster, Wolverhampton Wanderers F.C. v Budapest Honvéd FC, Molineux Stadium, 1954-55 in English football), rsssf.org `tablese/eng-intres50.html` (England XIs with clubs, captain, referee, crowd) and the Wikidata SPARQL endpoint (exact en label, footballer; birth plus birthplace and citizenship for the chosen items). No curl. Fetch summaries are a small model's read of the page, so every table was typed from the read and checked in code.

## Counts
- `era/events.json` 63 new: 16 champion events (First, Second, Third North, Third South for 1954-55 to 1957-58) each with the FULL table; 4 FA Cup finals 1955-58 with both XIs, captains, managers, scorers (Trautmann's broken neck 1956 and Ray Wood's injury 1957 in the notes); Wolves 3-2 Honvéd (13 Dec 1954, both XIs) and Wolves 4-0 Spartak Moscow; 8 European Cup ties (Manchester United 1956-57: Anderlecht 12-0 on aggregate including 10-0, Dortmund, Bilbao, Real Madrid; 1957-58: Shamrock Rovers, Dukla Prague, Red Star Belgrade, Milan) with both legs, scorers and crowds; the Munich air disaster (the eight players named); the 1958 Third/Fourth Division restructuring; 31 England internationals 2 Apr 1955 to 26 Nov 1958 with the England XI (the 1958 World Cup matches skipped).
- `people.json` 90 new (all with a Wikidata birth; no placeholders).
- `seasons/1954-55..1957-58/squads.json` 10 squads: the XIs of the four finals (8, XI only, with grounds) and the two XIs of Wolves v Honvéd (Wolves with `molineux`, Honvéd without a ground).
- No clubs, grounds or core corrections.

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds) for every row, 2W+D = points, goals for = goals against over the division, wins = losses, points descending and level clubs in goal-average order. All pass on the first typing.

## Conflicts and flags
- England 7-2 Scotland: the RSSSF read printed 04/04/1955; Wikipedia ("1954-55 in English football") gives 2 April 1955; staged 2 April.
- England 5-1 Finland XI: the printed list has 12 names (">44' Nat Lofthouse"); who he replaced is not marked in the read.
- Names as printed in the read versus the staged man: Ted Hopkinson = Eddie Hopkinson (Bolton), Ronald Baynham = Ron Baynham, Geoffrey Bradford = Geoff Bradford, John Brooks = Johnny Brooks (Tottenham, Wikidata Q6266386, not the 1927 Stoke man), Thomas Thompson = Tommy Thompson (existing id), Derek Clapton = Danny Clapton, Guique (referee) probably Guigue.
- Les Smith: Wikidata Q6529990 (b. 1927, Aston Villa and Wolves) is staged for both the Villa winger of the 1957 final and the Wolves left-winger of 13 Dec 1954; the club dates are not on any page read (review).
- Alex Govan, John Higgins, János Kovács, Ken Green, Trevor Smith, Peter Murphy, Mark Jones, Dave Ewing, Ken Barnes etc.: several Wikidata items share the name; the one with the right clubs was chosen and the others are named in the record's note (existing ids `alex-govan-1865`, `john-higgins-1865`, `janos-kovacs-1912` NOT reused).
- Harry Gregg has two Wikidata birth values (year staged). Eddie Stuart and Billy Spurdle: no England citizenship on Wikidata (born South Africa and Guernsey), staged england.
- 1957-58 European Cup Dukla: "Dukla Prague 1-0 Manchester United" read with Dvořák 17'. 1956-57 preliminary round: the page read gives Viollet 25' in both legs (first-leg minutes unverified).
- FA Cup finals: 1955, 1957 and 1958 print the XIs under swapped or missing headings (assigned by scorers and managers); 1955 positions are not labelled (shirts 1-11 given in order); 1958 Lofthouse's second goal 50' (table) v 55' (text); 1956 both XIs in one block, no swap found.
- Wolves v Spartak Moscow: only the Honvéd article mentions it (score 4-0, last ten minutes, within 14 months before 13 Dec 1954); no date, scorers or XI; staged as season, 1954-12-01 (placeholder date).
- The Munich page is inconsistent (Edwards listed among the dead though he survived the crash, Rayment among those who survived the crash); noted in the event.
- Clubs: Manchester United squads use `newton-heath`, Manchester City `ardwick`, Birmingham `small-heath` (the staged ids of those clubs).

## Gaps
- Champion dates (only season dates; no day on the pages). The European Cup 1956-57 first English entry is not stated on the page read (the brief says it).
- Wolves floodlit friendlies 1953-56 other than Honvéd and Spartak; Spartak XI/date; Honvéd's manager details from the article only.
- FA Cup semi-finals and earlier rounds; Home Championship tables 1954-58; Third Division squads; the 1958 World Cup matches (a later lane); Kenny Morgans, Albert Scanlon and the other Munich survivors as people.
- 1958-59 Football League season and the Fourth Division's first club list.

## Next batch ideas
1. England 1958-59 to 1960-61: Wolves 1959 and Burnley 1960, Tottenham 1961 double, FA Cup finals 1959-61 with XIs, the England XIs of those seasons.
2. The Busby Babes squads: Manchester United 1955-58 league and cup squads by season, Munich survivors and the 1958 rebuild.
3. Wolves' floodlit friendlies 1953-56 (v South Africa 30 Sep 1953, Spartak, Honvéd, Dynamo Moscow, Real Madrid) from Wolves history pages.

## Fold (R-162, 2026-12-02)
- `incoming/R-162/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 63 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 90 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1954-55/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1955-56/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1956-57/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1957-58/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
