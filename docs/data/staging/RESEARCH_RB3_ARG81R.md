# RB3-ARG81R: Metropolitano and Nacional 1981-1984 (Argentina, first level) + the Regional qualifiers

## Sources
- https://www.rsssf.org/tablesa/arg81.html (O. J. Gorgazzi, updated 15 Oct 2005), arg82.html (Pablo Ciullini, 29 May 2024), arg83.html (Gorgazzi, 15 Aug 2024),
  arg84.html (Ciullini, 11 Aug 2025). Only the first-level part is staged (each page goes on with other items: arg81 has no Primera B text).
- https://www.rsssf.org/tablesa/argint81.html .. argint84.html (Torneo Regional, Pablo Ciullini; updated 16 Mar 2026, 21 Jul 2011, 21 Jul 2011, 11 Jul 2013).
All eight pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). The raw HTML was decoded (windows-1252), tags stripped and parsed with
scripts, not summaries (scratch parsers in `.scratch/`, untracked). Every score, date and venue is what the page prints. Page-footer contact details (emails) are not staged.
Confidence: high for the numbers (printed tables re-summed, see below), medium as a whole: one source per year; es Wikipedia / El Grafico not read.
Method, naming and CSV shapes are those of the sister batch RB3-ARG77R.

## Files (shapes of RB3-ARG77R)
Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`;
`qualifiers_<year>_argentina-nacional.csv` = `season,club_id,printed_name,route,source`. New shape: `relegation_table_1984_argentina-metropolitano.csv` =
`season,pos,club_id,pts_1982,pts_1983,pts_1984,pts_total,seasons_played,average,status,source` (the printed promedios table, comma decimals written with a point).
102 files, 3,315 result rows, 463 table rows, 53 qualifier rows, 19 promedios rows.

| Year | Results rows | Tables |
|---|---|---|
| 1981 | metropolitano 306 (18 clubs x 34; table computed, 18); nacional 210 (groups A-D 42 each, intergroup 28, quarterfinals 8, semifinals 4, final 2; 4 computed group tables of 7); regional 382; qualifiers 11 | 22 files, 131 rows (15 printed Regional first-stage tables + 2 second-stage) |
| 1982 | metropolitano 342 (19 clubs x 36; printed table 19) + playoff 1 (Union SF 1-0 Quilmes, 20 Feb 1983, relegation playoff); nacional 270 (groups A-D 56 each, intergroup rounds 5 and 13: 32, quarterfinals 8, semifinals 4, final 2; 4 printed tables of 8); regional 142 (knockout pairs only: the page prints no tables); qualifiers 14 | 5 files, 51 rows |
| 1983 | metropolitano 342 (table computed, 19); nacional 198 (first stage groups A-H 12 each, second stage groups 6 each + intergroup 24, round of 16 16, quarterfinals 8, semifinals 4, final 2; 16 computed group tables); regional 324; qualifiers 15 | 32 files, 151 rows |
| 1984 | metropolitano 342 (printed table 19 + printed relegation averages 19); nacional 126 (groups A-H 12 each, round of 16 16, quarterfinals 8, semifinals 4, final 2; 8 printed tables of 4); regional 330; qualifiers 13 | 25 files, 130 rows |

Stage names: `metro`, `group-a..h` (1983: `first-stage-group-x`, `second-stage-group-x`, `second-stage-intergroup`), `intergroup`, `round-of-16`, `quarterfinal`, `semifinal`, `final`,
`relegation-playoff`. Rounds are kept as printed (`1.1`..`2.19` Metropolitano 1981/83, `1.1.1`..`1.2.7` Nacional 1981, `1`..`16` Nacional 1982 groups, `leg1`/`leg2` knockouts).
Regional: `stage` = `regional-<first-stage|second-stage|third-stage|final-stage|quarterfinals|semifinals|final|final-a-vs-b|finals-winners|finals-losers|group-losers|playoff>`,
`round` = `<group>-round<N>` or `<group>-leg1/leg2` (e.g. `1-a-round3`, `2-b-leg2`). Penalty shoot-outs: score at 90/120 plus note `penalties h-a` (`[6]1-0[7]` = 6-7 as printed; `PK 6-5` kept, with `aet`).
Dates: arg81/arg83 print `[22 Feb]` (no year), arg82/arg84 print `[Feb 12, Fri]`; the year is inferred from the season and checked against every printed weekday (0 mismatches).

## Verification
- Every printed table was re-summed from its result rows (2 points a win; Nacional group tables count the intergroup matches, as printed G=16 in 1982 shows).
  Nacional 1982 A-D (4 tables) and the Metropolitano 1982 table (19 rows): all equal the printed rows. Nacional 1984 A-H: all equal except **Chacarita Juniors (group F)**: printed 2 points, results give 8; the page note says
  "6 points deducted" (kept as printed, note says so). **Metropolitano 1984 (two printed blocks, identical): Rosario Central printed GF 27, results give 28; Chacarita printed GA 36, results give 37** (kept as printed, row notes say so; the suspended Atlanta 0-3 Rosario Central, "not continued", is stored with the printed score).
- Computed tables (no table printed): Metropolitano 1981 and 1983, Nacional 1981 groups A-D, Nacional 1983 first and second stage groups A-H; order points, goal difference, goals for; tie-breaks not printed; the note says "computed".
  Cross-checks: computed Metropolitano 1981 champion Boca (50), 1983 Independiente (48), both as the page says; the top two of every computed Nacional 1981 group are the eight quarterfinalists and the top two of every second-stage 1983 group are the sixteen round-of-16 clubs.
- **Racing (Cordoba), Nacional 1981 Group C**: the page says "[19 Nov]: Racing (C) was suspended 50 days, then it had 2 points deducted by match played" and prints "(Racing: 2 points deducted)" under two matches (v Platense 22 Nov, v Belgrano 29 Nov, both won). The computed table applies 2 points per marked match (4 in all, the note gives the points before deduction: 19). With the deduction Velez (17) is second in the group, as the quarterfinal line-up requires; without it Racing (19) would be. Interpretation, flagged.
- Awards: Metropolitano 1981 Talleres v Argentinos "2-2, awd 0-2" (6 Aug, doping) and Nacional 1981 Group D Instituto v San Lorenzo (Almagro) "0-0, awd 0-1" (suspended at 89') are stored as the awarded score with the played score in the note. Regional 1983: Las Heras v Racing (Trelew) played 1-3, "later awarded to Las Heras 3-0", and Sportivo Bragado v Deportivo La Plata suspended 0-0, "later awarded 0-1": stored as awarded. Regional "won points" cases with no printed score (Sportivo Barracas v Douglas Haig 1983, All Boys v Independiente (Neuquen) 1984) keep the printed score and the printed words in the note.
- `lp-wp` / `wp-lp` (Regional 1984 group 2-B, three Independiente (Neuquen) matches): no score printed; goals empty, the printed token in the note (read as "lost points / won points", home side first; not confirmed by the page).
- Suspended/abandoned: a match stopped and continued later is stored once with the replay date and the earlier fragment in the note (Metropolitano 1982 Argentinos v Nueva Chicago and Estudiantes v Velez, Metropolitano 1984 Chacarita v Boca, Nacional 1984 Atletico Tucuman v Belgrano, Regional 1981 Sportivo Espanol v Racing (Reconquista)); "not continued" and "Abandoned, the score stood" keep the printed score with the words in the note. Metropolitano 1981 Estudiantes LP v Racing Club (`[15 & 22 Apr]`) is dated 22 Apr; Metropolitano 1983 Ferro v Racing Club (`[ 1 Dec & ?]`) is dated 1 Dec, the printed date in the note. Two Regional 1984 final-stage legs (Ferro Carril Oeste (General Pico) v Germinal) are printed `[unknown]`: date empty.
- **Regional printed tables that disagree with their own results (kept as printed, row notes give the re-sum):** 1981: 1-A (Rivadavia Necochea GF/GA), 3 (Huracan San Rafael GA), 4 (Alianza Futbolistica, Defensores de La Plata), 7-C (Pucara 6 pts v 4 printed);
  1983: 1-A, 1-B, 2-A, 3-A, 4-A (16 rows: 2 to 5 per group; several are one result printed with home/away or the digits swapped, e.g. 1984 1-B General San Martin (La Plata) 2-0 Belgrano (Zarate) against a table that gives Belgrano the win); 1984: 1-A to 1-D, 2-A, 2-B, 3-A, 4-A, 5-B (26 rows). Nothing was corrected by inference. 1982 prints no Regional tables (pairs of legs only).

## Results in one line
- 1981: Metropolitano Boca Juniors (champion in round 2.17 v Racing Club 1-1, line-ups and Ref. Gnecco printed; Maradona p.k. 41'); Nacional River Plate (final v Ferro Carril Oeste 1-0 and 1-0, 16 and 20 Dec; Kempes 58'). No relegation text.
- 1982: Nacional Ferro Carril Oeste (final v Quilmes 0-0 and 2-0; goals Juarez 24', Rocchia 53'); Metropolitano Estudiantes (La Plata) (54 pts, final round v Talleres (Cba.); Ref. Romero). Relegated: Sarmiento (Junin) (19th, 24 pts) and Quilmes (lost the playoff v Union (Santa Fe), both on 27 pts). Promoted: Racing (Cba.). Libertadores 1983: Estudiantes (LP) (Metropolitano) and Ferro (Nacional).
- 1983: Nacional Estudiantes (La Plata) (final v Independiente 2-0 and 1-2, 4 and 10 Jun, aggregate 3-2; Temperley a semifinalist); Metropolitano Independiente (48 pts, title in round 2.19 v Racing Club 2-0; Ref. Esposito). Racing de Cordoba (Torneo Provincial 1981/82) and Estudiantes de Rio Cuarto (Torneo Provincial "Unidad Deportiva" 1982/83) qualified to the Nacional.
- 1984: Nacional Ferro Carril Oeste (final v River Plate 3-0 and 1-0; the second leg "suspended in 70, not continued"); Metropolitano Argentinos Juniors (51 pts, title in round 38 v Temperley, Olguin pen 35'). Relegated by the 2 worst averages 1982-84: Rosario Central (30.67) and Atlanta (24.00), both also last in the 1984 table. Libertadores 1985: Argentinos Juniors.

## Qualifiers to the Nacional (per page, "QUALIFIED TO NACIONAL <year>")
1981: 7 by regional-league performance + 4 by Regional tournament (Atletico Tucuman, Guarani A. Franco (Misiones/Posadas), Huracan (San Rafael), Loma Negra); 1982: 6 + 7; 1983: 7 + 6; 1984: 7 + 6. Plus the Torneo Provincial (Cordoba) winners printed as "NB" on arg82 (Union San Vicente) and arg83 (Racing de Cordoba, Estudiantes de Rio Cuarto), staged with route `torneo-provincial-cordoba (...)`.
All four lists are in the qualifiers files with the printed names. Regional tournament finals (stage `regional-finals-winners`/`regional-finals-losers`, 1981) are in the results files.

## Notes and special cases
- Club ids: develop/core ids as RB3-ARG77R (`club-atletico-huracan`, `quilmes-cricket-club`, `racing-cordoba-1965` for "Racing (C)/(Cba.)/(Cordoba)", `san-lorenzo-mar-del-plata-1965`, `kimberley-mar-del-plata`, `club-de-gimnasia-y-tiro`, `nueva-chicago`, `club-atletico-sarmiento-junin`, `estudiantes-de-rio-cuarto`...).
  **Unresolved (`-ar-unresolved`, no staged club): 183 distinct ids, 2,379 id uses**; 46 are the ARG77R ids reused unchanged, 137 are new (Regional guests, plus Loma Negra, Renato Cesarini, Huracan (San Rafael), Mariano Moreno (Junin), Union San Vicente (Cordoba), Union (General Pinedo), Ferro Carril Oeste (General Pico), Atletico Santa Rosa (La Pampa) among the Nacional guests).
  Slug = printed full name + town, as in ARG77R. Reused: `atletico-concepcion-tucuman-ar-unresolved` for every "Atletico Concepcion (Tucuman)" (ARG77R has a second id `concepcion-tucuman-ar-unresolved` for the same club in its 1979 Nacional files: a pair fix for the PM).
- Identity decisions (assumptions): abbreviations folded to one printed full form per club by letter-subsequence matching, then eyeballed; "Estudiantes (Rio IV)" = Estudiantes (Rio Cuarto) = `estudiantes-de-rio-cuarto`; "Deportivo Roca (General Roca)" = Deportivo Roca (Rio Negro); "Atletico Ledesma (LGSM/Jujuy)" = one club; "A.M.C.A. y Biblioteca Mitre (Gral. Baldissera, C. de Bustos)" = `bartolome-mitre-corral-de-bustos-ar-unresolved` (the ARG77R id; same town, probable); "Parana (Zarate)" folded to Atletico Parana (Zarate); "Parana FC (San Pedro)" = Parana (San Pedro); "Atletico Santa Rosa" (Nacional 1983) kept apart from "Atletico Macachin (Santa Rosa)"; "Deportivo La Plata" (1983, no town printed) kept apart from "Deportivo Veronica (La Plata)"; "Racing Club (Trelew)" = Racing (Trelew); "Guarani A. Franco (Misiones)" = Posadas.
  Typos read through: "Baldiserra", "Tesorieri" (kept in the id as printed), "Sgo del Estero", "Gimnasia y Esgrima (Mza.)".
- 1981 and 1983 Nacional: the intergroup matches are one per pairing per round and belong to the stage `intergroup` / `second-stage-intergroup`; the group membership for the computed tables comes from the within-group matches.
- arg81-84 print scorers only for finals (goals of the deciders in 1981-84 are in the page text, not staged), line-ups, referees and tickets for the title deciders (not staged: no column).

## Gaps
- Scorers, line-ups, referees and tickets of the deciders (Metropolitano 1981 Boca-Racing; Nacional 1981 Ferro-River; 1982 Ferro-Quilmes and Estudiantes-Talleres; 1983 Estudiantes-Independiente and Independiente-Racing; 1984 Ferro-River and Argentinos-Temperley) and top-scorer lists are not in the files.
- Venue empty where RSSSF prints no `[at]`; no attendances.
- Metropolitano 1981 and 1983 print no table (computed); arg81 and arg83 have no relegation text; 1983 prints no relegation (none printed).
- Regional 1982: pages print only legs, no group tables; the Regional leagues (Cordoba, Tucuman, Mendoza, Mar del Plata ligas, Torneo Provincial) behind the "regional league performance" qualifiers are not on these pages.
- Printed-table versus result discrepancies (list above) are page inconsistencies; no second source to settle them.
- Second source (es Wikipedia, El Grafico) not read.

## Next ideas
1. Resolve the 183 `-ar-unresolved` clubs (es Wikipedia / federation pages) and stage them with grounds and places; start with the Nacional guests 1981-84 (Loma Negra, Renato Cesarini, Huracan San Rafael, Mariano Moreno Junin, Union San Vicente, Union General Pinedo, Ferro General Pico, Atletico Santa Rosa, Atletico Concepcion, Estudiantes Santiago del Estero, Andino) and fix the `concepcion-tucuman` pair with ARG77R.
2. Scorers, line-ups and referees of the finals and decisive rounds 1981-84 from arg81-arg84, the top-scorer lists, and the Regional discrepancy rows against es Wikipedia / El Grafico; the Torneo Provincial (Cordoba) 1981-83 pages for the Racing and Estudiantes (Rio Cuarto) qualifications.
3. Metropolitano/Nacional 1985-86 (arg85, arg86, argint85..) and Primera B 1981-84 from the second-level pages next to these.

## Fold (RB3-ARG81R, 2026-12-09)
- `incoming/RB3-ARG81R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
