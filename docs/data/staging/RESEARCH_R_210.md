# R-210: Continental gaps 1974-75 to 1981-82 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-210`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. Pages came through the fetch tool's small summariser, so every score is `unverified`.

## Counts (incoming/R-210)
- `era/events.json` 176 (all `press`, news-only):
  - 117 league tables, each checked in code (W+D+L = games, 2W+D = points with printed deductions, points in order, wins = losses, goals for = goals against): USSR 1974-81 (calendar years; 1976 is the autumn stage only), Poland, Hungary, Czechoslovakia, Yugoslavia, Romania, Bulgaria, East Germany (BFC Dynamo's run: 1978-79 to 1981-82 each with its place in the run), Greece, Austria, Switzerland, Turkey 1978-79 to 1981-82, Sweden, Denmark, Norway 1975-81 (Finland 1975-78 only). Switzerland 1976-77 and 1977-78 are qualifying-phase tables (the later rounds use bonus points).
  - 28 national cup events: KNVB Cup finals 1975-82 (scores, dates, venues, scorers; the 1979 final and replay and the two-legged 1982 final), Belgian Cup finals 1975-82 (Anderlecht-Antwerp, Anderlecht-Lierse, Brugge-Anderlecht, Beveren-Charleroi, Beerschot-Brugge, Waterschei-Beveren, Standard-Lokeren, Waterschei-Waregem), with both XIs where the page printed them (1975, 1976, 1977, 1979 partly, 1980, 1981, 1982), Taca de Portugal finals 1975-82 (including the 1978 and 1979 replays; list-page data only).
  - 31 European events: Cup Winners' Cup rounds 1974-75 to 1981-82 (every round the pages showed, one event per round, ties without a British or Irish club, both legs, aggregates, dates where printed) and the UEFA Cup 1974-75 first and second rounds (second round partly).
- `people.json`, `clubs.json`, `seasons/*`: nothing added (no Wikidata births needed: XIs stay in event notes, no clubs or men were created).

## Tables checked in code: exceptions
- DDR-Oberliga 1974-75: goals for 513 v against 517 (page or summary error, kept as printed).
- Greece 1976-77: Atromitos 2W+D = 16, printed 13; the page says 2 points were deducted (3 implied).
- Austria 1980-81: goals for 509 v against 489 (kept as printed).
- Soviet 1978: draw-limit deductions inferred for Chornomorets (2) and Lokomotiv Moscow (1) because the table needs them; the summary named only three clubs.
- Poland 1975-76 and others: ties on points kept in the printed order.

## Sources read (fetch tool)
en.wikipedia season pages (leagues above), KNVB Cup and Belgian Cup season pages, KNVB Cup / Belgian Cup / Taca de Portugal main pages, fr.wikipedia Coupe de Belgique 1974-75 to 1981-82 (XIs), the Cup Winners' Cup season pages 1974-75 to 1981-82 and the UEFA Cup 1974-75 page (offsets 0, 100000, 200000).

## Conflicts and unsure
- KNVB attendances differ between the season pages and the KNVB Cup list page (1978: 50,000 v 38,248; 1979, 1980, 1981 also); both kept in the notes. The 1979 final summary lists Meutstege 14' as an own goal without saying for whom.
- Belgian Cup 1977 date: 11 or 12 June on the same page; 12 June staged. 1978-79 Beerschot XI assigned by manager (heading missing). Beveren-Charleroi XIs unreadable, not staged.
- Taca de Portugal 1979 replay date (1 July, the day after the final) as printed on the list page, not cross-checked; venues and attendances missing for 1977, 1979-82.
- Cup Winners' Cup 1978-79 second round Barcelona-Anderlecht: only the aggregate and the penalty shoot-out could be read; 1974-75 UEFA Cup rounds read twice with a few legs differing between reads (cleaner read staged).
- Cup Winners' Cup 1977-78 first-round club "VB" is printed as an abbreviation by the summary and left as is.

## Gaps (what remains, oldest first)
- Finland 1979-81 (split championship group with halved points; 1976-78 staged, 1979, 1980 and 1981 not), and 1982 calendar-year Nordic seasons.
- Cup Winners' Cup: 1975-76 semi-finals, 1976-77 and later quarter-finals partly, 1978-79 quarter-finals and semi-finals, 1980-81 semi-finals, 1981-82 quarter-finals and semi-finals (page text cut at 100,000 characters; read the offsets).
- UEFA Cup: 1974-75 third round to semi-finals; every round of 1975-76 to 1981-82 (the pages are 200,000 to 300,000 characters: first round starts at the beginning, later rounds sit at offsets 100,000 and 200,000).
- People: no XI men or Wikidata births were staged this batch (event notes only).
- Taca de Portugal 1971-82 XIs, Belgian Cup 1978 XIs, KNVB final XIs: not printed or not readable.

## Next
1. UEFA Cup 1975-76 to 1981-82 round by round (offsets), then the Cup Winners' Cup gaps above.
2. Finland 1979-81 league tables; Belgian and Dutch cup final men with Wikidata births and squads (Anderlecht, Brugge, Standard, Waterschei, AZ 67 line-ups).
3. National cup finals of other countries 1975-82 (Poland, Hungary, Czechoslovakia, Yugoslavia, Romania, Sweden) with scores.

## Fold (R-210, 2026-12-02)
- `incoming/R-210/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 176 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
