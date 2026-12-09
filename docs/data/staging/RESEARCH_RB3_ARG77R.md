# RB3-ARG77R: Metropolitano and Nacional 1977-1980 (Argentina, first level) + the Regional qualifiers

## Sources
- https://www.rsssf.org/tablesa/arg77.html (Pablo Ciullini, updated 28 May 2006), arg78.html (Ciullini, 7 Mar 2024), arg79.html
  (O. J. Gorgazzi, 21 Jan 2006), arg80.html (Gorgazzi, 31 Dec 2005). Only the first-level part is staged; arg77 goes on with Primera B, C, D.
- https://www.rsssf.org/tablesa/argint77.html .. argint80.html (Torneo Regional, Pablo Ciullini; updated 21 Jul 2011 for 1977-79, 25 Aug 2011 for 1980).
All eight pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). The raw HTML was decoded (windows-1252), tags stripped and
parsed with scripts, not summaries (scratch parsers in `.scratch/`, untracked). Every score, date and venue is what the page prints.
Confidence: high for the numbers (every printed table re-summed, see below), medium as a whole: one source per year; es Wikipedia / El Grafico not read.
Method, naming and CSV shapes are those of the sister batch RB3-ARG73R (and ARG69R).

## Files (shapes of RB3-ARG73R)
Results: `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note` (venue = printed `[at X]`/`at X`; attendance empty, none printed).
Tables: `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source` (note = RSSSF status word + label; printed values never overwritten).
`qualifiers_<year>_argentina-nacional.csv` = `season,club_id,printed_name,route,source` (route = `regional-league-performance` | `regional-tournament`).
Totals: 64 files = 2,948 result rows (incl. Regional), 308 table rows, 46 qualifier rows.

| Year | Files (rows) |
|---|---|
| 1977 | metropolitano results 506 (23 clubs x 44, all 23 tables re-sum) / table 23; metropolitano_playoff 1 (Platense v Lanus, penalties 8-7); nacional results 230 (groups A-D 56 each, semifinals 4, final 2) / tables A-D 8 each; regional results 88; qualifiers 11 |
| 1978 | metropolitano results 420 / table 21; nacional results 238 (A-D 56 each, quarterfinals 8, semifinals 4, final 2) / tables A-D 8 each; regional results 84; qualifiers 12 |
| 1979 | metropolitano results 198 (Group A 90, Group B 90, semifinals 4, final 2, relegation tournament 12; split in two Groups of 10) / tables A 10, B 10, playoff 2, semifinals 4, final 2, relegation-tournament 4; metropolitano_playoff 1 (Velez 4-0 Argentinos, 22 Jul); nacional results 210 (groups 42 each, intergroup 28, quarterfinals 8, semifinals 4, final 2) / tables A-D 7 each, quarterfinals 8, semifinals 4, final 2; prelibertadores 2 (Union v Velez, two legs); regional results 88; qualifiers 12 |
| 1980 | metropolitano results 342 / table 19 (computed); nacional results 210 (groups 42 each, intergroup 28, quarterfinals 8, semifinals 4, final 2) / tables A-D 7 each (computed); regional results 330 / 17 printed tables (first-stage groups, 1-Final, 7-Final, additional-place playoff); qualifiers 11 |

Stage names: `metro`, `group-a..d`, `intergroup`, `quarterfinal`, `semifinal`, `final`, `relegation-playoff` (1977), `relegation-tournament` (1979),
`playoff` (1979), `pre-libertadores`. Regional: `stage` = `regional-<first|second|third|fourth|fifth>-stage` (1980 also
`regional-first-stage-losers`); `round` = `group-<x>-leg1/leg2` (1977-79) or `group-<x>-roundN` (1980) or `leg1/leg2`. Metropolitano 1980 and Nacional 1980
rounds are printed `R.N` (rueda.round) and kept as `1.1`..`2.19`, `5.2` (final). Tie tags printed after a Regional final-stage line (1977 "F-E") stay in `note`.
`[6]2-2[5]` shoot-outs: score at 90/120 plus note `penalties 6-5`; arg79's `[aet, pen 4-3]` is kept as printed.

