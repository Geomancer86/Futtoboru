# RB3-ARG81SQ: Primera Division 1981 (Metropolitano and Nacional interior clubs) squads and men

Sister batch of RB3-ARG79SQ (same source family, file shapes and identity rule). The 1981 volume was found, so no fallback was needed.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1981"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1981.pdf; plain GET, 200, 176 pages). Every match prints both XIs with full names (surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- Reading: `pdftotext -enc UTF-8` (reading order, two-column layout), page headers removed; each club heading (name, score) followed by the line-up up to "DT:". **1031 line-up blocks parsed, every one with exactly 11 starters** (1031 "DT:" marks), 0 unparsed.
  Two typo forms were normalised: "((19m. X) (38m. Y))" (two subs in one outer bracket, 2 blocks) and "(59' Name)" for "(59m. Name)" (2 blocks). Page-break joins repaired by dropping the page header and number. `#page=N` is the physical PDF page (form-feed index) of the club heading of the man's first line-up.
- Clubs: 18 Metropolitano 1981 clubs + the 11 interior clubs of the Nacional = 29 squads. Club ids are those of `league_table_1981_argentina-metropolitano_RB3-ARG81R.csv` and `league_table_1981_argentina-nacional-{a..d}_RB3-ARG81R.csv`;
  the `-ar-unresolved` ids use the RB3-ARG81CL resolutions (`huracan-san-rafael`, `loma-negra-olavarria`; same as 73CL/77CL). Printed headings "GIMN. y ESGRIMA (Jujuy/Mendoza)" and "GIMNASIA y TIRO (Salta)" map to the Nacional table ids `gimnasia-y-esgrima-de-jujuy`, `gimnasia-y-esgrima-de-mendoza`, `club-de-gimnasia-y-tiro`.

## Counts
29 squads, 817 squad entries = 817 distinct men, **all new sourced records, 0 reused**. Ids follow the RB3-ARG67SQR scheme `<first-names-surname>-<club id>-1981` (PM change of 9 Dec after `-N-1865` suffixes collided between parallel batches); all 817 are unique and none is taken on origin/develop or origin/research (checked against every -1865 id string; an extra `-2` would be added on a clash, none occurred).

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record. The PDF prints no club-page links, so no id is reused. A man at two clubs in 1981 is two records. Spelling merges only inside one club, limited to a first-name prefix (or initial/accent/case difference) against the full name, same surname, and only when exactly one fuller name qualifies: 14 merges (all prefix merges, none by accent/case):
- talleres-cordoba: "Héctor BOCANELLI" (1+0) = "Héctor Angel BOCANELLI" (19+10)
- newells-old-boys: "Victor RAMOS" (1+0) = "Victor Rogelio RAMOS" (25+4)
- argentinos-juniors: "Carlos RANDAZZO" (1+0) = "Carlos Damián RANDAZZO" (18+1)
- instituto-atletico-central-cordoba: "Victor HEREDIA" (1+0) = "Victor Hugo HEREDIA" (49+0)
- instituto-atletico-central-cordoba: "Raúl CHAPARRO" (1+0) = "Raúl de la Cruz CHAPARRO" (45+0)
- instituto-atletico-central-cordoba: "Renato Quinto RUSSO" (0+1) = "Renato Quinto Eduardo RUSSO" (1+3)
- rosario-central: "Victor MARCHETTI" (1+0) = "Victor Rodolfo MARCHETTI" (32+0)
- rosario-central: "Adelqui CORNAGLIA" (1+0) = "Adelqui Mario CORNAGLIA" (24+7)
- rosario-central: "Pedro MAGALLANES" (1+0) = "Pedro Remigio MAGALLANES" (15+0)
- rosario-central: "Oscar AGONIL" (0+1) = "Oscar Américo AGONIL" (0+3)
- gimnasia-y-esgrima-de-mendoza: "Raúl Adolfo ZOLORZA" (1+0) = "Raúl Adolfo Rodolfo ZOLORZA" (12+0)
- gimnasia-y-esgrima-de-mendoza: "Antonio ALDERETE" (1+0) = "Antonio Rosa ALDERETE" (7+2)
- guarani-antonio-franco-posadas: "Oscar PALAVECINO" (1+0) = "Oscar Angel PALAVECINO" (12+0)
- club-atletico-san-martin-tucuman: "Gustavo Gerardo BASSITTA" (1+0) = "Gustavo Gerardo José BASSITTA" (7+1)

Counts in brackets are starts+substitute appearances of each variant. Same-surname men with different first names in one club stay two men. Printed all-capitals names (e.g. "JULIO CESAR" at Talleres) are staged with the last word as surname.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged. The same real man appears as separate records in other batches (dedupe is a later step that needs a linking source).
- No `moves` rows. Playoff / final-stage matches are included as printed.

## Validator
`validate_staging.py --incoming RB3-ARG81SQ --quiet`: see the lane report line.

## Fold (RB3-ARG81SQ, 2026-12-09)
- `incoming/RB3-ARG81SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 817 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1981/squads.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
