# RB3-ARG-COACH: head coaches of Argentine Primera clubs, 1965-72 (D85)

## Sources read
- Main: the AFA "Futbol Argentino: Cronicas y Estadisticas, 1a Division" PDFs 1965-1972 on historical-lineups.com
  (`https://www.historical-lineups.com/wp-content/uploads/2019/11/<year>.pdf`, plain fetch, text layer read by script with PyMuPDF word
  boxes, two columns per page). Every match prints `DT: <name>` for both sides; each club-year was reduced to spells.
  Citations are `#page=N` of the PDF (first and last page of the spell).
- Second read (es Wikipedia "Anexo:Entrenadores del ..." lists) for 9 clubs only: Boca Juniors, River Plate, Independiente, Racing Club,
  San Lorenzo, Rosario Central, Newell's Old Boys, Lanus, Estudiantes (LP). These lists print mostly years; no appointment dates beyond Boca's.
- RSSSF, other club lists: not read this batch (time).

## Method and file shape
- Develop stores a club's coach as `manager` in `seasons/<s>/squads.json` plus `staff/anchors.json` rows (season-1965); there was no
  coach-spell file, so `club_coaches_1965-72.json` is new: one row per spell (club, person, nameAsPrinted, from, to, matches, dateBasis,
  quote, source, confidence, notes).
- **from/to are the first and last round date in which the chronicle prints him as DT, not appointment or departure dates.** The chronicle prints
  no DT for the pre-season or for rounds it leaves blank (the DT field is missing in 79 club-matches).
- Names were clustered per club (same surname within one edit, first initials compatible; spelling variants D'Amico/D' Amico, Trigili/Trigilli,
  Lopes/Lopez merged). A man printed in a few matches inside another man's run (two matches or fewer) stays inside the run and is
  listed in the row's notes ("other DTs printed in between"); that includes the 1971 Metropolitano/Nacional overlap, where two tournaments ran in
  parallel and the printed DT sometimes differs by tournament. "Subcomision de Futbol" prints are no-coach gaps and have no row.
- Joint DTs printed as `A - B` (Banfield 1971 Lopez/Cavallero; Velez 1969 Allegri/Bermudez; Juventud Antoniana 1971) give each man a row and a note.
- Identity: no name matching across clubs. A man gets a NEW person `<name>-<club id>-coach` unless develop already has a non-generated person
  who is a manager of that club in a develop squad or staff anchor with the same surname and first initial (38 spells reuse such ids,
  no new person for them). Births: none from non-Wikidata pages printing a full date were read, so every new person is on the 1865 placeholder.
- Confidence: `sourced` = the AFA chronicle and the es Wikipedia list agree (club-listed man, overlapping years); `differs` = Wikipedia
  lists him at the club in other years only; `unverified` = chronicle only (all clubs outside the 9 above, and short spells the Wikipedia lists omit).

## Gaps and notes
- Printed spelling variants of one man at a club (Doval: "Francisco" in round 1, "Florencio" after; PLAN/RP-ARG65M2 left it undecided) are one spell here.
- Racing (Cordoba) and Sportivo Guzman 1967 (Promocional) print no DT: no rows. Nacional/Promocional-only clubs with fewer than 13 matches printed are absent.
- Wikipedia-only names (no chronicle match at the club): Newell's Sergio Palme 1969 (chronicle prints Zof, Miralles, Galan), Juan Carlos Montes 1972,
  Racing Ataulfo Sanchez / Jose Della Torre 1971, Estudiantes Mareque 1972: not rows.
- The 1966 PDF round dates carry no tournament separation; a few playoff/reclassification dates inherit the last "FECHA" heading date.
- Clubs covered: 50 club ids (18 + Colon, Quilmes, Deportivo Espanol, Union, Tigre, Almagro, Los Andes, Defensores de Belgrano, Nueva Chicago,
  Deportivo Moron and the Nacional interior clubs printed 1967-72).

## Next
1. Second reads for the 41 other clubs (es Wikipedia coach annexes, one per club; RSSSF).
2. Births for the 341 new persons (non-Wikidata pages printing a full date).
3. Fold into `staff/anchors.json` style in-season changes for 1965 (develop has 1965 only).

## Re-key (PM fix, B3 handover)
The 38 spells that reused develop person ids (27 persons) now each have a NEW person `<name>-<club id>-coach` in people.json (368 persons) with `possibleSameAs` = the develop id (same club, same printed name; not linked: no printed link).

## Fold (RB3-ARG-COACH, 2026-12-09)
- `incoming/RB3-ARG-COACH/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 368 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/club_coaches_1965_72_RB3-ARG-COACH.json`: 461 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): new kind with no staging target: spells stay in proposed/club_coaches_1965_72_RB3-ARG-COACH.json (461 rows, verbatim; the fold tool used to collapse a new proposal list to one row per club, fixed in tools/data/staging.py with a test), the 368 coach persons fold into people.json (0 id clashes).
