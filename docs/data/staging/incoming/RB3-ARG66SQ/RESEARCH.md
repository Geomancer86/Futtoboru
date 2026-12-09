# RB3-ARG66SQ: Primera Division 1966 (20 clubs) squads and men

## Sources read
- **Main source (all 20 clubs):** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas - A.F.A. 1a Division - 1966"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1966.pdf; fetched with the fetch tool, text read with pdftotext).
  It prints, for each of the 380 matches, both XIs with full first names + surnames, the substitute goalkeeper (A.S.) and the coach (DT);
  goalkeeper changes are printed in brackets (no outfield substitutes in 1966). 759 of 760 club line-ups parsed (one Platense line-up is lost in the
  PDF text layer). Every man in `seasons/1966/squads.json` is a man printed there; starts are counted per printed spelling and listed in each squad note.
  No positions are staged (the page prints none; slot order is not a source).
- rsssf.org/tablesa/arg66.html (table, one round-36 line-up Racing / Gimnasia); es Wikipedia "Campeonato de Primera Division 1966 (Argentina)"
  (top scorers only, no squads); es Wikipedia "Equipo de Jose" (Racing 1966 squad: Canadel and Vilanoba/Vilanova, Rambert, Vicente, Parenti, appearance table; agrees with the PDF).
- Wikidata SPARQL (query.wikidata.org through the fetch tool): per club, players with a P54 statement for the club (Argentine club, label in es/en), birth in 1920-1950,
  es label matching the surnames of the men still without a sourced birth. 20 queries; 27 births used. The es Wikipedia article is cited where Wikidata has a sitelink.
- national-football-teams.com: NOT used (club page 1966 list was fetched once for the club list only; squad pages not needed). historiadeboca / laferropedia not re-read (1965 lane notes).

## Counts
See the report (people, squads, corrections). 20 squads (the 20 clubs of docs/data/league_table_1966_argentina.csv, same ids); 538 distinct printed men, 299 reuse an existing staged id (the squads hold 536 entries, 2 surname-only men skipped),
237 are new (20 with a Wikidata birth, 217 on the 1865 placeholder because no page read prints a birth). 7 birth corrections for existing 1865-placeholder men
(`proposed/staging_corrections.json`, `applied: false`; the PM applies them).

## Method of identity (one man = one id)
A printed name is matched to staged/core men by surname + first-name initial; a man already in the club's staged squads (1965 line-ups etc.) is reused ("exact");
a unique man of plausible age (1915-1950) elsewhere is a "probable"; a unique Argentine 1865-placeholder man with the same first + last name is reused ("placeholder-reuse");
generated fillers (`generated: true`) are never reused. Rejected as too ambiguous (staged as new men): Oscar Lopez (Boca and Gimnasia, two men), Jose Gonzalez (Rosario Central),
Jose Dumas Rodriguez, Raul O. Perez, Luis Geronimo Lopez (A.S. of Argentinos and Lanus).
Goalkeepers who only appear as A.S. (bench) are in the squad with 0 starts ("may not have played").

