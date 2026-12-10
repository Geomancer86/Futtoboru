# RB3-ARG-MATCHDAY: match facts of every Argentine Primera match, 1965-72

## Already stored before this batch (grepped develop gamedata, docs/data/staging, origin/research staging)
- `incoming/RB3-ARG65SC/proposed/referees_1965_72_RB3-ARG65SC.json` (3,683 matches): season, tournament, stage, zona, fecha, fecha header date, club ids, goals, referee (by name-merged 1865-placeholder ids). No ground, crowd, receipts or page per match.
  It is the older, UNFOLDED batch (name-matched referee ids, one man across years); this batch does not use its referee ids. Its match list was only used to take club ids (all 3,683 rows re-found by printed names and goals).
- `docs/data/attendance_1965-66.csv`: English league home averages only. `core/era/atmosphere.json`, `official_seasons.json` hold no Argentine per-match crowd or receipt data.
- Nothing else stores referees, crowds or receipts per Argentine match.

## Source
AFA "Futbol Argentino: Cronicas y Estadisticas - 1a Division - <year>" PDFs, `https://www.historical-lineups.com/wp-content/uploads/2019/11/<year>.pdf` (1965..1972; plain GET, no bot check; same PDFs as the RB3-ARG*SQR lanes).
Text by `pdftotext -raw -enc UTF-8` (matches in order; team line, XI, `ARBITRO:` line, `CANCHA:` line, goals) plus `pdftotext -layout` only for the fecha header dates (raw mode garbles `(23 de marzo)` in 1968: "(3" / "3 de marzo)"). Parsed by script (scratch, not committed): a match = the two team lines before an `ARBITRO:` line (home first).
Page = the printed page number in the PDF header = the PDF page index (`#page=N` in `source`).

## Files
- `match_facts_1965-72.csv`: 3,697 rows, one per match, `confidence: unverified` (one read). Columns: id, season, competition, tournament, stage, zona, fecha, date (ISO), dateAsPrinted, dateSource, homeClubId, awayClubId, homeAsPrinted, awayAsPrinted, homeGoals, awayGoals, groundAsPrinted, refereeId, refereeAsPrinted, attendance, attendanceAsPrintedLabel, receiptsPesos, source (`...pdf#page=N`), confidence, notes.
- `people.json`: 176 referee Persons `<name>-referee-<year>`, born the 1865 placeholder, `confidence: placeholder` (as the other B3 squad batches), role in `notes`.

## What is printed, by year
Matches per year: 1965 306, 1966 380, 1967 511, 1968 514, 1969 481, 1970 469, 1971 541, 1972 495. Every match prints a referee and has a date.
| Year | Crowd (ENTRADAS) | Receipts (RECAUDACION, pesos) | Matches with neither |
|---|---|---|---|
| 1965 | none | all 306 | 0 |
| 1966 | none | none | 380 (no crowd, no receipts in the whole year) |
| 1967 | 365 (Metropolitano 245, Nacional 120) | 56 (the 56 Promocional matches only) | 90 (all Reclasificatorio) |
| 1968 | 368 (Metropolitano, Nacional) | none | 146 (Reclasificatorio 90, Promocional 56) |
| 1969 | 399 | none | 82 (Reclasificatorio 78, 4 others) |
| 1970 | 412 | none | 57 (Reclasificatorio 48, 9 others) |
| 1971 | 540 | none | 1 |
| 1972 | 478 | none | 17 (Reclasificatorio 15, 2 others) |
- The crowd label is `ENTRADAS: n` (entradas, tickets), stored as `attendance` with `attendanceAsPrintedLabel=ENTRADAS`; the books never print the word "publico". 1970 prints one `ENTRADAS:` with no figure (left empty).
- `RECAUDACION: $ n` is in pesos moneda nacional (the 1965 figures use dots as thousands separators, 1967 none); stored as an integer.
- Ground: only a `CANCHA:` line is printed, and only when the match was NOT at the home club's own ground (neutral or borrowed ground: 537 matches; 1965 20, 1966 8, 1967 69, 1968 75, 1969 109, 1970 83, 1971 95, 1972 78). `groundAsPrinted` is empty when none is printed: the ground is then not stated by the source (home ground is not inferred here).
- Date: the fecha/stage header date as printed, replaced by the `(Se jugo el D de mes)` note when one precedes the match (549 matches, `dateSource=played-on note`; 3,148 are header dates, so some may have been played on another day). Interzonal rows inherit the fecha header date unless a note is printed. The year is the season year (no year printed except 2 "de diciembre de N" notes).

