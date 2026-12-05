# R-814: LATAM first-season snapshots (Uruguay 1900, Sao Paulo 1902, Rio 1906)

Sources: RSSSF (Uruguay table: tablesu/uruhist.html; Rio: rsssfbrasil.com/tablesr/rj1906.htm; the guessed tablesu/uru1900 and tablesb/sp1902 pages are 404, no RSSSF Sao Paulo 1902 page found), es Wikipedia Uruguay 1900 (fixtures), pt Wikipedia Paulista 1902 (fixtures), pt/en Wikipedia Carioca 1906. Pages were read through a summarising fetch tool; the Rio RSSSF page came back condensed, so its 30 rows are checked only by the table cross-check below.
Files: `results_<YYYY>_<country>.csv`, `league_table_<YYYY>_<country>.csv`, `table_exceptions_R-814.json`, `competitions.json` (3 new leagues), `seasons/{1900,1902,1906}/season.json`.

- **1900 Uruguay**: 12 rows, 4 clubs (all reused: curcc, albion-uruguay, uruguay-athletic-club, deutscher-fussball-klub-montevideo). Table matches rows except Albion GA 8 v 6, Deutscher GF 4 v 3 / GA 30 v 31 (es Wikipedia flags the AUF table; exception filed, both kept as printed). `seasons/1900/season.json` is the staged Argentine file plus the Uruguay edition, country and calendar: the fold keeps the top-level file, so the PM must merge it by hand.
- **1902 Sao Paulo**: 21 rows = 20 league + the 26 Oct title play-off (SPAC 2-1 Paulistano, noted, outside the table). 5 clubs reused (sao-paulo-athletic-club, clube-athletico-paulistano, mackenzie-college-sao-paulo, germania-sao-paulo, internacional-sao-paulo). Table equals the 20 rows for every club; exception filed for the play-off row only. New staged season.json (only squads.json existed).
- **1906 Rio**: 31 rows = 30 league (27 scored + 3 walkovers without score) + 4 Nov relegation play-off v Riachuelo (riachuelo-rio). 6 clubs + Riachuelo reused. With the 3 walkover wins added W/D/L equal the printed table; GF/GA equal. Exception filed. New staged season.json.
- No new club records needed; all ids exist in staging clubs.json.

## Fold (R-814, 2026-12-05)
- `incoming/R-814/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1902/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
