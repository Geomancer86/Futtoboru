# R-903: Mexico 1968-69 and 1969-70, Chile 1971 and 1972 (continues R-899 and R-895)

Sources: RSSSF `tablesm/mex69.html`, `tablesm/mex6970.html`, `tablesc/chile71.html`, `tablesc/chile72.html`. Every page was read through the fetch tool's summary (a small model), in blocks of 6 to 9 rounds, each round's match count and every pair of clubs (each ordered pair once) checked by script. Tables were compared with the rows by script; each club that differed was re-read once. No row was changed to fit a table. es Wikipedia was NOT read as a cross-check (time limit).

Page deviation: the brief names `mex70.html`; that page is the Torneo Mexico 70 (not staged). The 1969-70 league season is on `mex6970.html`, which was used. Competitions `campeonato-de-primera-fuerza-mexico` (`_mexico`) and `chilean-primera-division` (`_chile-pro`).

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Mexico 1968-69 | 16 | 240 (+3) | 16/16 -> 16/16 | 0 |
| Mexico 1969-70 | 16 | 240 (+1) | 10/16 -> 10/16 | 2 entries (6 clubs: Cruz Azul, Leon, Irapuato, UNAM; America, Pachuca) |
| Chile 1971 | 18 | 306 (+1) | 18/18 -> 18/18 | 0 |
| Chile 1972 | 18 | 305 | 16/18 -> 16/18 | 1 entry (Union Espanola, Union San Felipe) |

## Mexico
- **1968-69:** 30 rounds of 8, printed 14 Mar 1968 to 2 Mar 1969 (no years printed, so match dates are blank and the printed date is in each note, as in R-899). Tournament suspended 16 Sep to 8 Nov for the Olympic Games (printed). Cruz Azul champions (44). Four matches printed first without a score and played later are staged once with the later printed date in the note: round 12 America v Necaxa (suspended by storm 20 Jun, played 26 Jan), round 16 UNAM v Cruz Azul (postponed 1 Aug, rescheduled 13 Aug in Estadio Azteca, played 10 Sep), round 19 Veracruz v Necaxa (suspended by rain 8 and 9 Sep, played 15 Dec), round 21 UNAM v Laguna (postponed 7 Nov, played 8 Nov). Two matches suspended with the result standing (Nuevo Leon v Laguna at 83 minutes, Guadalajara v Leon at 75 minutes) are staged as printed. Relegation play-off Oro v Nuevo Leon (1-1 aet 6 Mar, replay 2-2 aet 9 Mar, second replay 1-0 13 Mar; home side not printed, first-listed as home) is in the playoff file: Nuevo Leon relegated, Torreon promoted. Table equals the rows for all 16.
- **1969-70:** 30 rounds of 8, 5 Jun to 28 Dec (years not printed). Guadalajara champions (45); Cruz Azul and Veracruz level on 39, play-off for second place Cruz Azul 3-3 Veracruz aet, 3-2 on penalties (Estadio Azteca, printed Jan 4) in the playoff file; Zacatepec promoted; relegation suspended (Laguna was to meet the worst club of Mexico 70, series cancelled). Round 6 Guadalajara v America suspended at half time by rain 12 Jul (2-0), played 13 Jul (45 minutes left): staged once. Round 26 Guadalajara v Monterrey suspended at 72 minutes (4 Monterrey players sent off), result stood. **Points deduction:** Pumas UNAM 4 points deducted (6 Aug, irregular registration of Juan Armenta): the matches v Cruz Azul (round 4, 1-1), Irapuato (round 5, 2-1) and Leon (round 7, 3-3) are printed "match awarded to" the opponent. They are staged as decided on points without goals (printed score and credited side in the note); the table row note says "deducted". The page says the goals were not deducted and the table counts them: exception (4 clubs). Results and points equal the table with the awards applied. America (49 GA printed, rows 48) and Pachuca (49 GA printed, rows 50): both re-read verbatim (30 lines each), identical: exception.
- New clubs: `cd-laguna-torreon` ("Laguna", also the club promoted in 1967-68 per R-899; not merged with `santos-laguna`) and `cd-torreon-mexico` ("Torreon", promoted after 1968-69; a separate club from Laguna as both are in the 1969-70 table). All other clubs are existing ids as in R-899 (Monterrey = `monterrey-mexico-1956`, Nuevo Leon = `nuevo-leon-mexico`).
- Left over: es Wikipedia cross-checks; Torneo Mexico 70 (`mex70.html`) and the 1969-70 Segunda Division on `mex6970.html` not staged.

## Chile (no dates, round in each row note, 2-1-0, no bonus points printed on either page)
- **1971:** 18 clubs, 34 rounds of 9, 306 rows; table equals rows for all 18. Union San Felipe champions (46), Lota Schwager 2-1 Audax Italiano in the relegation play-off (no date or venue printed, home not printed: first-listed as home), Audax relegated, Naval promoted. The Second Division is not staged. Union San Felipe = existing `union-san-felipe`.
- **1972:** 18 clubs, 34 rounds, **305** rows; Colo Colo champions (52), Everton relegated, Palestino promoted. Round 17 prints nine lines in which Universidad Catolica appears twice (2-0 Union San Felipe and Green Cross 1-0 Universidad Catolica) and Union Espanola not at all; the first of those lines repeats the round 25 pair (Universidad Catolica 1-1 Union San Felipe) and is not staged (re-read once verbatim: same). The first-half Union Espanola v Union San Felipe match is not printed, so those two clubs differ from the table (34 played printed, 33 in the rows): exception. Naval = existing `deportes-naval`.
- Left over: Chile 1971 Second Division; first-phase tables of earlier Chile seasons (see R-895).

## Seasons and exceptions
- Created minimal: `seasons/1968-69`, `1969-70` (countries mexico, edition in each); `seasons/1971`, `1972` (shape of 1970, Chile calendar only, edition in each). Existing `squads.json` untouched.
- `clubs.json`: 2 new (`cd-laguna-torreon`, `cd-torreon-mexico`).
- `table_exceptions_R-903.json`: 3 entries, all kind conflict.

## Fold (R-903, 2026-12-06)
- `incoming/R-903/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1968-69/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1969-70/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
