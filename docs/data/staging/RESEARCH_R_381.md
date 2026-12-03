# R-381: South American second-division clubs 2026 (lane, 2026-12-03)

Sonnet. Fetch tool only (es/en.wikipedia.org `action=raw` page text; link lists from `api.php?prop=links` of the 2026 league pages: Serie B de Ecuador 2026, División Intermedia 2026, Copa Simón Bolívar 2026 (Bolivia), 2026 Primera Nacional, 2026 Liga FUTVE 2, 2026 Liga 2 (Peru)). No bot check or refusal met; text on fetched pages treated as data. Pages came through the fetch tool's small summariser, so every record is `unverified`. No new matches or people; no coordinates read. Titles are links printed on the league pages; a title that is a red link or has no link is not written. Validated with `staging.py validate --incoming R-381`: 0 errors. The proposed correction rows were checked by hand (club `club-atletico-vinotinto` exists; fields name, fullName, nameHistory).

## (1) Alias check of the 60 names (accent-insensitive on id, name, fullName, aliases, nameHistory of staging + core: no exact hit for any of the 60; decisions by page)
- Already with an id (no record): Estudiantes (BA) = `estudiantes-buenos-aires`; Gimnasia y Esgrima (J) = `gimnasia-y-esgrima-de-jujuy`; San Martín (T) = `club-atletico-san-martin-tucuman`; Inter Palmira = `internacional-futbol-club-de-palmira` (R-360 "Inter de Palmira"); Deportivo Miranda = `deportivo-italia-caracas` (renamed Deportivo Miranda 2023); Universitario S.F.X.CH. = `universitario-de-sucre` (R-357); Santo Domingo / Fancesa: see below.
- Hint-only names: Aragua = `aragua-futbol-club` (en page "Aragua F.C.": full name Aragua Fútbol Club, 20 August 2002, Maracay; same club); Ayacucho = `ayacucho-fc` (the 2026 Liga 2 page links "Ayacucho FC"); Monagas B, Zamora B, Academia Puerto Cabello B, Sport Huancayo II = reserve sides, parent club, no record. Mineros Potosí, Libertad (Pando, Quillacollo), Nacional (Sucre, La Pampa, Senac), Independiente, Atlético (Barinas, Sucre), Olympic: no page linked on a league page, no match: left open.
- Atlético Rojiblanco (Ecuador Serie B 2026 champion) = `club-atletico-vinotinto`: the es page "Atlético Fútbol Club (Guayaquil)" says it is "también conocido como Atlético Rojiblanco", founded 10 May 2022 as Club Atlético Vinotinto, renamed in February 2026, and bought the Serie B place of Club Atlético Vinotinto. `proposed/staging_corrections.json` sets name, fullName and nameHistory (to 2026). Ground of the page: Estadio Christian Benítez Betancourt (staged), the page is inconsistent about the home venue.
- Vinotinto Ecuador (runner-up) = NEW `vinotinto-del-ecuador-futbol-club` (Cuniburo FC 1992, renamed 2024), a different project from Atlético Vinotinto (the page cites an article "¿Quiénes son Vinotinto FC y Atlético Vinotinto?").
- Cuenca Juniors (2023) is not `deportivo-cuenca`; Liga de Portoviejo is not `ldu-quito` or `ldu-loja`; 10 de Noviembre Wilstermann Cooperativas (Potosí) is not `jorge-wilstermann-cochabamba`; García Agreda is not `union-central-tarija`; Ferrocarril Midland is not `midland-athletic` or `derby-midland`; Estudiantil CNI is a new Iquitos club.
- Santo Domingo (Ecuador) = NEW `sociedad-deportivo-santo-domingo` (the es title Club_Deportivo_Vargas_Torres redirects to it; page dates the franchise 1983 as Vargas Torres of Esmeraldas, renamed March 2026). Whether it is the same club as the earlier Santo Domingo IK9 (2015) is not settled by the page: record follows the Serie B franchise.

## (2) Records written (15 clubs, 10 grounds, en + es histories; no pt: no Brazilian club in the list)
- Ecuador 4: Cuenca Juniors, Liga de Portoviejo, Santo Domingo, Vinotinto del Ecuador.
- Paraguay 3: 3 de Noviembre, Paraguarí Atlético Club, Doctor Benjamín Aceval.
- Bolivia 5: 10 de Noviembre Wilstermann Cooperativas, FATIC, García Agreda, Empresa Minera Huanuni, Universitario del Beni.
- Argentina 2: Acassuso, Ferrocarril Midland. Peru 1: Estudiantil CNI.
- Grounds written: Serrano Aguilar, Reales Tamarindos, Etho Vega, Dr. Rubén Ramírez, General Bruguez, Isidro Roussillón Pascottini, Manuel Flores, José Lorgio Zambrano, La Quema, Ferrocarril Midland. Reused (staged): Víctor Agustín Ugarte (Potosí), IV Centenario (Tarija), Municipal de El Alto, Max Augustín (Iquitos), Atahualpa.
- Champions and promoted clubs of the R-379 events all have ids now (Novorizontino = `furia-novorizontino`, Maringá, Plaza Colonia, Envigado, Deportes Quindío, Cobreloa, Santaní, Godoy Cruz, Atlético Rojiblanco = `club-atletico-vinotinto`).

## Still without a record (39 of the 60: 38 Bolivia + Barquisimeto)
- Bolivia (no club article linked on the 2026 Copa Simón Bolívar page; links that exist go to municipalities, not clubs): 26 de Febrero, AFIZ, Amanecer, Astros de Pando, Bilbao Rioja, C.D. Filadelfia, C.D. Kivón, C.D. Pucarani, Chaco F.C. Pando, Ciudad N.S.C. Academia, Deportivo A y B, Deportivo Escara, Deportivo Shalon, El Sena, Esperanza, F.C. 22 de Octubre Caracollo, F.C. Tomina Lions, Fancesa, Germán Busch, Highland Players, I.N. San Juan, Impacto Deportivo (CID), Ingenieros, Ingenio Fútbol, Israel University, Los Ángeles F.C. (Cotoca), Mi Llajta, Municipal (Tarija), Primero de Mayo, Río San Juan Humi, San Martín (Yacuiba), Tiquipaya, Torrez El Alto, Universitario de Tarija, Virgen de Chijipata, Virginia U.S.C..
- Venezuela: Barquisimeto S.C. (en link is a red link: page missing). Héroes de Falcón: red link (R-360).
- Not tried: departmental league pages (Asociación Cruceña, Tarijeña, Cochabamba, Oruro, La Paz, Pando, Beni) as a source of club-article links for the Bolivian names; the 2025 Primera Nacional / Liga 2 pages for other clubs outside this list.

## Unsure
- Santo Domingo (see above); Acassuso page is outdated (infobox says Primera Nacional, text Primera B, squad dated 2019); Ferrocarril Midland founding date printed twice (26 April or 28 June 1914; only the year used); Paraguarí AC honours belong to the Selección; Atlético F.C. page names two home grounds.

## Next
1. Bolivian departmental league pages (and the Copa Bolivia 2026 page) for the club-article links of the ~38 unlinked Bolivian names.
2. Re-read the unfinished competitions after 9 Dec (R-379 follow-up).

## Fold (R-381, 2026-12-03)
- `incoming/R-381/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
