# R-858: Bolivia, Ecuador, Venezuela, Colombia 1936-1940 and Mexico 1935-36..1939-40

Sources: RSSSF `tablesm/mex36..mex40.html`, `tablesb/boldeptchamp.html`, `tablesb/bol39.html`, `tablesb/bol40.html` (bol38.html and es Wikipedia "Primera Division de la L.P.F.A. 1938" return 404); es Wikipedia "Competiciones oficiales del futbol paceno", "Campeonato de Primera Division 1936..1940 (Venezuela)", "Campeonato Amateur de Guayaquil" and its season pages "Campeonato Amateur de Guayaquil 1936..1940". All pages were read through the fetch tool's page summary (no raw text); the Mexico 1936-37 round list was re-read once because the first reading disagreed with the printed table, and every table was checked against its rows. Names staged without accents. Mexico: editions in the English season files (`seasons/<YYYY-YY>/season.json`, `mexico` added to `countries`, no countryCalendars entry; 1939-40 had no season.json, a minimal one is added). Calendar-year files 1936-1940 get bolivia/venezuela/ecuador in `countries` and `countryCalendars` (placeholder bounds); every existing edition kept.

| Country, season | Clubs | Table | Rows (scored) | Table check | Gaps |
|---|---|---|---|---|---|
| Mexico 1935-36 | 5 | full | 20 (20) | 5/5 | years not printed (derived from the season) |
| Mexico 1936-37 | 5 | full | 20 (20) | 3/5 (exception: Asturias, Espana) | page's own table v list differ by 2 goals |
| Mexico 1937-38 | 6 | full | 30 (30) | 6/6 | year printed for round 1 only |
| Mexico 1938-39 | 7 | full | 42 (41) | 5/7 (exception: Asturias, America) | 1 award (America walked off, awarded 1-0 to Asturias) staged without goals |
| Mexico 1939-40 | 6 | full | 45 (44) | 6/6 | 1 annulled match (America v Asturias, never replayed), no goals |
| Bolivia 1936, 1937, 1938 | 2 each | champion/runner-up in notes, no CSV | none | none | 1937 only in es Wikipedia; 1938 RSSSF prints two entries (champion conflict, exception) |
| Bolivia 1939 (La Paz) | 7 | second stage (final) | 2 playoffs (2) | none (other matches not printed) | first-stage table in the edition notes; points column of the two co-leaders reads 13, as read |
| Bolivia 1940 (La Paz) | 8 | full (14 each) | none | none | no matches printed |
| Venezuela 1936-1939 | 2-4 named | champion/runner-up in notes, no CSV | none | none | participants, tables, dated results not printed |
| Venezuela 1940 | 6 | full | none | none | only the final-round 9-0 is mentioned (no date) |
| Ecuador (Guayaquil) 1936 | 7 | full | 21 (21) | 6/7 (exception: Panama) | no dates (round only) |
| Ecuador 1937 | 7 | full | 20 (20) | 3/7 (exception: 4 clubs) | round-2 row malformed (same club both sides), not staged |
| Ecuador 1938 | 6 | full | 14 (14) | 4/6 (exception: Italia, Patria) | round-3 Italia v Patria not printed |
| Ecuador 1939 | 6 | full | 15 (15) | 5/6 (exception: Patria) | none |
| Ecuador 1940 | 6 | full | 15 (15) | 6/6 | none |
| Colombia 1936-1940 | - | - | - | - | none staged: no printed regional championship table or champion read (the national league starts in 1948) |

Notes: Mexico draws are 1 point, wins 2 (as printed). Not merged on name alone (new ids): Atletico Ayacucho (Bolivia 1939-40) v ayacucho-la-paz and deportivo-ayacucho-la-paz; Diablo Rojo (the 1939 page links it as "Sporting Packard", a red link) v sporting-packard-guayaquil; Ferroviario v es Wikipedia "Ferroviarios" (1938 Primera B). Reused ids: the-strongest, bolivar-la-paz, atletico-alianza-la-paz and ayacucho-la-paz (same printed name in the same La Paz league) and always-ready-la-paz. 11 new clubs. Cups (Copa Mexico 1935-40, Copa Venezuela, the Campeonato de Aragua), the Bolivian Primera B and lower categories, and Mexican/Venezuelan scorers are not staged. The Venezuelan match results printed without a date (Dos Caminos 3-0 Centro Atletico 1936, Union 4-4 Dos Caminos 1937, Union 9-0 Deportivo Espanol 1940) are in the edition notes only.

## Fold (R-858, 2026-12-05)
- `incoming/R-858/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1939-40/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
