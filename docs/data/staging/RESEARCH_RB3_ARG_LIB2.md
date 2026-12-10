# RB3-ARG-LIB2: Libertadores play-offs, 1968/1969 berths, second reads

Lane b3/R-RB3-ARG-LIB2. Files: `playoffs_arg_libertadores_berth.csv` (4 rows, 3 play-offs), `entrants_corrections_1968_1969_1976.csv` (8 rows), `libertadores_second_read_1967-80.csv` (252 rows, key `lib_key` = `year|round|date|home_id|away_id` of the RB3-ARG-LIB results row).

## Sources and method
es/en Wikipedia only (Copa Libertadores 1967-80 edition pages; Campeonato Nacional 1967, 1968, 1972, 1975, 1976, 1979 articles). Plain fetches, no 403s, no Wikidata. RSSSF not re-fetched. Caveat: the fetch tool summarises each page through a small model, so every number is a read of that summary, transcribed by hand into `.scratch` and compared by script; a summary can drop or swap a row (see the unresolved items). The es edition pages and RSSSF may share ancestry, so "agrees" is two reads, not independence.

## 1. Runners-up play-offs for a Libertadores place (as printed)
- 1976 edition: Huracan v Estudiantes, 25 Jan 1976, Estadio El Cilindro (Avellaneda), Estudiantes 3-2 (River had won both 1975 tournaments; neutral-ground match). Not a Metropolitano runner-up route as LIB wrote.
- 1977 edition: Huracan 1-4 River, 29 Dec 1976, La Bombonera (Boca won both 1976 tournaments). Luque x3, Mas; Houseman pen.
- 1980 edition: Union (Santa Fe, Nacional 1979 runner-up) 0-0 Velez, 27 Dec 1979; Velez 3-0 Union, 30 Dec 1979 (River won both 1979 tournaments). Velez qualified.
- 1979 edition: no play-off (es Nacional 1978 only says Independiente qualified as champion and Quilmes as Metropolitano winner). 1973: no play-off (San Lorenzo champion + River runner-up of Nacional 1972). Other years (1971-72, 1974, 1978) not checked beyond LIB routes.
- AFA rule text is not printed on any page: only "Argentina contaba con dos cupos" and "Al haberse consagrado X en ambos torneos, se dirimio el segundo cupo mediante un partido en cancha neutral" (1976, 1977; 1980 is a two-leg series on the clubs' grounds).

## 2. 1969: no league entrants
es Nacional 1968: "El campeon y el subcampeon clasificaron a la Copa Libertadores 1969, pero luego declinaron su participacion" (champion Velez Sarsfield, runner-up River Plate). es Copa Libertadores 1969: the only edition without Argentine and Brazilian league representatives; Estudiantes played as holder. No page prints an AFA decision, a withdrawal, a date or a reason. Answer: the two qualified clubs declined; why is not stated. (Not found: a source for the reason; a next source would be El Grafico 1969 or the AFA minutes, offline.)

## 3. 1968 berth wording
Settled: the 1967 Campeonato Nacional (es Nacional 1967: champion Independiente, "junto con el subcampeon, el Club Estudiantes de La Plata"). en Wikipedia calls it "1967 Primera Division champion/runner-up" (its name for the same title); core's Nacional wording is right. 1967's Metropolitano is not what gave the berths.

## 4. Second reads of the 249 one-read ties
Compared against es Wikipedia edition pages 1967, 1968 (groups, second phase, semi), 1970-80 (every Argentine-club match the page tables print; 1968 final not re-read, already `sourced`).
- Lifted to `sourced` (date and score agree): 243 (incl. 2 awarded matches of 1971, "w.o." printed, and the 1976 final play-off, 2-3 at Santiago). Venues filled as the city printed.
- `differs`: 4 of the 249: 1967-03-15 31 de Octubre v Racing (es table 0:3 Racing, RSSSF 3-0 to 31 de Octubre; es standings fit RSSSF); 1973-02-21 Oriente Petrolero 1-3 River (es 25 Feb); 1976-07-15 Penarol 0-1 Independiente (es 7 Jul); 1980-03-27 River 3-0 Chalaco (es 25 Mar). Scores agree in the last three, dates differ.
- Stay `unverified` (the es text read did not print the match): 1976-03-23 River v Portuguesa; 1977-04-13 River 2-1 Penarol.
- The three LIB `differs` ties: 1970 SF: es Wikipedia and RSSSF both print River 0-1 Estudiantes 7 May (Monumental) and Estudiantes 3-1 River 15 May (Hirschi); en Wikipedia (LIB staged) puts the 3-1 on 5 May: proposed 1970-05-15, kept `differs`. 1980 play-off Velez 1-1 River: es says 28 Apr (Avellaneda), RSSSF 8 May; proposed 28 Apr.
Totals: 249 one-read = 243 sourced + 4 differs + 2 unverified; plus 3 re-reported `differs` rows (1970 x2, 1980 play-off) = 252 rows.

## Gaps and next
1. The two unverified rows, and the three date `differs`, with RSSSF re-read for the dates.
2. Union (Santa Fe) club id: not checked against core/staging.
3. 1969 reason for the declines; the 1976 play-off date (25 Jan 1976, read once).
4. Group-stage venues are cities only.

## Fold (RB3-ARG-LIB2, 2026-12-09)
- `incoming/RB3-ARG-LIB2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): second reads, play-offs and entrant corrections fold as CSVs beside the LIB files (not merged into them), as the REG second reads; the 4 differs rows keep both readings in the second-read CSV.
