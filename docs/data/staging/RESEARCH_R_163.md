# R-163 research: Scotland, Wales and Ireland 1954-55 to 1957-58 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-163`: 0 errors (warnings only). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Scottish Division A/One and B/Two season pages 1954-58, Scottish Cup finals 1955-58, Scottish League Cup season pages and the 1957 final page, List of Welsh Cup finals, League of Ireland and Irish League season pages, Irish Cup season pages, FAI Cup, Republic of Ireland results 1954-59), londonhearts.com `scotland/games/<date>.html` (18 Scotland matches with both XIs), welshsoccerarchive.co.uk `international_details.php?id=` (Wales XIs), query.wikidata.org SPARQL (births, 4 batches of under 2000 characters each plus 3 retries).

## Counts
- `era/events.json` 70: 8 Scottish tables (Division A/One and B/Two 1954-58, each FULL table checked in code), 8 Irish tables (League of Ireland 1954-58 and Irish League 1954-58), 4 Scottish Cup finals (1955 and 1957 with replays), 4 League Cup finals (1957 Celtic 7-1 Rangers with both XIs), 4 Welsh Cup finals (1955 and 1958 with replays), 4 Irish Cup finals (1956 needed two replays), 4 FAI Cup finals, 10 Republic of Ireland friendlies (scorers, attendance, referee), 24 Scotland / Wales / Northern Ireland internationals (18 with a Scotland XI, 10 with a Wales XI, 4 with a Northern Ireland XI, Hungary/Portugal/Yugoslavia/Austria/West Germany/Poland XIs in the notes as plain text).
- `people.json` 98 new: 78 with a Wikidata birth, 20 placeholders (1865). About 60 men reused from staging.
- `seasons/1954-55..1957-58/squads.json` 10 entries: the XIs of the four Scottish Cup finals and the 1957 League Cup final (final-only lists, marked).

## Tables checked in code
All 16 tables: W+D+L = games for every row, 2W+D = points, goals for = goals against, wins = losses, points descending; printed goal totals match the pages (550, 520, 484, 492 League of Ireland; 522, 574, 599, 589 Irish League; Scottish tables 862, 1008, 1138, 1360, 1160, 1508, 1238, 1459). One exception: League of Ireland 1956-57 Shelbourne, 26 points from results, printed 24 (two points deducted by the League, as the page says). Ties noted in the events: 1955-56 Hearts v Hibernian (45, Hearts on goal ratio), Irish League 1954-55 Linfield and Glenavon on 36 (play-off 2-0, 25 May 1955), League of Ireland 1955-56 Evergreen/Sligo and Limerick/Dundalk (printed order, no tie-break on the page).

## Conflicts and flags
- Attendances: Scotland v Wales 1955 (53,772 londonhearts v 53,887 archive), 1957 (44,144 v 42,918): both printed. Wales v Scotland 1954 and 1956 agree.
- NI v Scotland 8 Oct 1955: half-time printed 0-2 but the scorers (NI 7' and 16') make it 2-0 to NI; Poland v Scotland 1 June 1958: printed half-time 1-0 but Collins scored at 21' and 53' (Poland at 84'): both flagged, minutes kept.
- Hungary v Scotland 29 May 1955: londonhearts prints Hungary 3-1 Scotland (Budapest); the Wikipedia season page lists the result as a 1-3 Scotland loss, the same score from Scotland's side.
- Wikidata birth conflicts: Alex Scott (Rangers) 1936-11-22 and 1937-11-22 (1936 staged); Harry Gregg 1932-10-25 and 27 (25 staged); John Donnelly (Celtic) 1937-01-01 read as year-only. Ally Hill and Peter McParland both read 1934-04-25 (checked: both genuinely carry that date on Wikidata).
- Matched with a flag: Norman Uprichard (londonhearts prints William Uprichard, Portsmouth); Des Palmer was not staged (not in any printed XI used). Sammy Wilson (Celtic) is the Northern Ireland man Q7409864 (staged as `ireland`).
- Placeholders (no Wikidata match with a fitting club): Tommy Anderson, Albert Murphy, Archie Robertson, Alfie Conn, Willie Craig, Andy Irvine, Ralph Collins, Jim Stewart, Alistair Mackay, David Curlett, Mike Clinton, Dan Currie, Joe Baker, John Fraser, Andy Aitken, Billy McCavana, George Brown, Tommy Murray, John Valentine, John Mudie, Jimmy Gardiner. Several (Conn, Mudie, Robertson, Valentine, Collins) are well-known men a later pass could fill by Wikipedia infobox.
- Staged placeholders reused as the same man: Willie Waddell, Johnny McKenzie (the R-158 Partick Thistle man), Johnny King, Bill Harris, Billy Graham.
- The Wikipedia Scottish League Cup season pages print neither referees nor XIs for 1954-56; the 1957 final page has both.

## Skipped on instruction
Every match v England (Scotland 2 Apr 1955, 14 Apr 1956, 6 Apr 1957, 19 Apr 1958; Wales 10 Nov 1954, 22 Oct 1955, 14 Nov 1956, 19 Oct 1957; Republic of Ireland qualifiers v England), and every 1958 World Cup match or qualifier (Scotland v Spain, Switzerland, Spain 1957 and the finals; Wales v Czechoslovakia, East Germany, Israel, finals; Republic of Ireland v Denmark 1956-57).

## Gaps
- Northern Ireland v Wales XIs for the NI side (no source read prints them); NI friendlies 1954-58 (no results page found); FAI internationals have no XIs.
- Foreign XIs are plain text in the notes (not staged as men).
- Welsh Cup final dates, scorers and XIs; FAI Cup final dates, scorers, XIs; Irish Cup XIs.
- Scottish Cup 1955-58 final minutes (1955) and League Cup 1954-56 referee, minutes and XIs; the 1957-58 Scottish League Cup second page conflicts nowhere.
- Scotland B and Scottish League XI matches; Wales v Yugoslavia 22 Sep 1954 scorers.

## Next batch ideas
1. Northern Ireland 1950-58: an NI results source with XIs for the home-nations matches, the NI friendlies.
2. Scottish Division clubs 1954-58: squads from club history pages (Hearts 1957-58 record side, Aberdeen 1954-55 champions, Rangers 1955-57).
3. Fill the 21 placeholder men of this batch by Wikipedia infoboxes.

## Fold (R-163, 2026-12-02)
- `incoming/R-163/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 70 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 94 new, 0 identical, 4 differing, 0 squads unioned
- `seasons/1954-55/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1955-56/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1956-57/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1957-58/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `jackie-blanchflower-1933` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `peter-mcparland-1934` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-gregg-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-casey-1930` differs from the top-level record (top-level kept, sources/notes merged)
