# R-197: Continental gaps 1970-71 to 1973-74 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-197`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts (incoming/R-197)
- `era/events.json` 67 (all `press`, news-only):
  - 43 league-season tables, each checked in code (W+D+L = games, points formula with printed deductions, points in order, wins = losses, goals for = goals against): USSR 1971-73 (calendar years), Romania 1970-71 to 1973-74, Bulgaria, DDR-Oberliga, Greece (3-2-1 points 1970-73), Swiss Nationalliga A, Austrian Nationalliga (de.wikipedia), Allsvenskan 1971-74, Danish 1st Division 1971-74, Norway 1971-74, Finland 1971-74. Turkey 1970-74 and the 1970 USSR season were already staged (skipped).
  - 4 Belgian Cup finals 1971-74 with both XIs (fr.wikipedia) and 4 Taca de Portugal finals 1971-74 (score and date only).
  - 10 Cup Winners' Cup round events 1970-71 to 1973-74 (every round read), 2 Fairs Cup 1970-71 round events (first round, second/third round, one quarter-final), UEFA Cup first rounds 1971-72, 1972-73, 1973-74 and the 1973-74 second round. One event per round holding every tie of clubs outside the British Isles and Ireland, both legs, aggregate, dates and scorers where printed.
- `people.json` 62 new men (28 with a Wikidata birth whose club list holds the final's club, 34 placeholders 1865); 15 men reused by id (Verheyen, Emmerich, Polleunis, Heylens, Dockx, Ejderstedt, Mulder, Van Himst, Piot, Thissen, Semmeling, Svensson, Cvetler, Jeck, John Crossan).
- `clubs.json` 3 new: sint-truidense-vv, sk-tongeren, sv-waregem (no founding dates on the pages read).
- `seasons/1970-71..1973-74/squads.json` 8 club-season entries (the Belgian Cup final XIs and substitutes: Beerschot, Sint-Truiden, Anderlecht x2, Standard x2, Tongeren, Waregem).

## Page defects kept as printed (in the event notes)
- Soviet 1973: the page prints a draw column split by shootout result and points that are not 2W+D (bonus-style); not checked. Bulgaria 1972-73: two annulled matches (four clubs show 33 games). DDR 1973-74: wins 133 v losses 134. Norway 1971: goals for 254 v against 252.
- Greece 1972-73: Panathinaikos 82 after a printed 3-point deduction; the page text says Olympiacos' 94 is off but 27W 6D 1L = 94 under 3-2-1.
- Austria 1973-74: trailing stray digit in goals (e.g. 051:280) read as 51:28; the last 857 characters of the page were not read.
- Cup pages: the fetch summaries (small model) sometimes could not label home sides or printed ambiguous lines; scores are `unverified`. 1973-74 UEFA Cup: Dinamo Tbilisi-Slavia Sofia aggregate 4-3 from the legs (one summary said 5-3).

## Gaps
- Fairs Cup 1970-71: semi-finals and most quarter-finals not read (page 288,127 chars, read to 200,000 in pieces). UEFA Cup 1971-72 and 1972-73: second round onward not read; UEFA Cup 1973-74: second round partly, third round onward not read. Cup Winners' Cup 1970-71 semi-final details.
- Taca de Portugal 1971-74: only the list rows (pt.wikipedia season pages 404); no XIs.
- Austria 1970-71/1971-72 relegations not marked on the page; Danish and Finnish top scorers and Danish relegations not on the pages.
- 34 placeholder men (no exact Wikidata row or no club list holding the final's club); Jos Daerden has two Wikidata rows (birth 26 and 28 Nov 1954).

## Unsure
- `jean-pierre-buntinx-1865` is used for the Sint-Truiden 1971 and the Tongeren 1974 line-ups (same name, probably one man).
- `john-crossan-1938` reused for Johnny Crossan of Tongeren 1974 (Wikidata birth matches the staged man).

## Next
1. Remaining rounds: UEFA Cup 1971-72 to 1973-74 second round to semi-finals, Fairs Cup 1970-71 quarter/semi-finals (offset pages beyond 200,000 characters).
2. Taca de Portugal 1971-74 line-ups (other sources), Belgian and Portuguese league tables 1971-74 already staged by R-194? (check), Yugoslav/Czech/Polish cup finals.
3. Placeholder births for the 34 men from club-history pages.

## Fold (R-197, 2026-12-02)
- `incoming/R-197/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 67 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 60 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/1970-71/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1971-72/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1972-73/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1973-74/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `jos-volders-1949` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rob-rensenbrink-1947` differs from the top-level record (top-level kept, sources/notes merged)
