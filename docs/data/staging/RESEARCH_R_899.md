# R-899: Sao Paulo 1968-1970, Mexico 1967-68 (continues R-896 and R-897)

Sources: RSSSF Brasil `tablessz/sp1968.htm`, `sp1969.htm`, `sp1970.htm`; RSSSF `tablesm/mex68.html`. Every page was read through the fetch tool's summary (a small model that will not quote verbatim, so each block was requested as CSV lines), in blocks, with every round's match count and every pair of clubs checked by script (each pair twice). Rows and tables were compared by script; each club that differed was re-read once (its lines, as printed) and every difference left is an exception, not a correction. pt Wikipedia and es Wikipedia were NOT read as cross-checks (time limit). Competitions `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf`) and `campeonato-de-primera-fuerza-mexico` (`_mexico`). RSSSF heads the SP goal columns "GA GF"; the values are GF then GA in all three pages (totals check).

## Sao Paulo (club ids as R-887/R-890/R-896)
| Season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| 1968 | 14 | 182 | 7/14 -> 7/14 (Guarani equals rows plus award) | 6 (Ferroviaria, Portuguesa, XV de Novembro, Palmeiras, Juventus, Comercial) |
| 1969 | 14 | 182 (+5 playoff) | 7/14 -> 7/14 | 7 (Santos, Ferroviaria, America, XV, Botafogo, Sao Bento, Paulista) |
| 1970 | 10 | 90 | 8/10 -> 8/10 | 2 (Sao Bento, Botafogo) |

- **1968:** 28 Jan to 3 Jul, two turnos; Santos champions, Comercial relegated. 29 Jun Guarani 1-1 Palmeiras: points awarded to Palmeiras (Guarani used an ineligible player), staged without goals, printed score in the note. Six matches are printed "postponed from 1st turno" (noted).
- **1969:** 26 Jan to 27 Jul. The page prints Group A and Group B tables of seven clubs, each club with 26 games (the whole league); staged as one table of 14 (position = order by points, the printed group position in the note). Turno Final of Santos, Palmeiras, Sao Paulo, Corinthians (Santos champions) in `results_1969_sao-paulo-lpf_playoff.csv`: five rows; Corinthians 1-3 Santos (8 Jun) is printed in the league list as well and staged once, in the league file. Page remarks [2-0?], [1-0?], [1-2?], [2-0?], [19/Mar?], [03/Jul?], [06/Jul?] are in the row notes; scores as printed. The new club `paulista-futebol-clube-1969` (printed "Paulista", no city) is in clubs.json.
- **1970:** 28 Jun to 13 Sep, 10 clubs, two turnos, Sao Paulo champions. The 11-club preliminary qualifying table (no matches printed) is not staged.

## Mexico
| League, season | Clubs | Rows | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Mexico 1967-68 | 16 | 240 | 16/16 -> 16/16 | 0 |

- **1967-68:** 30 rounds of 8, 6 Jul 1967 to 28 Jan 1968, read in four blocks (rounds 1-8, 9-16, 17-24, 25-30), every round's match count checked. Toluca champions (44), Morelia relegated, Pachuca promoted in, Laguna promoted (not a participant). Round 8 Monterrey v Leon (suspended by rain 26 Aug, printed without a score, then 1-2 on 27 Aug) and round 12 Monterrey v Nuevo Leon (postponed by storm 23 Sep, played 24 Sep, 2-4): each staged once with its own date. Round 15 Oro 0-3 Toluca carries the printed remark that Oro protested over four foreign players (not punished, 1 Nov). Table equals the rows for all 16. Pachuca = existing `cf-pachuca`; Nuevo Leon = `nuevo-leon-mexico`, Monterrey = `monterrey-mexico-1956`.
- **Left over (time limit):** Mexico 1968-69 (`tablesm/mex69.html`) and 1969-70 (`mex70.html`, with the short Torneo Mexico 70); es Wikipedia cross-checks of Mexico, pt Wikipedia cross-checks of Sao Paulo 1968-1970.

## Seasons and exceptions
- `seasons/1967-68` created minimal with its edition (`countries` mexico).
- `seasons/1968`, `1969`, `1970`: existing content kept (Chile, Rio), one Sao Paulo edition added each; the Brazil calendar opens/closes now cover the Sao Paulo dates.
- `table_exceptions_R-899.json`: Sao Paulo 1968 (6 clubs), 1969 (7), 1970 (2).

## Fold (R-899, 2026-12-06)
- `incoming/R-899/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1967-68/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
