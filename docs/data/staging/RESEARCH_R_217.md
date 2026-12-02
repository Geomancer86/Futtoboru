# R-217 research: Scotland, Wales and Ireland 1986-87 to 1989-90 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-217`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (season, cup final, European competition pages, "in Scottish football" pages, the Wales / Northern Ireland / Republic of Ireland results pages, UEFA Euro 1988 qualifying and Group 2, FAI Cup, Irish Cup, Welsh Cup finals), londonhearts.com match pages for 23 Scotland matches (both XIs), and the Wikidata SPARQL endpoint (9 queries of 6-8 exact names, each under 1,000 characters). Each page was read through the fetch tool's summary. Skipped as briefed: every match v England (Scotland Rous Cup 1987/88/89, Northern Ireland 1986/87, Republic of Ireland at Euro 1988), every 1990 World Cup match and qualifier, English clubs' ties.

## Counts
- `era/events.json` 168: 12 Scottish league champions (Premier, First and Second Division for 4 seasons), 8 League of Ireland / Irish League champions, each with the full table checked in code, 4 Scottish Cup finals and 4 League Cup finals with XIs, the two UEFA Cup final legs (both XIs), 63 European ties (UEFA Cup, European Cup, Cup Winners' Cup) of Scottish, Welsh and Irish clubs with both legs, 19 Scotland matches with both XIs, the Republic of Ireland v USSR and v Netherlands at Euro 1988 with XIs, 13 Wales, 11 Northern Ireland and 18 other Republic of Ireland matches (score, venue, attendance, scorers), 4 FAI Cup, 4 Irish Cup and 4 Welsh Cup finals.
- `people.json` 65: 63 with a Wikidata birth (exact name; the club list holds a club a page places him at), 2 placeholders (Billy Abercrombie: no Wikidata match; Alan McInally: Wikidata Q122798 carries two birth dates, 1963-02-10 and 1967-01-01).
- `proposed/staging_corrections.json` 2: `packie-bonner-1865` born 1960-05-24 and country ireland (Wikidata Q371002).

## Tables checked in code
All 20 tables: W+D+L = games, wins x points + draws (less printed deductions) = points, wins = losses, goals for = goals against, points descending. Flags (as printed, not corrected): First Division 1987-88 wins 198 v losses 200 and goals 766 v 751 (a second read printed the same cells; the page says 765 goals); Second Division 1988-89 prints Queen's Park (38 points) above Cowdenbeath (40) and its table source is tagged "citation needed". Premier Division 1989-90 sums to 414 goals against the page's 412. Irish League is 3 points for a win (Glentoran 1986-87 had 8 points deducted, Crusaders 4); League of Ireland 2 points; Forfar Athletic 1989-90 First Division 2 points deducted.

## Conflicts and flags
- Attendances: 1987 UEFA Cup final first leg 50,023 (final page) v 50,053 (Dundee United season page); Euro 1988 Ireland v Netherlands 64,731 (Euro page) v 60,800 (Ireland results page); Scotland v Ireland 1986 48,000 (londonhearts) v 49,000, 1987 40,081 v 45,081.
- 1988-89 UEFA Cup third round Hearts v Velez: the page's second-leg line was read as Velez 1-2 Hearts, which cannot fit the printed 4-2 aggregate after a 3-0 first leg; staged as Velez 2-1 Hearts (inferred), dates and venue not printed.
- 1986-87 UEFA Cup Rangers v Monchengladbach (third round): dates, venues and scorers not read (month placeholder); Dundee United's first-round second leg and some scorers come from the club's season page, which the tournament page does not print.
- Substitution minutes of 1 or 2 minutes in the 1986, 1987 and 1989 League Cup finals are printed that way and conflict with the goals; flagged in the events. Scotland v Malta 22 March 1988: half-time 1-0 to Malta against a 21' Scottish goal (as printed). Scotland v Poland 19 May 1990: Gary Gillespie own goal though he did not start (as printed).
- Londonhearts substitute/replaced-man layouts were ambiguous in several pages; only pairings the page states are staged (otherwise "no time" or "replaced man not printed"). Foreign players are not staged as people (as in R-212).
- Cleary 42' own goal for Dundalk (Wettingen 1989) and "Cleland 31'" for Dundee United at Glentoran are as printed.

## Gaps
- Welsh XIs: none (the Wales results page prints none; welshsoccerarchive.co.uk not fetched); Northern Ireland and other Republic of Ireland XIs only where a Scotland match page prints them (1986, 1987).
- Domestic cup finals of Wales, the Republic and Northern Ireland: no XIs (pages print none); FAI Cup finals have no dates (list page only; the single-season FAI Cup pages return 404).
- Unread: later rounds (quarter-finals on) of the 1987-88 UEFA Cup, 1988-89 UEFA Cup (after Hearts v Velez), 1989-90 Cup Winners' Cup and UEFA Cup beyond the second round, the 1987-88 and 1988-89 Cup Winners' Cup beyond the second round; Hearts' and Rangers' 1987-88 UEFA Cup place (none seen).
- Wales, Republic of Ireland and Northern Ireland matches of January-June 1990 (pre-World Cup friendlies) not staged: the Wales and Republic of Ireland results pages stop at 1989 in the pages read.
- Managers of the champions are named only where the page names them (no manager printed for Rangers 1987, Celtic 1988, Rangers 1989-90 on the league pages; the cup-final pages name Souness and McNeill).
- Existing placeholders left alone (`henry-smith-1865`, `andy-walker-1865`, `peter-grant-1865`, `john-clark-1865` and others are different men or unproven pairs): the 1956/1964/1965 men are staged under new ids (`henry-smith-1956`, `andy-walker-1965`, `peter-grant-1965`, `john-clark-1964`).
- Unsure id pairs: Willie Miller (two staged ids, 1924 and 1955, not resolved), Gary Stevens (two staged ids at Rangers, not resolved), Jimmy Nicholl (three ids).

## Next batch ideas
1. Wales XIs and referees 1986-90 from welshsoccerarchive.co.uk, Northern Ireland and Republic of Ireland XIs, and the Wales / Ireland matches of January-June 1990.
2. Later rounds of the 1987-88 to 1989-90 European competitions for Scottish, Welsh and Irish clubs (read each competition page past offset 200000), and Hearts' 1989-90 and Dundee United's 1987-88 ties.
3. Scotland squads 1986-90 for Aberdeen, Dundee United, Celtic, Rangers, Hearts from club-season pages.

## Fold (R-217, 2026-12-02)
- `incoming/R-217/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 168 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 62 new, 0 identical, 3 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `frank-mcavennie-1959` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dariusz-dziekanowski-1962` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dave-langan-1957` differs from the top-level record (top-level kept, sources/notes merged)
