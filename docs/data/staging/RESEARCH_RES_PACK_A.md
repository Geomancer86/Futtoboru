# RES-PACK-A: England 1894-95 to 1897-98 pack inputs

Finding: the four seasons were already staged richly (editions with participants, calendar, FA Cup format and exemptions, League tables, FA Cup finals, AGM rows for 1895, 1896, 1897, 1898, test-match history rows, squads). The 1894 AGM sits in 1893-94 history (`history-agm-1894`). What was missing: Southern League editions inside season.json (they sat in `proposed/southern_league_editions.json`), the competition records, a Test-match edition and results files, and Southern history rows.

Sources read (one request at a time): Wikipedia "Football League test matches" (all 1893-98 matches), Wikipedia 1894-95 Football League (no last-day date, no votes printed), Wikipedia 1894-95 Southern Football League (no dates, no previous league of members printed). Staged material re-used: `proposed/southern_league_editions.json`, era events `press-189x-southern-league-*`.

## Added
- `competitions.json`: `southern-league`, `southern-league-second`, `football-league-test-matches` (levels 2/3 placeholders; founded not set, year only 1894).
- `seasons/<s>/season.json` for 1894-95, 1895-96, 1896-97, 1897-98: full copy of the staged file (all content kept) plus the Southern League Div One and Two editions and a `football-league-test-matches-<s>` edition (participants, results in notes).
- `seasons/<s>/history.json` (new rows only): Southern League table row per season (from the staged tables, checked in code there), Southern founding row (1894-95), test-match results row per season.
- `results_<s>_test.csv` for 1892-93 to 1897-98 (35 matches, results shape; home/away follow the printed order, the page labels neither). Attendance only for 1893-95 where printed.

## Per season: gate before (pack_gate.py) and what is left
All four: level none. G1 participants in core and pack-ready blockers PASS.
- 1894-95: fails clubs >=11 sourced men 71.9%, >=14 46.9%, grounds 90.6%, capacity 59.4%, men sourced 97%, placeholders 15.9%, exact births 60.6%, positions 0%, ratings 0%, economy inherit, G3 era events 50%.
- 1895-96: 78.1%, 34.4%, grounds 93.8%, capacity 53.1%, sourced 96.7%, placeholders 17.4%, births 55.9%, positions/ratings 0%, economy inherit, G3 33.3%.
- 1896-97: 81.2%, 56.2%, grounds 96.9%, capacity 50%, sourced 98.8%, placeholders 12%, births 59.1%, positions/ratings 0%, economy inherit, G3 0%.
- 1897-98: 78.1%, 40.6%, grounds PASS, capacity 50%, sourced 98.4%, placeholders 9% (passes L1), births 62%, positions/ratings 0%, economy inherit, G3 0%.
This lane did not change any gate number (the gate reads squads/clubs/era, none touched; item 4 squads not reached).

## Still lacking (not found, nothing inferred)
- League `closes` (last match day) is a placeholder in all four seasons: the Wikipedia League pages print no final-day date; needs a dated source (englandfootballonline / club season pages with last fixtures).
- FA Cup `firstDraw` date placeholder in all four seasons.
- AGM day, place, proposers and vote counts for 1895-98 (no free page prints them); newcomers' `from` for the Southern League members (the pages say nothing about previous leagues) and for 1894-98 League newcomers beyond the staged rows.
- Southern League: opening/closing days, founding day, per-match results (only club-page matches in southern_results_*), Division Two tables are in history rows only (no table CSV).
- Test matches 1896-98: venues and attendances not printed; the 1897 and 1898 scores come from one page (dates agree with staged era events).
- G1/G2/G3 squad, ground, birth, position, rating, economy and era-event deficits above.

## Next
1. Last-day and first-draw dates from dated club season pages (Everton, Sunderland) per season. 2. Squad/ground deficits for the four seasons. 3. G3 era events (referee control 1894 etc.).

## Fold (RES-PACK-A, 2026-12-06)
- `incoming/RES-PACK-A/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1894-95/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895-96/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896-97/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897-98/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
