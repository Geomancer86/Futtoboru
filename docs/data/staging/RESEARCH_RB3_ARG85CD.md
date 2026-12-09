# RB3-ARG85CD: Primera C and Primera D, Argentina 1985 to 1987-88 (third level in 1985, fourth and fifth level from 1986-87)

Method, file names and CSV shapes copy RB3-ARG81CD (`participants_*` with the trailing `capacity` column, `relegation_table_*` for the promedios, `movements_*` with infobox/text/movement/result-text/footnote rows). CSV only, no JSON. Season keys follow RB3-ARG85B: `1985`, `1986`, `1986-87`, `1987-88`.

## Sources
- es Wikipedia season articles, raw HTML by plain GET with an honest UA (HTTP 200 every time, no Retry-After seen, 2 s between requests), parsed with scripts in `.scratch/` (untracked). Page names (the 1986-87 and 1987-88 articles use the short form `Primera_C_` / `Primera_D_`):
  - C: `Campeonato_de_Primera_División_C_1985_(Argentina)`, `..._C_1986_(Argentina)` (the Torneo Apertura 1986), `Campeonato_de_Primera_C_1986-87_(Argentina)`, `Campeonato_de_Primera_C_1987-88_(Argentina)`.
  - D: `Campeonato_de_Primera_División_D_1985`, `..._D_1986` (Apertura 1986), `Campeonato_de_Primera_D_1986-87`, `Campeonato_de_Primera_D_1987-88`.
  Every score, date, venue, table row and movement is what the page prints. Confidence: medium-high (one printed source per row; the tables were re-summed from the results where results exist).
- RSSSF: `tablesa/arg4-85`..`arg4-88`, `arg3-85/86`, `arg5-87/88` do not exist (404); `arg3-87`/`arg3-88` are B Metropolitana (staged by RB3-ARG85B). The only RSSSF page with Primera C/D content is `tablesa/argall.html` ("divisional movements", fourth and fifth level lists): staged as a cross-check in `movements_1985_1987-88_argentina-cd_rsssf.csv` (54 rows). It agrees with the es Wikipedia moves but omits Villa San Carlos (C 1986-87), Argentino (Merlo) (C 1987-88) and Victoriano Arenas (D 1987-88), and its 1986 row lists 19 clubs where the D page has 22.
- Venue is the printed "Estadio" column; `attendance` is empty (never printed).

## Naming
- `-argentina-c` = Primera C, `-argentina-d` = Primera D. 1985 is the old third / fourth level; **from 1986-87 C is the fourth level and D the fifth**, under B Metropolitana (the 1986 reform that created Nacional B).
- `-argentina-c-apertura` and `-argentina-d-apertura` (season `1986`) = the 1986 Torneo Apertura of each division (Feb to Jun 1986). C Apertura: two zones of ten, 18 rounds, then a double-leg knockout of the best six of each zone against the other zone (`fase-eliminatoria`): winners to Primera B, losers and the bottom four of each zone to the (new fourth-level) Primera C. D Apertura: four zones of seven (`clasificatoria-zona-a..d`), top three of each into two zones of six played at neutral grounds (`ronda-final-zona-a/b`), the top three of each promoted to Primera C.
- `stage` slugs: `league`, `zona-a`/`zona-b`, `fase-eliminatoria`, `final-por-el-campeonato`, `desempate-para-el-reducido`, `desempate-por-el-descenso`, `torneo-reducido-cuartos-de-final` / `-semifinales` / `-final`, `torneo-permanencia-semifinales` / `-final`. `round` = matchday, or `Ida`/`Vuelta`/`Desempate`.

## Files (this folder, 46 incl. this one)
| File family | Files | Rows |
|---|---|---|
| `results_<S>_<comp>.csv` | 7 | 1,787 |
| `league_table_<S>_<comp>-<stage>.csv` | 16 | 190 |
| `relegation_table_<S>_<comp>.csv` (promedios / tabla de descenso) | 5 | 102 |
| `participants_<S>_<comp>.csv` (with `capacity`) | 8 | 178 |
| `movements_<S>_<comp>.csv` (infobox, text, "Ascensos y descensos", result texts, footnotes) | 8 | 295 |
| `movements_1985_1987-88_argentina-cd_rsssf.csv` (RSSSF argall cross-check) | 1 | 54 |

