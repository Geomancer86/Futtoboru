# R-357: South American second-division clubs after R-354 (lane, 2026-12-03)

Sonnet. Fetch tool only (es.wikipedia.org; pt.wikipedia.org for Brazil); no bot check or refusal met; text on fetched pages treated as data. Pages came through the fetch tool's small summariser (first 100,000 characters per page), so every record is `unverified`. No new matches or people. Club records carry en + es histories (+ pt for Brazil) and a ground where a capacity or date is printed; coordinates not read; fields the page does not print are left out.

## (1) Alias check decisions (unsure pairs of RESEARCH_R_354.md)
- Cajamarca (Peru, Liga 2 2025) = NEW club `fc-cajamarca` (Fútbol Club Cajamarca, founded 5 Jan 2023, Cajamarca; Liga 2 2025 champion). It is NOT `utc-cajamarca` (Universidad Técnica de Cajamarca, 1964): the es Liga 2 2025 page lists FC Cajamarca and no UTC.
- Cantolao = `academia-deportiva-cantolao` (same full name, Callao, listed in the es Liga 2 2025 page as Academia Cantolao). Confirmed, no new record.
- Comerciantes (Peru) = NEW club needed: the es Liga 2 2025 page lists "Comerciantes FC" (Asociación Deportiva Comerciantes Fútbol Club, Iquitos), not `comerciantes-unidos` (Cutervo, Cajamarca). Not yet written (page title not found, 404 for Comerciantes_Fútbol_Club).
- Universitario (USFX) (Bolivia) = `universitario-de-sucre`: the es page names the club Club Deportivo Universitario San Francisco Xavier, "más conocido como Universitario de Sucre"; "USFX" is the abbreviation of the owner university only. Same club, medium confidence.
- Moquegua (Peru) = new `club-deportivo-moquegua` (founded 2021 as UCV Moquegua). The tables' UCV = Club Deportivo Universidad César Vallejo of Trujillo (a different club; not written yet).
- Not merged (a staged id matched only a part of the name; no page read for the other club, so the pair stays open until its own page is read): Atlético Goianiense v `atletico-clube-de-portugal` (the Goianiense page was read and prints Atlético Clube Goianiense of Goiânia, so it is a new record `atletico-clube-goianiense`); Caxias v `duque-de-caxias-futebol-clube`; Botafogo-PB v `botafogo-football-club`; Ypiranga v `club-athletico-ypiranga-sao-paulo`; Deportes Santa Cruz v `santa-cruz-futebol-clube`; Los Andes v `universidad-de-los-andes-fc`; Fernando de la Mora v `sport-colombia-fernando-de-la-mora`; Libertad F.C. (Bolivia) v the Asunción and Montevideo Libertad. Unión Tarija = `union-central-tarija` (its R-258 note says the page is headed Club Unión Tarija; same club by that note).
- Already with ids (no record needed): Coritiba, Ponte Preta, Albion (`albion-uruguay`), Deportivo Maldonado (`cd-maldonado`), Cúcuta (`cucuta-deportivo`), Jaguares (`jaguares-de-cordoba`), Universidad de Concepción, Deportes Concepción, Rubio Ñu, Real Potosí (`club-bamin-real-potosi`), Trujillanos, Gimnasia y Esgrima de Jujuy.
- Remaining unsure pairs not worked (country-name coincidences with other countries, left as R-354 listed them): Colegiales, Colón, Racing (C), 3 de Febrero, Guadalajara, San Luis, Independiente (CG), River Plate (PY), San Lorenzo (PY), Santos (PE), Bolívar (VE), Monagas B and Puerto Cabello B (reserve sides, no record), Barquisimeto.

