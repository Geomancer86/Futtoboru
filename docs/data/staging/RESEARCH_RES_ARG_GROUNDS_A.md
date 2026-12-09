# RES-ARG-GROUNDS-A: Argentina AFA grounds 1965-72 (gaps of RP-H03ARG/H03ARG2)

Method: es/en Wikipedia ground and club articles via WebFetch, one request per step, a second verbatim read where noted (verified = both reads agree; one read = second read not done in the time box). No Wikidata, no curl. Dead and never retried: en `Estadio_Libertadores_de_América_(1928)` (404), en `Estadio_Tomás_Adolfo_Ducó` (404), es `Estadio_Guido_y_Sarmiento` (404), es `Estadio_Ciudad_de_Lanús_–_Ciudad_de_Lanús` (404). One en page fetched on a wrong guess (`Estadio_Juan_Domingo_Perón`: capacity 26,000, lights 1957, opened 15 Aug 1951 v Racing) was not identified as any club of the scope and is discarded. Page text was treated as data.

**Main finding:** none of the pages read prints a whole-ground capacity for a 1965-72 year. `capacity` stays null everywhere; dated figures outside the window are in `capacity_dated_outside_window`. Official club sites, RSSSF and press were not fetched (time).

## Found / searched per club

| Club | Searched | Found (dated) | Status |
|---|---|---|---|
| Boca | en La Bombonera x2 | lights decided 1949, completed 1953; played at Ferro 1938-40; record 57,395 (no date/match) | verified |
| River | en Monumental x2 (100k chars) | 90,000 after 1958 works; record 100,000 17 Aug 1975 (after window) | verified; lights not in text read |
| Racing | en Presidente Perón x1 | towers 1966; ~120,000 v Celtic 1 Nov 1967 | one read |
| Independiente | en Libertadores x1 | closure 2006 (en) vs 2009 (es) | one read; nothing else |
| San Lorenzo | es Gasómetro x1, en Bidegain x1 | 75,000 undated; closed 2 Dec 1979, demolished 15 Aug 1981 | one read |
| Vélez | en Amalfitani x2 | Siemens lights 1969 v Santos; stands 1951; name 7 Dec 1968 | verified |
| Huracán | es Ducó x1 | renamed Ducó 23 Sep 1967; no capacity/lights | one read |
| Estudiantes | en Hirschi x2 | lights 1937; up to 28,000 mostly standing (1907-2005); 1960 fire | verified |
| Gimnasia | en Zerillo x1 | 1931 stand, late-1940s seats, 1959 collapse | one read |
| Newell's | en Bielsa x1 | cement stands 1971-73 | one read |
| Rosario Central | en Arroyito x1 | 36,000 in 1927; lights "1978" | one read |
| Argentinos Jrs | not searched this batch | none | gap remains |
| Atlanta | es Kolbowski x1 | lights Jan 1963, upgraded 1967 | one read |
| Banfield | es Sola x1 | nothing for 1960s-70s | one read |
| Chacarita | es x1 | nothing for 1960s-70s | one read |
| Ferro | es Etcheverri x1 | main platea 1971 (project 1967); tenants list | one read |
| Lanús | es x1 | nothing for 1960s-70s | one read |
| Platense | es Vicente López x1 | left Pedraza y Crámer 1971; new ground 1979; 1971-79 unknown | one read |
| Colón | es x2 | lights 2 Apr 1949; 20,000 in 1952; cabins 1966 | verified |
| Unión | es x2 | lights decided 3 Nov 1931; seats installed 1960s-70s | verified |
| Quilmes | es club article, 2 windows | Guido y Sarmiento 1916-95, ~30,000 undated, codos 1960s | one read |
| Nueva Chicago | es x1 | lights Dec 1956; 15,000 in 1942; opening date conflict 1940/1969 | one read |
| Almagro | es x1 | Tres de Febrero opened 7 Apr 1956; 19,000 undated | one read |
| Tigre | es x1 | opened 1936; head stand 1956; towers 1983 | one read |
| Primera B not searched | Morón, Los Andes, All Boys, Arsenal, Temperley, San Telmo, Deportivo Español, Villa Dálmine, Defensores de Belgrano, Sarmiento (Junín), Talleres (RE), Deportivo Italiano, El Porvenir, Dock Sud, Central Córdoba (Rosario), Excursionistas, Argentino de Quilmes, Almirante Brown, Estudiantes (BA), Liniers, Comunicaciones; Primera C | none | not searched (time) |

Not searched for any club: floodlight dates where the page printed none, period capacities from club history sites, press archives, RSSSF.

## Dated match crowds 1965-72 (PM addition; field `crowds_1965_72`, `capacity_anchors` empty)
Only es Copa Libertadores 1967 and 1969 pages were read (4 requests); no capacity anchor was found. Racing 99,148 (15 Aug 1967, v Nacional, verified x2). Estudiantes 55,000 (21 May 1969 v Nacional, verified x2; conflicts with en's 28,000 ceiling, neither used as capacity); 50,000 (7 May 1969) not re-readable, unused. RSSSF, AFA Crónicas PDFs, other years and the other grounds were not searched (time).

## Fold (RES-ARG-GROUNDS-A, 2026-12-09)
- `incoming/RES-ARG-GROUNDS-A/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_arg_afa_1965_72_RES-ARG-GROUNDS-A.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
