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
See clubs.json (the count is in the commit message and the final report). Countries done so far: Argentina, Brazil, Peru, Colombia, Chile, Uruguay, Ecuador, Venezuela (a few each); Paraguay and Bolivia still open.

## Gaps and next
- Pages that gave a 404 under the title tried: Asociación_Deportiva_Cajamarca, Comerciantes_Fútbol_Club, Club_Almirante_Brown_(Arrecifes), Club_Atlético_Agropecuario_Argentino, Defensores_Unidos_(Zárate), Estudiantes (Buenos Aires), Gimnasia y Tiro, Tristán Suárez, Club_Gimnasia_y_Esgrima_(Mendoza): need other titles via the clubs' own list pages.
- Central Norte (Argentina): the es page is a disambiguation (Tucumán 1911, Salta 1921, Resistencia 1926); which one plays the tables is not decided.
- Several records read only the first 100,000 characters.
