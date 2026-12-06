# R-880: Mexico 1952-53..1954-55, Paraguay 1951-1955

Every page was read through the fetch tool's summary (no raw page), so a score may be misread. Each difference between a table and its rows would be filed as an exception, not corrected.

## Mexico (RSSSF mex53, mex54, mex55)
- **Each season:** 12 clubs, 22 rounds, 132 rows; **all three tables equal the rows** (P, W, D, L, GF, GA, points at 2-1-0).
- **Dates:** a round that prints one date gives it to its matches (1952-53 round 1 only). Other rounds print a date per match or per group; match dates are left blank and the dates are in the note. In 1954-55 a match without a date line of its own is marked as listed under the previous date header (rounds 5 and 9-22; the fetched summary did not say which two round 7 matches share a line, so none is marked there).
- **Postponed matches:** staged once, as the later played match. Block matches carry their own printed date (1952-53: Marte v Zacatepec [Oct 1], Atlas v Puebla [Dec 18], Atlante v Leon [Dec 21]). Storm or rain postponements replayed inside their round (1952-53 rounds 2, 16, 17; 1953-54 round 9) are staged as the replayed line, the note says this is the lane's reading.
- **Suspended matches:** 1952-53 round 6 America v Leon (suspended at 45 minutes, Leon 0-1; the line of the next day prints 0-2) and 1953-54 round 12 Marte v Tampico (suspended at 56 minutes, 1-3; the next day's line "33 minutes left played" prints 3-4). Each is staged once with the printed final score, the note starts "continuation".
- **1953-54:** the page prints a notice that the tournament was suspended from 12 Dec to 12 Jan 1954 for the visit of Independiente Santa Fe and Gremio.
- **1954-55:** the last two (Atlante, Marte) played a promotion tournament with Zamora, Cuautla and Queretaro (10 matches) staged in `results_1954-55_mexico_playoff.csv`; Atlante stayed, Marte was relegated (printed). The page text under the second-division table says "Promoted: Atlas, Zamora and Cuautla", which does not fit; noted, not decided.
- **Champions (printed):** Tampico 1952-53, Marte 1953-54, Zacatepec 1954-55. Relegated: La Piedad, Atlas, Marte.
- **Club ids:** existing ids reused, including deportivo-toluca (record matches its debut 9 Aug 1953, 2-1 v Atlante), deportivo-irapuato and queretaro-fc (founded 1950 per its record; same country and tier, reused on that context and not on name alone). New: la-piedad-mexico, zamora-fc-mexico, cuautla-mexico (city, founding and ground not printed).
- **Not staged:** second division, cups, scorers (round 11 and 19 lines print scorers, not used).

## Paraguay (RSSSF parahist, points-only)
- **No result rows** for any season. Sources read: parahist only (es Wikipedia season pages not fetched in this lane).
- **1951:** 11 clubs, 20 played, 220 points fit 110 matches. Sportivo Luqueno 29, no champion label printed; Sport Colombia last, "Relegated" (id reused from the Fernando de la Mora club, promoted from the Segunda in 1950 per its record).
- **1952:** 11 clubs, no played column. Presidente Hayes 28; San Lorenzo last, "Relegated". Guarani's 15 points are printed "[inferred]" (exception).
- **1953:** 11 clubs, 20 played. Sportivo Luqueno 29; General Genes last, "Relegated" (new club general-genes-paraguay, city not printed).
- **1954:** 11 clubs, 20 played. Cerro Porteno 32; River Plate and Atlantida "Relegated". Nacional printed 22 points on a row after two 19-point rows sharing position 5; the points sum to 223, not 220, so 22 is probably a misprint of 19. Kept as printed (exception). The page says Rubio Nu was not promoted because the top flight was cut to nine clubs.
- **1955:** 9 clubs, aggregate table with W-D-L and goals (top five include the 4-match second phase, 20 played; the rest 16). Libertad champions (printed, 32 points). San Lorenzo "Relegated"; Nacional bt Sportivo Luqueno in a 3-leg relegation playoff, no scores printed, so no playoff file. The second-phase goals sum to 38-37 while the page notes +1 (exception); Bes 96 points (37, 29, 29, 25, 19) differ from the printed ones, in the row notes.
- **Positions:** a tie keeps the same position number for each tied club, as printed.

## Exceptions (`table_exceptions_R-880.json`)
Paraguay 1952 (Guarani), 1954 (Nacional, Sportivo Luqueno, Presidente Hayes), 1955 (five second-phase clubs). None for Mexico.

## Gaps
- Paraguay results, scorers and the 1955 relegation playoff legs are not printed by parahist; es Wikipedia season pages were not read.
- Mexico dates are blank in most rounds (see above).

## Fold (R-880, 2026-12-06)
- `incoming/R-880/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952-53/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953-54/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1954-55/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
