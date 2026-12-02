# R-182 research: England 1966-67 to 1969-70 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-182`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (Football League season pages 1966-67 to 1969-70; FA Cup final pages 1967-70; League Cup final pages 1967-70; 1967-68 and 1968-69 Fairs Cup season pages and the 1968 and 1969 Fairs Cup final pages; 1967-68 European Cup and 1968 final; 1970 Cup Winners' Cup final), rsssf.org `tablese/eng-intres60.html` and `eng-intres70.html`, and the Wikidata SPARQL endpoint (exact en label, footballer, birth, birthplace, clubs). No curl. Fetch summaries are a small model's read of the page; every table was typed from the read and checked in code.

## Counts
- `era/events.json` 67: 16 champion events (four divisions x four seasons, each with the FULL table); 4 FA Cup finals with both XIs (1970 with the Wembley draw and the Old Trafford replay); 4 League Cup finals with both XIs; Manchester United's 1967-68 European Cup (4 tie events + the final with both XIs); the 1968 Leeds and 1969 Newcastle Fairs Cup finals (both legs, XIs, routes); Manchester City's 1970 Cup Winners' Cup final; 35 England internationals 22 Oct 1966 to 24 May 1970 with the England XI (RSSSF), incl. the Euro 1968 qualifiers, the quarter-final with Spain, the Florence semi-final and the Rome third-place match.
- `people.json` 139 new (Wikidata births; 2 placeholders: John Smith (Swindon 1969) and John Aston (Manchester United 1968, the son, not the staged 1921 man)).
- `seasons/1966-67..1969-70/squads.json` 22 squads (with `ground` where a ground is staged): the XIs of the four FA Cup finals, four League Cup finals, the 1968 European Cup final, both Fairs Cup finals (Leeds, Ferencvaros, Newcastle, Ujpest) and Manchester City's 1970 Cup Winners' Cup final.

## Tables checked in code
All 16 tables: W+D+L = 42 (46 for the Thirds and Fourths), 2W+D = points (Peterborough United 1967-68: 50 on the rule, 31 printed after the 19-point deduction), goals for = goals against, wins = losses, points descending. All passed. Champions: Manchester United 1967, Manchester City 1968, Leeds United 1969 (Revie), Everton 1970 (Second: Coventry, Ipswich, Derby, Huddersfield; Third: QPR, Oxford, Watford, Orient; Fourth: Stockport, Luton, Doncaster, Chesterfield). The 1969-70 Third Division row for Reading was cut in the first read and filled from the continuation of the page.

## Conflicts and flags
- Final headings: the FA Cup finals 1967-70, the 1967 League Cup final, the 1968 Fairs Cup final's second leg and the 1969 Fairs Cup final print XIs under swapped or missing headings; assigned by managers, captains and scorers (noted in each event).
- RSSSF reads with 12 England names (substitution markers `>NN'`): Sweden 22 May 1968, Romania 6 Nov 1968, Bulgaria 11 Dec 1968, Mexico 1 Jun 1969, Netherlands 5 Nov 1969, Portugal 10 Dec 1969: the starting eleven is uncertain and flagged in each event. Printed names: Allan Mullery, Robert McNab, Michael Jones, Michael O'Grady, Norbert/Norman Stiles.
- Spain v England 8 May 1968: the first read cut the XI after Norman Hunter, a second read printed it in full (referee Krnavek).
- Unofficial England match Mexico 0-4 England (Guadalajara, 4 Jun 1969) is not staged; the England 1970 World Cup matches and qualifiers are skipped. The 1970 England page was read by a small model; clubs as printed (Newton, Everton).
- Fairs Cup 1968-69 route page: the read interleaves Newcastle's and Ujpest's columns; only the five Newcastle ties confirmed by a separate read are named; Newcastle-Feyenoord legs are 11 and 17 September 1968 (two reads, one of which swapped the legs; the aggregate 4-2 fixes it).
- Wikidata: George Armstrong's birthplace prints "Belfast" (probably wrong; the date 1944-08-09 is kept, country england); Tony Coleman, Terry Hibbitt and Colin Suggett show short club lists; Adolfo Calisto's birth date is 1 January (Wikidata precision); Ede Dunai 1949 (brother of Antal 1943).
- Staged ids not reused for the wrong man: joe-butler-1865 (1879, another Joe Butler), willie-penman-1922, john-smith-* (placeholders and the 1860s-90s men), john-aston-1921 (the father), jimmy-robertson-1865-2/3. Reused: tommy-wright-1944, graham-williams-1938, jimmy-robertson-1944, jose-torres-1938.
- Staged club ids used: `newton-heath` (Manchester United), `ardwick` (Manchester City), `royal-arsenal` (Arsenal), `leicester-fosse` (Leicester City). No staged ground for QPR, Swindon, Benfica, Ferencvaros or Ujpest (field omitted).
- Scottish clubs' European ties (Rangers, Dundee, Hibernian) appear only as Leeds' and Newcastle's route lines. Gornik Zabrze has no staged club, so its XI is in the event only (no squad, no people).

## Gaps
- Champion clinch dates (all 16 are season-only, 30 April); League Cup and FA Cup earlier-round dates; QPR/Swindon grounds; Gornik club and men; Fairs Cup earlier rounds for Newcastle (venues, scorers); substitutes who did not play; Euro 1968 group draw; England squad selection details.

## Next batch ideas
1. Scotland 1966-70 (Celtic's nine-in-a-row start under Stein, the 1967 European Cup win at Lisbon, Scottish Cup finals).
2. England 1970-71 to 1973-74 (Arsenal's 1971 double, Leeds, Derby 1972, the 1973 Wembley qualifier).
3. Clubs and grounds for the missing finalists (Queens Park Rangers Loftus Road, Swindon County Ground, Gornik Zabrze, Benfica, Ferencvaros).

## Fold (R-182, 2026-12-02)
- `incoming/R-182/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 67 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 130 new, 0 identical, 9 differing, 0 squads unioned
- `seasons/1966-67/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1967-68/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1968-69/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1969-70/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `bobby-hope-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `shay-brennan-1937` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rod-thomas-1947` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dezso-novak-1939` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sandor-katona-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `david-craig-1944` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bobby-moncur-1945` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arthur-mann-1948` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dick-krzywicki-1947` differs from the top-level record (top-level kept, sources/notes merged)