## Verification
Every printed table was re-summed from its result rows (2 points a win; Nacional group tables count the intergroup matches). Metropolitano 1977 (23),
1978 (21), 1979 A/B/playoff/semifinals/final/relegation (6 tables), Nacional 1977 A-D, 1978 A-D, 1979 A-D/quarterfinals/semifinals/final: all equal the printed
table except ONE row: Huracan, Metropolitano 1978, printed 36 points, W11 D13 L16 re-sums to 35 (kept as printed, row note says so).
Where a page prints a table twice (top summary and again after the matches) the values are identical (1977-78); in 1979 the top summary is the pre-playoff ordering, the later block is staged.
- Awards stored as the awarded score with the printed words in `note` (played score named): 1978 Nacional Platense v Huracan (played 1-1, awarded 0-1), San Martin (Tuc) v Quilmes
  (0-0, awarded 0-1), San Martin (Mza) v San Martin (Tuc) (0-0, awarded 1-0); 1980 Nacional Group B San Lorenzo (MdP) v Boca (played 1-2, "awarded 1-0 on 19 Feb 1981 by doping"). The re-sums then equal the printed tables.
- Suspended/abandoned matches: a match stopped and replayed later in the same round is stored once (the replay): 1977 Metro round 1 (5 matches, rain) and Boca-Estudiantes LP round 26,
  Independiente-All Boys round 3; 1978 Platense-Chacarita and Newell's-Ledesma (continued next day). 1979 Nacional intergroup Independiente v Racing (abandoned 0-1 in 40' on 21 Oct, remaining 50 minutes
  played 22 Nov, final 2-3): stored once with both dates in `note`. 1980: matches "suspended and continued next day" keep the printed final score; the note says so.
- 1977 and 1978 Regional pages print no tables. 1979 prints none. 1980 prints tables for its league-format groups; 17 are staged and re-summed. **Printed 1980 tables that disagree with their own results (kept as printed, row notes say so):**
  group 1-C (Ramon Santamarina printed W7 but a printed 0-1 loss to Huracan Tres Arroyos, round 5), 2-A (Independiente Esquel and Talleres de Canadon Seco each 1 goal off), 3 (Atletico Macachin: printed W2 D3 L5 GF5 GA11 7 pts, results W1 D3 L6 4-13), 4 (Andino GA printed 20, results 10; the printed table is unbalanced GF 61 / GA 71),
  6-A (one match missing, see Gaps), 7-B (Libertad and Juventud Unida Gualeguaychu have their W/D/L swapped in the table, same points), 7-C (Sportsman D/L swapped, 9 pts printed v 8), 8 (one match missing, see Gaps).
- Computed tables: Metropolitano and Nacional 1980 print NO table (arg80 only has the results and "Champion: ..."). The five 1980 tables are computed from the printed results, ordered by points, goal difference, goals for; the note says "computed"; tie-breaks and qualification marks are not printed.
- Page wording 1977 Metropolitano: the table at the top labels Platense and Lanus "Relegated Playoff", the one after the matches "Relegation Playoff"; staged the lower form.

## Results in one line
- 1977: Metropolitano River Plate (63 pts, 23 clubs; title won in round 46 v Ferro, line-ups, Ref. Ducatelli printed); Platense and Lanus level on 38 for the relegation playoff (16 Nov, at San Lorenzo; 0-0, Platense won on penalties 8-7, "Lanus relegated to Second Division"); Temperley and Ferro Carril Oeste relegated.
  Nacional Independiente (Group winners Newell's, Estudiantes LP, Independiente and Talleres de Cordoba (Group C); semifinals Talleres-Newell's 1-1/1-0 and Independiente-Estudiantes LP 1-1/3-1; final Independiente-Talleres 1-1 and 2-2, Independiente champion "on goals away rule", 25 Jan 1978, line-ups and Ref. Barreiro printed).
