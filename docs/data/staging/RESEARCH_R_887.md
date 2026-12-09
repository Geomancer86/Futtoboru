# R-887: Rio de Janeiro 1961-1965, Sao Paulo 1961-1962 (continues R-877, R-882)

Every page was read through the fetch tool's summary (a small model), so a score may be misread. Every table was checked against the rows by script; each difference is an exception, not a correction. Competitions `campeonato-carioca-lfrj` (`_rio-lfrj` files) and `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`). Sources: RSSSF Brasil rj1961..rj1965 and sp1961, sp1962 (rows, tables); pt Wikipedia season pages (tables, participants, champion). Organiser: no page names one for Rio (links go to the FFERJ); pt Wikipedia names the Federacao Paulista de Futebol for Sao Paulo 1961 and 1962.

## Rio (all ids existing, Campo Grande = `campo-grande-atletico-clube`)
- **1961:** 12 clubs, 122 rows, 30 Jul to 28 Dec. RSSSF prints only games and points; W/D/L/GF/GA in the table file come from pt Wikipedia and equal the rows for all 12 (games and points also equal RSSSF). Botafogo champions; Portuguesa, Canto do Rio, Bonsucesso and Madureira played the first round only (11 games). RSSSF also prints a "title match" line (17 Dec, Botafogo 1-2 America, with scorers); it is the same game as the 17 Dec row America 2-1 Botafogo of the third round, so it is not staged twice.
- **1962:** 13 clubs, 156 rows, 30 Jun to 16 Dec. Table equals rows for all 13; pt Wikipedia identical. Botafogo champions (15 Dec, Flamengo 0-3 Botafogo). 16 Sep Bonsucesso v Olaria suspended, finished 18 Sep (noted on the row, one row).
- **1963:** 13 clubs, 158 rows (two annulled, no goals: Bonsucesso v Fluminense 20 Jul printed 0-3, replayed 7 Aug 0-1; Madureira v Vasco 18 Aug printed 1-1, replayed 25 Sep 1-2). Table equals rows for all 13. Flamengo champions on the 15 Dec 0-0 v Fluminense (RSSSF prints the match once in the round list as Fluminense-Flamengo and again with the report as Flamengo-Fluminense; one row staged, orientation of the round list). pt Wikipedia: same table apart from typos (Portuguesa W 14, Sao Cristovao GD -14); it does not mention the annulments.
- **1964:** 13 clubs, 156 rows. Table equals rows for all 13. Fluminense and Bangu 35 points each; the two tie-break matches (16 Dec 1-0, 20 Dec 3-1 to Fluminense, not counted in the table) are in `results_1964_rio-lfrj_playoff.csv`. Four clubs relegated (RSSSF 1965 page: Campo Grande, Sao Cristovao, Olaria, Madureira to the Divisao de Acesso; Canto do Rio left the Federation). Two rows noted "interrupted and concluded" on 14 Oct and 5 Nov. pt Wikipedia prints Bonsucesso GA 38 where RSSSF and the rows give 28.
- **1965:** 8 clubs, 56 rows, 11 Sep to 19 Dec. Table equals rows for all 8; pt Wikipedia identical. Flamengo champions.

## Sao Paulo
- **1961:** 16 clubs, 240 rows, 2 Jul to 17 Dec. Table equals rows for all 16; pt Wikipedia identical. Santos champions; Portuguesa Santista relegated. New club: Esportiva = `associacao-esportiva-guaratingueta` (pt Wikipedia link; not merged with `guaratingueta-futebol`). Palmeiras, Comercial (RP), Botafogo-SP, Ferroviaria, Jabaquara as in R-877/R-882.
- **1962:** 16 clubs, 240 rows, 8 Jul to 16 Dec. **Table does not equal the rows for 11 clubs** (RSSSF table as printed; the printed Santos line 24-5-1, 54 points is itself inconsistent); pt Wikipedia prints a different table that matches the rows for Santos and Sao Paulo but still differs for 10 clubs. Exception filed, no table chosen. Santos champions; Taubate relegated. New club: Prudentina = `associacao-prudentina-de-esportes-atleticos` (pt Wikipedia link; not merged with `corinthians-presidente-prudente`). RSSSF heads the goal columns "GA GF" but the values are GF then GA; staged as GF, GA.

## Left over (time limit)
Sao Paulo 1963, 1964, 1965 (RSSSF sp1963..sp1965 not read).
Season packs 1963-1965 carry the Rio edition only; the Sao Paulo editions are to be added when its files land.

## Fold (R-887, 2026-12-06)
- `incoming/R-887/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
