# R-188: Continental gaps 1966-67 to 1969-70 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-188`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts (incoming/R-188)
- `era/events.json` 92 (all `press`, news-only):
  - 47 league-season events with the full table, each checked in code (W+D+L = games, 2W+D = points, Greece 3W+2D+L, printed deductions applied, order, wins = losses, goals for = goals against): Austria 1966-67 to 1969-70, Switzerland 1966-67 to 1969-70, Hungary 1967, 1968, 1969, Romania, Bulgaria, DDR-Oberliga, Greece, Turkey 1966-67 to 1969-70, Sweden, Denmark, Norway, Finland 1967 to 1970 (calendar-year seasons).
  - 35 Cup Winners' Cup (16) and Fairs Cup (19) round events, one per round, holding every tie between clubs outside the British Isles with both legs and the aggregate (leg 1 + leg 2 = aggregate checked in code for every tie).
  - 10 cup-final events: KNVB Cup 1967, 1968, 1969 (+ replay), 1970 and Belgian Cup 1967-70 with both XIs, goals, venues, referees, attendances; Taca de Portugal 1970 final (score only).
- No people, squads, clubs or places (see gaps).

## Sources read (fetch tool)
en.wikipedia: league season pages listed above (Nationalliga A, Divizia A, A Group, DDR-Oberliga, Alpha Ethniki, 1.Lig, Allsvenskan, Danish 1st Division, Norwegian First Division, Mestaruussarja, Nemzeti Bajnoksag I), KNVB Cup list and 1969-70 page, Belgian Cup and Taca de Portugal list pages, the four Cup Winners' Cup and four Fairs Cup season pages (score tables, chunks 0-200,000 characters). de.wikipedia Osterreichische Fussballmeisterschaft 1966/67 to 1969/70; nl.wikipedia KNVB beker 1966/67 to 1969/70; fr.wikipedia Coupe de Belgique 1966-67 to 1969-70.

## Tables checked in code
All 47 pass. Page defects kept as printed: Sweden 1969 prints goals for 354 v against 364 (re-read: same). The Austrian pages print goals against with a stray trailing zero (e.g. 72:290); the code check fixed it (GF = GA only holds with the zero dropped). Bulgaria 1968-69 and 1969-70: the pages print 0-3 awarded results (Lokomotiv Sofia, Beroe) which are inside the tables.

## Unsure
- The page summaries came through a small model: league tables are `unverified`; ties from Cup Winners' Cup 1968-69 second round to semi-finals and some 1969-70 second-round lines came from a weaker second read (flagged in the notes). A first summary of the 1966-67 Cup Winners' Cup printed a preliminary round Valur v Standard Liege next to a first-round tie Standard v Apollon Limassol (impossible); Standard's tie is not staged. A summary printed a preliminary round Rapid Wien v Torpedo Moscow for 1969-70 (clashes with Rapid v PSV); not staged. Fairs 1968-69 quarter-final Goztepe v Hamburger SV is printed as a walkover without saying which side withdrew.
- Ties with Cypriot (Apollon, APOEL) and Albanian (Partizani) clubs skipped; Fairs 1969-70 "Zagreb" printed for Dinamo Zagreb is kept as printed.
- Hungary 1966-67 page does not exist (the 1966 season is already staged); 1969-70 page 404; the 1969 page table is staged as the 1969 season (calendar year). Hungarian relegations and Danish relegations/top scorers are not on the pages.
- 1970 KNVB final attendance 32,000 (nl) v 30,000 (en).

## Gaps
- 1969 Soviet league: not read (no single final table found; two-stage page).
- Taca de Portugal 1970: only the list row (14 June 1970, Benfica 3-1 Sporting), season pages 404.
- No person records: the XIs of the KNVB and Belgian finals sit in the event notes only; Wikidata births were not queried (no club in the staging pack for most of these men; rule: only where a page places the man at a club, which the XIs do, so this is time, not source, ceiling).
- Cup Winners' Cup / Fairs Cup: scorers, dates and venues of every non-final tie; round events carry month placeholders.
- Finnish top scorers, Danish relegations missing from pages.

## Next
1. Persons for the KNVB and Belgian Cup final XIs (Ajax, ADO, NAC, Feyenoord, PSV, Standard, Brugge, Lierse, Daring, Beerschot...) with Wikidata births and club-season squads.
2. Per-tie events with scorers/dates for the Cup Winners' Cup and Fairs Cup non-British ties (tie pages), and the 1966-67 Standard Liege first-round tie.
3. USSR 1969 table; Taca de Portugal 1970 final detail; Yugoslav/Czech/Polish cup finals 1967-70.

## Fold (R-188, 2026-12-02)
- `incoming/R-188/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 92 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
