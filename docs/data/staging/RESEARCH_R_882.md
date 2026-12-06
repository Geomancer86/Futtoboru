# R-882: Sao Paulo 1959-1960, Chile 1956-1958 (continues R-877, R-878)

Every page was read through the fetch tool's summary (a small model), so a score may be misread. Every table was checked against the rows by script; each difference is an exception, not a correction.

## Sao Paulo (Campeonato Paulista, LPF; `sao-paulo-lpf` files)
Source: RSSSF Brasil sp1959, sp1960 (rows and tables); pt Wikipedia 1959 and 1960 (participants and links, tables, organiser FPF, play-offs). Dates as printed (dd/mm/yyyy).
- **1959:** 20 clubs, 383 rows, 24 May 1959 to 10 Jan 1960. The three Palmeiras v Santos play-off games (5, 7, 10 Jan 1960, "Jogos-desempate") are counted in the printed 41 games of both clubs, so they are in the results file with a note. Table equals the rows for all 20 clubs. Palmeiras champions; XV de Jau, Nacional and Comercial (SP) relegated. Comercial (RP) = `comercial-futebol-clube-ribeirao-preto`, Comercial (SP) = `comercial-fc-sao-paulo`, kept apart. Botafogo-SP, America-SP, Ferroviaria, Palmeiras, Jabaquara as in R-877. pt Wikipedia prints the table before the play-off (Santos 63-151:53, Palmeiras 63-107:32 in 38 games), which is the RSSSF row set minus the three play-off games; its 7 Jan line reads "Santos 2-2 Palmeiras" where RSSSF prints Palmeiras first (a draw either way; RSSSF kept).
- **1960:** 18 clubs, 306 rows, 11 Jun to 18 Dec 1960. Table equals the rows for all 18. Santos champions; Ponte Preta, America and Corinthians (PP) relegated. pt Wikipedia: same table; America, Juventus and Corinthians (PP) then played a "Rebolo" mini-tournament for the last two relegation places (Juventus 7 points from 4 games stayed up). RSSSF prints none of those matches, so they are not staged (not read, left open).
- **New clubs:** `nacional-atletico-clube-sao-paulo` (pt Wikipedia 1959 link "Nacional Atletico Clube (Sao Paulo)"), `corinthians-presidente-prudente` (pt Wikipedia 1960: "Corinthians de Presidente Prudente"). No other merge on name alone.

## Chile (`chile-pro` files)
Source: RSSSF chile56, chile57, chile58. No dates printed; each row's note carries its round. Points 2-1-0.
- **1956:** 14 clubs, 26 rounds, 182 rows; table equals the rows for all 14. Colo Colo champions. The page marks Santiago Morning "Relegated" and also says no team was relegated as the league was extended to ten clubs in 1957 (as printed). Second Division: Universidad Catolica beat La Serena 3-2 in the final play-off and was promoted (not staged).
- **1957:** 14 clubs, 182 rows. Audax Italiano champions. San Luis (Quillota) is printed with 17 points for 12-6-8 (30 by the rule): the page prints [-13] for an ineligible player; the row note says "deducted"; exception filed. Three-club relegation group (Univ. Catolica 1-0 Ferrobadminton, Ferrobadminton 1-0 O'Higgins, O'Higgins 4-2 Univ. Catolica) is in `results_1957_chile-pro_playoff.csv`; the page says the resulting relegation of Univ. Catolica was revoked and San Luis went down. The Second Division final play-off La Serena 1-0 Santiago Morning is not staged.
- **1958:** 14 clubs, 182 rows; table equals the rows for all 14. Santiago Wanderers champions (34 points; Colo Colo and La Serena 33). Green Cross relegated on the 1956-58 average; Ferrobadminton not relegated (the page's rule: it competed in the first championship, 1933; noted as the page's statement). La Serena = existing `deportes-la-serena`.
- **New club:** `san-luis-quillota`. Other ids existing (Rangers = `rangers-talca`, Ferrobadminton = `club-deportivo-ferrobadminton`).

## Left over (time limit)
Chile 1959, 1960; Peru 1956 to 1960.

## Fold (R-882, 2026-12-06)
- `incoming/R-882/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
