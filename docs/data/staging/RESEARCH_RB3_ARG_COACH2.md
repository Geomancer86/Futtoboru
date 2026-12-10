# RB3-ARG-COACH2: head coaches of Argentine Primera clubs, 1973-80 (D85)

Same method, file shape and rules as RB3-ARG-COACH (1965-72). Files: `club_coaches_1973-80.json` (one row per spell), `people.json` (new persons only).

## Sources read
- Main: AFA "Futbol Argentino: Cronicas y Estadisticas, 1a Division" PDFs 1973-1980 on historical-lineups.com
  (`https://www.historical-lineups.com/wp-content/uploads/2019/11/<year>.pdf`, plain GET, text layer read with PyMuPDF). Every match prints
  `DT: <name>` for both sides; 9,435 DT prints were reduced to spells. Citations are `#page=N` of that year's PDF (first and last page of the spell).
  The 1977 volume holds Jan 1978 rounds and playoffs, the 1978 volume Jan 1979 (dates printed with the year, e.g. "4 de enero de 1978").
- Second read: es Wikipedia coach annexes for 11 clubs only: Boca Juniors, River Plate, Independiente, Racing Club, San Lorenzo, Rosario Central,
  Newell's Old Boys, Lanus, Estudiantes (LP), All Boys, Gimnasia y Esgrima (LP). Other annex titles tried returned 404 (Huracan, Velez, Ferro, Argentinos,
  Banfield, Platense, Chacarita, Colon, Union, Talleres, Belgrano, Instituto, Atlanta, Quilmes, Temperley, Atletico Tucuman, San Martin T), one try per guessed title.
  The lists print mostly years: a spell is `sourced` when a list row names the man (first name + surname) with a year inside the spell's years.

## Method
- from/to = first and last round date in which the chronicle prints him as DT (`dateBasis`), not appointment or departure dates. The round date is the heading date of the
  "N FECHA (d de mes)" block (the "(Se jugo el ...)" notes are ignored); playoff headings use their own printed date.
- Names are clustered per club (same surname within one edit, compatible first initials; spelling variants merged and listed in notes, e.g. D'Accorso, Trigili/Trigilli,
  Delacha/Dellacha, Pastor/Pascual Acosta Barreiro). A man printed in two matches or fewer inside another man's run stays inside the run, listed under
  "other DTs printed in between". A spell is split when more than 250 days pass between two of his printed matches.
- Joint DTs printed `A-B` (Banfield and Quilmes Lopez-Cavallero, Ferro Oscar Lopez-Oscar Cavallero, Velez Cielinski-Montano-Bermudez, Temperley Iturrieta-Borgogno,
  Racing Cejas-Zavagno, Atlanta Nuin-Rocha, Velez Correa-Troncoso-Tagliani, Velez Romero-Violi, Tucuman Corvalan-Granero) give each man a row; a part printed as a surname only stays a surname-only person.
- "Subcomision de Futbol" prints are no-coach gaps: no row.
- Identity (PLAN B3 HANDOVER): each coach is a NEW person `<name>-<club id>-coach-1973-80`, never linked to a player, no Wikidata, no name matching, births on the 1865 placeholder.
  Where develop or RB3-ARG-COACH holds a man with the same surname (within one edit) and first name at the same club, the candidate id is kept in `possibleSameAs` (people.json and row notes) and NOT reused: no printed link.
- Confidence: `sourced` = chronicle + es Wikipedia list row with an overlapping year (two reads); `differs` = the list prints him at the club in other years only;
  `unverified` = chronicle only (every club outside the 11 above, and men the lists omit, mostly short spells).

## Counts
- 528 spells, 65 clubs, 263 club-seasons (club + yearbook year) with a printed DT.
- Confidence: 63 sourced, 17 differs, 448 unverified.
- Persons: 410 new (`people.json`), 0 reused; 95 spells (59 persons) carry a `possibleSameAs` candidate.

## Gaps and notes
- Club ids: `circulo-deportivo-nicanor-otamendi` has no club record (id is a stub); `atletico-concepcion-tucuman` for "Atl. Concepcion (Banda del Rio Sali)" rests on name and town only;
  `quilmes-club` follows RB3-ARG-COACH (the SQ batches use `quilmes-cricket-club`); `racing-cordoba-1965`, `san-lorenzo-mar-del-plata-1965`, `altos-hornos-zapla-palpala`,
  `club-atletico-tucuman` are the ids the SQ batches use.
- The DT field is blank in some matches (no row); the chronicles' printed spelling varies (e.g. Pastor/Pascual Acosta Barreiro) and is kept in notes.
- Single-match and two-match spells are real prints (interim or caretaker, or a printing slip) and stay `unverified`.
- Not covered: clubs that only appear in a Nacional with no printed DT, and pre-1973 rounds.

## Next
1. Second reads for the other 54 clubs (other annex titles, RSSSF, club history pages).
2. Births for the new persons from non-Wikidata pages printing a full date.

## Fold (RB3-ARG-COACH2, 2026-12-09)
- `incoming/RB3-ARG-COACH2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 410 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/club_coaches_1973_80_RB3-ARG-COACH2.json`: 528 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): spells stay a proposal (proposed/club_coaches_*_RB3-ARG-COACH2.json, verbatim); coach persons fold into people.json (0 id clashes); possibleSameAs links are not merged (identity rule).
