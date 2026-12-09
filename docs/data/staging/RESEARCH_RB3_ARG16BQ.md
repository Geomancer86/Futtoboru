# RB3-ARG16BQ: audit and completion of RB3-ARG16B (lower levels 2016 to 2019-20, C and D 2011-12)

Lane b3/R-RB3-ARG16BQ. RB3-ARG16B's files are untouched; nothing folded. Files: `audit_RB3-ARG16B.csv` (file, club, class, explanation), `corrections_results_RB3-ARG16B.csv` (result corrections: none, header only), `corrections_league_table_RB3-ARG16B.csv` (7 table-row corrections), `movements_2016_2019-20_argentina-lower_complete.csv` (16B's shape plus a `vs_16B` column: dup / fix / new).

## Method
Re-summed all 50 league tables from the staged results (halves by round, cumulative = Apertura + Clausura, mid tables by trying every round cut), and re-checked the 17 promedios tables (points column vs the season table, sum of columns). Differing rows were compared with the raw source: RSSSF arg2016..arg2020 (plain GET, Latin-1) and the es Wikipedia wikitext of the two 2011-12 articles (`action=raw`; all 380 C and 306 D article results equal the staged ones).

## Counts (50 audited rows)
| Class | Rows |
|---|---|
| (a) parser miss in results | 0 |
| (b) printed fault | 31 |
| (c) award, deduction or convention | 19 |

No result is missing, doubled, mis-scored or keyed to a wrong club: all staged results equal the page results. Two table-side defects are fixed in `corrections_league_table_*` (page quirks the table parser followed, not result misses).

## 2017-18 Primera C (the case in the brief)
- CS Barracas is absent only from the page's Campeonato table (19 rows). The all-season table (arg2018 L3356) and the promedios print it as 38 7 11 20 34-57 32 = the re-sum of the staged results. Correction: add the row.
- The seven GF/GA differences (Central Cordoba R +2/+3, Argentino de Quilmes +6/+4, Lujan +4/+3, J. J. Urquiza +7/+4, Leandro N. Alem 0/+2, Midland +1/+2, Merlo 0/+2) are exactly each club's goals in the Reducido (staged `results_2017-18_argentina-c_playoff.csv`): the page's Campeonato table shows W D L Pts for 38 games but the all-season GF-GA. Printed fault, results right.

## Other findings
- 2019-20 C Clausura: the page prints five club names twice; the six affected rows carry another club's figures (Excursionistas, Real Pilar, Lujan, Ituzaingo, Argentino de Merlo, General Lamadrid); each equals that club's re-sum and is re-keyed in the table corrections. This was 16B's "6 rows differ".
- 2017-18 D promedios: the 2017-18 column is all-season points including the Reducido (+6, +8, +1, +2, +9: exactly the Reducido points of Argentino de Merlo, Atlas, Argentino de Rosario, Liniers, General Lamadrid).
- 2018-19 BM half-1: the page table is cut before two postponed round-19 matches (both played 2019-02-26).
- 2019-20 D: Liniers v Central Ballester abandoned, score stood, one point off each (arg2020 L6652); Central Ballester's cumulative 12 equals its Apertura figure (printed fault, 17 expected).
- 2016 promedios: the oldest column is struck out on the page and left out of the printed total (BM Defensores de Belgrano, Flandria; BN Talleres).
- 2011-12 C/D: nine printed-table faults, every result equals the article.

## Movements (71 rows: 44 dup, 8 fix, 19 new)
- `fix`: 16B put every Nacional relegation at to_level BM. The page says "Relegated to Federal A" for 2016-17 (Central Cordoba SdE, Douglas Haig, Parana, Crucero del Norte). For 2017-18 Juventud Unida (G), Boca Unidos, Estudiantes (SL) and for 2018-19 Olimpo the clubs are not in the next Primera B Metropolitana table (level code `FA`, Federal A). All Boys, Flandria, Riestra (2017-18) and Los Andes (2018-19) stay BM.
- `new`: 2016 Juventud Unida (SL) BN to FA, San Martin (T) FA to BN; 2016-17 Federal A winners to BN (Agropecuario, Atletico Mitre); 2017-18 Defensores de Belgrano (BM Reducido), Villa San Carlos relegated, J. J. Urquiza (C Reducido), General Lamadrid (D Reducido), Federal A winners (Central Cordoba SdE, Gimnasia M); 2018-19 Villa San Carlos (C Reducido, third promotion), Real Pilar (D Reducido), Federal A (Estudiantes RC, Alvarado); 2019-20 Platense (BN second promotion), Tristan Suarez (BM second), San Telmo (BM third, match shared with Federal A).
- Disaffiliations (Centro Espanol 2016-17, Claypole 2017-18) are status rows with to_level `out`, no level move.
- 2019-20: AFA annulled the relegations (27 Apr 2020); none listed. Federal A inner moves and Federal A to BN 2019-20 are outside the staged levels.
- Penalty winners are read from the bracket numbers on the page (`[4] 1-1 [2]` = shoot-out 4-2).
- The 2011-12 movements stay in 16B's `movements_2011-12_argentina-cd.csv` (not re-audited here).

## Fold (RB3-ARG16BQ, 2026-12-09)
- `incoming/RB3-ARG16BQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
