# R-212 research: Scotland, Wales and Ireland 1982-83 to 1985-86 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-212`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (season, cup final, European Cup/CWC/UEFA Cup season pages, "in Scottish football" pages, Wales/Northern Ireland/Republic of Ireland results pages, List of Welsh Cup finals, FAI Cup, Irish Cup season pages, 1983-84 British Home Championship), londonhearts.com match pages for Scotland (19 matches, both XIs; the directory index returned 403 and is dead), and the Wikidata SPARQL endpoint (6 queries of 5-9 exact names, each under 460 characters). Each page was read through the fetch tool's summary. England matches, English clubs' European ties (Coleraine v Tottenham, Drogheda v Tottenham, Dundalk v Liverpool, UCD v Everton), every 1986 World Cup match and qualifier (Scotland v Iceland/Spain/Wales/Australia, Wales, Northern Ireland and Republic of Ireland qualifiers) were skipped.

## Counts
- `era/events.json` 164: 20 league tables checked in code (Premier Division x4, First x4, Second x4, League of Ireland x4, Irish League x4); Scottish Cup finals x4 and League Cup finals x4 with XIs where printed; Aberdeen's 1982-83 Cup Winners' Cup (5 ties plus the final with both XIs) and the 1983 Super Cup (two legs with XIs); Dundee United's 1983-84 European Cup (4 ties, semi-final in two legs); 40+ other European ties of Scottish, Welsh and Irish clubs; 19 Scotland matches with both XIs (from londonhearts); Jock Stein's death as one neutral event; 20 Wales, 13 Northern Ireland, 16 Republic of Ireland matches (score, venue, attendance, scorers); Welsh Cup, FAI Cup and Irish Cup finals; the last British Home Championship (Northern Ireland, 1984).
- `people.json` 50 new: 48 with a Wikidata birth (exact name; the club list holds the club the staged line-up places him at), 2 placeholders (Steve Gray of Aberdeen, Packie Bonner of Celtic: the query returned no match under that exact name).

## Tables checked in code
All 20 tables: W+D+L = games, 2W+D = points (League of Ireland 1982-83 fits 3W+D: checked as such), wins = losses, goals for = goals against, points descending. Flags not corrected: Premier Division 1982-83 goals for 536 v against 537 (the page counts 529 goals in all); First Division 1984-85 goals 757 v 748 and Second Division 1985-86 goals 814 v 824 (probably summary errors; not re-fetched); Irish League 1983-84 Larne 13 points = 2W+D 15 minus the page's 2-point deduction.

## Conflicts and flags
- Aberdeen v Waterschei and others: dates taken from the 1982-83 Cup Winners' Cup page; the first read labelled the Lech Poznan tie as the first round, the second read as the second round: staged as the second round.
- Scotland v East Germany 1982: the "in Scottish football" page names Souness as the second scorer, the match page Sturrock: the match page is followed. East Germany 1983 (half-time 0-2 for a 2-1 loss), Northern Ireland 1983 (half-time 0-1 for a 0-2 loss), France 1984 (half-time 0-2 for a 2-0 loss): printed half-time scores do not fit; flagged in the events.
- Canada v Scotland 19 June 1983: the substitution Strachan for Andy Gray at 46' is odd for a two-goal scorer; as printed.
- Welsh Cup 1982-83: the page prints a 3-2 aggregate, its own legs sum to 4-1.
- Rapid Wien v Celtic 1984 (second leg replayed at Old Trafford): the summary is unclear which leg was replayed; month placeholder.
- Dundee United v Rapid Wien 1984 first-leg venue: club page "Stade de Sclessin", tournament page Vienna.
- The Premier Division pages' "European places" lines conflict with the tie pages (e.g. Celtic named for the Cup Winners' Cup in 1983-84, but the UEFA Cup page prints Celtic v AGF): not reproduced.
- 1985 League Cup final referee George Smith (text) v Bob Valentine (infobox); 1985 Scottish Cup final Beedie 55' v 53'.
- Wikidata label differences: none needed beyond exact names; Andy Watson, Billy Stark, Gordon Hunter, Willie McStay each matched several men (picked by the club list and the staged club).

## Gaps
- Wales XIs only inside the two Scotland match events (welshsoccerarchive.co.uk not fetched); Northern Ireland and Republic of Ireland XIs only inside the Scotland pages; Wales, Northern Ireland and Republic of Ireland matches have no referees, and no Wales, NI or ROI XIs elsewhere.
- Northern Ireland 1984 to 1986 pages were read to 12 Jun 1986; the Republic of Ireland page stops at 27 Feb 1985 for the first read and picks up from 26 Mar 1985 (the 27 Feb 1985 Israel friendly is not staged: venue and attendance not printed).
- Second-leg dates and venues of many European ties are not printed in the part of the pages read (100,000-character window); later-round ties (quarter-finals onward) of Scottish clubs in the 1984-85 to 1985-86 European Cup, Cup Winners' Cup and UEFA Cup, and the 1982-83 UEFA Cup (Rangers, Dundee United, Glentoran, Shamrock Rovers: the page was too garbled), were not read. Dundee United's 1984-85 UEFA Cup and 1985-86 UEFA Cup second round onward, Hearts' 1985-86 UEFA Cup, Rangers 1982-83 UEFA Cup are not staged.
- No manager printed for the Premier Division champions of 1982-83, 1983-84, 1984-85, 1985-86 on the league pages (the cup-final pages name Ferguson for Aberdeen).
- No squads, clubs or grounds staged; only people named in line-ups with a Wikidata birth (about 50 of roughly 130 Scottish men; the rest already existed in staging or core by name).
- Scottish Cup finals 1983-86 and League Cup finals' substitution minutes are not printed.

## Next batch ideas
1. Wales XIs and referees from welshsoccerarchive.co.uk (1982-86), Northern Ireland and Republic of Ireland XIs from their federations' archives.
2. Later rounds of the 1982-86 UEFA Cup, Cup Winners' Cup and European Cup for Scottish, Welsh and Irish clubs with dates and venues (read each competition page past offset 100000).
3. Scotland squads 1982-86 for Aberdeen, Dundee United, Celtic, Rangers, Hearts from club-season pages.

## Fold (R-212, 2026-12-02)
- `incoming/R-212/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 164 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 46 new, 0 identical, 4 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `mo-johnston-1963` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `graeme-sharp-1960` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `steve-nicol-1961` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gordon-chisholm-1960` differs from the top-level record (top-level kept, sources/notes merged)
