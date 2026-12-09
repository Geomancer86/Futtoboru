# RB3-ARG69SQ: Primera Division 1969 and 1970 (Metropolitano and Nacional clubs) squads and men

## Sources read
- **Main source:** historical-lineups.com PDFs "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1969 / 1970"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1969.pdf and .../1970.pdf; fetched with the fetch tool, no bot check; text read with `pdftotext -enc UTF-8`).
  Each match prints both XIs with full first names + surnames, substitutes with minute (these years have outfield substitutes), the bench (SUP.) and the coach (DT).
  Parsed by script: 962 (1969) and 941 (1970) blocks ending in a line-up; 944 and 932 are real 11-man line-ups of the 27 clubs staged (the rest: 6 garbled blocks in 1969,
  stats-page junk, and Ferro Carril Oeste / San Telmo reclasificatorio line-ups which are not Metropolitano/Nacional clubs and are skipped).
  Every man in `seasons/<y>/squads.json` is a man printed as a starter or as a substitute who came on. Starts are counted per printed spelling in each squad note.
- The club pages at the end of each PDF (player, matches, goals, previous club) were NOT staged: their text layer is letter-spaced ("Ju an Carlo s") and unreliable; they could add men who only appear in garbled blocks.
- RSSSF / es Wikipedia / national-football-teams.com: not read this batch (the PDF covers every club of both tournaments).

## Counts
Squads: 27 clubs per year (1969: 22 Metropolitano + 6 interior Nacional minus overlap; 1970: Metropolitano clubs + Gimnasia Jujuy/Mendoza, Kimberley, San Martin SJ/T, Talleres), 711 + 762 = 1473 squad entries,
1037 distinct men; 555 reuse an existing staged id, 482 are new (all on the 1865 placeholder, see Gaps).

## Method of identity (one man = one id)
A printed name is matched by squashed surname + first-name tokens against staged people of develop, research and the incoming RB3-ARG66SQ / 67F / 67SQ folders:
same club + same full first name -> exact; same club + first name is a token prefix -> exact-prefix (126 uses); same full first + surname at another club, born 1905-1955 or on the 1865 placeholder, country South American -> probable
(165 uses, listed in `proposed/unsure_pairs_RB3-ARG69SQ.json`); several staged men with the same name -> the one with a dated birth, else the shortest id, kind `probable-multi` (below).
`generated` fillers are never reused; ids dropped by applied dedupe merges resolve to the kept id; new ids avoid `retired`, dropped and every staged id.
Initial-only and different-middle-name matches were switched off (they paired different men). Printed spelling variants of one man in one club (prefix-compatible first names) are one man.

## Gaps
- **No births:** 482 new men sit on the 1865 placeholder (plus reused 1865 men). es Wikipedia / Wikidata searches answered HTTP 429 (Too Many Requests) on the first try and again later in the batch; not circumvented, no births staged.
  `proposed/staging_corrections.json` was therefore not written.