## Gaps
- **Not staged, no first name printed:** "Zucca" (Newell's, 20 starts) and "Delem" (River, 6 starts). Need a Newell's / River club page.
- 217 new men on the 1865 placeholder (no birth read). Wikidata covers only ~10% of these men; es Wikipedia has no article for most Colon/Quilmes/Chacarita/Platense men.
- Spelling variants merged by hand: Hazam/Hazan (Newell's, same man: both printed once), D'Errico (Quilmes), Ruiz/Ruiz (Platense), Chaves (Quilmes).
- A man listed in two clubs (mid-season moves, source prints both): roque-avallay-1945 (Independiente 1 start, then Newell's 32), eduardo-curia-1865 (Velez 1 start, Lanus 6),
  isaac-andrade-1937 (Atlanta 2, Quilmes 26). Validator treats it as a warning for 1966 (not a pack season); no `moves` rows written (the PDF gives no dates in the text read).
- Coaches (DT) are in the squad notes with match counts, not staged as people/officials (no birth, and officials are PM-shaped).
- Start-of-season vs end: the PDF has no transfer list; it shows only who started which match.
- Country is `argentina` for every new man (nationality not printed): Uruguayan/Paraguayan imports (e.g. Cubilla, Matosas, Bordon, Rambert?) are marked only where already staged with another country.

## Unsure id pairs (decided, but not certain)
- argentinos-juniors: "Raúl Decaría" -> raul-decaria-1939 (probable; born 1939-05-22)
- argentinos-juniors: "Mario Bonczuk" -> mario-bonczuk-1939 (probable; born 1939-10-22)
- argentinos-juniors: "Néstor Sanguinetti" -> nestor-sanguinetti-1865 (placeholder-reuse; born 1865)
- argentinos-juniors: "Rubén Zárate" -> ruben-zarate-1865 (placeholder-reuse; born 1865)
- club-atletico-huracan: "Alfredo Obberti" -> alfredo-obberti-1945 (probable; born 1945-08-12)
- club-atletico-huracan: "Eladio Zárate" -> eladio-zarate-1942 (probable; born 1942-01-14)
- boca-juniors: "Carlos Jorge Minoian" -> carlos-jose-minoian-1939 (probable; born 1939-04-21)
- boca-juniors: "Angel Rojas" -> angel-clemente-rojas-1944 (multi; born 1944-08-28)
- boca-juniors: "Norberto Menéndez" -> norberto-menendez-1936 (multi; born 1936-12-14)
- boca-juniors: "Hugo Zarich" -> hugo-zarich-1940 (probable; born 1940-03-17)
- newells-old-boys: "Ricardo Giménez" -> ricardo-fortunato-gimenez-1937 (probable; born 1937-02-26)
- newells-old-boys: "Zucca" printed with surname only (20 starts), not staged (no first name printed)
- newells-old-boys: "Roque Avallay" -> roque-avallay-1945 (probable; born 1945-12-14)
- newells-old-boys: "Juan Carlos Bertoldi" -> juan-carlos-bertoldi-1938 (probable; born 1938-05-10)
- colon-santa-fe: "Raúl Cardozo" -> raul-cardozo-1865 (placeholder-reuse; born 1865-01-01)
- colon-santa-fe: "Néstor Subiat" -> nestor-gilberto-subiat-1942 (probable; born 1942-10-12)
- colon-santa-fe: "Luis Medina" -> luis-medina-1940 (probable; born 1940-11-10)
- colon-santa-fe: "Néstor Errea" -> nestor-errea-1939 (probable; born 1939-04-27)
- colon-santa-fe: "Néstor Manfredi" -> nestor-manfredi-1942 (probable; born 1942-08-22)
- ferro-carril-oeste: "Daniel Rodríguez" -> daniel-rodriguez-1865 (placeholder-reuse; born 1865)
- estudiantes-la-plata: "Alberto Poletti" -> alberto-jose-poletti-1946 (multi; born 1946-06-20)
- estudiantes-la-plata: "Miguel López" -> miguel-angel-lopez-1942 (probable; born 1942-03-01)
- estudiantes-la-plata: "Raúl Madero" -> raul-horacio-madero-1939 (multi; born 1939-05-21)
- estudiantes-la-plata: "Juan Verón" -> juan-ramon-veron-1944 (multi; born 1944-03-17)
- estudiantes-la-plata: "Carlos Pachamé" -> carlos-pachame-1944 (multi; born 1944-02-25)
- estudiantes-la-plata: "Hugo Spadaro" -> hugo-spadaro-1865 (multi; born 1865-01-01)
- gimnasia-y-esgrima-la-plata: "Alfredo González" -> alfredo-gonzalez-1865 (placeholder-reuse; born 1865)
- gimnasia-y-esgrima-la-plata: "Carlos Castillo" -> carlos-castillo-1865-2 (placeholder-reuse; born 1865)
- gimnasia-y-esgrima-la-plata: "Néstor Borgogno" -> nestor-borgogno-1865 (placeholder-reuse; born 1865)
- gimnasia-y-esgrima-la-plata: "José Paflik" -> jose-paflik-1865 (placeholder-reuse; born 1865-01-01)
- velez-sarsfield: "Vladislao Cap" -> vladislao-cap-1934 (probable; born 1934-07-05)
- velez-sarsfield: "Osvaldo Biaggio" -> osvaldo-biaggio-1865 (placeholder-reuse; born 1865)
- velez-sarsfield: "Mario Rodríguez" -> mario-rodriguez-1937 (probable; born 1937-10-20)
- club-atletico-lanus: "Juan Guidi" -> juan-hector-guidi-1930 (multi; born 1930-07-04)
- banfield-athletic-club: "Nelson López" -> nelson-juan-lopez-1941 (multi; born 1941-06-24)
- banfield-athletic-club: "Fernando Areán" -> fernando-jose-arean-1942 (probable; born 1942-02-16)
- banfield-athletic-club: "José Sanfilippo" -> jose-sanfilippo-1935 (probable; born 1935-05-04)
- banfield-athletic-club: "José Ramos Delgado" -> jose-ramos-delgado-1935 (probable; born 1935-08-25)
- platense: "Rubén García" -> ruben-garcia-1865 (placeholder-reuse; born 1865-01-01)
- quilmes-cricket-club: "Isaac Andrade" -> isaac-andrade-1937 (probable; born 1937-07-13)
- quilmes-cricket-club: "Juan Valentino" -> juan-valentino-1865 (placeholder-reuse; born 1865)
- quilmes-cricket-club: "Pedro Cubilla" -> pedro-cubilla-1933 (probable; born 1933-05-25)
- racing-club-avellaneda: "Oscar Martín" -> oscar-raimundo-martin-1934 (multi; born 1934-06-23)
- racing-club-avellaneda: "Juan Rulli" -> juan-carlos-rulli-1937 (multi; born 1937-04-11)
- racing-club-avellaneda: "Jaime Martinoli" -> jaime-donald-martinoli-1940 (multi; born 1940-10-05)
- racing-club-avellaneda: "Néstor Rambert" -> nestor-rambert-1942 (probable; born 1942-08-08)
- club-atletico-atlanta: "Isaac Andrade" -> isaac-andrade-1937 (probable; born 1937-07-13)
- club-atletico-atlanta: "José Vázquez" -> jose-vazquez-1940 (probable; born 1940-12-07)
- club-atletico-atlanta: "Raúl O. Pérez" -> raul-perez-1865 (placeholder-reuse; born 1865)
- rosario-central: "José González" -> jose-tristan-gonzalez-1865 (placeholder-reuse; born 1865)
- rosario-central: "Marcelo Pagani" -> marcelo-pagani-1941 (probable; born 1941-08-19)
- rosario-central: "Enzo Gennoni" -> enzo-enrique-gennoni-1943 (probable; born 1943-04-27)
- rosario-central: "Aldo Poy" -> aldo-pedro-poy-1945 (multi; born 1945)
- rosario-central: "Luis Giribet" -> luis-giribet-1865 (placeholder-reuse; born 1865-01-01)
- rosario-central: "Daniel Alberto Carnevali" -> daniel-carnevali-1946 (probable; born 1946-12-04)
- river-plate-buenos-aires: "Juan Guzmán" -> juan-carlos-guzman-1941 (probable; born 1941-07-21)
- river-plate-buenos-aires: "Abel Vieitez" -> abel-vieitez-1865 (placeholder-reuse; born 1865)
- river-plate-buenos-aires: "Juan Lallana" -> juan-carlos-lallana-1938 (multi; born 1938-12-24)
- river-plate-buenos-aires: "Hugo D' Ambrosio" -> hugo-dambrosio-1865 (placeholder-reuse; born 1865)
- river-plate-buenos-aires: "Delem" printed with surname only (6 starts), not staged (no first name printed)
- river-plate-buenos-aires: "Humberto Horacio Ballesteros" -> humberto-ballesteros-1944 (probable; born 1944-05-08)
- river-plate-buenos-aires: "Pedro Prospitti" -> pedro-prospitti-1941 (probable; born 1941-07-24)
- san-lorenzo-de-almagro: "Carlos Buttice" -> carlos-adolfo-buttice-1942 (probable; born 1942-12-17)
- club-atletico-independiente: "Idalino Monges" -> idalino-monges-1940 (probable; born 1940-06-05)
- club-atletico-independiente: "Tomás Rolan" -> tomas-rolan-barrios-1936 (multi; born 1936-01-13)
- club-atletico-independiente: "Jesús Roldán" -> jesus-roldan-1865 (placeholder-reuse; born 1865)
- club-atletico-independiente: "Rubén Navarro" -> ruben-marino-navarro-1933 (multi; born 1933-03-30)
- club-atletico-independiente: "Raúl Savoy" -> raul-savoy-1940 (multi; born 1940-11-11)

Known staged duplicates found on the way (for the dedupe lane, not changed here): `fernando-parenti-1865` (Racing 1965) vs `fernando-david-parenti-1941` (born 1941-02-04 unstarred);
`miguel-loayza-1865` vs `miguel-angel-loayza-1938` (Wikidata gives 1940-06-21 for "Miguel Loayza", so these may be two men); `juan-jose-rodriguez-1937` (staged from the 1959 Boca squad, merged
into Racing 1965) vs `juan-rodriguez-1944` (Chile 1974 squad): the Racing "Yaya" Rodriguez is probably not the 1937 Boca man; `angel-clemente-rojas-1865/-1944/-1944-2`;
`alberto-jose-poletti-1865/-1946`; `joao-cardoso-1865/-1865-2` (Independiente and Newell's, same Brazilian born 1939-11/12-25); `tomas-rolan-1865` vs `tomas-rolan-barrios-1936`.
Wikidata conflicts not applied: Carlos Bilardo (born 1938-03-16 and 1939-03-16 both in Wikidata), Antonio Alcibar (printed "Alcabar", Newell's), Anibal Tarabini (printed "Roberto Tarabini").

## Next batch ideas
1. Births for the 217 placeholder men: Wikidata by name for the 1966 Boca/River/Independiente reserves, es Wikipedia club-history pages (Colon, Quilmes, Chacarita, Platense), bdfa.com.ar was 403 for earlier lanes.
2. Argentina 1966 non-Primera: Primera B 1966 (22 clubs) line-ups from the same PDF series (historical-lineups publishes the Ascenso volumes?), and substitutes/transfers (1966 transfer news) to date the Andrade/Curia/Avallay moves.
3. Coaches 1966 as officials (Pizzuti, Zubeldia, Lorenzo, Zof...) with births from Wikidata, shape per OFFICIALS_SHAPE_R-789.md.

## Validation
`validate_staging.py --incoming RB3-ARG66SQ`: first run found 1 error (new id luis-suarez-1865 was a dropped dedupe id; renamed luis-suarez-club-atletico-huracan-1865). The re-run did not finish within ~20 min on this machine (53k staged people), so 0 errors is not confirmed: the PM should re-run it at fold time.
