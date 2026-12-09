# RB3-ARG66B: Primera B (second level) 1967 to 1972, and a check of 1966

## Sources
- https://www.rsssf.org/tablesa/arg2-66.html ... arg2-72.html (Argentina Second Level 1966 to 1972, Pablo Ciullini / RSSSF; source printed:
  newspaper La Nacion; updated 2007 to 2012). Found through the "(2nd level)" links on arg66/arg67.html (the `arg67.html..arg72.html` pages are
  first level only; there is no `argb` page, `argb.html` is HTTP 404). Index pages arg2champ.html / argall.html answered 200 but were not needed.
- All seven pages answered HTTP 200 to a plain GET (no bot check, no header tricks). The raw HTML was parsed with a script (tags
  stripped, entities decoded, latin-1 pages decoded as latin-1); the scratch parsers live in `.scratch/` (untracked). Every score, date and venue
  is what the page prints, not a summary. Confidence: high for the RSSSF numbers (re-summed, below); medium as a whole (one source per year; es
  Wikipedia season articles not read, except what develop's 1966 files already carry).
- develop's `docs/data/league_table_1966_argentina-b.csv` / `results_1966_argentina-b.csv` (es Wikipedia) were compared with RSSSF, not rewritten.

## Files (this folder; naming and CSV shapes of RB3-ARG67R / RB3-ARG69R, `-b` suffix as develop's 1966 files)
Results: `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note` (venue = printed `[at X]` / `at X`, "at " dropped;
attendance empty, RSSSF prints none). Tables: `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source` (note = the page's bracket status).
Every match has a date (the page prints a date header per round day; a postponed match carries its own printed date, so dates inside a round
can step back). 2 points a win.

| Year | Files (rows) |
|---|---|
| 1966 | `results_1966_argentina-b_playoff.csv` 18 (extra-promotion playoff, Jan 1967: preliminary, quarter, semi, final, two legs, venues); `results_1966_argentina-b_dates.csv` 462 (RSSSF date + round for every league match, to overlay develop's results, which carry 69 dates; shape `date,home_id,away_id,home_goals,away_goals,round,source`); `promedios_1966_argentina-b.csv` 22 (the relegation average table; own shape `season,pos,club_id,pts_1964,pts_1965,pts_1966,pts_total,games,average,note,source`) |
| 1967 | `league_table_1967_argentina-b-group-a` 10, `-group-b` 11; `results_1967_argentina-b.csv` 200 (A 90 + B 110, stage group-a/group-b); `results_1967_argentina-b_playoff.csv` 1 (Defensores de Belgrano 2-0 Tigre, 29 Jul, at Platense); `-b-promocional` table 11 / results 110; `-b-reclasificacion` table 10 / results 90 |
| 1968 | `league_table_1968_argentina-b` 19 / `results_1968_argentina-b` 171; `-b-promocional` 9 / 72; `-b-reclasificatorio` 10 / 90 |
| 1969 | `-b` (first stage) 17 / 136; `-b-championship` 9 / 72; `-b-reclasificatorio-step1` 8 / 56; `-b-reclasificatorio-step2` 7 / 21 |
| 1970 | `-b` (first stage) 16 / 240; `-b-championship` 8 / 28; `-b-relegation` 8 / 28; `-b-reclasificatorio` 4 / 6 |
| 1971 | `-b` 15 / 210 |
| 1972 | `-b` 17 / 272 |

Totals: 189 table rows (17 table files; promedios 22 separate), 1821 match rows (+ 462 date-overlay rows). Club lists = the table files.
The page's own "Primera A Reclassification" tournaments (1967, 1968; 1969 second stage; 1970) are first-level and already staged by RB3-ARG67R /
RB3-ARG69R (same matches), so they are NOT repeated here; the second-level clubs in them (Tigre, Los Andes, Almagro, Nueva Chicago, Ferro,
San Telmo, Almirante Brown, Dep. Moron...) appear there.

## Verification
Every table was re-summed from its result rows (P W D L GF GA Pts, 2 points a win; the same results count in the table the page prints):
- 1966: RSSSF table equals develop's table (22 rows, 0 differences, positions included). Results: 462 vs 462, pair sets identical, **one score
  differs**: Tigre v Central Cordoba (Rosario), 10 Dec 1966 (round 41): develop (es Wikipedia) 3-0, RSSSF 1-1. RSSSF's 1-1 is the one consistent with the
  printed W/D/L of both clubs (develop's 3-0 breaks Tigre's 17 W 9 D); RSSSF's own GF/GA for Tigre and Central Cordoba are off by one goal each way
  (printed Tigre 56-55, results 55-56; CC 43-54 vs 44-53), so the page has one unlocated typo. Both versions are staged as printed; the PM decides.
  RSSSF also prints per-match points `{n}` (round 1) / running points that were stripped.
- 1967 to 1972: 13 of 17 tables equal the printed table exactly (1967 groups A/B, Promocional, Reclasificacion; 1968 first stage; 1969 all four; 1970
  championship, relegation, reclasificatorio; 1972); the other four are listed next (1971 re-sums once the printed deduction is applied, then differs by Lanus GA only).
- Printed-table faults, kept as printed with a note:
  - 1968 Promocional: printed All Boys 10 W 2 L (24 pts) and Argentino de Quilmes 1 W 13 L (4 pts); the results (Quilmes 1-0 All Boys, All Boys 3-0 Quilmes)
    give 9 W 3 L (22) and 2 W 12 L (6). Goals equal. The page gives no reason (an award is probable); noted on the Quilmes 1-0 row. It moves All Boys from 24
    to 22 and 2nd to a tie for 3rd.
  - 1968 Reclasificatorio: Villa Dalmine printed 7-5-6 33-24 19 (results 8-5-5 35-23 21), Deportivo Italiano printed 5-4-9 (results 5-5-8), Sarmiento
    printed 16-22 (results 15-24); results total 259 goals vs 258 printed. Not located.
  - 1970 first stage: Defensores de Belgrano printed GF 49, results 48 (printed GF total 668 vs GA 667: a typo).
  - 1971: Lanus printed GA 31, results 34 (printed GA total 597 vs GF 600: a typo).
  - 1971: Nueva Chicago printed 19 pts = 33 - 14 (page note: 14 points deducted, alleged bribery attempt around its match at Temperley).

## Results and moves as printed
- 1966: Union (SF) champion and promoted; extra playoff for a second place (24-team first level): Deportivo Espanol beat Nueva Chicago 2-1, 3-2 in the final
  and was promoted. Relegation by averages was suspended: Excursionistas (22nd on the average) saved. Quarter-final Almagro v Tigre decided by toss of
  coin. The `[2]3-3[1]` / `[2]4-2[2]` markers on two second legs are kept verbatim in the note (not explained on the page).
- 1967: groups A and B; top two of each to the Primera A Reclassification, 3rd to 7th/8th to the Primera B Promotional, rest to the Primera B
  Reclassification. Championship playoff Defensores de Belgrano 2-0 Tigre (29 Jul, at Platense): Defensores champion. Primera A reclass (first level): Tigre
  and Los Andes promoted. Primera B Reclassification: Liniers promoted to Primera B (Comunicaciones 2nd on points, not promoted, page note); Talleres (RE),
  Central Cordoba (Ros.), El Porvenir relegated. Promotional winner Deportivo Italiano (29 pts).
- 1968: one 19-club league (18 rounds); Almagro, Nueva Chicago, Union (SF), Deportivo Moron to the Primera A Reclassification (Union and Moron promoted, Ferro
  and Tigre relegated there); 5th to 13th Promotional (Arsenal 26 pts first), last six to the Primera B Reclassification: El Porvenir promoted, Villa Dalmine,
  Deportivo Italiano and Sarmiento (Junin) relegated.
- 1969: first stage 17 clubs; top nine to the Championship group, rest to the Relegation group. Page prints no Relegation group. Ferro Carril Oeste and
  San Telmo to the Primera A Reclassification (stage 2: Banfield stayed in the first level, Moron relegated, Ferro and San Telmo stayed second level).
  Primera B Reclassification (two stages): Comunicaciones promoted; Sportivo Dock Sud, El Porvenir, Argentino de Quilmes relegated.
- 1970: first stage 16 clubs (30 rounds); Championship group (8, one round): Ferro and Almirante Brown to the Primera A reclass, Ferro promoted;
  Relegation group (8): Tigre relegated, Almagro and Liniers to the Primera B reclass, where Talleres (RE) was promoted and Almagro, Liniers relegated.
- 1971: Lanus champion and promoted (final-round line-ups printed); Defensores de Belgrano relegated.
- 1972: All Boys champion and promoted (title decided in the last round v Excursionistas, goal Benitez 59', at Huracan); Excursionistas and Deportivo Espanol relegated.

## Notes and special cases
- Suspended matches: 1967 Promocional round 12 Dock Sud v Moron (suspended in 73' at 1-2, continued 18 Dec, 2-3): the 18 Dec row is the match, the first
  row is dropped and cited in the note. 1969 first stage round 8 All Boys v Deportivo Espanol (suspended in 8' at 0-0, continued 26 Apr): same. 1971 round 17
  Nueva Chicago v Temperley (printed `x-x`, suspended, bribery attempt; 3-1 on 18 Aug): same. 1968 Reclasificatorio round 18 Almirante Brown 2-0 J.J. de Urquiza:
  suspended in 65', no continuation printed; stored with the score at suspension and the table re-sums with it.
- Printed typos read through: "Depotivo Español", "Argentino de Quimes", "Sportivo Dock sud", "Fenix"/"Fénix", "J.J.de Urquiza". The Primera A reclass tables on
  the same pages were not parsed here.
- Club ids: develop's 1965/1966 B ids and the sister batches' ids (`quilmes-cricket-club` for Quilmes, `ferro-carril-oeste`, `platense`,
  `club-atletico-lanus`); the same-name Primera C clubs reuse the staged `-1965` ids (`liniers-1965`, `comunicaciones-buenos-aires-1965`, `flandria-1965`,
  `arsenal-de-llavallol-1965`, `fenix-buenos-aires-1965`, `jj-urquiza-1965`) and `club-atletico-colegiales-argentina`; `Estudiantes (Bs.As.)` is
  `estudiantes-buenos-aires` (staged, founded 1898). No `-ar-unresolved` ids were needed. "Arsenal" is `arsenal-de-sarandi` as in develop's 1966 table.
  A same-club check of the `-1965` ids against Primera B 1967-72 appearances is a PM job.

## Gaps
- Scorers, line-ups and referees are printed only for the championship deciders (1966 none; 1967 final, 1971 last round, 1972 last round) and for top-scorer lists
  per tournament; none staged (see next idea 1).
- No attendances. Venues only where printed (1966 playoff, 1967 playoff and Promotional, 1969 step 2 of the reclass); league match venues are not printed.
- Single source; es Wikipedia season pages (second source, attendances, the 1968 Promocional award and the 1966 Tigre match) not read.

## Next ideas
1. Line-ups, goals and referees of the 1967 final, 1971 and 1972 last rounds and the per-tournament top scorers (printed on the same pages).
2. es Wikipedia `Campeonato de Primera B 19xx` pages as a second source: resolve the 1966 Tigre-Central Cordoba score, the 1968 Promocional All Boys award and
   the 1968 Reclasificatorio discrepancy.
3. Primera C 1967-72 (RSSSF arg3-nn pages if present) and the Primera A Reclassification overlaps with RB3-ARG67R/69R for a promotion/relegation ledger.

## Fold (RB3-ARG66B, 2026-12-09)
- `incoming/RB3-ARG66B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
