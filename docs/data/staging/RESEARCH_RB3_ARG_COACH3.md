# RB3-ARG-COACH3: head coaches of Argentine Primera clubs, 1981 to 1988-89 (D85)

Same method, file shape, `dateBasis` and identity rule as RB3-ARG-COACH2 (1973-80). Files: `club_coaches_1981-89.json` (one row per spell), `people.json` (new persons only).

## Sources read
- Main: AFA "Futbol Argentino: Cronicas y Estadisticas, 1a Division" PDFs on historical-lineups.com (plain GET, text layer read with PyMuPDF):
  `1981.pdf`, `1982.pdf`, `1983.pdf`, `1984.pdf`, `1985-86.pdf`, `1986-87.pdf`, `1987-88.pdf`, `1988-89.pdf` under
  `https://www.historical-lineups.com/wp-content/uploads/2019/11/` (`1985.pdf`...`1989.pdf` are 404). 8,000+ "DT:" prints reduced to spells; citations are `#page=N` (physical PDF page) of the volume, first and last print of the spell.
- Round date = the "N FECHA (d de mes[ de year])" heading date (playoff headings too). Headings with no printed year take the volume's first year (1985-86 volume: Nacional 1985 undated = 1985; 1986 dates print the year).
- Second read: es Wikipedia coach annexes for 9 clubs only (Boca Juniors, River Plate, Independiente, Racing Club, San Lorenzo, Rosario Central, Newell's Old Boys, Estudiantes (LP), Gimnasia y Esgrima (LP)),
  fetched through the WebFetch tool (a page summary of the list rows: some rows may be missing, only rows printed were used). The Wikipedia API answered HTTP 429 to the lane, so no other annex title was searched; Lanus has no 1981-89 volume row. Other clubs have no second read.
- Method (clustering, spells split after 250 days, men with 2 matches or fewer inside another run stay in the run, joint `A-B` prints one row per man, "Subcomision" prints dropped) as in COACH2.

## Identity
Every coach is a NEW person `<name>-<club id>-coach-1981-89` (one per club for the whole period, spells share it), never reused by name, no player link, no Wikidata, births on the 1865 placeholder.
Where RB3-ARG-COACH or COACH2 holds the same first name + surname (within one edit) at the same club, that id is in `possibleSameAs` (person and row notes) with "same club, same printed name; not linked: no printed link". (`quilmes-cricket-club` here = `quilmes-club` there.)

## Counts
379 spells (rows), 69 clubs, 226 club-seasons (club + volume with a printed DT). Confidence: 87 sourced, 7 differs, 285 unverified. 317 new persons, 0 reused; 67 persons (91 spells) carry `possibleSameAs`.

## Gaps and notes
- Club ids follow the SQ batches / COACH2: `racing-cordoba-1965`, `san-lorenzo-mar-del-plata-1965`, `altos-hornos-zapla-palpala` (1985 SQ wrote `altos-hornos-zapla`), `circulo-deportivo-nicanor-otamendi` (stub id from COACH2; the 1985 SQ used `circulo-deportivo-mar-del-plata` for the same "CIRC. DEPORTIVO (N. Otamendi)"),
  `atletico-uruguay-concepcion-del-uruguay` (stub: "ATL. URUGUAY (C.D.U.)", 1984; no club record seen), `cipolletti`, `quilmes-cricket-club` (SQ id).
- Printed oddities kept: "Sa" (Guarani A. Franco 1985, a surname fragment), joint DTs (Grillo-Gonzalez, Anzarda-Correa, Cousillas-Perazzo, Lopez-Cavallero) as surname-only persons; "Osvaldo-Pezzano Perez" (Temperley 1986) kept as printed, one row.
- Round dates are chronicle dates, not appointments; Nacional/Metropolitano rounds of one year interleave, so a spell dated across a break is one run when no other man is printed.
- The 1989 Liguilla and the Jan 1989 rounds sit in the 1988-89 volume.

## Next
1. Second reads for the 60 other clubs (annex titles via a non-throttled fetch, RSSSF, club pages).
2. Births for the new persons from non-Wikidata pages printing a full date.

## Fold (RB3-ARG-COACH3, 2026-12-09)
- `incoming/RB3-ARG-COACH3/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 317 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/club_coaches_1981_89_RB3-ARG-COACH3.json`: 379 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): spells stay a proposal (proposed/club_coaches_*_RB3-ARG-COACH3.json, verbatim); coach persons fold into people.json (0 id clashes); possibleSameAs links are not merged (identity rule).
