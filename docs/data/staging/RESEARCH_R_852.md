# R-852: Peru, Bolivia, Ecuador, Venezuela 1931-1935 and Mexico 1930-31..1934-35

Sources: RSSSF `tablesm/mex31..mex35.html`, `tablesp/peruhist.html`, `tablesb/boldeptchamp.html`, `tablesb/bol32.html`; es Wikipedia "Campeonato Peruano de Futbol de 1931..1935", "Competiciones oficiales del futbol paceno", "Campeonato de Primera Division 1931..1935 (Venezuela)", "Campeonato Amateur de Guayaquil". All pages were read through the fetch tool's page summary (no raw text), so scores are as that read gave them; names staged without accents. Mexico: editions in the English season files (`seasons/<YYYY-YY>/season.json`, `mexico` added to `countries`, no countryCalendars entry). Calendar-year files 1931-1935 get peru/bolivia/venezuela/ecuador in `countries` and `countryCalendars`; every existing edition kept.

| Country, season | Clubs | Table | Rows (scored) | Table check | Gaps |
|---|---|---|---|---|---|
| Mexico 1930-31 | 8 | as of cancellation | 8 (8) | 8/8 | no champion (cancelled); 3-3 Marte-Necaxa read from a corrupted character |
| Mexico 1931-32 | 8 | full | 56 (56) + 3 playoff | 8/8 | none |
| Mexico 1932-33 | 5+5 (two series) | `_mexico-serie-a`, `-b` | 20+20 (40) + 2 playoff | 10/10 | tables count 8 matches per club; cup not staged |
| Mexico 1933-34 | 6 | full | 30 (29) + 3 playoff | 4/6 (exception: Atlante, Espana) | 1 award (printed 1-0, staged without goals) |
| Mexico 1934-35 | 6 | full | 45 (45) | 6/6 | none |
| Peru 1931 | 12 | first teams | 66 (64) | 10/12 (exception) | 2 walkovers (1 credited side not printed); matchday 7 dates for 4 of 6 matches |
| Peru 1932 | 8 | first teams | 28 (28) | 4/8 (exception: goal sums) | the page's own 117 v 116 inconsistency |
| Peru 1933 | 10 | first teams | 45 (44) | 6/10 (exception) | 1 walkover awarded to Circolo |
| Peru 1934 | 9 | first teams | 36 (30) + 1 playoff | 6/9 (exception) + champion conflict | 6 walkovers (5 awarded to Circolo's opponents; 1 side not printed) |
| Peru 1935 | 5 | full | 6 (6) | 5/5 | 4 fixtures never played (no row) |
| Bolivia 1931, 1932, 1935 | 2 each | placings | 1932: 4 (4) | none | 1933-34 not held (nothing staged); 1932 unfinished (Chaco War), 11 clubs in the edition |
| Venezuela 1931 | 5 | first round only | none | none | table as printed (two 4th places) |
| Venezuela 1932 | 8 | participant list order | none | none | runner-up conflict (exception) |
| Venezuela 1933-1935 | 2 each | champion/runner-up | none | none | no participant lists, tables or results |
| Ecuador 1931-1935 | 4 each | placings | none | none | no matches or tables printed |

Notes: Peru uses `peruvian-primera-division` (the amateur seasons as es Wikipedia names them, win 3 / draw 2 / loss 1 points, so points are staged as printed and not checked). Federacion Universitaria = `universitario-de-deportes` (RSSSF peruhist: renamed 1933). Walkovers/awards are rows without goals whose note says "decided on points", with the credited side only where printed. Not merged on name alone (new ids, possible identity in the club notes): Bolivian Nimbles Railway v Nimbles Sport(s), Huracan de Viacha v Huracan, Ayacucho v Deportivo Ayacucho; Club Mexico (`club-mexico-city-1910`, printed "Mexico FC" 1932-35 as the page says it "rejoined") is not `mexico-fc-mexico-city` (1907-08). 22 new clubs. Cups (Copa Mexico, Copa Alcalde Zamora, Copa Venezuela, Copa Ford, Copa Relampago) are not staged. RSSSF peruhist was read only to character 100000 (1931-35 are in that part). The Peru reserves and promotion tables, Peru 1934 full-page scorers and Mexican scorers are not staged.

## Fold (R-852, 2026-12-05)
- `incoming/R-852/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
