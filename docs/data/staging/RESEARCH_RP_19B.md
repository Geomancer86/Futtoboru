# RP-19b: France 1965-66 (Division 2 pool, Division 1 table and results)

Sources read, one request each: en Wikipedia "1965-66 French Division 2" and "1965-66 French Division 1" (table + results grid), fr Wikipedia "Championnat de France de football D2 1965-1966" (table). The fetch tool summarises pages through a small model, so every figure was checked arithmetically. RSSSF tablesf/fran66.html returned 404 (not used). Wikidata not used.

| Competition | Clubs | Rows | Check | Exceptions |
|---|---|---|---|---|
| Division 2 (`league_table_1965-66_france-b.csv`) | 19 | table only, no results | W/D/L, points (2 per win) and total goals for = against (988) hold | 2 (en vs fr Wikipedia goals) |
| Division 1 (`league_table_1965-66_france.csv`) | 20 | table | points and totals (1190 = 1190) hold | none |
| Division 1 results (`results_1965-66_france.csv`) | 20 | 380 = 20 x 19, no dates printed (blank) | the 380 scores reproduce W/D/L/GF/GA of all 20 table rows | none |

Division 2 clubs: 9 existing ids (`stade-de-reims`, `olympique-de-marseille`, `bastia`, `sporting-toulon-var`, `fc-metz`, `us-boulogne`, `grenoble-foot-38`, `montpellier-hsc`, `ac-ajaccio`) plus `racing-club-de-france` for "RC Paris" (its record says it is also called RC Paris) = 10 existing, and 9 new `-1965` ids (Limoges, Avignon, Beziers, Cherbourg, Angouleme, Besancon, Forbach, Aix-en-Provence, Marignane). Division 1: 19 existing ids, 1 new (`fc-rouen-1965`; staged `fc-rouennais` is a 1913 record with no continuity stated); Rennes uses `stade-rennais-fc`, Toulouse `toulouse-fc-1937`. Reuse follows each record's founding/continuity note; no name-only merge. Towns are not printed in the tables, so no city field.

Notes: en Wikipedia marks only Reims "Promoted"; fr Wikipedia text says Reims and Marseille went up. Division 1 relegation play-offs (Nimes, Lille v Bastia, Limoges) are in the table notes only; play-off scores not staged. Competition ids `french-league`, `french-league-second` (COMPETITIONS_V2 names none). The `countryCalendars` france entry has placeholder dates.

## Fold (RP-19b, 2026-12-06)
- `incoming/RP-19b/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
