# R-842: second-source check of the Sao Paulo seasons that rest on RSSSF alone

Sources: pt Wikipedia season pages (one fetch each, through a summarising tool) and, where it helped, RSSSF Brasil `tablessz/sp<YYYY>.htm` (1906, 1909, 1929 re-read). No Wikidata. Finding: the pt Wikipedia pages for 1929 LAF, 1924, 1925, 1906 copy the RSSSF match list (same scores, typos and walkover marks); they are a check against misreadings of the staged rows, not an independent result source. 1930, 1928 and both 1927 pages print a table only (1927 APEA: the champion's 16 matches). Match rows were diffed by (day/month, score) against the staged files: 1929 LAF 116/116, 1924 87/87, 1925 62/62, 1906 and 1909 identical; no row needed correcting.

## Changes (staged files in this folder, same names)
1. `league_table_1930_sao-paulo-apea.csv`: Corinthians 19-4-3 pts 42 (was 20-4-2, 44); Sao Paulo 16-9-1 GF 77 GA 27 pts 41 (was 15-10-1 74-27, 40); Sirio 10-3-13 pts 23 (was 9-3-14, 21); Ypiranga 3-3-20 pts 9 (was 4-3-19, 11); Germania 6-1-19 pts 13 (was 5-1-20, 11); positions 8-14 reordered to the pt Wikipedia order. Two sources: pt Wikipedia 1930 table and the RSSSF 1930 match list (the staged rows) agree; the RSSSF printed table differs.
2. `league_table_1924_sao-paulo-apea.csv`: AA das Palmeiras 4-0-6 GF 21 GA 28 pts 8 (was 5-0-5 22-27, 10); Germania 3-1-6 GF 17 GA 20 pts 7 (was 2-1-7 16-21, 5). Two sources: pt Wikipedia 1924 table (Palmeiras 12 games 4-0-8 23-33 and Germania 10 games 3-1-6 17-20, which include the triangular for Palmeiras) and the RSSSF match list with Germania 2-1 Palmeiras on 25 May. The triangular stays out of the table, as before.
3. `league_table_1909_sao-paulo.csv`: Paulistano lost 2 (was 3). Two sources: RSSSF sp1909 prints 5-4-1 in 10 games before the play-off, pt Wikipedia lists the 5 Dec play-off loss; 11 games.
4. `table_exceptions_R-842.json`: revised entries (R-842 text first, earlier text after) for 1906, 1909, 1924, 1925, 1927 APEA, 1927 LAF, 1928 APEA, 1929 LAF, 1930 APEA.

## Per season
- 1930 APEA: no match list on pt Wikipedia. 5 clubs corrected (above). Confirmed by both printed tables, still in conflict with rows: Santos GA 38 (rows 39), Internacional 45-43 (rows 42-42), Sirio GF 65 (rows 66), Ypiranga 29-100 (rows 28-101), Germania GA 79 (rows 76). Palestra Italia: three different values (RSSSF 17-6-3 85-27, pt Wikipedia 18-6-2 83-28 pts 40, rows 18-6-2 85-29), not decided, row unchanged.
- 1929 LAF: list identical, table identical except Independencia points (RSSSF 23, pt Wikipedia 21; 8-5-7 = 21): both recorded, staged unchanged. Rows v table differences for 9 clubs stay in conflict (both sources print the same table); the three "0 x WO" results have no credited side in either source.
- 1928 APEA: no list; table equals staged; Palestra, Portuguesa, Guarani, Sirio printed figures confirmed, rows still differ; removing the 14 Oct 6-1 does not reproduce the printed figures, nothing decided.
- 1927 APEA: Portuguesa 13, Comercial 9, Silex 11 games confirmed against rows 12, 8, 10 (still in conflict); Guarani not comparable (pt Wikipedia includes the quadrangular). 1927 LAF: all 10 clubs equal the staged table (pt Wikipedia 3 points per win); Paulista, Internacional, Atletico Santista, Sant'Anna confirmed, rows still differ.
- 1924 APEA: corrected (above); Sao Bento and Santos walkover wins counted in both printed tables, rows stay without goals; nothing decided about the reason.
- 1925 APEA: table (Palestra 5-1-4, Germania 3-0-7) printed the same in both; list has the 1-1 draw; conflict stays.
- 1906: RSSSF and pt Wikipedia disagree on the date of Paulistano 2-5 Palmeiras (22 Jul v 02/07; staged 2 Jul, undecided) and on the table (RSSSF prints 3 clubs, e.g. Germania 12 points 8 games 16-8); both recorded, nothing changed.
- 1909: RSSSF read for the first time (staged rested on pt Wikipedia alone): same 30 matches, walkover credit printed in both; table figures confirmed except Paulistano loss (corrected). Palmeiras GF/GA and Germania GF/GA still differ from rows by one goal, both printed tables agree; the pattern would fit 27 Jun Palmeiras-Germania 3-0 but both lists print 2-1: not decided.

## Fold (R-842, 2026-12-05)
- `incoming/R-842/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