Results per file: C 1985 394 (380 league + 14 Reducido legs); C 1986 Apertura 192 (90 + 90 zone + 12 knockout legs; infobox says 192); C 1986-87 394 (380 + 14, the Reducido with printed venue, date and scorers); C 1987-88 400 (380 + 14 Reducido + 6 Torneo Permanencia); D 1985 382 (364 zone matches as the infobox says + final 2 + tie-break 2 + Reducido 14); D 1986-87 19 (descent playoff 1, final 2, tie-break 2, Reducido 14; infobox 239 = 220 zone matches not printed + these 19); D 1987-88 6 (Reducido semifinals and final; infobox 386 = 380 + 6). D Apertura 1986 prints tables only.

## Verification
- Every table with staged results was re-summed (2 points a win): C 1985, C 1986 Apertura both zones, C 1986-87, D 1985 both zones agree exactly. **C 1987-88**: W/D/L and points agree for all 20; four goal figures differ and are kept as printed with the figures in the row note: Leandro N. Alem GA printed 48 (results 46), Ituzaingó GA printed 38 (results 36), Comunicaciones GF printed 57 (results 37), Tristán Suárez GF printed 48 (results 44). The results sum to 960 goals, equal to the infobox total, and the printed table's GF/GA columns do not balance (984/964), so the page table has the typos.
- Tables with no results (D 1986 Apertura, D 1986-87, D 1987-88): formula check only (W+D+L = played, points = 2W+D, GF-GA = Dif): no faults.
- Promedios (`relegation_table_*`): points per season add up to the printed total and total / (PJ or Temp) = printed average in every row (the page truncates: `49,66` for 49.667; 2-decimals rounding elsewhere; tolerance 0.01). Decimal comma kept as printed. The current-season column also equals the league table points in every row (C 1985, 1986-87, 1987-88 and the 1986 Apertura column; D 1986-87, 1987-88), and the previous-season columns equal the earlier tables, **except D 1986-87 promedios, 1985 column: Central Ballester 19 (D 1985 zone table: 21) and Sportivo Barracas 10 (zone table: 14)**; both printed, kept as printed (a points deduction is plausible, not printed).
- Torneo Reducido (C 1985, 1987-88, D 1985, 1986-87, 1987-88): the page prints only a bracket with each club's goals in leg 1, leg 2 and a total (penalty figures in brackets, markers such as `(v.d.)`, `(p)`, `(t.s.)` kept in the note, meaning not printed). The page note says the club on the first line "defined the series as local"; read as hosting the second leg, so each row's home/away is **inferred** (flagged in the note, confidence medium); venues not printed; dates from the header rows ("4 y 12 de diciembre"). Where a header gives a range ("7 al 28 de febrero", D 1986-87 quarter-finals; "3 al 10 de julio", D 1987-88 semifinals, which sits oddly before the final of 30 Mar / 3 Apr 1988) the leg dates are left empty and the printed text is in the note. Leg goals add up to the printed totals in all ties (checked). C 1986-87 also prints each Reducido match in full (home/away, venue, date, scorers, penalty shoot-outs): those rows are the real ones (scorers and penalties in the note) and agree with the bracket in all 7 ties.
- C 1987-88 final: Defensores Unidos won the second leg 1-0 after the 0-0 match was suspended at half-time for crowd trouble; the page's footnote says it was awarded on 9 June (the row keeps the printed 0-1 and the footnote text).
- Dates: C/D 1985 and the Apertura pages print day and month (year = season year); 1986-87 and 1987-88 print day and month (months July to December = first year, January to June = second year; D 1987-88 months May to December = 1987); the Torneo Permanencia prints full dates.

## Ids
- Reused from earlier batches (`participants_*` of RB3-ARG67CD/73CD/77CD/81CD, RB3-ARG85B): all 34 clubs of the C and D pages resolve to an existing id; **no new `-ar-unresolved` id was created**. Page spellings mapped: "Arsenal"/"Arsenal de Sarandí" = `arsenal-de-sarandi` (as in 85B); "Argentino (M)"/"Argentino" (Merlo) = `argentino-de-merlo-ar-unresolved`; "Armenio" = `deportivo-armenio-ar-unresolved`; "Sarmiento (J)" = `club-atletico-sarmiento-junin`; "Talleres"/"Talleres (RdE)" = `talleres-remedios-de-escalada`; "San Martín"/"San Martín (B)" = `san-martin-de-burzaco-ar-unresolved`; "Brown" = `brown-de-adrogue-1965`; "Midland" = `club-atletico-ferrocarril-midland`; "J.J. de Urquiza" = `jj-urquiza-1965`; "Juventud Unida" = `juventud-unida-san-miguel-1965`; "Colegiales" (Munro) = `club-atletico-colegiales-argentina`.
- **Unsure pairs for the PM:** (1) "Lugano" (Tapiales, ground José María Moraños) of D 1986-87 and 1987-88 is mapped to `general-belgrano-tapiales-ar-unresolved`: same town and ground as General Belgrano, and the 1986 Apertura points in the Lugano promedios row (4) equal General Belgrano's Zona D total (4); the pages never print the rename. (2) "Puerto Italiano" (D 1985-88, and "Puerto Nuevo" on the D 1985 geography table and D 1987-88 infobox) = `puerto-italiano-ar-unresolved` (as in 81CD); the 81CD footnote says Puerto Nuevo renamed itself Puerto Italiano in 1984, so `puerto-nuevo-campana-ar-unresolved` is the same club.

