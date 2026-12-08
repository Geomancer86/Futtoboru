# RP-ARG65S4: identity evidence and birth dates for RP-ARG65S men, round 4 (research record only)

Producer D82 Q-6. Continues RP-ARG65S2 (49 men, folded) and RP-ARG65S3 (37 rows, on branch ws/R-RP-ARG65S3). Output is only `proposed/identities_1965_RP-ARG65S4.json` (same shape): no person ids, no pack edits, no Wikidata. 44 new men; none overlaps the S2 or S3 rows.

## Method
One request at a time. Link-following instead of guessing: the es.wikipedia category pages "Categoria:Futbolistas del <club>" (and for Ferro the decade page "... en los anos 1960") were read page by page; the printed names found in a category list were then fetched at the link's own title. Accepted only when the man's own article states a club span covering 1965 at THAT club (career table or infobox, prose where flagged) and the name matches the printed name (short forms like Juan / Juan Carlos noted per row). Where a page gives two birth dates (text vs infobox vs category year) `birth_date` is null and `birth_dates_seen` keeps both. Category lists also surfaced men of other clubs (Magliolo, Pentrelli, Martinoli, Palma, Canseco, Manillo, Juarez, Toriani, Mircoli, Decaria, Subiat, Wehbe); they were fetched and are counted under their line-up club.

## Flags for the PM
- Birth date left null for conflict: Isaac Andrade, Juan Murua, Antonio Rosl, Juan Trebucq, Jose Magliolo, Luis Pentrelli. Pedro Confesor: year 1945 only. Antonio Manillo: no date ("siglo XX").
- Weaker: Luis Pentrelli (Racing span only in the infobox, body gives no years); David Inigo (Chacarita in prose, no table).
- Single-year spans: Enzo Gennoni (Platense 1965), Oscar Ramos (Argentinos 1965), Martin Canseco (Rosario Central 1965). Span ends in 1965: Garabal, Calics, Chaldu, Decaria, Subiat(each row quotes its span).
- NOT confirmed, held out of the JSON: Roque Marrapodi (Ferro; printed Marapodi, one-letter difference), Abel Vieytez (Argentinos; printed Vieitez, one-letter difference), Edilberto Righi (Banfield; printed Ediberto, as in S3). Angel Marcos (Ferro): article says only "empezo en 1963 en Ferro", no span. Alberto Mariotti (Argentinos): club table has no years. Julio San Lorenzo (Banfield): no Banfield years. Hugo Zarich (Atlanta): no Atlanta years. Antonio Sastre (Independiente): the es article is the 1911-born man, no 1965 span.
- Osmar Miguelucci: S3 recorded "no article found" after one WebSearch; the es article exists (reached through the Argentinos category).

## Per club (running total S2 + S3 + S4 / line-up men printed; S3 rows include Gatti and Solari, already staged, overlap not linked)
| Club | Line-up | S2 | S3 | S4 | Total | Share |
|---|---|---|---|---|---|---|
| argentinos-juniors | 22 | 0 | 1 | 4 | 5 | 23% |
| san-lorenzo-de-almagro | 25 | 6 | 2 | 1 | 9 | 36% |
| boca-juniors | 24 | 9 | 2 | 0 | 11 | 46% |
| velez-sarsfield | 21 | 3 | 1 | 2 | 6 | 29% |
| estudiantes-la-plata | 21 | 7 | 1 | 0 | 8 | 38% |
| rosario-central | 21 | 0 | 11 | 4 | 15 | 71% |
| ferro-carril-oeste | 21 | 0 | 0 | 3 | 3 | 14% |
| river-plate-buenos-aires | 16 | 10 | 3 | 0 | 13 | 81% |
| club-atletico-huracan | 24 | 0 | 4 | 0 | 4 | 17% |
| club-atletico-atlanta | 21 | 0 | 1 | 5 | 6 | 29% |
| club-atletico-lanus | 21 | 0 | 5 | 0 | 5 | 24% |
| gimnasia-y-esgrima-la-plata | 24 | 0 | 3 | 6 | 9 | 38% |
| banfield-athletic-club | 20 | 0 | 0 | 5 | 5 | 25% |
| platense | 22 | 0 | 2 | 4 | 6 | 27% |
| club-atletico-independiente | 28 | 8 | 0 | 3 | 11 | 39% |
| racing-club-avellaneda | 26 | 6 | 1 | 2 | 9 | 35% |
| chacarita-juniors | 21 | 0 | 0 | 3 | 3 | 14% |
| newells-old-boys | 26 | 0 | 0 | 2 | 2 | 8% |
| all 18 | 404 | 49 | 37 | 44 | 130 | 32% |

## S4 confirmed per club
- ferro-carril-oeste (3): Antonio Garabal, Felipe Ribaudo, Miguel Tojo
- chacarita-juniors (3): Pedro Confesor, David Iñigo, Néstor Rambert
- newells-old-boys (2): Raúl Belén, Juan Sarrachini
- club-atletico-atlanta (5): Oscar Clariá, Carlos Angel Biasutto, Isaac Andrade, Juan Puntorero, Roberto Salomone
- banfield-athletic-club (5): Oscar Calics, Mario Chaldú, Nelson López, Norberto Raffo, Roberto Zárate
- argentinos-juniors (4): Jorge Coch, José Malleo, Osmar Miguelucci, Oscar Ramos
- platense (4): Enzo Gennoni, Jorge Miranda, Juan Murúa, Enrique Topini
- gimnasia-y-esgrima-la-plata (6): Guillermo Escalada, Eduardo Restivo, Roberto Rogel, Antonio Rosl, Jorge Spedaletti, Juan Trebucq
- san-lorenzo-de-almagro (1): José Magliolo
- racing-club-avellaneda (2): Luis Pentrelli, Jaime Martinoli
- rosario-central (4): Ricardo Palma, Martín Canseco, Antonio Manillo, Ernesto Juárez
- club-atletico-independiente (3): Osvaldo Rubén Toriani, Dante Mírcoli, Raúl Decaría
- velez-sarsfield (2): Néstor Subiat, Omar Wehbe

## Searched, not finished (not 'not found')
- Ferro: only the 1960s decade category was read (26 men). Not in it, not searched: Etchevest, De Gioia, Beron, Mogaburu, Leonardi, Collado, Piazza, Pastorini, Luppo, Orrego, D'Aversa, Carrasco, Rodriguez, Diaz, Saccani, Fernandez.
- Chacarita: the whole category (457 pages) was read; no other printed name appears in it. The men not in it have no category link followed.
- Newell's: the whole category (599 pages) was read; only Belen and Sarrachini of the 26 printed names appear in it. No link exists for the other 24, so none was fetched.
- Banfield, Argentinos, Atlanta, Platense, Gimnasia: the whole category read; printed names found in it were fetched (confirmed or held out above); the others have no category entry.
- Other clubs (Huracan, Lanus, San Lorenzo, Boca, Velez, Estudiantes, River, Independiente, Racing): only men that appeared in the categories above were fetched; their own category lists were not read.
- Dead URLs (never retried): es Categoria Futbolistas_del_Club_Atletico_Chacarita_Juniors_en_los_anos_1960, ...Newell's_Old_Boys_en_los_anos_1960, Categoria Futbolistas_del_Club_Atletico_Argentinos_Juniors, Club_Atletico_Argentinos_Juniors, Jorge_Miranda_(futbolista), Nestor_Subiat.

## Fold (RP-ARG65S4, 2026-12-08)
- `incoming/RP-ARG65S4/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/identities_1965_RP-ARG65S4.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
