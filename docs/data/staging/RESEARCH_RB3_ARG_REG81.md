# RB3-ARG-REG81: the Argentine interior route, 1981-88 (D85, forward years)

Builds on RB3-ARG-REG73 / REG73B (CSV shapes, club-id rules, league ids), RB3-ARG81CL (club ids, already folded), and the staged RB3-ARG81R / 85R league tables (not duplicated: no tie results here). No Wikidata. Pages read with the fetch tool (small-model summaries, not raw HTML): `sourced` = two different pages (or two sections that print the same fact) agree; `unverified` = one read; `differs` = reads disagree. Clubs only. Plain GETs, serial; no 403s or challenges. Dead URLs: `Campeonato_Nacional_de_1985` (404, not retried, no variant guessed; the working `Campeonato_Nacional_<year>_(Argentina)` titles came from a search result).

## Files
- `regional_champions_1981-88_RB3-ARG-REG81.csv`: 260 rows (every tournament the es Wikipedia table prints per season), 24 leagues (the 23 of REG73 + Jujeña from REG73B), 1981-88. Columns of REG73 plus `nacional_plaza_same_year` / `_is_champion` / `_next_year`, comparing each champion with the RSSSF plaza of the league. No runner-ups: none of the pages print them (Cultural's "SZ" column is undefined, not read as runner-up). Confidence: 250 `unverified`, 8 `sourced` (Santafesina: champions table and the page's own all-time list agree), 2 `differs` (Cultural 1985, Correntina 1981 Apertura).
- `torneo_regional_entrants_1981-85_RB3-ARG-REG81.csv`: 384 rows = Regional entrants (1981 78, 1982 78, 1983 72, 1984 75, 1985 81). REG73 shape; `zone` is the RSSSF group label; `league_printed` only where es Wikipedia prints it (all 78 of 1981, 37 clubs of zones 1-3 in 1982; the es 1983-85 articles print no league column). `qualified_to_nacional` is joined from the qualifiers file. 143 `sourced` (1981 all 78: es table + RSSSF; 1982 zones 1-3: 37; 1983: the 28 clubs the es table prints), 241 `unverified` (RSSSF only).
- `nacional_qualifiers_1981-85_RB3-ARG-REG81.csv`: 64 rows. `sourced` 62 (RSSSF and the es Nacional page agree on the club and on the route; for the Regional also the es Torneo Regional article), 2 `differs` (es only, see below). Per year (sourced): 1981 11 (7 league + 4 Regional), 1982 13 (6 + 7), 1983 13 (7 + 6), 1984 13 (7 + 6), 1985 12 (6 + 6).
- `plazas_fijas_1981-85_RB3-ARG-REG81.csv`: per year the counts, participants, the printed rule text and the sources.
- `change_1986_torneo_del_interior_RB3-ARG-REG81.csv`: the 1985/86 change as printed, the Torneo del Interior editions 1986, 1986-87, 1987-88, 1988-89 (promoted clubs).
- `proposed/new_clubs.json`: 22 `-ar-unresolved` stubs (league champions with no id in staging or core; town is the league seat, `placeholder`).

## The route in 1981-85 (as found)
- Every year the Nacional took 19 (1983-85), 18 (1982) or 17 (1981) clubs from the Metropolitano plus the interior: "plazas fijas" (clubs qualified by their regional league; es: "Los N equipos del interior clasificados por sus ligas") and the Torneo Regional winners ("Los N equipos clasificados en el Torneo Regional").
- The plaza by league is **not** always the champion of that year's league title as the es league page prints it: in Mendoza (1984 Gimnasia y Esgrima, 1985 Huracán Las Heras) and Mar del Plata (1982 San Lorenzo, 1984 Kimberley) the plaza holder is the previous year's champion; in Tucumán 1983/84 the plaza holder is also the Y-1 champion; Salta and Jujuy drift in the same way (1981 Gimnasia y Tiro vs Central Norte, 1982 Gimnasia vs Cuyaya). Reading: the plaza of Nacional Y goes to the club that won the league's season ending before the Nacional starts, which is the es table's year Y-1 in these leagues; no page states it. See the `nacional_plaza_*` columns.
- Torneo Regional editions: 1981 (Feb-Jul 1981, 78 entrants, 4 places, finalists of the eight-group knockout qualify directly, losers play an Extra Phase for the other two), 1982 (held 18 Oct-21 Dec 1981, "1982-83" in the es title), 1983 (72 "ganadores de las plazas de sus ligas", 6 places, ties decided by coin toss for Andino and Renato Cesarini), 1984 (6 places), 1985 (81 entrants, 6 groups, 6 places, "el último que otorgó clasificados a Campeonato Nacional").
- Nacional qualifiers by year, 1981-85, are in the CSV; all 62 sourced rows match RSSSF `argint81..85`.

