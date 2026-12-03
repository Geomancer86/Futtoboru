# R-354: South American second divisions 2025 (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org; es.wikipedia.org for Bolivia and Venezuela); no bot check or refusal met; text on fetched pages treated as data. Pages came through the fetch tool's small summariser (windows of 100,000 characters via `offset`), so every figure is `unverified`. Events only (`incoming/R-354/era/events.json`, 11 `press` news events, effects empty); no people, clubs or squads. Tables typed into scratch files (`.scratch/`, untracked) and checked in code: P = W+D+L, 3W+D less printed deductions (or plus printed bonus points) = points, points in order, GF sum = GA sum and wins = losses on full-league tables; round and group tables holding part of a league: the first three checks only. No 2025 second-tier South American event was staged before (grep of era/events.json).

## Staged (one event each)
Brazil Série B (champions Coritiba) and Série C (Ponte Preta, final 18/25 Oct); Argentina Primera Nacional (Gimnasia y Esgrima de Mendoza, both zones, final, whole Reducido as printed); Uruguay Segunda División (Albion, promotion play-offs); Colombia Primera B (Jaguares Torneo I, Cúcuta Deportivo Torneo II, both first-stage tables, finals, semi-final group points, top eight of the aggregate); Chile Primera B (Universidad de Concepción, liguilla); Paraguay División Intermedia (Rubio Ñu); Peru Liga 2 (Cajamarca; zone, group, descent tables, play-offs); Ecuador Serie B (Guayaquil City; first stage, promotion and relegation rounds); Bolivia Copa Simón Bolívar (Real Potosí; six group tables; es page); Venezuela Segunda División (Trujillanos; es page, two group tables, quarter and semi-finals).

## Table checks
All tables came out equal except:
- Venezuela, as printed on the es page (re-read to confirm): Angostura 28 played, 5-7-16 = 22 points, printed 27; Real Frontera 28 played, printed 11-5-2 (= 18 matches; its 38 points agree with 11 wins and 5 draws, so the printed 2 losses may be 12, not inferred). GF sum equals GA sum in both groups; wins differ from losses in the Occidental group because of the Real Frontera row.
- Bolivia group F: GF sum 44, GA sum 49 as printed (all other groups balance); left as printed.
- Peru Groups A and B: points are 3W+D plus the printed bonus (zone leaders 2, second 1): Cajamarca +2, Moquegua +1, Comerciantes +2, San Marcos +1; Mannucci's printed 2-point deduction holds (17 less 2 = 15).
- Chile: Santiago Morning 38 less 3 less 6 = 29 holds.

## Defects and gaps (left as printed)
- Brazil Série B: final top-scorer list beyond Pedro Rocha not read. Série C: the champion is not stated in words in the body text (aggregate row bolded, reference title 'campeã'); top-scorer totals beyond Iago Teles (8) not matched to players.
- Argentina: the page marks several sides 'bsr' without saying why (it decides ties on sporting advantage, not printed); goal attribution of the 11 October final not clear.
- Uruguay: no scorers for the first leg of the play-off final; top scorer not read; Atenas's advance on 'better season record' as printed.
- Colombia: semi-final group match scores and aggregate rows 9-16 not read; the Cúcuta ineligible-player 0-3 award is in the table but its sanction detail is not printed.
- Paraguay: no play-off printed; destination of Pastoreo and Guaraní (F) after relegation unclear on the page.
- Peru: no single final table; aggregate scores of the two-legged ties are not printed; Grupo Descenso table dated 20 September 2025 (final matches not on the page); top scorers cite an Instagram post (not a source).
- Ecuador: top scorer and playoffs not printed; round tables show 32 matches (carry-over of first-stage points not stated, not checked).
- Bolivia: no en page (404 for `2025_Copa_Simón_Bolívar_(Bolivia)`, es title `Copa_Simón_Bolívar_2025_(Bolivia)` read); the final's date and score and the knockout dates not printed; edition number differs between the es page (37th) and en list (32nd). The play-off dates (21 and 23 Dec 2025) are printed but the event is dated 7 December, the close of the Copa.
- Venezuela: no en article (`2025_in_Venezuelan_football` red link); es page prints no year in the infobox and no final result; event date month-level (16 Nov 2025).
- Dead titles (404): `2025_Uruguayan_Segunda_División`, `2025_Categoría_Primera_B`, `2025_Copa_Simón_Bolívar_(Bolivia)`, `2025_Venezuelan_Segunda_División`, `Liga_FUTVE_2_2025` (es), `Copa_Simón_Bolívar_2025` (es).

## NOT reached
Peru and Ecuador top-scorer pages, Colombia aggregate rows 9-16, Argentine and Uruguayan goal-scorer lists, the 2024-25 Primera División relegation links of each country, Bolivia knockout bracket, Venezuela final.

## Next
1. R-354b: Série D 2025 final, Argentina Primera B Metropolitana and Federal A 2025, Colombia Torneo BetPlay aggregate, Peru Liga 3, Bolivia and Venezuela finals from other pages.
2. Club records for the unmatched champions and play-off winners (Coritiba and Albion already have ids): Gimnasia y Esgrima de Mendoza, Deportivo Madryn, Estudiantes de Río Cuarto, Ponte Preta (id exists), Cúcuta (exists), Cajamarca, Guayaquil City (exists), Real Potosí (exists), Trujillanos (exists), Rubio Ñu (exists).

