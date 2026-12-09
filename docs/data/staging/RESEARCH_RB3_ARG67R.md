# RB3-ARG67R: Metropolitano 1967 and 1968, Nacional 1968 (Argentina, first level)

## Sources
- https://www.rsssf.org/tablesa/arg67.html (Argentina First Division A 1967, O. J. Gorgazzi / RSSSF, updated 20 Oct 2006)
- https://www.rsssf.org/tablesa/arg68.html (Argentina First Level 1968, same author)
Both pages answered HTTP 200 to a plain GET (no bot check, no header tricks); the raw HTML was parsed with a script (text
decoded, tags stripped), so every score, date and venue below is what the page prints, not a model summary. The scratch
parser lives outside the repo (`.scratch/`, untracked). Confidence: high for the RSSSF numbers (every table re-summed, below);
medium as a whole because it is one source (es Wikipedia was not read, see gaps).

## Files (all in this folder)
Same CSV shapes as `docs/data/league_table_1966_argentina.csv` / `results_1966_argentina.csv`, naming after the existing
suffix precedent (`-b`, `_playoff`). Results files carry four trailing columns after `source`: `venue` (printed `[at X]`,
"at " dropped), `stage`, `round` and `note`. `attendance` is empty (RSSSF prints none for these rounds, only the 1968
Metropolitano final ticket count, 47,347, and the 1968 Nacional playoff decider, 26,807, in text). Dates are printed day and
month with the page's year; none missing.

| File | Rows |
|---|---|
| league_table_1967_argentina-metropolitano-a.csv / -b.csv | 11 + 11 |
| results_1967_argentina-metropolitano.csv (group A 110, group B 110, intergroup 22) | 242 |
| results_1967_argentina-metropolitano_playoff.csv (2 semifinals + final) | 3 |
| league_table_1967_argentina-promocional.csv / results_..._promocional.csv | 8 / 56 |
| league_table_1967_argentina-reclasificacion.csv / results_..._reclasificacion.csv | 10 / 90 |
| league_table_1968_argentina-metropolitano-a.csv / -b.csv | 11 + 11 |
| results_1968_argentina-metropolitano.csv (A 110, B 110, intergroup 22; includes the awarded match) | 242 |
| results_1968_argentina-metropolitano_playoff.csv | 3 |
| league_table_1968_argentina-reclasificatorio.csv / results_..._reclasificatorio.csv | 10 / 90 |
| league_table_1968_argentina-nacional.csv / results_1968_argentina-nacional.csv (16 clubs, 15 rounds) | 16 / 120 |
| results_1968_argentina-nacional_playoff.csv (3-way decider) | 3 |
| league_table_1968_argentina-promocional.csv / results_..._promocional.csv | 8 / 56 |

The 1967 Nacional is NOT redone (RP-ARG67 holds it: 120 matches re-summed). Not written: 1967 Nacional.

## Verification
Every table (both Metropolitano groups per year counting the 22 intergroup matches each club plays, Promocional,
Reclasificatorio, Nacional 1968) was re-summed from its result rows in Python: P W D L GF GA Pts equal the printed table
for all 8 tables, 0 mismatches (one rule, see Notes: the awarded match). Match counts: 110/group, 22 intergroup, 90 / 56 /
120 as the formats require.

## Results in one line
- Metropolitano 1967: Estudiantes (LP) champion, final 3-0 Racing (6 Aug, at San Lorenzo); semifinals Estudiantes 4-3 Platense
  (3 Aug, at Boca), Racing 2-0 Independiente (4 Aug). Group tops: Racing/Estudiantes (A), Platense/Independiente (B).
- Metropolitano 1968: San Lorenzo champion (unbeaten in the group, 14W 8D), final 2-1 Estudiantes aet (4 Aug, at River Plate);
  semifinals San Lorenzo 3-1 River (31 Jul), Estudiantes 1-0 Velez (1 Aug), both at Racing.
- Nacional 1968: Velez Sarsfield, River Plate and Racing tied on 22 points, 3-way playoff (19, 22, 29 Dec): River 2-0 Racing,
  River 1-1 Velez, Racing 2-4 Velez; Velez champion as printed (playoff table: Velez 3 pts GF 5, River 3 pts GF 3, Racing 0; RSSSF prints no tiebreak rule).
- Relegation/promotion as printed (RSSSF "Reclasificacion" tournament, not promedios): 1967 Union (SF) and Deportivo Espanol
  relegated, Tigre and Los Andes promoted; 1968 Ferro Carril Oeste and Tigre relegated, Union (SF) and Deportivo Moron promoted.
  RSSSF prints no promedios table on these two pages.

## Notes and special cases
- Awarded match 1968, group A round 16: Newell's 2-0 Lanus on the pitch (16 Jun), Newell's had fielded an ineligible player;
  RSSSF prints a second line dated 19 Jul "lp-wp, awarded", i.e. the points went to Lanus. The printed table keeps the pitch
  goals (2-0) and gives Lanus the win: the file stores the row as 2-0 with a note; the re-sum applies the same rule and matches.
- Abandoned 1968 Promocional match Huracan (CNQ) v Banfield (15 Sep, abandoned at 0-1 in 43 minutes at Lipton): not written as
  a row; the replay on 26 Sep (0-1, "the score stood") is the row.
- RSSSF typo "Sortivo Guzman" in the 1967 Promocional table is read as Sportivo Guzman.
- Club ids: reuse the develop CSV ids; clubs not in develop use the staging `clubs.json` ids (Belgrano C., Olimpo,
  Independiente Rivadavia, San Martin TUC/SJ/Mendoza, Central Cordoba SdE, Chaco For Ever, Huracan Ingeniero White, Racing
  Cordoba, San Lorenzo MdP, Sportivo Guzman). **Unresolved, provisional ids** (no staged club found, never guessed):
  `huracan-cnq-ar-unresolved` (RSSSF code "CNQ"), `atletico-de-la-juventud-ar-unresolved`. Staged ids with a `-1965` suffix
  (Racing Cordoba, San Lorenzo MdP, Sportivo Guzman) are the only staged ids for those clubs; a pair fix is a PM job.
  The 1967 Nacional extra clubs San Martin (MDZ), Chaco For Ever etc. are the Regional winners, see RP-ARG67.
- Intergroup matches are 22 per year (each Metropolitano club plays 22 = 20 in group + 2 intergroup); file stage `intergroup`.

## Gaps
- es Wikipedia season articles (second source) not read: single source for everything; attendances not printed.
- Group tables with home venue for non-"[at]" matches are not printed (venue only where RSSSF prints it).
- Scorers of the 1967-68 matches and the final line-ups (RSSSF prints XIs and referee for finals and the 1968 playoff decider)
  are not in these files; they sit in the pages above (next idea 1).
- No promedios table (RSSSF has none for 1967-68; the Reclasificacion decided).

## Next ideas
1. Scorers + line-ups + referees of the 1967 and 1968 finals and the Nacional 1968 playoff decider (printed on the same pages).
2. es Wikipedia season pages for a second source on the 1967/1968 Metropolitano (attendances, venues) and the Nacional 1968 rounds.
3. Resolve "Huracan (CNQ)" and "Atletico de la Juventud" (Regional runners-up) against Regional pages (argint67/argint68).

## Fold (RB3-ARG67R, 2026-12-09)
- `incoming/RB3-ARG67R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
