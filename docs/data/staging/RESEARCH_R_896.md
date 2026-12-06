# R-896: Rio de Janeiro 1966-1970, Sao Paulo 1966-1967 (continues R-887, R-890)

Every page was read through the fetch tool's summary (a small model), so a score may be misread. Each table was checked against the rows by script; a club that differed was re-read once (its lines verbatim) and every difference left is an exception, not a correction. Competitions `campeonato-carioca-lfrj` (`_rio-lfrj` files) and `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`). Sources: RSSSF Brasil rj1966..rj1970, sp1966, sp1967 (rows, tables); pt Wikipedia season pages (cross-check). No new club ids (Bragantino = existing `clube-atletico-bragantino`, the pt Wikipedia 1966 page links Clube Atletico Bragantino).

## Rio (all ids existing)
RSSSF prints only games and points for the aggregate (1966-1970: 1st turno for 12 clubs, 2nd turno for the top 8, 11 + 7 games). The aggregate W/D/L/GF/GA in the table files is the sum of the two pt Wikipedia stage tables; it is not a table printed as one block, and equals the rows. The four clubs out of the 2nd turno show 11 games.
- **1966:** 12 clubs, 94 rows, 11 Sep to 18 Dec. Bangu champions (32). Table equals the rows for all 12; both stage tables of pt Wikipedia equal the rows. 18 Dec Bangu 3-0 Flamengo ended after a brawl (five Flamengo and four Bangu players sent off), the 3-0 stood (noted).
- **1967:** 12 clubs, 94 rows, 23 Aug to 17 Dec. Botafogo champions (32). RSSSF prints the 17 Dec Botafogo 2-1 Bangu as a league row and again as the "final": staged once. 21 Oct Campo Grande v Bangu suspended at 18 minutes (power failure), rest played 25 Oct ("continuation"); 19 Nov Vasco v Fluminense ended after a mass brawl (noted). Table equals the rows for all 12. pt Wikipedia prints America GF 3 in the 2nd turno (RSSSF and rows 6): a typo.
- **1968:** 12 clubs, 94 rows, 9 Mar to 9 Jun. Botafogo champions (32). Portuguesa v Botafogo (17 Mar) suspended by rain, completed 20 Mar (one row, "continuation"). Table equals the rows for all 12 (pt Wikipedia prints the 1st turno as two groups of six).
- **1969:** 12 clubs, 94 rows, 8 Mar to 22 Jun. Fluminense champions (28). RSSSF's "title match" (Fluminense 3-2 Flamengo, 15 Jun) repeats the 2nd turno row Flamengo 2-3 Fluminense: staged once in the round-list orientation (noted). Table equals the rows for all 12; pt Wikipedia prints the same full final table.
- **1970:** 12 clubs, 94 rows, 27 Jun to 20 Sep. Vasco champions (29), the 17 Sep Botafogo 1-2 Vasco printed again as a title match (staged once). **Madureira (printed GF 13 GA 30; rows 13 and 32) and Campo Grande (printed 14-41; rows 16-37) differ**: the printed 2nd turno lines are GA 13 and GF 4 GA 21, the rows 15 and 6, 17. Both clubs' 2nd turno lines re-read: equal to the rows. Table kept as printed (pt Wikipedia identical), exception filed.
- Tied positions are staged 1..12 with a note ("level with ...", printed position shared).

## Sao Paulo (club ids as R-887/R-890)
- **1966:** 15 clubs, 209 rows, 31 Jul to 19 Dec, plus one row in `results_1966_sao-paulo-lpf_playoff.csv`: 22 Dec Guarani 3-1 Noroeste, a tie-break for the relegation place that pt Wikipedia prints (the page's own table has both on 21 points); RSSSF does not print it, so its source is pt Wikipedia only. Palmeiras champions; Noroeste and Bragantino relegated. **Table differs from the rows for 7 clubs** (Corinthians, Santos, Prudentina, Portuguesa Santista, Juventus, Guarani, Noroeste); all seven clubs re-read verbatim, rows equal the page lines. The page prints 27 lines for Corinthians and Portuguesa Santista where the table has 28 games (their first-turno meeting is not printed; none added). Exception filed, table kept as printed (pt Wikipedia identical). RSSSF heads the goal columns "GA GF" but the values are GF then GA.
- **1967:** 14 clubs, 182 rows, 2 Jul to 19 Dec, plus the 21 Dec title tie-break Santos 2-1 Sao Paulo (both on 41) in the play-off file. Santos champions; Prudentina relegated. 10 Dec Juventus v America is a walkover (W.O.) awarded to Juventus, printed 1-0: row staged without goals, printed score in the note; the printed Juventus line (26 games, 18 points) equals the rows plus that win. **Table differs from the rows for 5 clubs** (Santos GA, America GA, Botafogo, Sao Bento, Portuguesa Santista); all re-read verbatim, rows equal the page lines; exception filed. pt Wikipedia prints the same table except that it counts the tie-break for Santos and Sao Paulo (43 and 41 points over 27 games) and gives Juventus 19.

## Left over (time limit)
Sao Paulo 1968, 1969, 1970 (RSSSF sp1968..sp1970 and pt Wikipedia not read). Season packs 1968-1970 carry the Rio edition only; the Sao Paulo editions are to be added when its files land.

## Seasons
`seasons/1966..1970/season.json` in this folder carry the Rio editions (1966, 1967 also Sao Paulo) with `countries` and a Brazil calendar; no top-level season files existed for these years at fetch time.

## Fold (R-896, 2026-12-06)
- `incoming/R-896/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
