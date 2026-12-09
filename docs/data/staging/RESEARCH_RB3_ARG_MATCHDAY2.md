# RB3-ARG-MATCHDAY2: match facts of every Argentine Primera match, 1973-80

Same method, columns and rules as `incoming/RB3-ARG-MATCHDAY` (1965-72, on origin/research); this batch continues it for the Metropolitano and Nacional of 1973-80.

## Already stored before this batch
- Staged results (`results_<year>_argentina-metropolitano|nacional_RB3-ARG73R/77R.csv`, club ids + scores + dates, no referee, crowd, ground-as-printed or page) and the RB3-ARG73SQ..80SQ squads. Used only to take club ids (by printed name + season, voted on score and date); nothing else stores referees, crowds or grounds per match.

## Source
AFA "Futbol Argentino: Cronicas y Estadisticas - 1a Division - <year>" PDFs, `https://www.historical-lineups.com/wp-content/uploads/2019/11/<year>.pdf` (1973..1980, plain GET). `pdftotext -raw -enc UTF-8`; page = PDF page index (`#page=N` in `source`, the page where the match's first team line sits; a note says when the text runs onto the next page). Parsed by script (scratch, not committed): a match = the two team lines (`NAME n`, home first) before an `ARBITRO:` line; header state from the `CAMPEONATO ...`, `N FECHA (date)`, `ZONA`, `INTERZONAL(ES)`, `RONDA FINAL`, `CUARTOS/SEMIFINALES/FINAL`, `DESEMPATE`, `PARTIDO DE` lines; `(Se jugo el D de mes)` notes apply to the match that follows them.

## Files
- `match_facts_1973-80.csv`: 4,703 rows, one per match, `confidence: unverified` (one read). Columns exactly as in RB3-ARG-MATCHDAY (receiptsPesos is always empty: no RECAUDACION is printed in 1973-80). `tournament` = metropolitano | nacional; `stage` = fecha, interzonal, ronda-final, cuartos(-ida/-vuelta), semifinal(-ida/-vuelta), final(-ida/-vuelta), partido-ida/-vuelta, desempate; `zona` = A-D, A-B / C-D for interzonales, campeonato / descenso (Metropolitano 1976 groups); the header text as printed is in `notes`.
- `people.json`: 194 referee Persons `<name>-referee-<year>`, born the 1865 placeholder, `confidence: placeholder`.

## What is printed, by year
| Year | Matches (Metro / Nacional) | ENTRADAS (crowd) | CANCHA (ground) | No date printed | Suspended+resumed (1 row each) | Referee persons |
|---|---|---|---|---|---|---|
| 1973 | 503 (272 / 231) | 0 (not printed that year) | 84 | 0 | 0 | 20 |
| 1974 | 524 (169 / 355) | 520 | 121 | 1 | 0 | 26 |
| 1975 | 665 (380 / 285) | 664 | 104 | 0 | 0 | 25 |
| 1976 | 653 (353 / 300) | 650 | 220 | 76 | 0 | 28 |
| 1977 | 737 (507 / 230) | 736 | 162 | 0 | 11 | 26 |
| 1978 | 658 (420 / 238) | 657 | 175 | 0 | 2 | 27 |
| 1979 | 411 (199 / 212) | 390 | 69 | 0 | 1 | 22 |
| 1980 | 552 (342 / 210) | 545 | 127 | 0 | 1 | 20 |
- Every match prints a referee. No year prints receipts (RECAUDACION) or the word "publico"; the crowd label is `ENTRADAS: n` (tickets), stored as `attendance` with label ENTRADAS.
- Ground: only a `CANCHA:` line is printed, only when the match was not at the home club's own ground (as in 1965-72); empty otherwise (not inferred). Printed spellings kept (e.g. "Boca Juniors, neutral", "Atlanta, local Platense").
- Dates: the fecha header date; the `(Se jugo el D de mes)` note replaces it when printed before the match (`dateSource=played-on note`, 413 matches); a note without a year takes the year (season or season+1) that lies closest to the header date (Nacional 1977 and 1978 end in January 1978 and 1979; explicit years are used as printed). 1976 Nacional: 65 matches take a standalone "24 DE OCTUBRE"-style line printed above the fecha header (`dateSource=standalone header date`); 76 matches of the 1976 Nacional (several fechas of zonas C-D and A-B print neither a header date nor a note) and the 1974 Metropolitano tie-break print no date at all: `date` left empty (77 rows).
- Suspended matches: when a match was suspended and resumed, the book prints two blocks (same teams, same header; the second with the final score and its own CANCHA/referee). They are ONE row here (15 matches: 1977 11, 1978 2, 1979 1, 1980 1): final score = the resumed block, ENTRADAS/ground/referee of the first block, the details of both parts in `notes`. In 1977 Independiente-All Boys (Ottone, resumed under Ducatelli) and 1979 Independiente-Racing (Gnecco, resumed under "Teodoro Nitti", printed short; the season's person is Teodoro Pascual Nitti) the resumed part had another referee, named only in `notes`; the row's refereeId is the first part's.
- Interzonal rows (Nacional, and the 1974/1976 Metropolitano interzonals of the A and B zones) are the matches printed under an INTERZONAL header.

## Referees (identity rule)
Each printed name is a NEW Person per season (194 records, no matching across seasons or to players or earlier batches; no Wikidata). Spelling variants merged WITHIN a season only (printed spelling kept per match in `refereeAsPrinted`, listed in the person's `notes`), 4 merges, 6 matches, all 1976:
- Carlos Espósito (2) into Carlos Alfonso Espósito (5); Oscar Veiró (2) into Oscar Antonio Veiró (10); Sergio Enrique García (1) into Sergio García (41); Carlos Manuel González (1) into Carlos González (6) (the last two are short/long forms of a common name: least certain).
Not merged: Jorge Galvé (1976, 7 matches) vs Raúl Galvé (other years, and 1976 has no Raúl): different given name as printed.

## Club ids
By printed name + season, voted against the staged results (same score within 4 days), then checked: 4,703 rows, 65 ids. Where the squad lanes resolved a club that the results file left `-ar-unresolved`, the squad id is used: `altos-hornos-zapla-palpala`, `atletico-regina`, `atletico-ledesma-libertador-general-san-martin`, `circulo-deportivo-mar-del-plata` (printed "Circ. Dep. (Nicanor Otamendi)": taken as that club by the squad lane, not judged here), `huracan-san-rafael`, `jorge-newbery-junin`, `los-andes-san-juan`, `puerto-comercial-ingeniero-white`, `sarmiento-resistencia`. Still `-ar-unresolved` (as in the staged results): `alvarado-mar-del-plata`, `deportivo-roca-rio-negro`, `concepcion-tucuman` (Atl. Concepcion, Banda del Rio Sali), `alianza-juventud-unida-pringles-san-luis`. Ids taken from the results with no 1973-80 squad: `club-atletico-patronato`, `club-atletico-san-telmo`, `club-atletico-tigre`, `club-de-gimnasia-y-tiro` (Salta), `racing-cordoba-1965`. A cross-check of every row against the staged results (same ids and score) leaves 15 rows with no equal result row besides the 15 Huracan (San Rafael) rows (squad id `huracan-san-rafael` vs the results' unresolved id); these differ in score or date in the staged file (e.g. 1973 Atl. Tucuman 4-0 Gimnasia y Esgrima Jujuy 21 Oct, 1976 River 4-1 Huracan, final of 22 Dec), not in ids; the printed book value is kept.

## Spot check
36 rows drawn at random (seed 73) and compared with the page text of their `#page=N` (`pdftotext -raw`, the pages themselves): team names with goals, `ARBITRO:` name, `ENTRADAS:` figure and `CANCHA:` line all appear literally on the page for 36 of 36; the date string of the applied header or note was found in the 4 pages up to the match for 36 of 36 (4 of the 36 take a "Se jugo" note). Faults found and fixed before the final build: team names with a comma inside the parentheses ("HURACAN (San Rafael, Mendoza)", which had glued 15 matches to the wrong teams), lines of the RONDA FINAL header, the "(Se jugo...)" regex, year-crossing Nacionales, the suspended/resumed duplicates (4,718 raw blocks -> 4,703 matches). An integrity pass over all 4,718 blocks (the team 1 line lies after the previous ARBITRO line, no goal/ARBITRO line between the two team lines) has 0 failures.
Not checked: every interzonal/final date inherited from a header; the zona label of each row beyond the header text kept in `notes`.
Not run: validate_staging.py (as instructed); both files load with python `json.load` / `csv` in UTF-8.

## Gaps and next
- 1973 prints no crowd; 1974-80 miss a few; no receipts anywhere in 1973-80; ground of home matches is not printed; 76 matches of 1976 have no printed date.
- Dates are the header date unless a "Se jugo" note is printed (could differ by a day or two); a second read (RSSSF, es.wikipedia fecha tables) would lift `unverified`.
- Next: Primera B/C/D and Copa matches are not in these PDFs; the 1981-84 yearly PDFs, if the site has them, follow the same layout.

## Fold (RB3-ARG-MATCHDAY2, 2026-12-09)
- `incoming/RB3-ARG-MATCHDAY2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 194 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): new kind with no staging target: match facts stay a CSV (match_facts_*_RB3-ARG-MATCHDAY2.csv); the referee persons fold into people.json (0 id clashes).