- 1978: Metropolitano Quilmes (54 pts, one point ahead of Boca; the title won in round 42 v Rosario Central, line-ups printed); Banfield and Estudiantes (Bs.As.) relegated.
  Nacional Independiente (quarterfinal winners Independiente, Talleres (Cba), River Plate, Union (Santa Fe); semifinals Independiente-Talleres 2-1/2-1 and River-Union 1-0/1-1; final v River Plate 0-0 and 2-0, 10 Jan 1979; Talleres de Cordoba won Group A).
- 1979: Metropolitano River Plate (group A winner, semifinal v Independiente 4-3/2-1; final v Velez Sarsfield 2-0 and 5-1); relegation tournament: Platense stays, Gimnasia y Esgrima (LP), Chacarita and Atlanta relegated (the first official match at Ciudad de Vicente Lopez is noted on the page). Nacional River Plate (final v Union Santa Fe 1-1, 0-0; River "Champion" on the page, tie-break not printed). Pre-Libertadores Velez v Union 0-0 and 3-0 (27 and 30 Dec).
- 1980: Metropolitano River Plate ("Champion", no table printed; title won in round 2.15 v Tigre 3-1, line-ups and 8,000 tickets printed). Nacional Rosario Central (final v Racing (Cordoba) 5-1 and 0-2, 17 and 21 Dec, aggregate 5-3 on the page). No relegation or promotion text on arg80.

## Qualifiers to the Nacional (per page, "QUALIFIED TO NACIONAL <year>")
1977 (7 by regional-league performance: Belgrano (Cba), Central Norte, Circulo Deportivo (MdP), Gimnasia y Esgrima (Jujuy), Independiente Rivadavia, San Martin (Tuc), Talleres (Cba); 4 by Regional tournament: Los Andes (San Juan), Cipolletti, Atletico Ledesma, Sarmiento (Resistencia)).
1978 (8 + 4), 1979 (8 + 4), 1980 (7 + 4); all four lists are staged in the qualifiers files with the printed names.

## Notes and special cases
- Club ids: develop/core ids for Metropolitano/Nacional clubs as ARG73R (`club-atletico-huracan`, `quilmes-cricket-club`, `all-boys`, `san-lorenzo-mar-del-plata-1965`, `racing-cordoba-1965` for "Racing (Cba)", `kimberley-mar-del-plata`, `estudiantes-buenos-aires` for "Estudiantes (Bs.As.)", `club-de-gimnasia-y-tiro` for Gimnasia y Tiro (Salta), ...). RB3-ARG67F resolutions reused (`cipolletti`, `atletico-parana`, `huracan-comodoro-rivadavia`, `deportivo-mandiyu`, `guarani-antonio-franco-posadas`, `talleres-canadon-seco-santa-cruz`, `sportivo-patria-formosa`, `racing-trelew`...). 
  **Unresolved (`-ar-unresolved`, no staged club): 120 distinct ids, 1,087 id uses** (Regional guests mainly; of the Metropolitano/Nacional clubs only Atletico Ledesma, Circulo Deportivo (Mar del Plata), Los Andes (San Juan), Sarmiento (Resistencia), Altos Hornos Zapla, Alvarado (Mar del Plata), Deportivo Roca, Atletico Concepcion (Tucuman), Alianza Juventud Unida Pringles (San Luis)). Slug = printed full name + town, as in ARG73R.