## Club names (alias check: name, fullName, aliases, nameHistory, staged + core, country-aware; disambiguator brackets such as (M), (RC) dropped for the match)
76 names matched exactly one staged or core id in the same country (not listed). Hand notes from the R-325 decisions: Quilmes -> `quilmes-cricket-club`; Colón (Argentina, Santa Fe) -> `colon-santa-fe`; Colón (Uruguay) -> `colon-montevideo`; Central Español -> `central-football-club-montevideo`; Aragua -> `aragua-futbol-club`; Marítimo -> `club-sport-maritimo-de-venezuela`.

Unsure (not tied):
- Colegiales (argentina): colegiales-lambare (same name, other country or country not confirmed)
- Colón (argentina): colon-montevideo (same name, other country or country not confirmed)
- Racing (C) (argentina): racing-club-montevideo (same name, other country or country not confirmed)
- 3 de Febrero (bolivia): club-atletico-3-de-febrero (same name, other country or country not confirmed)
- Guadalajara (bolivia): cd-guadalajara (same name, other country or country not confirmed)
- San Luis (chile): san-luis-de-potosi (same name, other country or country not confirmed)
- Atlético (colombia): atletico-clube-de-portugal (same name, other country or country not confirmed)
- Independiente (CG) (paraguay): club-atletico-independiente (same name, other country or country not confirmed)
- River Plate (paraguay): river-plate-buenos-aires (same name, other country or country not confirmed)
- San Lorenzo (paraguay): san-lorenzo-de-almagro (same name, other country or country not confirmed)
- Santos (peru): santos-futebol-clube (same name, other country or country not confirmed)
- Bolívar (venezuela): bolivar-la-paz (same name, other country or country not confirmed)
- Cajamarca (peru): utc-cajamarca (Universidad Técnica de Cajamarca is a different club by name; Liga 2 'Cajamarca' not confirmed)
- Comerciantes (peru): comerciantes-unidos (not confirmed)
- Cantolao (peru): academia-deportiva-cantolao (likely, not confirmed)
- Universitario (USFX) (bolivia): universitario-de-sucre (USFX = Sucre, not confirmed)
- Monagas B / Academia Puerto Cabello B (venezuela): reserve sides of monagas-sport-club / academia-puerto-cabello-cf (not confirmed)
- Barquisimeto (venezuela): page says Academia Rey was renamed Barquisimeto Sport Club; no staged id
- Racing (C) (argentina): Racing de Córdoba, the id racing-club-montevideo is Uruguayan

No staged id (clubs of the tables and play-offs, by country):
- argentina: Agropecuario Argentino, Almirante Brown, Alvarado, Central Norte, Chaco For Ever, Defensores Unidos, Defensores de Belgrano, Deportivo Madryn, Deportivo Maipú, Deportivo Morón, Estudiantes (BA), Estudiantes (RC), Gimnasia y Esgrima (J), Gimnasia y Esgrima (M), Gimnasia y Tiro, Güemes, Los Andes, Mitre (SdE), Quilmes, San Martín (T), San Miguel, San Telmo, Talleres (RdE), Tristán Suárez
- bolivia: 1 de Mayo, ABB, Chaco F.C., Chocorosi, Ciudad Nueva S.C., Deportivo Shalon, Fancesa, Ingenieros, Ingenio, Libertad F.C., Municipal Tarija, Nacional Sucre, Nueva Cliza, Olympic, Pucarani, Río San Juan Humi, San Juan F.C., Tiquipaya, Torre Fuerte, Universitario (USFX), Universitario de Pando, Unión Tarija
- brazil: ABC, Amazonas, Anápolis, Athletic, Atlético Goianiense, Avaí, Botafogo-PB, Brusque, CRB, CSA, Caxias, Confiança, Cuiabá, Floresta, Itabaiana, Londrina, Maringá, Operário Ferroviário, Remo, Retrô, Tombense, Vila Nova, Ypiranga
- chile: Deportes Recoleta, Deportes Santa Cruz
- colombia: Barranquilla, Bogotá, Inter Palmira, Orsomarso, Real Cundinamarca, Real Santander
- ecuador: 22 de Julio, 9 de Octubre, Atlético Vinotinto, Chacaritas, Gualaceo, Independiente Juniors, Leones, San Antonio, Vargas Torres
- paraguay: 12 de Junio, Encarnación, Fernando de la Mora, Pastoreo
- peru: ADA, Bentín Tacna Heroica, Cajamarca, Cantolao, Comerciantes, Coopsol, Llacuabamba, Moquegua, Pirata, San Marcos, UCV
- uruguay: Artigas, Central Español, Cerrito, La Luz, Uruguay Montevideo
- venezuela: Academia Puerto Cabello B, Angostura, Aragua, Atlético El Vigía, Barquisimeto, Deportivo Miranda, Dynamo Puerto, Héroes de Falcón, Monagas B, Real Frontera, Titanes, Ureña

## Fold (R-354, 2026-12-03)
- `incoming/R-354/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
