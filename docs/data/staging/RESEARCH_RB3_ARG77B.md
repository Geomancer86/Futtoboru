# RB3-ARG77B: Primera B (second level) 1977 to 1980

## Sources
- https://www.rsssf.org/tablesa/arg2-77.html, arg2-78.html, arg2-79.html, arg2-80.html (Argentina Second Level, Pablo Ciullini / RSSSF; sources printed: Los Andes
  newspaper for 1977, La Nacion + Los Andes for 1978, Los Andes + Mendoza for 1979, La Nacion for 1980; pages updated 2006). All answered HTTP 200 to a plain GET, no bot check.
  Raw HTML parsed with a script (tags stripped, entities decoded, latin-1; scratch in `.scratch/`, untracked). Every score and date is what the page prints.
- https://www.rsssf.org/tablesa/argall.html ("divisional movements") for who entered and left Primera B each year (same convention as RB3-ARG73B: second-level row of year Y = promoted C to B and relegated B to C, played from Y+1).
- Method and CSV shapes copied from RB3-ARG73B (`git show 23e114742:...`). Confidence: high for the numbers (every table re-summed from its results), medium as a whole (one primary source per year; es Wikipedia not read).

## Files (this folder)
Results: `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note` (attendance empty, none printed; venue only where printed).
Tables: `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source` (note = the page's bracket status plus any re-sum difference). 2 points a win. Every row carries a date (the page prints a date header per round day).

| Year | Files (rows) |
|---|---|
| 1977 | `league_table_1977_argentina-b` 19 / `results_1977_argentina-b` 342 (19 clubs, 36 rounds, one bye per round; Estudiantes (Bs.As.) champion, promoted); `results_1977_argentina-b_playoff` 1 (Relegation Playoff, Almagro 3-1 Talleres (RE), 8 Nov, at San Lorenzo) |
| 1978 | table 18 / results 306 (18 clubs, 34 rounds; Ferro Carril Oeste champion, promoted); `_playoff` 1 (Villa Dalmine 2-0 Lanus, 25 Nov, at San Lorenzo) |
| 1979 | table 18 / results 306 (Tigre champion, promoted; Flandria relegated directly, no playoff) |
| 1980 | table 20 / results 380 (38 rounds; Sarmiento (Junin) champion, promoted; Chacarita Juniors relegated) |
| all | `movements_1977_1980_argentina-b.csv` 27 |

Totals: 75 table rows (4 files), 1334 match rows (6 files), 27 movement rows.

## Verification
Every table was re-summed from its result rows. Exact equality for 1977, 1979, 1980 (1977 only after storing the suspended Villa Dalmine v Defensores row as the later 0-1 the page prints). 1978 differences, kept as printed with notes in the table rows:
- Three matches carry the page note "Later X won points" (Nueva Chicago 1-0 Almirante Brown r11; Nueva Chicago 5-2 Deportivo Italiano r15; San Telmo 1-1 Almagro r33). The printed table is after the awards, the score rows are the matches as played (the 73B convention). The W/D/L/Pts and most GF/GA differences of Almirante Brown, Nueva Chicago, Deportivo Italiano, San Telmo, Almagro follow from this (no award score is printed, none stored).
- Unlocated faults (page prints no reason): El Porvenir GF printed 46 (results 44), Arsenal GA printed 47 (results 45).
- Suspended/withdrawn rows: 1977 r13 Estudiantes (Bs.As.) 4-2 Almagro "Suspended in 88'" (table counts it as 4-2, stored as printed); 1977 r30 Villa Dalmine v Defensores printed 0-0 "Suspended in 42'; later Defensores won 0-1", stored 0-1 with note; 1978 r33 Argentino de Quilmes v Defensores printed `x-x` "Defensores withdrew; played in Nov 11" (x-x row dropped, the 11 Nov 4-1 stored with note); 1979 r26 Armenio v Almirante Brown suspended in 41' 27 Aug and continued 28 Aug (continued 0-0 row stored, noted).

## Results and moves as printed
- 1977: Estudiantes (Bs.As.) champion and promoted; 15th/16th (Almagro, Talleres (RE), level on 31) played the Relegation Playoff, Almagro won; Talleres (RE), Central Cordoba (Ros.), Deportivo Moron, Comunicaciones relegated (argall). Argentino de Quilmes and Deportivo Armenio newly in B; Ferro Carril Oeste, Lanus, Temperley relegated from first level for 1978.
- 1978: Ferro Carril Oeste champion (line-ups, goals and referee of the deciding round, Ferro 3-2 Los Andes, 21 Oct, printed on the page); 16th/17th (Villa Dalmine, Lanus, level on 29) playoff won by Villa Dalmine; San Telmo relegated directly, Lanus after the playoff.
- 1979: Tigre champion (deciding round v Almirante Brown, 1-1; line-ups printed); Deportivo Italiano 2nd; Flandria last, relegated.
- 1980: Sarmiento (Junin) champion (deciding round 37, 8 Nov: Sarmiento 2-1 Chacarita Juniors, line-ups printed); Chacarita relegated. Top scorers 1980 printed (Iglesias 25, Franceschini 23, Acevedo 20, Mas 20...): not staged.

## Notes and special cases
- Club ids reused from RB3-ARG73B and staged `clubs.json` (develop + research): `arsenal-de-sarandi` (as in 66B/73B), `talleres-remedios-de-escalada` (as in 73B; a second staged id `club-atletico-talleres-remedios-de-escalada` exists), `estudiantes-buenos-aires`, `flandria-1965`, `comunicaciones-buenos-aires-1965`, `club-atletico-atlanta` (a second staged id `atlanta-argentinos-juniors` exists), `deportivo-espanol-buenos-aires`, `gimnasia-y-esgrima-la-plata`, `chacarita-juniors`, `ferro-carril-oeste`, `all-boys`, and the rest as in 73B.
- Unresolved: `deportivo-armenio-ar-unresolved` (no staged club; same id as the 73B movements file; appears in 1977-80 tables and results). Whether `arsenal-de-sarandi`, `flandria-1965`, `comunicaciones-buenos-aires-1965` are the same clubs as the 1977-80 sides is a PM same-club check, as in 66B/73B.
- Pages print `{n}` running points beside each 1978-80 row (stripped). No league venues printed.

## Gaps
- Line-ups, goals and referees printed for the 1978, 1979 and 1980 deciding rounds only: not staged (73B precedent). 1980 top scorers not staged; the 1977-79 pages print none.
- No attendances; league venues not printed.
- Awarded-match scores of the three 1978 "won points" cases are not printed.
- Single primary source per year (RSSSF, newspaper-based); es Wikipedia season pages not read.

## Next ideas
1. Line-ups, goals, referees of the 1978, 1979, 1980 deciders and the 1980 top scorers (printed on the same pages), plus the 1973-76 deciders from 73B.
2. es Wikipedia `Campeonato de Primera B 1977..1980` as a second source for the 1978 table faults and award scores.
3. Primera C 1977-80 (RSSSF arg3-nn) to complete the promotion ledger (Sarmiento, Talleres (RdE), Deportivo Espanol, Deportivo Moron entered from C) and resolve Deportivo Armenio.

## Fold (RB3-ARG77B, 2026-12-09)
- `incoming/RB3-ARG77B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
