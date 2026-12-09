# R-918: Colombia 1974 Finalizacion, Colombia 1975 Apertura + Finalizacion, Ecuador national 1976

Sources: es Wikipedia `Campeonato_colombiano_1974`, `Campeonato_colombiano_1975`, `Campeonato_Ecuatoriano_de_Fútbol_1976`; RSSSF `tablese/ecua76.html` (second source and the only source of Ecuador 1976 stage matches). Read through the fetch tool's page summary. Goalscorers not staged. No Wikidata. Points 2-1-0.

| League, season | Clubs | Table staged | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|---|
| Colombia 1974 (Finalizacion added) | 14 | printed Reclasificacion (kept, unchanged) | 182 Apertura (kept) + 147 Finalizacion matrix = 329 (+32 kept) | Finalizacion 14/14 (matrix reproduces both printed group tables exactly) | 0 new (the R-915 Apertura entry stands) |
| Colombia 1975 (Apertura + Finalizacion) | 14 | printed Reclasificacion (kept) | 182 Apertura + 147 Finalizacion = 329 (+30 hexagonal kept) | Apertura 0/14 -> 0/14; Finalizacion 8/14 -> 8/14 | 2 entries (14 clubs; 6 clubs) |
| Ecuador 1976 | 12 | sum of the three printed stage tables | 192 (+2) | first stage 10/10, second stage 10/10, Cuadrangular 4/4 | 0 |

## Notes
- Colombia 1975 lists: the page prints Apertura in two vueltas, each numbered fecha 1-13 (primera vuelta 16 Feb to 4 May, segunda vuelta 4 May to "junio 02"). Staged as fechas 1-26 (segunda vuelta fecha n = fecha 13+n). Dates left blank where the page prints a repeated or out-of-sequence date: fecha 13 and 14 are both printed "mayo 04/1975", fecha 26 is printed "junio 02/1975" (after 29 June). Fecha 13 prints "Cucuta 0 - 2 Deportivo": staged as Deportivo Cali (the only club without another match in the fecha; noted in the row). Both vueltas were read twice and were identical. The printed Apertura table is not reproduced by the lists for any club (printed GF 463, lists 455); the Finalizacion lists reproduce 8 of 14 group-table rows (Cali GF, America GA, Bucaramanga GA, Junior GA, Caldas GF, Tolima GF differ). Differing clubs re-read once, identical, nothing changed. Exceptions filed. The staged Reclasificacion table (47 matches) differs from the sum of the lists for all 14 clubs.
- Colombia 1975 Finalizacion: 21 fechas x 7; the page has no "Fecha 18" and prints "Fecha 19" twice (19 and 26 October). Staged as fechas 18 and 19 in the file with the printed headings and dates in the notes (the position in the sequence, not an inferred date). Fechas 15 and 16 are both printed "octubre 05/1975": dates blank. The page's fecha lists do not mark Grupo A / Grupo B / Intergrupos, so the groups are not staged on the rows.
- Colombia 1974 Finalizacion: the page prints one 14 x 14 results matrix (no fechas, no dates, axes unlabelled; home = row is the Apertura convention and is stated in each row). Cells holding two scores (e.g. `0:1 0:0`) are staged as two rows. 147 matches, 21 per club; all 14 club rows (W-D-L, GF, GA) equal the printed Grupo A and Grupo B tables, so the matrix is staged. `results_1974_colombia.csv` has the 182 existing Apertura rows plus 147 new ones.
- Ecuador 1976: es Wikipedia prints all stage fecha blocks empty (dashes); the matches come from RSSSF round lists (home team first, no dates). Every stage table equals the sum of its RSSSF matches for all clubs, and equals the es Wikipedia tables. 12 clubs (Carmen Mora and Dep. Quito second stage only; America de Quito and 9 de Octubre first stage only; Audaz Octubrino both stages). Cuadrangular Pts include bonus points (6/2/2/2). Dep. Cuenca beat Emelec 2-0 and drew 0-0 in the runners-up decider (playoff file); es Wikipedia mentions 27 de noviembre for El Nacional 2-1 Dep. Cuenca (year not printed in the extract, date blank). The sources disagree on which clubs were relegated, so none is staged. El Nacional champions (14 points).
- No new clubs: all ids exist in `clubs.json` (audaz-octubrino, carmen-mora-ecuador etc.).
- Season files: `seasons/1974` and `seasons/1975` (Colombian edition notes extended, all existing content kept), `seasons/1976` (adds country ecuador, its countryCalendars entry and the ecuadorian-national-championship-1976 edition; peru/uruguay/chile content kept).

## Not done
- Colombia 1975 Apertura table mismatch and 1974 Apertura matches that still differ (exceptions); Finalizacion Grupo/Intergrupos labels; Ecuador 1976 promotion/Serie B.

## Fold (R-918, 2026-12-06)
- `incoming/R-918/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
