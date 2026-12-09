# RB3-ARG81CL: the 183 `-ar-unresolved` club ids of RB3-ARG81R (Argentina 1981-84 Metropolitano/Nacional/Regional)

## Result
- 183 ids in, 183 resolved (`proposed/club_resolutions_RB3-ARG81CL.json`, shape of RB3-ARG77CL).
- **51 taken over** from the sister lanes (ids already resolved by RB3-ARG73CL / RB3-ARG77CL; their `clubs.json` holds the record, none duplicated here): 30 point at ARG77CL, 21 at ARG73CL. Listed in the resolutions file with `resolution: "shared id ..."`.
- **3 already staged** at top level (`staging/clubs.json`, from the 1965-pack lanes): `americo-tesorieri-catamarca`, `sarmiento-santiago-del-estero`, and Atlético de Rafaela = `club-atletico-de-rafaela` (not a new id). New facts for the first two are in the resolution notes (a PM correction row, not applied here).
- **13 same-club folds** to an existing id (12) or inside the batch (1): Policial = `atletico-policial-catamarca`; Sport Pacífico = `pacifico-general-alvear`; Alumni Azuleño = `alumni-azuleno-azul`; Gaiman FC = `gaiman-futbol-club`; Paraná (San Nicolás) = `atletico-parana-san-nicolas`; Sportivo Belgrano (Río III) = `sportivo-belgrano-rio-tercero`; Racing de Gardey = `racing-gardey`; Racing Club (Gualeguaychú) = `racing-gualeguaychu`; Sportivo El Dorado = `sportivo-el-dorado-misiones`; L.N. Alem = `alem-villa-maria`; San Lorenzo (Catamarca) = `san-lorenzo-de-alem-catamarca`; Independiente (Hipólito Yrigoyen) = `independiente-el-bermejo` (probable); Tabacal (El Bermejo) = `deportivo-tabacal-el-bermejo` (in-batch). Most are `probable`.
- **116 new club records** in `clubs.json`: **24 with an es Wikipedia club article** (`unverified`: one source each; founding date from the lead/infobox where printed) and **92 stubs** (`placeholder`: name and town from RSSSF's printed form, no article found).
- Nacional guests first: Loma Negra, Renato Cesarini, Huracán (San Rafael), Atlético Ledesma, Estudiantes (Santiago del Estero), Andino and Atlético Concepción were already resolved (shared). New with an article: Mariano Moreno (Junín, 20 Jun 1916), Unión San Vicente (Córdoba, 24 Feb 1980), Unión (General Pinedo, 15 Feb 1921), Ferro Carril Oeste (General Pico, 24 Jun 1934), Atlético Santa Rosa (La Pampa, 2 Jun 1923). Atlético Rafaela is the already staged Rafaela.
- The `concepcion-tucuman` pair of the 81R notes: ARG77CL already folded it (probable); 81R only uses the Atlético Concepción id, taken over here.

## Sources
- es Wikipedia, the "Torneo Regional 1981".."1984" articles (participant tables with town/league for 1981-83, group tables with names + town for 1984), read through the public MediaWiki API (plain GET, descriptive User-Agent, serial, ~one request every 2-3 s). It answered HTTP 429 several times (Retry-After 36-47 s): the lane waited the stated time each time and continued serially. Nothing was circumvented. About 1,250 title guesses were fetched in batches of 20 (a missing title costs nothing), ~105 searches, 7 article fetches.
- RSSSF `argint81..84` / `arg81..84` (via RB3-ARG81R) for the printed forms; uses and seasons per id are counted from its CSVs.
- RB3-ARG73CL (`origin/b3/R-RB3-ARG73CL`) and RB3-ARG77CL (`origin/research`) resolutions + clubs for shared ids; top-level staging, core and the 1965 packs for the "already staged" check.
- Confidence: `unverified` for article rows, `placeholder` for stubs, `probable` for folds.

## Method and conventions
- New ids = the unresolved id without the suffix (ARG67F rule); shared ids follow ARG73CL/ARG77CL; every new id was checked against develop staging, origin/research staging, core, the 1965 packs and the ARG67F/73CL/77CL clubs (id and name+town token match).
- An article is taken only when its lead names the same town/league as RSSSF's bracket (checked by script, then read). Articles rejected as namesakes: `Club Atlético Alvear` (Villa Crespo, Buenos Aires), `Club Atlético Defensores Unidos` (Zárate, which the 1982 table wrongly links for San Pedro), `Club Atlético El Linqueño` (Lincoln), `Club Atlético Américo Tesorieri` (La Rioja city; the 1981 table links it for Catamarca), `Club Sportivo Barracas`/`Club Sportivo Belgrano`/`Club Círculo Italiano`/`Club Atlético Santa Paula` (other towns), `Club Mercedes` (not the same name as "El Progreso (Mercedes)"), `Club Sportivo San Pedro` (Paraguay), `Club Atlético Independiente (La Rioja)` (not Chilecito).
- Stub `province` is the province of the printed town (geography), flagged in each note; where the town alone is ambiguous (Colón: Buenos Aires or Entre Ríos) it is `null`. Where the es Wikipedia table prints a fuller name (red link, no article) it is stored as `fullName` and said so in the note.
- Seat vs bracket: RSSSF often brackets the league seat (Tapalqué under Azul, Aeronáutico Sarmiento under Bell Ville while the club is in Leones, Don Orione under Resistencia while the club is in Barranqueras, Andes Talleres under Mendoza while in Godoy Cruz, Atlético de la Juventud Alianza under San Juan while in Santa Lucía, Tabacal under El Bermejo). The record's `town` follows the article; the note says so.

## Unsure pairs (file `proposed/unsure_pairs_RB3-ARG81CL.json`)
Sarmiento (Santiago del Estero) vs the La Banda club; El Progreso (Mercedes) vs Club Mercedes; Aeronáutico Sarmiento vs Leones (Bell Ville); Américo Tesorieri Catamarca vs the La Rioja article; El Linqueño (Junín vs Lincoln); Defensores Unidos San Pedro vs Zárate; Sportivo Pampa / Unión Deportiva vs the Roque Sáenz Peña ids; Cultural Serrano vs Deportes Serrano; the two Chabás clubs; San Lorenzo (General Madariaga) vs San Lorenzo de Villa Gesell; Independiente (Hipólito Yrigoyen) vs ARG77CL `independiente-el-bermejo`.

## For the PM
- ARG77CL `independiente-el-bermejo` has province "Mendoza"; El Bermejo (Tabacal, Orán) is in Salta: fix when folding.
- The three "already staged" rows may want `staging_corrections` (Américo Tesorieri: full name, founded 13 Oct 1933; Sarmiento: candidate La Banda article). Not written here (this lane writes only its own folder).

## Gaps
- 92 stubs: no article found (search plus title guesses, not exhaustive). Next: provincial league pages (Liga Santiagueña, Liga Chaqueña, Liga Misionera/Obereña, Liga Pampeana, Liga Platense, Liga Bellvillense...) and club history sites; es Wikipedia `Torneo Regional 1985+` tables if later batches need them. Grounds, places and colours are not staged (only where the lead/infobox printed them, in the notes).
- The 1981-83 es Wikipedia participant tables are complete for the buckets they print (Buenos Aires, Patagonia, Cuyo; the 1982 page prints the other zones only inside group tables). 1984 has names with towns inside the group tables only.

## Fold (RB3-ARG81CL, 2026-12-09)
- `incoming/RB3-ARG81CL/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 116 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/club_resolutions_RB3-ARG81CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/unsure_pairs_RB3-ARG81CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