## (2) Club records written
clubs.json (en + es, pt for the Brazilian clubs; grounds where a capacity or opening is printed). Written: Argentina 20 (Gimnasia y Esgrima de Mendoza, Estudiantes de Río Cuarto, Madryn, Alvarado, Chaco For Ever, Agropecuario, Almirante Brown, Maipú, Morón, Güemes, Mitre SdE, San Martín T, San Telmo, Gimnasia y Tiro, Tristán Suárez, San Miguel, Los Andes, Talleres RdE, Estudiantes BA, Defensores Unidos); Brazil 13 (Londrina, ABC, Atlético Goianiense, Avaí, CRB, Cuiabá, Vila Nova, Remo, Brusque, Confiança, Tombense, Operário Ferroviário, Amazonas); Peru 8 (FC Cajamarca, Moquegua, Coopsol, Llacuabamba, Pirata, UCV Trujillo, ADA Jaén, Bentín Tacna Heroica); Colombia 4 (Real Santander, Real Cundinamarca, Barranquilla, Bogotá); Chile 2 (Recoleta, Santa Cruz); Ecuador 3 (9 de Octubre, Gualaceo, 22 de Julio); Uruguay 1 (La Luz); Venezuela 5 (Angostura, Real Frontera, Ureña, Titanes, Atlético El Vigía). Deportivo Miranda = `deportivo-italia-caracas` (already staged as R-243: founded 1948 as Deportivo Italia, Deportivo Miranda from 2023); no new record.
Champions and promoted clubs of the R-354 events: all now have an id (new this batch: Gimnasia y Esgrima de Mendoza, Estudiantes de Río Cuarto, Londrina, FC Cajamarca, Madryn, Moquegua).

## Still without an id (55 of the R-354 list)
- Argentina 2: Central Norte (es page is a disambiguation: Tucumán 1911, Salta 1921, Resistencia 1926; which one is in the tables not decided), Defensores de Belgrano (Villa Ramallo; es title not found).
- Bolivia 21: 1 de Mayo, ABB, Chaco F.C., Chocorosi, Ciudad Nueva S.C., Deportivo Shalon, Fancesa, Ingenieros, Ingenio, Libertad F.C., Municipal Tarija, Nacional Sucre, Nueva Cliza, Olympic, Pucarani, Río San Juan Humi, San Juan F.C., Tiquipaya, Torre Fuerte, Universitario de Pando, Unión Tarija (maps to `union-central-tarija`; pages for the rest not tried).
- Brazil 10: Anápolis, Athletic (MG), Botafogo-PB, CSA, Caxias (RS), Floresta, Itabaiana, Maringá, Retrô, Ypiranga (RS).
- Colombia 2: Inter Palmira, Orsomarso (es titles tried 404).
- Ecuador 6: Atlético Vinotinto, Chacaritas, Independiente Juniors (404), Leones, San Antonio, Vargas Torres (the es title Club_Deportivo_Vargas_Torres redirects to Sociedad Deportivo Santo Domingo, which prints a Vargas Torres franchise of Esmeraldas becoming Santo Domingo in March 2026; not conflated here).
- Paraguay 4: 12 de Junio (404), Encarnación (404), Fernando de la Mora, Pastoreo.
- Peru 2: Comerciantes (Iquitos; es title not found), San Marcos (the es page FC_San_Marcos is the Nicaraguan club; the Huaraz club's title not found).
- Uruguay 3: Artigas, Cerrito (404), Uruguay Montevideo.
- Venezuela 5: Barquisimeto, Dynamo Puerto, Héroes de Falcón (404), and the reserve sides Academia Puerto Cabello B and Monagas B (no record by design).

## Gaps and next
- es titles that gave 404: Asociación_Deportiva_Cajamarca, Comerciantes_Fútbol_Club, Club_Almirante_Brown_(Arrecifes), Club_Atlético_Agropecuario_Argentino, Defensores_Unidos_(Zárate), Defensores_de_Belgrano_(Villa_Ramallo), Club_Gimnasia_y_Esgrima_(Mendoza), Orsomarso, Inter_Palmira, Cerrito_Football_Club, Club_Deportivo_12_de_Junio, Sportivo_Encarnación, Independiente_Juniors, Héroes_de_Falcón_Fútbol_Club. The opensearch API of es.wikipedia returned the neighbourhood page for Cerrito, not a club; titles need another route (the league pages' links).
- All records read the first 100,000 characters of each page only; the Palmarés sections were often cut off, so honours lists are partial. Coordinates not read.
- Next: R-357b for the 55 above (Bolivia first: 21 clubs, es pages of the 2025 Copa Simón Bolívar groups), then the Deportivo Miranda/Italchacao and Quilmes style name chains for the older clubs.

## Fold (R-357, 2026-12-03)
- `incoming/R-357/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 56 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 49 new, 0 identical, 2 differing, 0 squads unioned
- `text/en/history.json`: 56 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 56 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - grounds.json: `estadio-pablo-comelli` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `estadio-jorge-basadre-tacna` differs from the top-level record (top-level kept, sources/notes merged)