## Results in one line
- C 1985: Defensa y Justicia champion (57), Deportivo Armenio won the Reducido (final v Almagro 0-0, 4-2 on the inferred legs); San Martín (B) and Barracas Central relegated. C 1986 Apertura: zone leaders Dock Sud (Zona A, 24) and Berazategui (Zona B, 24); knockout winners to Primera B 1986-87: Arsenal, Berazategui, Deportivo Merlo, Comunicaciones, Almagro, Dock Sud; the other 14 to the new fourth-level Primera C. C 1986-87: Deportivo Laferrere champion (53), Talleres (RE) won the Reducido (final v Central Córdoba (R) 2-0, 1-2), Villa San Carlos and Deportivo Riestra relegated. C 1987-88: Central Córdoba (R) champion (56), Defensores Unidos won the Reducido (final v Defensores de Cambaceres 1-0 and the awarded 1-0), Liniers and Argentino (Merlo) relegated; Torneo Permanencia (two B Metropolitana clubs and the two best-placed C clubs not promoted): Argentino de Rosario beat Colegiales in the final (3-0, 1-0), Berazategui relegated to Primera C.
- D 1985: Argentino de Merlo champion (final v Deportivo Laferrere 1-2, 2-0), Leandro N. Alem won the Reducido (final v Laferrere 0-0, 1-0 on the inferred legs). D 1986 Apertura: Deportivo Laferrere, Claypole, Luján (Zona A) and Deportivo Riestra, Villa San Carlos, Liniers (Zona B) promoted. D 1986-87: Muñiz champion (final v Brown de Adrogué 2-1, 1-1), Brown won the Reducido; Sportivo Barracas lost the tie-break to Fénix (0-2) and, with Ferrocarril Urquiza (last on the averages), was disaffiliated for a year. D 1987-88: Lugano champion (55), Justo José de Urquiza won the Reducido (final v Villa San Carlos 1-2, 3-1 on the inferred legs); Central Ballester and Victoriano Arenas disaffiliated.

## Gaps
- No zone match results for D 1986 Apertura, D 1986-87 and D 1987-88 (only the playoffs); the Wikipedia pages cite Biblioteca del Fútbol Argentino "Resultados de 198x". Those tables are formula-checked only.
- Reducido legs: home/away order inferred, no venues (except C 1986-87); some leg dates empty (ranges).
- No attendances, referees, or scorers for league matches; Goleadores tables (top four to six) not staged. Capacities as printed (D 1985 prints none; `Cañuelas` and `Central Ballester` 1987-88 print no capacity).
- Footnotes ("No posee", "Propiedad de ...", "Hacía de local en...") are `footnote` rows in `movements_*` keyed by club for participants, and not applied to individual result venues.
- The es Wikipedia C 1986-87 and 1987-88 pages print the Reducido match tables only for 1986-87.
- `validate_staging.py` not run (CSV only).

## Next ideas
1. Primera C / D 1988-89 to 1991-92 in the same shape (C 1989-90 introduced Torneo Reducido changes; the articles are `Campeonato_de_Primera_C_<yy-yy>_(Argentina)`), and the 1985-87 zone results of D from the Biblioteca del Fútbol Argentino if it can be fetched without a bot check.
2. Goleadores tables of C and D 1977-88 as people/squad notes.
3. Resolve the `-ar-unresolved` club ids of C/D (club pages, Lugano = General Belgrano) and fold them.

## Fold (RB3-ARG85CD, 2026-12-09)
- `incoming/RB3-ARG85CD/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