## Referees (identity rule)
Each printed name is a NEW Person per season: 176 records over 1965-72 (20, 18, 22, 22, 20, 26, 25, 23 per year); no matching across seasons, to players or to the 65SC referee ids; no Wikidata. Same name in two seasons = two records.
Spelling variants merged WITHIN a season only (printed spelling kept per match in `refereeAsPrinted`, listed in the person's `notes`), 8 variant spellings, 45 matches:
- 1967: Angel Norberto Coerezza (15) into Angel Norberto Coerezza with accent (24); Jorge Anibal Alvarez (13) into Jorge Anibal Alvarez with accent (16); Aurelio D. Bossolino (1) into Aurelio Domingo Bossolino; Miguel F. Comesana (1) into Miguel Francisco Comesana; Guido Nicolas V Guazzardi (1) into Guido Nicolas Guazzardi.
- 1968: Angel Norberto Coerezza (5) into the accented form; Juan Carlos Angel Rodriguez (8) into the accented form.
- 1971: Juan Carlos Cazayous (1) into Juan Carlos Casayouz (13) (same given names, one-letter variant).
Not merged (different men, as printed): Duval vs Roberto Goicoechea (both every year 1965-67), Atilio / Oscar / Sergio Garcia (1970-72). Short forms in 1965 ("Luis Spinetto", "Angel Coerezza") are their own records for that season (1965 prints them throughout, no full-name variant that year).

## Club ids
Taken from the RB3-ARG65SC match list by printed name and goals (3,683 of 3,697 rows). 14 Don Orione (Barranqueras, Chaco) matches of the 1971 Nacional that list omits are added (the 65SC parse had 527 of 541 matches in 1971): club `don-orione-barranqueras` (staged; a second staged record `don-orione-resistencia` and the `don-orione-chaco` resolution may be the same club: not judged here). Seven interior clubs had a null id in 65SC and get the staged id of the same printed name and town: Huracan (Corrientes) `huracan-corrientes` (its CNQ identity is only PROBABLE per RES-ARG-CLUBRES), Huracan (Comodoro Rivadavia), Guarani A. Franco (Posadas) `guarani-antonio-franco-posadas`, Juventud Antoniana (Salta), Independiente (Trelew), Bartolome Mitre (Posadas), and Atletico de la Juventud (San Juan) `atletico-de-la-juventud-alianza-san-juan` (printed without "Alianza": a name variant, same 1967 Nacional entrant; check at promotion).

## Spot check
34 rows drawn at random (seed 21) and compared by hand with the page text (raw and layout): team names, goals, referee, ENTRADAS/RECAUDACION, CANCHA, and the header date or "Se jugo" note that applies. 34 of 34 agree (e.g. 1965 p4 Independiente 1-1 Boca, $ 3.950.000; 1967 p60 San Martin (Mendoza) 2-1 San Lorenzo, ENTRADAS 5747, CANCHA Godoy Cruz; 1971 p107 San Martin (Tucuman) 1-1 San Lorenzo dated 12 Oct from the 2a fecha header, the "14 de octubre" note on that page belongs to another match). Two script faults found and fixed before the final build: lowercase "y/de/la" inside team names (Gimnasia y Esgrima, Atletico de la Juventud) and one line holding both `ARBITRO:` and `CANCHA:` (1971 p145). Not checked: every date of an interzonal/final inherited from a header; ISO dates all parse, all in the season year, weekdays Sun 2,552, Sat 315, Wed 297, Fri 231, Thu 147, Mon 81, Tue 74.
Not run: validate_staging.py (stalls on this machine); both JSON/CSV files load with python `json.load` / `csv` in UTF-8.

## Gaps and next
- 1966 prints no crowd or receipts; Reclasificatorio/Promocional (1967-72) print none or receipts only; ground of home matches is not printed.
- Dates of matches with no note are the header date (could differ by a day or two); a second read (RSSSF, es.wikipedia fecha tables) would lift `unverified`.
- Next: the Primera B/C/D and Copa matches are not in these PDFs; a second read of crowds from press (El Grafico) is not online.

## Fold (RB3-ARG-MATCHDAY, 2026-12-09)
- `incoming/RB3-ARG-MATCHDAY/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 176 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): new kind with no staging target: match facts stay a CSV (match_facts_*_RB3-ARG-MATCHDAY.csv); the referee persons fold into people.json (0 id clashes).
