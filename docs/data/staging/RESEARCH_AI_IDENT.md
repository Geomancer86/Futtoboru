# RESEARCH AI-IDENT (FUT-06): sources for the 14 placeholder AI identity rows
Rows are in `core/tactics/modern_identities.json` (rows 5-8, 10, 12-20: Racing, Estudiantes, Leeds, Liverpool-reading, Celtic, San Lorenzo, Independiente x2, River, Boca, Tottenham, Everton, Derby, Benfica). Detail: `ai_identities_AI-IDENT.csv`.
Finding: en/es Wikipedia and the web print almost no formation labels for 1960s club sides; shapes are mostly lineup-derived.
- Estudiantes 1967-70: change FOUR_FOUR_TWO to FOUR_THREE_THREE (two lineups, 1968 Libertadores final and v Man Utd, agree; label inferred). Sourced.
- San Lorenzo 1968: FOUR_THREE_THREE confirmed by two lineups. Sourced.
- Racing 1966-67: keep FOUR_TWO_FOUR but "estimate"; the 1966 match lineup reads 4-4-2; tags confirmed by es.wikipedia ("combativo y dinamico de asociacion").
- Celtic 1967: 4-2-4 stays, low: the final lineup has two midfielders and four forwards, en.wikipedia Stein says "4-4-2". Tag "attack first" sourced (Stein quote).
- Leeds: 4-4-2 not printed; 1972 reads 4-2-3-1, 5-3-2 without the ball; no such shape in the catalogue, so keep FOUR_FOUR_TWO low; add tag "defend a lead" (en.wikipedia Revie).
- Liverpool: tags "pass and move, short passing" sourced twice; `transition: buildUp` stays a placeholder reading.
- Benfica: 4-2-4 low (Guttmann pioneer; switched to 4-3-3 and WM).
- Everton: replace tag "compact" with "cultured, attacking" (en.wikipedia Catterick, low).
- Independiente (both spans), River, Boca, Tottenham, Derby: no printed evidence found; they stay placeholder/estimate. Derby tag "direct and possession mixed" is unsupported (Clough "didn't like tactics"); Tottenham 4-4-2 is doubtful (1961 half-back side).
## For a code lane
1. Apply Estudiantes -> FOUR_THREE_THREE and set tag L to M (lineup-derived) on Estudiantes and San Lorenzo shape rows; reword refs to name the lineups.
2. Everton tag swap; Leeds tag add. Leave other rows `placeholder`.
3. Next research: El Gráfico "Historia del futbol argentino por Juvenal" chapters XIII-XV (1961-75), Wilson "Inverting the Pyramid", Guardian retrospectives (pages not reached here).
Limits: web fetch returned summaries only, El Gráfico pages were largely 403; no game data changed.