- Mononym line-up entries (surname only, no first name printed), not staged: "Kaneko" (Velez 1970), "Marcos" (Newell's 1970), a Bertolotti and Trebucq in garbled blocks; start counts are in the squad notes.
- Bench men who never came on (SUP.) are not staged; Ferro Carril Oeste and San Telmo (reclasificatorio only), Albano and Almirante Brown (1970 reclasificatorio) have no squad.
- Garbled blocks (column text interleaved) are skipped, so a man seen only in them is missing and start counts can be low by a few.
- A man listed in two clubs in one year (mid-season move) stays a validator warning (1969/1970 are not pack seasons); no `moves` rows (the PDF has no transfer dates in the text read).
- Coaches (DT) are not staged. Positions are not staged (not printed in the line-ups).
- Country = argentina for new men (nationality not printed): Uruguayan/Paraguayan/Brazilian imports are only marked where already staged.

## Unknown-person ids (reuse of ids that are not on develop)
413 reused ids exist only on origin/research (incoming RB3-ARG67SQ 364, RB3-ARG67F 26, RB3-ARG66SQ 23); 63 reused ids are on develop and not on research. The first group is an "unknown person" error for
`validate_staging --incoming RB3-ARG69SQ` on a develop base until those folders fold; list in `proposed/ids_not_on_develop_RB3-ARG69SQ.json`.

## Unsure id pairs
All 308 reused-id pairs that were not an exact name at the same club: `proposed/unsure_pairs_RB3-ARG69SQ.json`. Most doubtful (several staged men share the name; the one with a dated birth was taken, else the shortest id) and the manual override:
- 1969 banfield-athletic-club: "Fernando Luis LAVEZZI" -> fernando-luis-lavezzi-1865 (probable-multi(fernando-luis-lavezzi-1865,fernando-luis-lavezzi-1865-2))
- 1969 banfield-athletic-club: "David ACEVEDO" -> david-acevedo-1937 (probable-multi(david-acevedo-1937,david-acevedo-1937-2))
- 1969 banfield-athletic-club: "Mario PARDO" -> mario-pardo-1943 (probable-multi(mario-pardo-1943,mario-pardo-1865-2))
- 1969 club-atletico-huracan: "Luis Norberto ABDENNUR" -> luis-norberto-abdennur-1865 (probable-multi(luis-norberto-abdennur-1865,luis-norberto-abdennur-1865-2))
- 1969 club-atletico-independiente: "Ricardo VIZZO" -> ricardo-vizzo-1865 (probable-multi(ricardo-vizzo-1865,ricardo-vizzo-1865-2))
- 1969 club-atletico-los-andes: "Oscar Vicente STORTI" -> oscar-vicente-storti-1865 (probable-multi(oscar-vicente-storti-1865,oscar-vicente-storti-1865-2))
- 1969 club-atletico-los-andes: "Luis MEDINA" -> luis-medina-1940 (probable-multi(luis-medina-1940,luis-medina-1865))
- 1969 club-atletico-san-martin-tucuman: "Carlos ROMANO" -> carlos-romano-1865 (probable-multi(carlos-romano-1865,carlos-romano-1865-2))
- 1969 club-atletico-union-santa-fe: "Osvaldo Delfín FERNANDEZ" -> osvaldo-delfin-fernandez-1865 (probable-multi(osvaldo-delfin-fernandez-1865,osvaldo-delfin-fernandez-1865-2))
- 1969 club-atletico-union-santa-fe: "Juan Carlos DIAZ" -> juan-carlos-diaz-1865 (probable-multi(juan-carlos-diaz-1865,juan-carlos-diaz-1865-2))
- 1969 club-deportivo-moron: "Néstor Juan CANEVARI" -> nestor-juan-canevari-1865 (probable-multi(nestor-juan-canevari-1865,nestor-juan-canevari-1865-2))
- 1969 colon-santa-fe: "Ricardo Rubén Ramón ULRICH" -> ricardo-ruben-ramon-ulrich-1865 (probable-multi(ricardo-ruben-ramon-ulrich-1865,ricardo-ruben-ramon-ulrich-1865-2))
- 1969 gimnasia-y-esgrima-la-plata: "José Carlos MAGLIOLO" -> jose-carlos-magliolo-1943 (probable-multi(jose-carlos-magliolo-1943,jose-carlos-magliolo-1865))
- 1969 gimnasia-y-esgrima-la-plata: "Carlos Jorge MINOIAN" -> carlos-jose-minoian-1939 (override(66SQ pairing))
- 1969 newells-old-boys: "Jorge Ubaldo TRAVERSO" -> jorge-ubaldo-traverso-1947 (probable-multi(jorge-ubaldo-traverso-1947,jorge-ubaldo-traverso-1865))
- 1969 newells-old-boys: "Julio ALAS" -> julio-alas-1943 (probable-multi(julio-alas-1943,julio-alas-1865))
- 1969 platense: "Ramiro PEREZ" -> ramiro-perez-1865 (probable-multi(ramiro-perez-1865,ramiro-perez-1865-2))
- 1969 racing-club-avellaneda: "Raúl CARDOZO" -> raul-cardozo-1865 (probable-multi(raul-cardozo-1865,raul-cardozo-1865-2,raul-cardozo-1865-3))
- 1970 banfield-athletic-club: "Carlos Jorge MINOIAN" -> carlos-jose-minoian-1939 (override(66SQ pairing))
- 1970 banfield-athletic-club: "Oscar LOPEZ" -> oscar-lopez-1937 (probable-multi(oscar-lopez-1937,oscar-lopez-1939,oscar-lopez-1865,oscar-lopez-1865-2))
- 1970 club-atletico-huracan: "Rolando Jorge GRAMARI" -> rolando-jorge-gramari-1943 (probable-multi(rolando-jorge-gramari-1943,rolando-jorge-gramari-1865))
- 1970 club-atletico-huracan: "Julio ALAS" -> julio-alas-1943 (probable-multi(julio-alas-1943,julio-alas-1865))
- 1970 club-atletico-independiente: "Juan José DE MARIO" -> juan-jose-de-mario-1941 (probable-multi(juan-jose-de-mario-1941,juan-jose-de-mario-1865))
- 1970 club-atletico-los-andes: "Jorge Alberto CORDERO" -> jorge-alberto-cordero-1865 (probable-multi(jorge-alberto-cordero-1865,jorge-alberto-cordero-1865-2))
- 1970 club-atletico-san-martin-san-juan: "Ricardo VIZZO" -> ricardo-vizzo-1865 (probable-multi(ricardo-vizzo-1865,ricardo-vizzo-1865-2))
- 1970 club-atletico-san-martin-san-juan: "Raúl CARDOZO" -> raul-cardozo-1865 (probable-multi(raul-cardozo-1865,raul-cardozo-1865-2,raul-cardozo-1865-3))
- 1970 gimnasia-y-esgrima-de-jujuy: "José René HERRERA" -> jose-rene-herrera-1865 (probable-multi(jose-rene-herrera-1865,jose-rene-herrera-1865-2))
- 1970 kimberley-mar-del-plata: "Salvador Héctor CATALANO" -> salvador-hector-catalano-1865 (probable-multi(salvador-hector-catalano-1865,salvador-hector-catalano-1865-2))
- 1970 kimberley-mar-del-plata: "Rubén Alberto LUCANGIOLI" -> ruben-alberto-lucangioli-1865 (probable-multi(ruben-alberto-lucangioli-1865,ruben-alberto-lucangioli-1865-2,ruben-alberto-lucangioli-1865-3,ruben-alberto-lucangioli-1865-4))
- 1970 kimberley-mar-del-plata: "Carlos Rodolfo RAMIREZ" -> carlos-rodolfo-ramirez-1865 (probable-multi(carlos-rodolfo-ramirez-1865,carlos-rodolfo-ramirez-1865-2))
- 1970 kimberley-mar-del-plata: "Eduardo Rolando UCHA" -> eduardo-rolando-ucha-1865 (probable-multi(eduardo-rolando-ucha-1865,eduardo-rolando-ucha-1865-2,eduardo-rolando-ucha-1865-3))
- 1970 kimberley-mar-del-plata: "Luis José FORTUNATO" -> luis-jose-fortunato-1865 (probable-multi(luis-jose-fortunato-1865,luis-jose-fortunato-1865-2))
- 1970 newells-old-boys: "Enrique Alberto CAVOLI" -> enrique-alberto-cavoli-1865 (probable-multi(enrique-alberto-cavoli-1865,enrique-alberto-cavoli-1865-2))
- 1970 quilmes-cricket-club: "Marcos Ernesto COMINELLI" -> marcos-ernesto-cominelli-1865 (probable-multi(marcos-ernesto-cominelli-1865,marcos-ernesto-cominelli-1865-2))
- 1970 quilmes-cricket-club: "Jorge Ubaldo TRAVERSO" -> jorge-ubaldo-traverso-1947 (probable-multi(jorge-ubaldo-traverso-1947,jorge-ubaldo-traverso-1865))
- 1970 quilmes-cricket-club: "José Carlos MAGLIOLO" -> jose-carlos-magliolo-1943 (probable-multi(jose-carlos-magliolo-1943,jose-carlos-magliolo-1865))
- 1970 quilmes-cricket-club: "Roberto Jesús PUPPO" -> roberto-jesus-puppo-1937 (probable-multi(roberto-jesus-puppo-1937,roberto-jesus-puppo-1865))
- 1970 river-plate-buenos-aires: "Ramiro PEREZ" -> ramiro-perez-1865 (probable-multi(ramiro-perez-1865,ramiro-perez-1865-2))
- 1970 rosario-central: "Norberto Américo MENUTTI" -> norberto-americo-menutti-1943 (probable-multi(norberto-americo-menutti-1943,norberto-americo-menutti-1865))
- 1970 rosario-central: "Julio Antonio CORREA" -> julio-antonio-correa-1945 (probable-multi(julio-antonio-correa-1945,julio-antonio-correa-1865))

## Next ideas
1. Births for the 482+ placeholder men once the Wikipedia/Wikidata rate limit lifts (es Wikipedia -> Wikidata P569 with the club in P54), most-used men first.
2. The club roster pages of the 1969/1970 PDFs (full name, matches, previous club) read with a layout-aware parser: gives previous clubs (transfers) and men missing from garbled blocks.
3. Same PDF method for 1971 and 1972 (Metropolitano + Nacional), then Ferro/San Telmo and the Primera B clubs.

## Validator
`python tools/data/validate_staging.py --incoming RB3-ARG69SQ` (develop base, ~17 min): 638 errors, all "unknown person" for the 413 research-only ids above (no other error kind); 113210 warnings (staging-wide, mostly pre-existing).
