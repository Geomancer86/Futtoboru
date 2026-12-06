# RP-19d: West Germany Bundesliga 1965-66 (table + all 306 results)

Pages read, one request at a time through the fetch tool: Wikipedia "1965-66 Bundesliga" (table, full 18x18 results grid, grounds), RSSSF https://www.rsssf.org/tablesd/duit66.html (all 34 rounds with date headings, a few matches with their own printed date). German Wikipedia not read. Wikidata not used.

| League | Rows | Clubs reproducing their table | New clubs | Exceptions |
|---|---|---|---|---|
| Bundesliga (`results_1965-66_west-germany.csv`, `league_table_1965-66_west-germany.csv`) | 306 results, all dated (RSSSF round dates) | 18 of 18 (P W D L GF GA Pts) | 2 (Borussia Neunkirchen, Tasmania Berlin) | none |

Notes:
- Dates are as RSSSF prints them. Matches under their own date: Meidericher-Nuernberg 29 Dec 1965 (listed after round 17), Dortmund-Frankfurt 19 Jan 1966, Hannover-Braunschweig 7 Apr, TSV 1860-Kaiserslautern 12 Apr, Braunschweig-Frankfurt 26 Apr; round 3 played 27 and 28 Aug; round 32 Kaiserslautern-Hannover 7 May, the rest 14 May. The `source` column names the round. RSSSF prints no year; Aug-Dec = 1965, Jan-May = 1966.
- The RSSSF extraction had four slips (a team name repeated, one score short of its listed scorers). Each was settled by the unique missing pairing and the Wikipedia grid: Hannover-Karlsruhe 5-2 (round 8), Karlsruhe-Meidericher 0-4 (round 11), Dortmund-Hamburg 2-2 (round 7), Koeln-Tasmania 4-0 (round 28; four scorers listed). After that all 306 scores equal the Wikipedia grid cell by cell and every club's P W D L GF GA Pts equals the printed table.
- Grid has no dates, so dates come from RSSSF only.
- Attendance not read.
- Clubs: reused existing staged ids where the club is the same continuous side: `tsv-1860-muenchen`, `borussia-dortmund`, `fc-bayern-muenchen`, `werder-bremen`, `1-fc-koeln`, `1-fc-nuernberg`, `eintracht-frankfurt`, `msv-duisburg` (the Meidericher SV of the staged record, renamed 1967), `hamburger-sv`, `eintracht-braunschweig`, `vfb-stuttgart`, `hannover-96`, `borussia-monchengladbach`, `fc-schalke-04`, `1-fc-kaiserslautern`, `karlsruher-sc`. These staged records carry country `germany`; not changed here. New `-1965` ids with country `germany` (D73: club records keep the modern country; first written as west-germany, changed before commit): `borussia-neunkirchen-1965`, `tasmania-berlin-1965` (not merged with `bfc-tasmania-1890`). Grounds are in the club notes (no city field).
- Competition `bundesliga` (level 1, country `germany`), edition `bundesliga-1965-66` in `seasons/1965-66/season.json`, which is a copy of the current top-level file with the edition and the country `west-germany` added; at fold the top-level file keeps its content, so copy the edition and the country by hand (as RP-19a). Participants include 16 existing ids whose clubs have country `germany`; only the season-level countries list names `west-germany` (the state on the date).
- `table_exceptions_RP-19d.json` is an empty list.

## Fold (RP-19d, 2026-12-06)
- `incoming/RP-19d/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
