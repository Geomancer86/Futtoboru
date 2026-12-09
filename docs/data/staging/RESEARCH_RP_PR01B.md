# RP-PR01B: real president and stadium, the 18 Primera A 1965 clubs (FUT-05 L3)

**18 clubs, president: 4 real in pack + 6 newly sourced/conflicted here; stadium: 0 of 18 with a real 1965 name+capacity.**

## Table: gaps before -> after
Pack = season-1965 on origin/develop (squads.json president, grounds.json). All 18 pack grounds are generated (ARG65-03, band capacity, placeholder; only Independiente's name "La Doble Visera" is a real name). All pack presidents other than the four in the first block are generated men.

| Club | President in pack (before) | President after this batch | Stadium in pack (before) | Stadium / capacity after |
|---|---|---|---|---|
| Argentinos Juniors | generated (Anibal Garcia) | not found: no list fetched (es list page not tried; club page not fetched) | "Argentinos Juniors ground" generic, 31,500 band | unchanged (RP-ARG65G: Medanos y Boyaca, no 1965 cap) |
| Banfield | generated | not found: es club page list not reached (page truncated) | generic, 53,000 band | unchanged |
| Boca Juniors | generated (conflict row only) | **Alberto J. Armando 1960-1980**, 3 pages agree; Zappino has no role printed anywhere (decided) | generic, 61,500 band | **1965 name: no official name until 1986 ("Estadio de Boca Juniors" 1940-86; Alberto J. Armando only from 27 Dec 2000)**; capacity not printed for 1950-75 |
| Chacarita | generated | not found: not fetched | generic, 28,000 band | unchanged |
| Atlanta | generated | not found: es Anexo URL 404; es club page truncated (Presidentes section not reached) | generic, 32,000 band | unchanged |
| Huracan | generated | not found: es Anexo 404; whole es club page read (4 fetches), the Presidentes section is not in the rendered text | generic, 52,000 band | unchanged |
| Independiente | **real** Herminio Sande 1964-66 (RP-17c) | same | "La Doble Visera", 63,000 band | unchanged |
| Lanus | generated | not found: es club page read 0-100000 and 300000-351414 only, list not seen | generic, 29,500 band | unchanged |
| Estudiantes LP | generated | **Mariano Mangano 1960-1970** (single es list) | generic, 61,500 band | unchanged |
| Ferro Carril Oeste | generated | not found: not fetched | generic, 57,000 band | unchanged |
| Gimnasia LP | generated | **Laureano Duran 1957-1967** (es + en lists agree) | generic, 35,000 band | unchanged |
| Newell's | generated | **conflict by boundary**: Julio Cabanellas 1963-1965 and Domingo Lucente 1965-1968 both include 1965 (single es list) | generic, 48,000 band | unchanged |
| Platense | generated | not found: not fetched | generic, 49,000 band | unchanged (Manuela Pedraza y Cramer 1917-71 in RP-ARG65G2) |
| Racing | **real** Santiago Saccol 1964-67 (RP-17c) | same | generic, 48,000 band | 1965 name **not found** (en page prints no name after "Presidente Peron" and no 1955 renaming); capacity: only undated 120,000 original / 50,880 now |
| River Plate | generated | **conflict kept**: Liberti 1960-67 (lapaginamillonaria + en infobox) vs es list 1964-67 unnamed entry 22 vs en text "1960-64 and 1966-69" | "Monumental", 60,500 band | capacity not dated; Cronista (2024) "68,000 para ese entonces" for "hace 60 anos" (~1964, year not printed) in note only |
| Rosario Central | generated | **Adolfo Boerio 1965-1968** (single es list; printed 1963-1968 in another line of the same page, election 1965) | generic, 60,500 band | unchanged |
| San Lorenzo | **real** Ricardo Soriva 1963-65 (RP-17c) | same | generic, 59,000 band | unchanged |
| Velez | **real** Jose Amalfitani 1941-69 (RP-17c) | same | generic, 55,000 band | unchanged |

Totals: real president 4 -> 8 (Boca, Estudiantes, Gimnasia, Rosario Central added; Gimnasia 2 pages, Boca 3). Conflicts kept: River, Newell's. Not found after search: 8 clubs (Argentinos, Banfield, Chacarita, Atlanta, Huracan, Lanus, Ferro, Platense). Stadium: Boca name resolved (the pack's later name is wrong for 1965); no capacity dated 1960-70 found for any club.

## Searched / not searched (honest)
- Presidents fetched: en Boca chairmen list, en Alberto Armando, es Anexo Boca, es Anexo River (entry 22 unnamed), lapaginamillonaria River list, en Antonio Liberti, es Anexo Gimnasia, en Gimnasia presidents, es Presidentes Estudiantes, es Anexo Rosario Central, es Presidentes Newell's.
- Dead/unusable (not retried): es `Anexo:Presidentes_del_Club_Atlético_Huracán` 404, `...Atlético_Atlanta` 404, en `List_of_Club_Atlético_River_Plate_presidents` 404; es club pages for Huracan (all 377k chars read, no list), Lanus (partial) and Atlanta (partial) had no president list in the rendered text.
- **NOT searched for presidents**: Argentinos, Banfield, Chacarita, Ferro, Platense (no club-specific fetch); no club official sites for any club; no newspaper archives.
- Stadiums fetched: en La Bombonera, buenosaires.gob.ar Bombonera piece and turismo page, en El Cilindro, Cronista River 60-years piece. Web searches only (no usable page fetched): Rosario Central Gigante capacity 1960s, River pre-1978 capacity (search summaries, not used).
- **NOT searched for stadium name/capacity**: Independiente, San Lorenzo, Velez, Huracan, Estudiantes, Gimnasia, Newell's, Argentinos, Atlanta, Banfield, Chacarita, Ferro, Lanus, Platense in this batch (RP-ARG65G/G2 covered them with no 1965 capacity). The 1978 World Cup pre-works route was only tried through one River search (no page with a dated pre-works capacity fetched).
- No Wikidata, no curl; nothing inferred. Output: `proposed/presidents_1965_RP-PR01B.json` (7 rows), `proposed/grounds_1965_RP-PR01B.json` (3 rows, capacity null).

## Fold (RP-PR01B, 2026-12-08)
- `incoming/RP-PR01B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_1965_RP-PR01B.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/presidents_1965_RP-PR01B.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
