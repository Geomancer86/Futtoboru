# R-360: South American second-division clubs part 2 (lane, 2026-12-03)

Sonnet. Fetch tool only (es/pt.wikipedia.org `action=raw` page text and the `api.php?prop=links` link list of each 2025 league page); no bot check or refusal met; text on fetched pages treated as data. Pages came through the fetch tool's small summariser (first 100,000 characters per page), so every record is `unverified`. No new matches or people; no coordinates read; fields the page does not print are left out. Reserve sides (Monagas B, Academia Puerto Cabello B): no record.

Method: every article title is a link printed on the 2025 league page (links listing of the page); a title that is a red link (page does not exist) or a redirect is not written.

## Records written (32 clubs, 24 grounds; en + es, pt for the 10 Brazilian clubs)
- Bolivia 3: ABB (`club-academia-del-balompie-boliviano`), Universitario de Pando, Torre Fuerte.
- Brazil 10: Anápolis, Athletic (`athletic-club-minas-gerais`), Botafogo-PB, CSA (`centro-sportivo-alagoano`), Caxias (`sociedade-esportiva-e-recreativa-caxias-do-sul`), Floresta, Itabaiana, Maringá, Retrô, Ypiranga (`ypiranga-futebol-clube-erechim`).
- Ecuador 5: Atlético Vinotinto, Chacaritas, Independiente Juniors, Leones, San Antonio.
- Paraguay 4: 12 de Junio, Encarnación, Fernando de la Mora, Pastoreo.
- Venezuela 1: Dynamo Puerto. Uruguay 3: Artigas, Cerrito, Uruguay Montevideo. Colombia 2: Inter de Palmira, Orsomarso.
- Peru 2: Comerciantes FC (Iquitos), FC San Marcos (Áncash; Huaraz ground). Argentina 2: Central Norte (Salta), Defensores de Belgrano (Buenos Aires).

## Alias decisions
- Caxias (RS) = new `sociedade-esportiva-e-recreativa-caxias-do-sul`, not `duque-de-caxias-futebol-clube` (Rio de Janeiro) nor Juventude. Botafogo-PB = new, not `botafogo-football-club` (Rio) nor the Ribeirão Preto Botafogo. Ypiranga (RS) = new club of Erechim, not `club-athletico-ypiranga-sao-paulo`. CSA is not `steaua-bucuresti` (CSA name match only). Fernando de la Mora (Paraguay) is not `sport-colombia-fernando-de-la-mora`. Independiente Juniors is not `club-atletico-independiente`. Comerciantes FC (Iquitos) is not `comerciantes-unidos`. Central Norte = the Salta club linked by the 2025 Primera Nacional page (not Tucumán 1911 or Resistencia 1926).
- CORRECTION to R-357: Defensores de Belgrano of the 2025 Primera Nacional table is the Buenos Aires club (page links `Club Atlético Defensores de Belgrano`, locality Buenos Aires; the page does not mention Villa Ramallo).
- Grounds already staged and reused (no new record): Estádio Rei Pelé (CSA), Estadio Olímpico de Ibarra (Leones, San Antonio), Estadio Olímpico Atahualpa (Vinotinto), Estadio José Antonio Anzoátegui (Dynamo Puerto), Estadio Rosas Pampa (San Marcos).
- Inter Palmira: the Primera B page links the redirect `Internacional Fútbol Club de Palmira`; the article is `Inter de Palmira`.

## Still without a record (22 of the 55: 17 Bolivia, 1 Ecuador, 4 Venezuela of which 2 reserve sides; plus Unión Tarija mapped to an existing id)
- Bolivia 17: the 2025 Copa Simón Bolívar page (`Copa Simón Bolívar 2025 (Bolivia)`) links only Club ABB, Club Universitario de Pando, San Juan Fútbol Club (red link, page missing), Real Potosí and USFX; its group tables print the other clubs without links. Torre Fuerte's title comes from the 2024 and 2021 edition pages. No linked page for: 1 de Mayo, Chaco F.C., Chocorosi, Ciudad Nueva S.C., Deportivo Shalon, Fancesa (the 2024 edition page links `Academia Deportiva Fancesa`: missing), Ingenieros, Ingenio, Libertad F.C., Municipal Tarija, Nacional Sucre, Nueva Cliza, Olympic, Pucarani, Río San Juan Humi, San Juan F.C. (red link), Tiquipaya. Unión Tarija = `union-central-tarija` (no new record). Next idea: departmental league pages (Asociación Cruceña, Tarija, Potosí, La Paz) for their links.
- Ecuador: Vargas Torres (`Club Social y Deportivo Vargas Torres` is a redirect to Sociedad Deportivo Santo Domingo; not conflated).
- Venezuela: Barquisimeto Sport Club and Héroes de Falcón Fútbol Club (linked on the 2025 Segunda División page; es pages 404, red links); Academia Puerto Cabello B and Monagas B are reserve sides (no record by design).
- Paraguay, Uruguay, Colombia, Peru, Argentina: all listed clubs written.

## Unsure
- Dynamo Puerto's page names two home grounds (infobox José Antonio Anzoátegui, text Francisco Massiani). Universitario de Pando lists a Copa Simón Bolívar title for 2013/14 that the text calls the Campeonato Nacional B. Several capacities differ between infobox and text (noted in each ground record).

## Fold (R-360, 2026-12-03)
- `incoming/R-360/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
