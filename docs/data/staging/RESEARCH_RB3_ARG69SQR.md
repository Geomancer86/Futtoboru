# RB3-ARG69SQR: Primera 1969 and 1970 squads, redo of the held RB3-ARG69SQ (Argentina)

Method copied from RB3-ARG67SQR: every man printed in a line-up, per season and club, is a NEW sourced record. No existing id is reused
(no club page link or own-article link was used, so reused-by-printed-link = 0). No name matching across clubs, seasons, core or staging.
No Wikidata. No births: every man carries the staging placeholder 1865-01-01 (confidence `placeholder`); no non-Wikidata page printing a full date was read.

## Source
AFA "Futbol Argentino: Cronicas y Estadisticas, 1a Division", 1969 and 1970 (historical-lineups.com PDFs,
https://www.historical-lineups.com/wp-content/uploads/2019/11/1969.pdf and .../1970.pdf). Text read with PyMuPDF; each match prints both XIs
(starters, substitutes as "(minute name)", bench "SUP.:", then "DT:"). Parsed: 962 line-ups in 1969 and 938 in 1970, every one a clean 11 starters; this equals
2 x the matches of RB3-ARG69R (1969: 245 Metropolitano incl. playoffs + 3 Petit + 78 Reclasificatorio + 155 Nacional = 481; 1970: 469), so no line-up is missing.
Each person record cites the PDF with `#page=N` of the first printed page; the note lists up to six pages and the counts as starter / substitute who came on / bench (SUP.).
Bench men who never came on are included (they are printed in the line-up).

## Clubs
1969: 29 clubs, 835 men; 1970: 29 clubs, 887 men (Metropolitano, Nacional, Petit, Reclasificatorio and Reclasificatorio de Primera clubs, incl. Ferro Carril Oeste and San Telmo
1969, Ferro Carril Oeste and Almirante Brown 1970, which have 3 line-ups each). Club ids are the ids used by RB3-ARG69R (research); every printed club header resolved, none left out.
The Regional (interior qualifier) clubs have no line-ups in these PDFs, so none are staged.

## Identity
- Ids `<name>-<club id>-<year>`; the first-name field is empty for men printed with a surname only. Country = the club's country (nationality not printed).
- Same man inside ONE club and season: accent/case/punctuation variants are one man automatically (printed as "Jose Miguel MARIN" and "José Miguel Marín" in starters and bench).
  Beyond that, only these merges, each logged below: (a) first-name list is a prefix of the longer one, or an initial against the full name ("Roberto E. Gutierrez"
  with "Roberto Gutierrez"), same surname, never printed in the same line-up, and the short form matches no second man; (b) a one-letter typo of the whole name
  with the same surname, never printed in the same line-up. A surname-only entry is never merged into a full name. 70 merges.
- Not merged (left as two records, expect later sourced merging): word-order swaps (e.g. Merlo, Cibeyra at River 1969), different middle names, surname-only entries
  (Kaneko, Marcos, Vidal...), and the cases listed under "NOT merged".
- The same man in 1969 and 1970, or at two clubs, is two records (no printed link).

## Gaps
- The club pages at the end of each PDF (player, matches, goals) have a letter-spaced, unreliable text layer and were not read; a man printed only there would be missing.
- Positions, coaches (DT), referees not staged. No mid-season `moves`.

## Merge log (accent/case merges are not listed)
- 1969 rosario-central: "raul osvaldo castronovo" + "raul castronovo" (initial/shorter first name)
- 1969 san-lorenzo-de-almagro: "pedro alexi gonzalez" + "pedro alexis gonzalez" (typo (one letter))
- 1969 san-lorenzo-de-almagro: "hector rodolfo veira" + "hector veira" (initial/shorter first name)
- 1969 colon-santa-fe: "carlos alberto colman" + "carlos colman" (initial/shorter first name)
- 1969 colon-santa-fe: "hector daniel velazquez" + "hector velazquez" (initial/shorter first name)
- 1969 banfield-athletic-club: "oscar enrique haack" + "oscar haack" (initial/shorter first name)
- 1969 boca-juniors: "aldo virgilio villagra" + "aldo virgilo villagra" (typo (one letter))
- 1969 argentinos-juniors: "horacio guillermo durich" + "horacio durich" (initial/shorter first name)
- 1969 argentinos-juniors: "jorge roberto dubanced" + "jorge robarto dubanced" (typo (one letter))
- 1969 river-plate-buenos-aires: "roberto gutierrez" + "roberto e. gutierrez" (initial/shorter first name)
- 1969 quilmes-cricket-club: "isaac francisco andrade" + "issac francisco andrade" (typo (one letter))
- 1969 club-atletico-huracan: "nestor manuel hernandorena" + "nestor hernandorena" (initial/shorter first name)
- 1969 club-atletico-huracan: "tito manuel gomez" + "tiro manuel gomez" (typo (one letter))
- 1969 club-atletico-huracan: "carlos alberto babington" + "carlos babington" (initial/shorter first name)
- 1969 newells-old-boys: "jorge ubaldo traverso" + "jorge traverso" (initial/shorter first name)
- 1969 newells-old-boys: "hernan carlos ramirez" + "hernan ramirez" (initial/shorter first name)
- 1969 newells-old-boys: "roque alberto avallay" + "roque avallay" (initial/shorter first name)
- 1969 newells-old-boys: "carmelo alfonso noto" + "camelo alfonso noto" (typo (one letter))
- 1969 racing-club-avellaneda: "roberto alfredo perfumo" + "roberto perfumo" (initial/shorter first name)
- 1969 racing-club-avellaneda: "marcos ernesto cominelli" + "marcos cominelli" (initial/shorter first name)
- 1969 racing-club-avellaneda: "enrique ernesto wolff" + "enrique wolff" (initial/shorter first name)
- 1969 racing-club-avellaneda: "roberto marcelo salomone" + "roberto salomone" (initial/shorter first name)
- 1969 club-atletico-los-andes: "ciro luis rodolfo barbosa" + "ciro luis barbosa" (initial/shorter first name)
- 1969 club-atletico-los-andes: "rodolfo edgardo vallaud" + "rodofo edgardo vallaud" (typo (one letter))
- 1969 club-atletico-union-santa-fe: "hugo francisco figueroa" + "hugo figueroa" (initial/shorter first name)
- 1969 club-atletico-union-santa-fe: "delfin edmundo benitez" + "delfin edmunfo benitez" (typo (one letter))
- 1969 estudiantes-la-plata: "camilo abelardo aguilar" + "camilo alelardo aguilar" (typo (one letter))
- 1969 chacarita-juniors: "horacio ricardo neumann" + "horacio neumann" (initial/shorter first name)
- 1969 chacarita-juniors: "julio cesar cuello" + "julio cuello" (initial/shorter first name)
- 1969 club-atletico-san-martin-tucuman: "oscar c. salomon" + "oscar camilo salomon" (initial/shorter first name)
- 1969 talleres-cordoba: "martin eduardo fonseca" + "martin fonseca" (initial/shorter first name)
- 1969 talleres-cordoba: "roberto rodolfo cortez" + "roberto cortez" (initial/shorter first name)
- 1969 talleres-cordoba: "abel montoya" + "abel samuel montoya" (initial/shorter first name)
- 1970 velez-sarsfield: "miguel angel alfredo benito" + "miguel angel benito" (initial/shorter first name)
- 1970 racing-club-avellaneda: "antonio gomez" + "antonio andres gomez" (initial/shorter first name)
- 1970 boca-juniors: "antonio ubaldo rattin" + "antonio rattin" (initial/shorter first name)
- 1970 chacarita-juniors: "carlos maria garcia cambon" + "carlos garcia cambon" (initial/shorter first name)
- 1970 colon-santa-fe: "luis benitez" + "luis a. benitez" (initial/shorter first name)
- 1970 river-plate-buenos-aires: "jorge eduardo dominichi" + "jorge dominichi" (initial/shorter first name)
- 1970 river-plate-buenos-aires: "ricardo omar montivero" + "ricardo montivero" (initial/shorter first name)
- 1970 river-plate-buenos-aires: "nestor leonel scotta" + "nestor scotta" (initial/shorter first name)
- 1970 river-plate-buenos-aires: "cesar augusto laraignee" + "cesar laraignee" (initial/shorter first name)
- 1970 river-plate-buenos-aires: "ricardo osvaldo pellerano" + "ricardo pellerano" (initial/shorter first name)
- 1970 estudiantes-la-plata: "marcos norberto conigliaro" + "marcos conigliaro" (initial/shorter first name)
- 1970 estudiantes-la-plata: "juan miguel echecopar" + "juan echecopar" (initial/shorter first name)
- 1970 estudiantes-la-plata: "carlos oscar pachame" + "carlos pachame" (initial/shorter first name)
- 1970 estudiantes-la-plata: "camilo abelardo aguilar" + "camilo aguilar" (initial/shorter first name)
- 1970 estudiantes-la-plata: "rodolfo antonio fucceneco" + "rodolfo fucceneco" (initial/shorter first name)
- 1970 club-atletico-lanus: "fernando evarildo lires martinez" + "fernando lires martinez" (initial/shorter first name)
- 1970 club-atletico-lanus: "alejandro roberto trillo" + "alejandro trillo" (initial/shorter first name)
- 1970 club-atletico-lanus: "rene castillo" + "renne castillo" (typo (one letter))
- 1970 newells-old-boys: "enrique alberto cavoli" + "enrique cavoli" (initial/shorter first name)
- 1970 newells-old-boys: "alfredo domingo obberti" + "alfredo obberti" (initial/shorter first name)
- 1970 newells-old-boys: "ricardo eugenio coronel" + "ricardo coronel" (initial/shorter first name)
- 1970 newells-old-boys: "osvaldo meites" + "osvaldo agustin meites" (initial/shorter first name)
- 1970 club-atletico-independiente: "andres arturo bertolotti" + "andres bertolotti" (initial/shorter first name)
- 1970 rosario-central: "hector alberto diaz" + "hector diaz" (initial/shorter first name)
- NOT merged (ambiguous) 1970 rosario-central: eduardo solari, ['eduardo miguel solari', 'eduardo manuel solari']
- NOT merged (ambiguous) 1970 rosario-central: eduardo solari, ['eduardo miguel solari', 'eduardo manuel solari']
- 1970 gimnasia-y-esgrima-la-plata: "jose bernabe leonardi" + "jose leonardi" (initial/shorter first name)
- 1970 platense: "nil roque chagas" + "nils roque chagas" (typo (one letter))
- 1970 club-atletico-huracan: "edgardo luis cantu" + "edgardo cantu" (initial/shorter first name)
- 1970 club-atletico-huracan: "hector rodolfo veira" + "hector r. veira" (initial/shorter first name)
- 1970 club-atletico-atlanta: "juan antonio gomez voglino" + "juan gomez voglino" (initial/shorter first name)
- 1970 argentinos-juniors: "olindo baudilio guzman" + "olindo baudulio guzman" (typo (one letter))
- 1970 argentinos-juniors: "luis perez" + "luis ramon perez" (initial/shorter first name)
- 1970 argentinos-juniors: "dardo norberto urchevik" + "dardo urchevik" (initial/shorter first name)
- 1970 argentinos-juniors: "ruben ajras" + "ruben e. ajras" (initial/shorter first name)
- 1970 club-atletico-san-martin-tucuman: "carlos rolando gomez" + "carlos gomez" (initial/shorter first name)
- NOT merged (cooccur) 1970 club-atletico-san-martin-tucuman: raul rodriguez, raul roberto rodriguez
- 1970 talleres-cordoba: "jose lopez" + "jose a lopez" (initial/shorter first name)
- 1970 gimnasia-y-esgrima-de-jujuy: "segundo roque escobar" + "segundo escobar" (initial/shorter first name)
- 1970 club-atletico-san-martin-san-juan: "isaac roque paz" + "isaac roque. paz" (typo (one letter))

## Fold (RB3-ARG69SQR, 2026-12-09)
- `incoming/RB3-ARG69SQR/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1650 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1969/squads.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1970/squads.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
