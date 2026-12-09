# RB3-ARG81B: Primera B (second level) 1981 to 1984

## Sources
- https://www.rsssf.org/tablesa/arg2-81.html, arg2-82.html, arg2-83.html, arg2-84.html (Argentina Second Level, Pablo Ciullini / RSSSF; newspapers printed: Los Andes + Mendoza for 1981 and 1982, La Nacion for 1983 and 1984). All answered HTTP 200 to a plain GET, no bot check.
  Raw HTML parsed with a script (tags stripped, entities decoded, latin-1; scratch in `.scratch/`, untracked). Every score and date is what the page prints.
- https://www.rsssf.org/tablesa/argall.html ("divisional movements") for who entered and left Primera B each year (convention of RB3-ARG73B/77B: second-level row of year Y = promoted C to B and relegated B to C, played from Y+1; first-level row = promoted from B and relegated to B).
- Method and CSV shapes copied from RB3-ARG77B; the promedios file uses the shape of RB3-ARG81R `relegation_table_1984_argentina-metropolitano.csv`. Confidence: high for the numbers (every table re-summed from its results), medium as a whole (one primary source per year; es Wikipedia not read).

## Files (this folder)
Results: `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note` (attendance empty, none printed; venue only where printed, i.e. playoff matches).
Tables: `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source` (2 points a win; note = Group letter + the page's bracket status + any re-sum difference).

| Year | Files (rows) |
|---|---|
| 1981 | `league_table_1981_argentina-b` 22 / `results_1981_argentina-b` 462 (22 clubs, 42 rounds, one table; Nueva Chicago champion and Quilmes 2nd, both promoted); `_playoff` 1 (Relegation Playoff, El Porvenir 0-0 Villa Dalmine, penalties 4-3, 15 Dec at Atlanta; Almagro relegated directly) |
| 1982 | table 22 (Group A 11 + Group B 11) / results 462 (42 rounds, all 22 clubs play each other; San Lorenzo Group B winner, promoted); `_playoff` 15 (Relegation Playoff All Boys 0-0 Talleres (RE), penalties 3-2, at Huracan; Playoff for the Second Promotion Place QF/SF/Final in two legs: Temperley won over Atlanta on penalties 13-12; Argentino de Quilmes relegated directly) |
| 1983 | table 22 / results 462 (Atlanta champion, promoted); `_playoff` 15 (Relegation Playoff Deportivo Espanol 1-1 Central Cordoba (Ros.), penalties 6-4, 4 Dec at Sarmiento (Junin); Second Promotion playoff won by Chacarita Juniors over Los Andes, final second leg 3-3 "Suspended in 89'" as printed); `relegation_table_1983_argentina-b` 22 |
| 1984 | table 22 / results 462 (Deportivo Espanol champion with 67 pts, promoted; Arsenal and Deportivo Armenio relegated on the 3-year average); `_playoff` 14 (Second Promotion playoff won by Gimnasia y Esgrima LP over Racing Club 3-1, 4-2); `relegation_table_1984_argentina-b` 22 |
| all | `movements_1981_1984_argentina-b.csv` 32 |

Totals: 88 table rows (4 files), 44 promedios rows (2 files), 1848 league match rows + 45 playoff rows (8 files), 32 movement rows.
Playoff stage names: `relegation-playoff` (round `playoff`) and `second-promotion-playoff` (rounds `qf-leg1`, `qf-leg2`, `sf-leg1`, `sf-leg2`, `final-leg1`, `final-leg2`). Penalties are the numbers the page prints in brackets beside the score (`[4]0-0[3]`), written in the note.

## Verification
Every table was re-summed from its result rows. Exact equality for all of 1984 (22 clubs) and for the rest except the cases below, kept as printed with the cause in the table row note:
- Suspended matches: a row marked "Suspended in N'; continued <date>" is stored once, as the continued match the page prints later (partial score dropped, noted): 1982 1 case (Defensores de Belgrano v Banfield, continued 31 Aug), 1983 1 case (Arsenal v Quilmes, continued 15 Nov), 1984 8 league cases (r4 on 25 Feb continued 27/29 Feb; El Porvenir v Deportivo Armenio continued 23 Oct) and 2 in the promotion playoff. A suspension with no continuation printed is stored as printed: 1982 Banfield 4-0 El Porvenir (41', "not continued"), San Lorenzo 1-0 El Porvenir (87'), San Lorenzo 0-1 Banfield (70'), 1984 Deportivo Espanol 1-0 Deportivo Italiano (86'), and the 1984 semifinal Lanus 2-1 Racing Club "Suspended in 87'" (who advanced past it is not printed).
- Awards (table after the award, result row as played, the 73B/77B convention): 1982 Moron 1-1 San Lorenzo (suspended 88', "later Moron won points 1-0") explains San Lorenzo and Moron; 1983 Atlanta 3-2 Deportivo Armenio (suspended 47', later Armenio won points 0-2) explains Atlanta and Armenio; 1983 Villa Dalmine 1-3 Colon (suspended 74', awarded 0-3) explains Colon and Villa Dalmine.
- Unlocated faults (page prints no reason): 1981 Atlanta GA printed 63, results 53 (table totals GF 1159 v GA 1169 show the typo); 1982 Deportivo Armenio GA 53 v 52, Temperley GA 49 v 48, Deportivo Italiano GA printed 43 v 53, Lanus GF 43 v 42, All Boys GA 56 v 57.
- The promedios tables were checked: points add up to the total and total/seasons = printed average (comma decimals written with a point). 1983 uses `pts_1982,pts_1983` (no 1984 column value); clubs without a season print `--` (empty).

## Results and moves as printed
- 1981 (Feb 21 to Dec): Nueva Chicago 58, Quilmes 55 promoted. El Porvenir/Villa Dalmine (35 each) relegation playoff, El Porvenir won on penalties; Almagro last (28).
- 1982: two groups of 11 listed, every club plays 42 rounds (one league). Group A: Gimnasia y Esgrima LP, Chacarita, Almirante Brown, Deportivo Espanol to the Second Promotion playoff; Group B: San Lorenzo promoted, Atlanta, Banfield, Temperley, Deportivo Italiano to the playoff. Talleres (RE) (Group A 10th) and All Boys (Group B 11th) played the relegation playoff, Talleres relegated; Argentino de Quilmes relegated directly.
- 1983: Group B Atlanta promoted (53); Tigre, Almirante Brown, Los Andes, Chacarita, Deportivo Italiano, All Boys, Quilmes, Estudiantes (Bs.As.) to the playoff (8 clubs, QF to final). Relegation by 1982+1983 average: Villa Dalmine relegated, Central Cordoba (Ros.) lost the playoff to Deportivo Espanol. Line-ups, goals and referee of the deciding round (Central Cordoba v Atlanta, Newell's Old Boys) are printed: not staged. Top scorers 1983 printed (Seppaquercia 22, Clara 20, J.Diaz 19...): not staged.
- 1984: Deportivo Espanol (Group A) promoted directly; Racing Club, Argentino (Ros.), Gimnasia y Esgrima LP, Tigre (A) and Defensores de Belgrano, Lanus, Nueva Chicago, Deportivo Moron (B) to the playoff; Gimnasia y Esgrima LP won it. Relegation by the 3-year average (1982, 1983, 1984): Arsenal and Deportivo Armenio. Deciding round line-ups (Defensores de Belgrano v Deportivo Espanol, at Atlanta, goals 56' Donaires, 64' Lorea, 70' D'Angelo, 73' Caceres) and top scorers 1984 (Mir 27, Donaires 24...) are printed: not staged.

## Notes and special cases
- Club ids reused from RB3-ARG77B and staged `clubs.json`: `arsenal-de-sarandi`, `talleres-remedios-de-escalada`, `estudiantes-buenos-aires`, `club-atletico-atlanta`, `deportivo-espanol-buenos-aires`, `gimnasia-y-esgrima-la-plata`, `chacarita-juniors`, `all-boys` and the rest as in 77B; new in this batch from staged `clubs.json`: `racing-club-avellaneda`, `san-lorenzo-de-almagro`, `colon-santa-fe`, `central-cordoba-rosario`, `club-atletico-san-miguel`, `rosario-central`, `quilmes-cricket-club`, `club-atletico-lanus`, `nueva-chicago`.
- Unresolved: `deportivo-armenio-ar-unresolved` (as in 77B) and `argentino-rosario-ar-unresolved` (Argentino de Rosario: no staged club; appears in 1983 movements and the 1984 table/results/playoff). Whether `arsenal-de-sarandi` (printed "Arsenal" / "Arsenal FC") is the same club as the 1981-84 side is a PM same-club check, as in 77B.
- The page prints `{n}` running points beside each 1981-82 row (stripped); 1983-84 pages print none. No league venues printed.
- The pages print a tournament-level group split (A/B) only as table presentation; fixtures cross groups, so results are one league per year.

## Gaps
- Line-ups, goals and referees printed for the 1983 and 1984 deciding rounds only: not staged (77B precedent). 1983 and 1984 top scorers not staged.
- No attendances; league venues not printed. Only some playoff matches name a venue.
- Penalty-shootout numbers are read as the bracketed digits (they agree with who advanced in every case); 1984 SF second-leg Lanus 2-1 Racing "Suspended in 87'" leaves the tie outcome unprinted on the page (Racing reached the final).
- Single primary source per year (RSSSF, newspaper-based); es Wikipedia season pages not read, so the unlocated table faults are unconfirmed.
- 1981 argall first-level row also lists Atletico Racing (Cordoba) promoted from outside Primera B: not a Primera B movement, not staged.

## Next ideas
1. Line-ups, goals, referees of the 1983 and 1984 deciders and top scorers 1983-84 (printed on the same pages), plus the earlier deciders from 73B/77B.
2. es Wikipedia `Campeonato de Primera B 1981..1984` as a second source for the unlocated table faults and the 1984 SF outcome.
3. Primera C 1981-84 (RSSSF arg3-nn) to complete the promotion ledger (Chacarita, Lanus 1981, Central Cordoba and Villa Dalmine 1982, Argentino (Ros.) and Talleres 1983, San Miguel 1984 entered from C) and resolve Argentino de Rosario and Deportivo Armenio.

## Fold (RB3-ARG81B, 2026-12-09)
- `incoming/RB3-ARG81B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