## The 1986 change as found (not interpreted)
- es Nacional 1985: "el último de este tipo que se jugó en la Primera División"; "con la reestructuración de los torneos, se produjo la participación orgánica de los equipos indirectamente afiliados". es Torneo Regional 1985: "fue el último que otorgó clasificados a Campeonato Nacional".
- AFA created the Campeonato Nacional B in 1985/86; the Torneo del Interior (1986-1995) became "la vía de acceso" of the regional-league clubs to the second division (third tier for indirectly affiliated clubs).
- Torneo del Interior 1986: transitional first edition, aimed to "ascender trece equipos para el nuevo Campeonato Nacional B", played while the last Torneo Regional was still being run, 14 provinces, each league ran its own qualifier (Córdoba designated Belgrano, Misiones Guaraní Antonio Franco). The 13 promoted (ids in the repo): Atlético Concepción `atletico-concepcion-tucuman`, Belgrano `club-atletico-belgrano`, Central Córdoba (SdE) `club-atletico-central-cordoba-santiago-del-estero`, Central Norte `club-atletico-central-norte-salta`, Chaco For Ever `chaco-for-ever`, Cipolletti `cipolletti`, Deportivo Maipú `club-deportivo-maipu`, Douglas Haig `douglas-haig-pergamino`, Ferro Carril Oeste (General Pico) `ferro-carril-oeste-general-pico`, Gimnasia y Esgrima (Jujuy) `gimnasia-y-esgrima-de-jujuy`, Guaraní Antonio Franco `guarani-antonio-franco-posadas`, Mandiyú `deportivo-mandiyu`, Unión (Villa Krause) `union-villa-krause`.
- Torneo del Interior 1986-87: 108 league-place winners, 6 zones, 57 clubs in the zonals, Zonal Noroeste and Sureste promoting one club each to Nacional B; Atlético Tucumán promoted. 1987-88: San Martín (Tucumán) and Estación Quequén; 1988-89: Atlético de Rafaela and Olimpo (es TdI article only). No per-league quota is printed for 1986+.

## Differences and oddities
- `differs` (qualifiers): 1982 Racing (Córdoba): es Nacional 1982 counts 8 Regional clubs and adds Racing; RSSSF and the Regional results show 7. 1985 Belgrano (Córdoba): es Nacional 1985 counts 7 Regional clubs (adds Belgrano), RSSSF and es Torneo Regional show 6 and name no Belgrano.
- 1984 Ferro Carril Oeste (General Pico): both RSSSF and es list it as qualified, but the RSSSF Group 2 final results read as a win for Germinal (Rawson). Kept as listed by both; a human should check the Group 2 final.
- Torneo Regional 1984: es says 48 participants in 6 zones; the RSSSF group lists sum to 75. The 75 are staged `unverified`.
- Sanjuanina: the fetch summary reads "Atlético Alianza" as champion in every year 1981-88 (plus a second club from 1983); treated as a parse artefact of the page list, a lead only. Córdoba (Cordobesa) 1986-87 and San Luis 1983 (no tournament held) have no champion row.
- Correntina 1981 Apertura: the table prints "Atlético Tucumán" (same slip as 1978 in REG73); kept as printed.
- Cultural 1985: the table lists All Boys, a footnote names Villa Mengelle (season cancelled early in a referees dispute).
- Near-twins left open: `azul-athletic-azul` vs the RB3-ARG85CL typo twin `azul-atheltic-azul`; `club-atletico-union-santiago` vs `union-santiago-santiago-del-estero`; `concepcion-futbol-club-tucuman` (Tucumana champion 1988) vs `atletico-concepcion-tucuman`; `independiente-el-bermejo` (province conflict kept from 81CL); Mitre (Gral. Baldissera) put on `bartolome-mitre-corral-de-bustos`, `unverified`; 1985 Germinal (Trelew) on `germinal-rawson`; Jorge Newbery (Tucumán, 1985) on `jorge-newbery-aguilares`; Sportivo Ferroviario (Corrientes champion) on `ferroviario-corrientes`; Deportivo Madryn on `club-social-y-deportivo-madryn`.

## Not done
- Leagues with no champion rows 1981-88: Rafaela, Concordia, Formosa, Confluencia (REG73B) and the many non-REG73 leagues (Neuquén, Bariloche, Santa Cruz, Chilecito, Villa Mercedes, Santo Tomé...). Champion second reads (club palmarés pages) not done; 250 rows stay `unverified`.
- Entrant leagues for 1983-85 and zones 4-7 of 1982 (no league column on es Wikipedia); the 1986-88 Torneo del Interior entrant lists (the staged 85R league tables hold them).
- The 1986 promoted clubs: only the six named by the es TdI article search snippet had a second mention.

## Sources
es Wikipedia: Torneo Regional 1981, 1982, 1983, 1984, 1985; Campeonato Nacional 1981-85 (Argentina); Torneo del Interior (1986-1995), 1986, 1986-87; the 24 league pages (Cordobesa, Tucumana, Mendocina, Marplatense, Santiagueña, Salteña, Sanjuanina, Santafesina, del Sur, Rosarina, Chaqueña, Correntina, Posadeña, Paranaense, Catamarqueña, Riojana, Sanluiseña, Cultural, Rionegrina, Valle del Chubut, Comodoro, Río Cuarto, Villamariense, Jujeña). RSSSF `tablesa/argint81..85`.

## Next
1. Champion second reads from club palmarés pages and the missing leagues (Rafaela, Concordia, Formosa, Confluencia, Neuquén).
2. Resolve the 22 stubs and the near-twins above; settle the 1984 Group 2 final (Ferro or Germinal) and the 1982/1985 `differs` rows.
3. Torneo del Interior 1986-88 route per league (which tournament decided each place) from the es edition pages' league sections.

## Fold (RB3-ARG-REG81, 2026-12-09)
- `incoming/RB3-ARG-REG81/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/new_clubs.json`: 0 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/new_clubs.json: differs from the top-level file (top-level kept)
- Fold note (B3 research PM, RB3-FOLD-1210): its proposed/new_clubs.json came as {batch, clubs:[...]}; folded by id by hand: 19 new, 3 differing (defensores-del-norte-catamarca, sanjustino-san-justo, sarmiento-la-banda: top kept).
