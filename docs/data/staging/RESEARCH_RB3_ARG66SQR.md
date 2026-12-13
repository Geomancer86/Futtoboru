# RB3-ARG66SQR: Primera 1966 squads (Argentina), redo of the held RB3-ARG66SQ

Method copied from RB3-ARG67SQR (WS, B3 HANDOVER in PLAN.md): every man printed in a line-up, per season and club, is a NEW sourced
record. No existing id is reused (no club page link or own-article link was read, so reused-by-printed-link = 0). No name matching
across clubs, seasons, core or staging. No Wikidata. No births: every man carries the staging placeholder 1865-01-01 (confidence
`placeholder`). No non-Wikidata page printing a full birth date was read.

## Source
AFA "Futbol Argentino: Cronicas y Estadisticas, 1a Division, 1966" (historical-lineups.com PDF,
https://www.historical-lineups.com/wp-content/uploads/2019/11/1966.pdf, 84 pages). Text read with PyMuPDF; the parser finds each club
header + score, then the printed paragraph up to "DT:" (one Platense paragraph prints "DTs: Scardulla y Schneider"). 760 line-ups = 20 clubs
x 38 fechas, all parsed, 11 starters each. Each person record cites the PDF with `#page=N` of the first printed page (PDF page = printed
page number); the note lists up to six pages and how often the man was printed as starter / bench keeper (A.S.) / replacement "(minute name)".

## Identity
- One record per man; ids `<name>-<club id>-1966`; the first-name field is empty for men printed with a surname only (Zucca, Newell's;
  Delem, River), kept as printed. Initials stay as printed ("Carlos M. Rodriguez"). Last name = last word, plus a lower-case particle
  (De la Mata, Juan de la Cruz | Kairuz) and four printed double surnames (Ramos Delgado, Aguirre Suarez, Conde Mendez, Perez Delledone).
- The same man at two clubs is two records (no printed link).
- Country = the club's country (nationality not printed).
- Merges inside ONE club only, when the variants are clearly one man: accent/apostrophe/case variants; a short form (first name + surname)
  against a longer printed form with the same first name and surname (middle names added), never printed in the same line-up as the longer
  form; one surname-only print against the one full name with that surname. Refused: any pair printed together in one line-up, any short
  form matching two long forms (none arose). Different first names stay apart (Angel and Alfredo Rojas at Boca; Ermindo and Daniel Onega at River;
  the Medinas at Colon; Roberto, Carlos and Luis Geronimo Lopez at Lanus; Abel and Osvaldo Perez at Boca). 45 merges:
- argentinos-juniors: "Luis López" into "Luis Gerónimo López" (short form of full name)
- argentinos-juniors: "Diéguez" into "Omar Diéguez" (surname only)
- club-atletico-huracan: "Raúl Navarro" into "Raúl Ramón Navarro" (short form of full name)
- club-atletico-huracan: "Justo Zayas" into "Justo Ramón Zayas" (short form of full name)
- boca-juniors: "Carlos Minoián" into "Carlos Jorge Minoian" (short form of full name)
- boca-juniors: "Rubén Sánchez" into "Rubén Omar Sánchez" (short form of full name)
- boca-juniors: "Osvaldo Pérez" into "Osvaldo Mario Pérez" (short form of full name)
- newells-old-boys: "Alfredo Gironacci" into "Alfredo Mariano Gironacci" (short form of full name)
- newells-old-boys: "Eduardo Tazare" into "Eduardo Aníbal Tazare" (short form of full name)
- newells-old-boys: "Juan Bertoldi" into "Juan Carlos Bertoldi" (short form of full name)
- colon-santa-fe: "Antonio Sanguinetto" into "Antonio Leonardo Sanguinetto" (short form of full name)
- colon-santa-fe: "José Burtovoy" into "José Luis Burtovoy" (short form of full name)
- colon-santa-fe: "José Mincheli" into "José Luis Mincheli" (short form of full name)
- colon-santa-fe: "Jorge Drago" into "Jorge Alberto Drago" (short form of full name)
- chacarita-juniors: "Héctor Cordero" into "Héctor Jorge Cordero" (short form of full name)
- chacarita-juniors: "Jorge Traverso" into "Jorge Ubaldo Traverso" (short form of full name)
- ferro-carril-oeste: "Roberto Larrubia" into "Roberto Román Larrubia" (short form of full name)
- ferro-carril-oeste: "Rodolfo Piazza" into "Rodolfo Francisco Piazza" (short form of full name)
- estudiantes-la-plata: "Juan Oleynicky" into "Juan Alberto Oleynicky" (short form of full name)
- gimnasia-y-esgrima-la-plata: "Arnoldo Labella" into "Arnoldo Antonio Labella" (short form of full name)
- gimnasia-y-esgrima-la-plata: "Ricardo Romera" into "Ricardo Bernabé Romera" (short form of full name)
- gimnasia-y-esgrima-la-plata: "Hugo Carballo" into "Hugo Raúl Carballo" (short form of full name)
- velez-sarsfield: "Carlos Caballero" into "Carlos Rafael Caballero" (short form of full name)
- velez-sarsfield: "Eduardo Ucha" into "Eduardo Rolando Ucha" (short form of full name)
- club-atletico-lanus: "Hugo Piazza" into "Hugo Jorge Piazza" (short form of full name)
- banfield-athletic-club: "Oscar Cavallero" into "Oscar Armando Cavallero" (short form of full name)
- banfield-athletic-club: "Ediberto Righi" into "Ediberto Luis Righi" (short form of full name)
- platense: "Silvio Ruiz" into "Silvio Ruíz" (accent/case/punct)
- platense: "Enrique Topini" into "Enrique José Topini" (short form of full name)
- platense: "Juan Hurt" into "Juan Carlos Hurt" (short form of full name)
- quilmes-cricket-club: "Alberto D'Errico" into "Alberto D’Errico" (accent/case/punct)
- quilmes-cricket-club: "Hugo Cháves" into "Hugo Chaves" (accent/case/punct)
- quilmes-cricket-club: "Alfonso Palminteri" into "Alfonso Luis Palminteri" (short form of full name)
- quilmes-cricket-club: "Carlos Michelena" into "Carlos Tomás Michelena" (short form of full name)
- racing-club-avellaneda: "Agustín Cejas" into "Agustín Mario Cejas" (short form of full name)
- racing-club-avellaneda: "Luis Carrizo" into "Luis Angel Carrizo" (short form of full name)
- club-atletico-atlanta: "Carlos Biasutto" into "Carlos Angel Biasutto" (short form of full name)
- club-atletico-atlanta: "Miguel Sánchez" into "Miguel Angel Sánchez" (short form of full name)
- rosario-central: "Antonino Spilinga" into "Antonino Rodolfo Spilinga" (short form of full name)
- rosario-central: "Edgardo Andrada" into "Edgardo Norberto Andrada" (short form of full name)
- river-plate-buenos-aires: "Humberto Ballesteros" into "Humberto Horacio Ballesteros" (short form of full name)
- river-plate-buenos-aires: "Amadeo Carrizo" into "Amadeo Raúl Carrizo" (short form of full name)
- river-plate-buenos-aires: "Hugo Gatti" into "Hugo Orlando Gatti" (short form of full name)
- club-atletico-independiente: "Osvaldo Toriani" into "Osvaldo Rubén Toriani" (short form of full name)
- club-atletico-independiente: "Miguel Santoro" into "Miguel Angel Santoro" (short form of full name)

## Counts
760 line-ups, 20 clubs, 538 men after merges. Coaches (DT) not staged as people (no officials shape here).

## Gaps
- Positions not staged (the page prints none; slot order is not a source). Births all placeholder. No mid-season `moves` (the PDF prints no
  dates for transfers; the validator may warn on a man in two clubs only if ids repeat, which they do not here).
- "Hector Cordero" (Chacarita, printed as starter) merged into "Hector Jorge Cordero"; "Jose Ubaldo Cordero" (Chacarita) kept apart (printed once, different first name).

## Fold (RB3-ARG66SQR, 2026-12-09)
- `incoming/RB3-ARG66SQR/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 352 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1966/squads.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