- Identity decisions (assumptions, a pair fix is a PM job): abbreviations folded to one printed full form per club; "Atletico Ledesma" (Jujuy / GSM / LGSM / Libertador Gral. San Martin) = one club (same id as ARG73R); "Gaiman (Trelew)" = Gaiman F.C. (Trelew); "Sp. Roque Saenz Pena" (1979) = Sportivo Roque Saenz Pena (Chaco);
  "Matienzo (Goya)" (1980) = Benjamin Matienzo (Goya); "Bartolome Mitre (Baldiserra-Cba)" = "(C. de Bustos)" = "(Corral de Bustos)" (same group and tie, folded to Corral de Bustos); "Alianza Juventud Pringles" (1979 Nacional) = "Alianza Juv. Unida-Pringles (San Luis)" (1980; one id, the 1979 venue "Estudiantes (LUQ)" fits San Luis);
  "Atl. Parana (Parana)" = staged `atletico-parana`; Atletico Parana (San Nicolas) is another club; Benjamin Matienzo (Goya) and Benjamin Matienzo (Cruz del Eje) are two clubs; "Racing (Cba)"/"Racing (Cordoba)" is not Racing Club (Avellaneda); Union Pampa Alegria (R.S. Pena) kept as its own id (not `union-roque-saenz-pena` and not `defensores-unidos-de-pampa-alegria`, ARG73R ids: same town, unverified).
  Typos read through: "Argentinos Junors", "Insituto", "Semfinalist", "championshipo", "Concepion del Uruguay".
- 1977 Nacional has no intergroup matches (8-club groups, 14 matches); 1978 as well; 1979 and 1980 have 7-club groups plus 28 intergroup matches (group tables count 14 games).
- 1979 Metropolitano group A and B each have a second block table after the matches; the group A playoff (Velez v Argentinos, 22 Jul, for second place) is not part of the 18-match table.
- arg77 prints scorers for most matches and arg78-80 only for finals; none staged (no column). Line-ups printed for the title deciders are not staged.
- Regional date notes: the 1980 pages print dates as `[Jan 20, 1980]`/`[Jan 27]` and the final stage lines of 1977-79 carry tags like `F-E`, kept in `note`.

## Gaps
- Scorers, line-ups, referees and tickets of the deciders (1977 River-Ferro, Independiente-Talleres; 1978 Quilmes-Rosario Central, Independiente-River; 1979 River-Velez and River-Union; 1980 River-Tigre, Rosario Central-Racing (Cba)) and the top-scorer lists are not in the files.
- Venue empty where RSSSF prints no `[at]`; no attendances.
- arg80 has no tables (computed) and no relegation text.
- 1980 Regional gaps in the printed pages: group 8 prints 29 of 30 league matches (one Mandiyu v Guarani (Paso de los Libres) meeting is missing: the table's Mandiyu GF/GA and G are 5/3 and 1 game above the results); group 6-A prints 11 of 12 (Deportes Serrano v Central Argentino (Canals) missing: G printed 6, results 5). Not filled by inference.
- Regional leagues (Cordoba, Tucuman, Mendoza, Mar del Plata ligas) behind the "regional league performance" qualifiers are not on these pages.
- Second source (es Wikipedia, El Grafico) not read.

## Next ideas
1. Resolve the 120 `-ar-unresolved` Regional clubs (es Wikipedia / federation pages) and stage them with grounds and places; start with the Nacional guests of 1977-80 (Atletico Ledesma, Circulo Deportivo MdP, Los Andes San Juan, Sarmiento Resistencia, Altos Hornos Zapla, Alvarado MdP, Deportivo Roca, Atletico Concepcion, Alianza Juventud Unida Pringles).
2. Scorers, line-ups and referees of the finals and last-round deciders 1977-80 (arg77-arg80) plus the top-scorer lists; check the 1980 tables and the two missing Regional matches against es Wikipedia / El Grafico.
3. Primera B 1977-80 (second-level pages next to these) and the Metropolitano/Nacional 1981-85 batch (arg81..arg85, argint81..).

## Fold (RB3-ARG77R, 2026-12-09)
- `incoming/RB3-ARG77R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
