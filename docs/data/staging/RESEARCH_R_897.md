# R-897: Paraguay 1963-1965, Mexico 1965-66 and 1966-67 (continues R-893 and R-894)

Sources: RSSSF `tablesp/para63.html`, `para64.html`, `para65.html`; `tablesm/mex66.html`, `mex67.html`. Every page was read through the fetch tool's summary (a small model, which will not quote verbatim), in blocks of 6 to 8 rounds, with every round's match count checked (5 per round Paraguay 1963 and 1964, 4 per round 1965, 8 per round Mexico). Rows and tables were compared by script. es Wikipedia was NOT read as a cross-check (time limit). Competitions `paraguayan-primera-division` (`_paraguay`) and `campeonato-de-primera-fuerza-mexico` (`_mexico`). Points 2-1-0. Match dates are blank where a round prints several dates (the printed date block each match sits under is in the row note); matches with their own printed date (replays, postponed, continuations) carry it.

| League, season | Clubs | Rows (+ playoff) | Clean before / after re-read | Exceptions (clubs) |
|---|---|---|---|---|
| Paraguay 1963 | 11 | 110 (+3 playoff) | 11/11 -> 11/11 | 0 |
| Paraguay 1964 | 10 | 90 | 10/10 -> 10/10 | 0 |
| Paraguay 1965 | 9 | 72 (+5 playoff) | 7/9 -> 7/9 | 2 (Rubio Nu, Nacional) |
| Mexico 1965-66 | 16 | 240 | 14/16 -> 14/16 | 2 (Guadalajara, Necaxa) |
| Mexico 1966-67 | 16 | 240 | 16/16 -> 16/16 | 0 |

## Paraguay
- **1963:** Cerro Porteno champions. Round 3 River Plate v Sol de America abandoned at 0-0 in 56 minutes: staged once as the 28 Aug replay (own date). Playoff against 11th place Sportivo Luqueno v Tembetary (4-4, 2-2, 3-1; Dec 19, Dec 23, Jan 12 1964) in `results_1963_paraguay_playoff.csv`; Tembetary relegated. The promotion/relegation playoff Rubio Nu v Sportivo Luqueno (2-1, 1-1) is not staged (Rubio Nu not a participant). Rubio Nu then plays 1964.
- **1964:** Guarani champions, Sol de America relegated. Round 4 Sol de America v Nacional is printed under its own date (Jul 20), kept as a normal row. The Libertad v Sportivo Luqueno relegation playoff (Sportivo Luqueno not a participant) is not staged.
- **1965:** nine clubs, one bye each round. Guarani and Olimpia tied on 23 points: championship playoff (Jan 9, 16, 23 1966; Olimpia champions) and the San Lorenzo v Presidente Hayes relegation playoff (Dec 23 and 30; tied on promedio, Presidente Hayes relegated) in the playoff file. Round 15 Rubio Nu v Nacional abandoned at 1-2 in 73 minutes after incidents; the remaining 17 minutes were fixtured for Dec 9 but Nacional did not show; the printed footnote says the win and 2 points were awarded to Rubio Nu, the goal records not changed. Staged once, 9 Dec, as a continuation row without goals (award rule, printed score and credited side in the note), so the rows differ from the printed table for Rubio Nu and Nacional (exception). Round 10 prints two dates (Oct 30, Oct 31) in a way the summary could not assign; the round note carries both.
- Not staged: Copa Asuncion, Segunda and Tercera, Interligas, Copa Republica, topscorers.

## Mexico
- **1965-66:** 30 rounds, 27 May to 19 Dec 1965. America champions, Zacatepec relegated, Nuevo Leon promoted. Own-date rows: America v Ciudad Madero (suspended by rain 26 Aug, replayed 27 Aug), UNAM v Oro (suspended by rain 9 Sep, 10 Sep), Atlante v Irapuato (rain 23 Sep, 24 Sep), Monterrey v Zacatepec (suspended at 1-1 in 65 minutes by electric failure 25 Sep, 25 minutes played 26 Sep, printed 2-1; one row as a continuation). Table equals rows except Guadalajara GA (printed 33, rows 34) and Necaxa GA (printed 42, rows 40). Both clubs' 30 lines re-read once verbatim (via the summary): equal to the staged rows; nothing changed; exception filed.
- **1966-67:** 30 rounds, 21 Jul 1966 to 19 Feb 1967. Toluca champions, Ciudad Madero relegated, Pachuca promoted (not a participant). Own-date rows: Veracruz v Toluca (postponed, 31 Aug), Ciudad Madero v Atlante (tropical storm Ines, 16 Oct), Necaxa v Veracruz (postponed by rain 12 Jan, 14 Jan), Atlas v UNAM (12 Jan, 17 Jan). Round 6 prints one date block as "Aug 20" between Aug 27 and Aug 31 (quoted as printed, probably a typo; dates are blank). Table equals the rows for every club; the summary of the table gave Oro 13 losses, which does not fit 30 played and 27 points, so the table row has 12 (equal to the rows) and the note says so. Stadium remarks (Estadio Azteca, Ciudad de los Deportes, opening of Estadio Leon 16 Oct) are in the row notes.

## Clubs
Existing ids: Paraguay `olimpia-asuncion`, `nacional-asuncion`, `river-plate-asuncion`, `cerro-porteno`, `guarani-asuncion`, `libertad-asuncion`, `presidente-hayes-asuncion`, `sol-de-america-asuncion`, `san-lorenzo-paraguay`, `sportivo-luqueno`, `atletico-tembetary-paraguay`, `club-rubio-nu` (printed "Rubio Nu"); Mexico the ids of R-894 (`ciudad-madero-mexico`, `cruz-azul`, `cd-veracruz`, `pumas-unam`, ...). New (clubs.json): `nuevo-leon-mexico` (printed "Nuevo Leon", Monterrey; not merged with `monterrey-mexico-1956`).

## Seasons and exceptions
- `seasons/1963`, `1964`, `1965`, `1965-66`: existing content kept, one edition added each; `seasons/1966-67` created minimal with its edition.
- `table_exceptions_R-897.json`: Paraguay 1965 (Rubio Nu, Nacional), Mexico 1965-66 (Guadalajara, Necaxa).

## Left
- es Wikipedia cross-check of the five tables (not done), Segunda divisions and cups not staged.

## Fold (R-897, 2026-12-06)
- `incoming/R-897/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1966-67/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
