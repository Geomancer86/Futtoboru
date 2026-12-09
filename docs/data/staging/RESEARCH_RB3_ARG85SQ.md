# RB3-ARG85SQ: Primera squads of the 1985 Campeonato Nacional and the 1985-86 season (first European-calendar season)

Sister batch of RB3-ARG82SQ (same source family, file shapes and identity rule), redone for the 1985 Nacional (the last one) and the 1985-86 Primera.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1985-86"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1985-86.pdf; plain GET, 200, 2.4 MB, 194 pages + 1 empty). Tried and found NOT to exist (404): `1985.pdf`, `1986.pdf`, `1985-1986.pdf`.
  Found (200) but not used: `1986-87.pdf` (next season, out of scope). The single `1985-86.pdf` volume holds BOTH seasons: pages 3-40 Campeonato Nacional 1985 (Feb-Sep 1985), pages 78-153 Primera 1985-86 (Jul 1985 - Apr 1986),
  pages 180-185 the 1986 Liguilla Pre-Libertadores (booked to 1985-86). Page numbers are the physical PDF pages (form-feed index = printed page number); `#page=N` is the page where the man first appears (line-up or squad table).
- Reading: `pdftotext -raw -enc UTF-8` (the default layout mode scrambled the column order on one Talleres/Newell's page; raw order keeps each club block whole). A block is a club heading + score, a ";"-separated line-up
  (first names + SURNAME in capitals), substitutes "(NNm. Name)" (incl. double changes), then "SUP.:" and "DT". **1048 line-up blocks parsed (320 Nacional + 684 Primera + 44 Liguilla), every one with exactly 11 starters.**
- Squad tables ("PROCEDENCIA / JUGADOR / PJ GC EXP", "SURNAME, First names") of pages 46-77 (Nacional 1985, 32 clubs) and 161-179 (Primera 1985-86, 19 clubs) are also read: they add bench men who never came on and
  cross-check the line-up parse (1985: 707 table rows, only 1 line-up man absent from the table; 1985-86: 677 rows, 2 absent). The Liguilla squad tables (pages 189-194, two clubs per page) are NOT parsed: the 4 clubs that only
  played the Liguilla (Alianza Cutral Co, Concepcion F.C., Guemes, Olimpo) and the Liguilla appearances of the others come from line-ups only.

## Seasons and clubs (season keys of RB3-ARG85R: `1985` = Campeonato Nacional 1985, `1985-86` = Primera 1985-86)
- `seasons/1985/squads.json`: **32 clubs** (the whole Nacional 1985: 19 Primera clubs of the era + 13 interior clubs). 708 men.
- `seasons/1985-86/squads.json`: **25 clubs** = the 19 Primera clubs + the Liguilla Pre-Libertadores entrants Belgrano, Guarani A. Franco (also Nacional clubs), Alianza (Cutral Co), Concepcion F.C. (Tucuman), Guemes (Santiago del Estero), Olimpo (Bahia Blanca). 768 men.
  The Octogonal / Primera B promotion Liguilla (Huracan, Lanus, Tigre, Deportivo Italiano...) is not in this PDF.
- Club ids are those of the RB3-ARG85R tables/results with the unresolved ids replaced by the RB3-ARG81CL / 85CL resolutions on research: `argentino-firmat`, `atletico-de-la-juventud-alianza-san-juan`, `ramon-santamarina-tandil`, `alianza-cutral-co`,
  `concepcion-futbol-club-tucuman`, `huracan-las-heras-mendoza`. One id is kept as 85R/77CL wrote it although the heading says otherwise: the PDF prints "CIRC. DEPORTIVO (N. Otamendi)" / "Club Circulo Deportivo (Cdte. Nicanor Otamendi, Bs. As.)",
  and the id is `circulo-deportivo-mar-del-plata` (77CL placeholder club). Otamendi lies in the Mar del Plata area but the town is not Mar del Plata: the club fold is a PROMOTION GATE item for the WS PM.

## Counts
57 squads (32 + 25), **1476 men = 708 (1985) + 768 (1985-86), all new sourced records, 0 reused.** Ids follow `<name-slug>-<club id>-<season>` with season `1985` or `1985-86`; each checked against every `"...-1985"` / `"...-1985-86"` id on origin/develop and
origin/research (261 existing ids each, no clash) and unique inside the batch.

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record; a man at two clubs in a season is two records; the same real man in 1985 and 1985-86 is two records (dedupe is a later step that needs a linking source).
Same-club merges, limited to accent/case/initial/first-name-prefix: **44 merges, all accent only** (the squad table prints "Miguel Angel", the line-ups "Miguel Ángel"); no initial or prefix merge was needed. Each merged record repeats its variants in its notes.
- 1985 altos-hornos-zapla: "Miguel Angel VACAFLOR" (0+0 line-ups, 1 squad-table row); "Miguel Ángel VACAFLOR" (9+0 line-ups, 0 squad-table row) -> "Miguel Ángel VACAFLOR"
- 1985 argentino-firmat: "Victor Angel AGONIL" (0+0 line-ups, 1 squad-table row); "Victor Ángel AGONIL" (1+2 line-ups, 0 squad-table row) -> "Victor Ángel AGONIL"
- 1985 argentino-firmat: "Angel Antonio LANDUCCI" (0+0 line-ups, 1 squad-table row); "Ángel Antonio LANDUCCI" (7+0 line-ups, 0 squad-table row) -> "Ángel Antonio LANDUCCI"
- 1985 argentinos-juniors: "Miguel Angel LEMME" (0+0 line-ups, 1 squad-table row); "Miguel Ángel LEMME" (2+3 line-ups, 0 squad-table row) -> "Miguel Ángel LEMME"
- 1985 atletico-de-la-juventud-alianza-san-juan: "Miguel Angel SERONERO" (0+0 line-ups, 1 squad-table row); "Miguel Ángel SERONERO" (2+0 line-ups, 0 squad-table row) -> "Miguel Ángel SERONERO"
- 1985 cipolletti: "Miguel Angel TORRES" (0+0 line-ups, 1 squad-table row); "Miguel Ángel TORRES" (6+0 line-ups, 0 squad-table row) -> "Miguel Ángel TORRES"
- 1985 club-atletico-belgrano: "Miguel Angel LUDUEÑA" (0+0 line-ups, 1 squad-table row); "Miguel Ángel LUDUEÑA" (7+0 line-ups, 0 squad-table row) -> "Miguel Ángel LUDUEÑA"
- 1985 club-atletico-central-norte-salta: "Omar Angel MARCHESE" (0+0 line-ups, 1 squad-table row); "Omar Ángel MARCHESE" (8+1 line-ups, 0 squad-table row) -> "Omar Ángel MARCHESE"
- 1985 club-atletico-huracan: "Angel Roberto BELTRAN" (0+0 line-ups, 1 squad-table row); "Ángel Roberto BELTRAN" (4+1 line-ups, 0 squad-table row) -> "Ángel Roberto BELTRAN"
- 1985 club-atletico-independiente: "Miguel Angel GAMBIER" (0+0 line-ups, 1 squad-table row); "Miguel Ángel GAMBIER" (1+3 line-ups, 0 squad-table row) -> "Miguel Ángel GAMBIER"
- 1985 estudiantes-de-rio-cuarto: "Angel Rubén CAMPAGNA" (0+0 line-ups, 1 squad-table row); "Ángel Rubén CAMPAGNA" (0+2 line-ups, 0 squad-table row) -> "Ángel Rubén CAMPAGNA"
- 1985 estudiantes-la-plata: "Angel RONCI" (0+0 line-ups, 1 squad-table row); "Ángel RONCI" (0+4 line-ups, 0 squad-table row) -> "Ángel RONCI"
- 1985 estudiantes-la-plata: "Miguel Angel RUSSO" (0+0 line-ups, 1 squad-table row); "Miguel Ángel RUSSO" (10+0 line-ups, 0 squad-table row) -> "Miguel Ángel RUSSO"
- 1985 gimnasia-y-esgrima-la-plata: "Angel Ismael FLORES" (0+0 line-ups, 1 squad-table row); "Ángel Ismael FLORES" (4+0 line-ups, 0 squad-table row) -> "Ángel Ismael FLORES"
- 1985 guarani-antonio-franco-posadas: "Adolfo Miguel Angel DIAZ CESPEDES" (0+0 line-ups, 1 squad-table row); "Adolfo Miguel Ángel DIAZ CESPEDES" (3+0 line-ups, 0 squad-table row) -> "Adolfo Miguel Ángel DIAZ CESPEDES"
- 1985 huracan-las-heras-mendoza: "Miguel Angel BORDON" (0+0 line-ups, 1 squad-table row); "Miguel Ángel BORDON" (8+0 line-ups, 0 squad-table row) -> "Miguel Ángel BORDON"
- 1985 instituto-atletico-central-cordoba: "Miguel Angel RODRIGUEZ" (0+0 line-ups, 1 squad-table row); "Miguel Ángel RODRIGUEZ" (10+0 line-ups, 0 squad-table row) -> "Miguel Ángel RODRIGUEZ"
- 1985 platense: "Carlos Angel BIASUTTO" (0+0 line-ups, 1 squad-table row); "Carlos Ángel BIASUTTO" (9+0 line-ups, 0 squad-table row) -> "Carlos Ángel BIASUTTO"
- 1985 platense: "Miguel Angel JUAREZ" (0+0 line-ups, 1 squad-table row); "Miguel Ángel JUAREZ" (7+0 line-ups, 0 squad-table row) -> "Miguel Ángel JUAREZ"
- 1985 racing-cordoba-1965: "Miguel Angel RUTAR" (0+0 line-ups, 1 squad-table row); "Miguel Ángel RUTAR" (2+2 line-ups, 0 squad-table row) -> "Miguel Ángel RUTAR"
- 1985 ramon-santamarina-tandil: "Eduardo Angel BARBERO" (0+0 line-ups, 1 squad-table row); "Eduardo Ángel BARBERO" (5+0 line-ups, 0 squad-table row) -> "Eduardo Ángel BARBERO"
- 1985 talleres-cordoba: "Miguel Angel OVIEDO" (0+0 line-ups, 1 squad-table row); "Miguel Ángel OVIEDO" (9+0 line-ups, 0 squad-table row) -> "Miguel Ángel OVIEDO"
- 1985-86 argentinos-juniors: "Miguel Angel LEMME" (0+0 line-ups, 1 squad-table row); "Miguel Ángel LEMME" (18+4 line-ups, 0 squad-table row) -> "Miguel Ángel LEMME"
- 1985-86 boca-juniors: "Angel Guillermo HOYOS" (0+0 line-ups, 1 squad-table row); "Ángel Guillermo HOYOS" (10+3 line-ups, 0 squad-table row) -> "Ángel Guillermo HOYOS"
- 1985-86 club-atletico-huracan: "Angel Roberto BELTRAN" (0+0 line-ups, 1 squad-table row); "Ángel Roberto BELTRAN" (16+0 line-ups, 0 squad-table row) -> "Ángel Roberto BELTRAN"
- 1985-86 club-atletico-independiente: "Angel Ismael FLORES" (0+0 line-ups, 1 squad-table row); "Ángel Ismael FLORES" (0+2 line-ups, 0 squad-table row) -> "Ángel Ismael FLORES"
- 1985-86 club-atletico-independiente: "Miguel Angel GAMBIER" (0+0 line-ups, 1 squad-table row); "Miguel Ángel GAMBIER" (3+1 line-ups, 0 squad-table row) -> "Miguel Ángel GAMBIER"
- 1985-86 club-atletico-independiente: "Miguel Angel OVIEDO" (0+0 line-ups, 1 squad-table row); "Miguel Ángel OVIEDO" (1+0 line-ups, 0 squad-table row) -> "Miguel Ángel OVIEDO"
- 1985-86 club-atletico-temperley: "Miguel Angel BORDON" (0+0 line-ups, 1 squad-table row); "Miguel Ángel BORDON" (22+0 line-ups, 0 squad-table row) -> "Miguel Ángel BORDON"
- 1985-86 club-atletico-union-santa-fe: "Miguel Angel TORRES" (0+0 line-ups, 1 squad-table row); "Miguel Ángel TORRES" (2+10 line-ups, 0 squad-table row) -> "Miguel Ángel TORRES"
- 1985-86 estudiantes-la-plata: "Angel RONCI" (0+0 line-ups, 1 squad-table row); "Ángel RONCI" (9+6 line-ups, 0 squad-table row) -> "Ángel RONCI"
- 1985-86 estudiantes-la-plata: "Miguel Angel RUSSO" (0+0 line-ups, 1 squad-table row); "Miguel Ángel RUSSO" (23+0 line-ups, 0 squad-table row) -> "Miguel Ángel RUSSO"
- 1985-86 gimnasia-y-esgrima-la-plata: "Angel Ismael FLORES" (0+0 line-ups, 1 squad-table row); "Ángel Ismael FLORES" (10+1 line-ups, 0 squad-table row) -> "Ángel Ismael FLORES"
- 1985-86 instituto-atletico-central-cordoba: "Miguel Angel RODRIGUEZ" (0+0 line-ups, 1 squad-table row); "Miguel Ángel RODRIGUEZ" (24+0 line-ups, 0 squad-table row) -> "Miguel Ángel RODRIGUEZ"
- 1985-86 newells-old-boys: "Miguel Angel FULLANA" (0+0 line-ups, 1 squad-table row); "Miguel Ángel FULLANA" (1+1 line-ups, 0 squad-table row) -> "Miguel Ángel FULLANA"
- 1985-86 platense: "Carlos Angel BIASUTTO" (0+0 line-ups, 1 squad-table row); "Carlos Ángel BIASUTTO" (33+0 line-ups, 0 squad-table row) -> "Carlos Ángel BIASUTTO"
- 1985-86 platense: "Miguel Angel GAMBIER" (0+0 line-ups, 1 squad-table row); "Miguel Ángel GAMBIER" (0+9 line-ups, 0 squad-table row) -> "Miguel Ángel GAMBIER"
- 1985-86 racing-cordoba-1965: "Miguel Angel BARRIOS" (0+0 line-ups, 1 squad-table row); "Miguel Ángel BARRIOS" (28+5 line-ups, 0 squad-table row) -> "Miguel Ángel BARRIOS"
- 1985-86 racing-cordoba-1965: "Miguel Angel MADERA" (0+0 line-ups, 1 squad-table row); "Miguel Ángel MADERA" (1+2 line-ups, 0 squad-table row) -> "Miguel Ángel MADERA"
- 1985-86 racing-cordoba-1965: "Miguel Angel RUTAR" (0+0 line-ups, 1 squad-table row); "Miguel Ángel RUTAR" (0+4 line-ups, 0 squad-table row) -> "Miguel Ángel RUTAR"
- 1985-86 talleres-cordoba: "Angel David COMIZZO" (0+0 line-ups, 1 squad-table row); "Ángel David COMIZZO" (10+1 line-ups, 0 squad-table row) -> "Ángel David COMIZZO"
- 1985-86 talleres-cordoba: "Miguel Angel JUAREZ" (0+0 line-ups, 1 squad-table row); "Miguel Ángel JUAREZ" (8+5 line-ups, 0 squad-table row) -> "Miguel Ángel JUAREZ"
- 1985-86 talleres-cordoba: "Miguel Angel LUDUEÑA" (0+0 line-ups, 1 squad-table row); "Miguel Ángel LUDUEÑA" (27+0 line-ups, 0 squad-table row) -> "Miguel Ángel LUDUEÑA"
- 1985-86 talleres-cordoba: "Miguel Angel OVIEDO" (0+0 line-ups, 1 squad-table row); "Miguel Ángel OVIEDO" (36+0 line-ups, 0 squad-table row) -> "Miguel Ángel OVIEDO"

Not merged (kept as two records, differences beyond the rule): Union (Santa Fe) 1985-86 "Francisco Rubén ROSENDO DE SOUZA" (line-ups) and "Rubén Francisco SOUZA" (squad table PJ 5): first-name order and surname form differ. Possibly the same man; a link pass must decide.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Procedencia (previous club) is printed in the squad tables but not staged (no `moves` rows). Positions not staged. Coaches (DT) not staged.
- Bench men who never came on are staged only when the squad table prints them (Nacional 1985 and Primera 1985-86 clubs); not for the Liguilla-only clubs.
- Liguilla squad tables not parsed (see above). Playoff/final-stage matches are included as printed.

## Validator
`validate_staging.py --incoming RB3-ARG85SQ --quiet`: see the lane report line.

## Fold (RB3-ARG85SQ, 2026-12-09)
- `incoming/RB3-ARG85SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1432 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1985-86/squads.json`: 25 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1985/squads.json`: 30 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
