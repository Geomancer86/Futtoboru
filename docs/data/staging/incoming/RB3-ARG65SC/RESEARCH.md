# RB3-ARG65SC: Argentine top scorers and referees, 1965-72

## Sources
- **Main (Primera, every year 1965-72):** historical-lineups.com PDFs "Futbol Argentino: Cronicas y Estadisticas - A.F.A. 1a Division"
  (`https://www.historical-lineups.com/wp-content/uploads/2019/11/<year>.pdf`, fetched with the fetch tool, no bot check; same book family as the
  RB3-ARG66SQ/67SQ squad lanes). Text via `pdftotext -raw` per page (the default and -layout modes garble the two-column match pages and the
  score tables; -raw keeps team, score, XI, `ARBITRO:` and goal lines in match order).
  - **Referees:** every match entry prints `ARBITRO: <full name>`. A match = the two team blocks before it (home first). 3,683 matches parsed:
    1965 306 (18 clubs, complete), 1966 380 (complete), 1967 511, 1968 514, 1969 481, 1970 469, 1971 527, 1972 495
    (Metropolitano, Nacional, Reclasificatorio, Promocional 1967-68; the interzonal/semi/final matches carry `stage`).
  - **Top scorers:** the "Los Goleadores" table of each tournament (Primera 1965/66; Metropolitano, Nacional, Reclasificatorio, Promocional 1967-72 as printed): 787 rows,
    full names ("SURNAME, Given names"), club, J/C/P/TL/O columns and TOTAL (goals = TOTAL; every row's columns re-summed to the total, totals non-increasing).
- **Primera B and C (full names):** es.wikipedia season articles `Campeonato_de_Primera_División_B_<y>_(Argentina)` (1965, 1966, 1972) and
  `..._C_<y>_(Argentina)` (1965-72), "Goleadores" tables (plain GET, honest user agent, HTTP 200, parsed from raw HTML): 156 rows with B/C. Rows with only an initial
  ("M. González", C 1966) are kept without a person.
- **Primera B 1967-70 (initial + surname):** RSSSF `tablesa/arg2-67.html` .. `arg2-70.html` ("Top scorers" blocks, incl. promotional, reclassification, championship and relegation groups),
  read through the fetch tool (it returns a model-made transcription, not raw HTML: confidence stays `unverified`, re-check before promotion). `arg2-71` prints none; `arg2-72` agrees with es.wikipedia (used es.wikipedia).
  RSSSF prints only "J.Perez" style names, so these 82 rows carry `personId: null` (never invent first names).

## Files (incoming/RB3-ARG65SC)
- `people.json`: 221 new men: **50 referees** (role in `notes`, 1865 placeholder birth, country argentina, one man per surname + compatible given names) and
  171 scorers not yet staged (placeholder births: no Wikidata pass this batch). Reused ids: 855 scorer rows point at existing men from develop staging (235 rows),
  RB3-ARG66SQ (40 rows) and RB3-ARG67SQ (351 rows incl. its `-1865` ids); none only on `research` top level.
- `proposed/top_scorers_1965_72_RB3-ARG65SC.json`: 943 rows = Primera 787, Primera B 108, Primera C 48. Fields: id, season, competition (`argentina-primera|b|c`), tournament, rank (row order), personId (or null),
  nameAsPrinted, clubId (or null), clubAsPrinted, goals, columnsAsPrinted, sources, confidence, notes. 88 rows have no personId (82 initial-only, 4 ambiguous, 2 surname-only).
- `proposed/referees_1965_72_RB3-ARG65SC.json`: 3,683 matches: season, tournament, stage, zona, fecha, fecha date as printed, home/away club ids and printed names, goals as printed, refereeId, refereeAsPrinted.
  The date is the fecha header ("1a FECHA (5 de marzo)"), not always the day the match was played ("(Se jugo el 3 de marzo)" notes are not carried).

## Matching rule (one man = one id)
Printed surname + compatible given names (first name equal, later names prefix-compatible) against people from develop staging, research staging, RB3-ARG66SQ and RB3-ARG67SQ;
a hit needs the same club in a staged squad (any season), or all given names equal for a man in some staged Argentine squad. Several staged ids for one man (`oscar-mas-1946` / `-2`,
placeholder vs dated twins) resolve to the dated, un-suffixed id; the others are named in the row `notes`. Kerning gaps in the PDF tables ("Hec tor", "L OPEZ") are repaired from the books' own
vocabulary (`nameRepaired`), the raw text stays in `nameAsPrinted`.

## Unsure / gaps
- Unsure pair (not resolved, `personId: null`, 4 rows): Ermindo Onega, staged twice (`ermindo-onega-1940` / `ermindo-onega-1940-2`, birth dates differ); the WS dedupe decides.
  Referee spellings kept separate: Casayouz vs Cazayous (Juan Carlos, almost certainly one man), Roberto vs Duval Goicoechea (two men), Garcia (Atilio, Oscar, Sergio), Gonzalez (initial J only).
  "Jorge Martinez Mayo": surname split guessed (last word).
- Referee `Ain` (surname only) has no person; 2 matches carry `refereeId: null`.
- 91 matches (7 clubs, interior sides with no staged id: Atletico de la Juventud (San Juan), Huracan (Corrientes), Huracan (Comodoro Rivadavia), Juventud Antoniana (Salta), Guarani A. Franco (Posadas),
  Bartolome Mitre (Posadas), Independiente (Trelew)) and a few scorer rows have `clubId: null`. Sportivo Italiano (C) is also not staged.
- 4 matches of 1972 appear twice with the same teams and fecha (Estudiantes-Huracan f19, Banfield-Chacarita f8, River-Boca, Gimnasia-Estudiantes reclasificatorio f4): replays or a parse repeat; ids carry a `-2` suffix, check the PDF.
- Discrepancy: RSSSF `arg2-67` prints "Da Graca 10" for the 1967 Primera reclassification, the PDF prints 9; RSSSF total may include a play-off. Not resolved.
- **Not found:** referees of Primera B, C and D (no page prints them; the es.wikipedia B/C/D articles and RSSSF have none), top scorers of Primera D (no scorers table on any `Division_Superior_de_Futbol_Aficionado` article),
  Primera B 1971 scorers (RSSSF prints none, es.wikipedia article has no table), Primera C RSSSF (only 1971, positions only). RSSSF finals pages print referee surnames only ("Referee: Coerezza"): not staged.
- Births: all 171 new scorers and 50 referees are 1865 placeholders; a Wikidata P54 pass for the ~70 Primera top-three scorers per year is the obvious follow-up.

## Next
1. Wikidata births for the 171 new scorers (query by name + club; the 1967/68 lane's method) and for famous referees (Wikipedia has pages for Coerezza, Goicoechea, Barreiro, Pestarino).
2. Per-match goal lines of the same PDFs (`<minute> m. <score> <SURNAME>`, with penalty/free-kick notes) as match events for the 3,683 matches, plus the bench keeper and DT lines (coaches were not staged in 66SQ/67SQ).
3. Primera B/C/D top scorers 1967-71 from Yametti's *El libro de la C* / Wikipedia player pages if a second online source appears; D has none online.
