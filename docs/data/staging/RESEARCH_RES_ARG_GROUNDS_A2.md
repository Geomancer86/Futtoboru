# RES-ARG-GROUNDS-A2: Argentina grounds 1965-72, Primera B and dated crowds (continues RES-ARG-GROUNDS-A)

Method: es/en Wikipedia ground, club and tournament articles via WebFetch, one request per step. "verified" = two reads agree; "one read" = second read not done. No Wikidata, no curl. Page text treated as data. Dead and never retried: es `Club_Atlético_El_Porvenir` (404), es `Estadio_Eva_Perón_(Junín)` (404), es `Club_Almirante_Brown_(Isidro_Casanova)` (404), es `Club_Estudiantes_de_Buenos_Aires` (404). The plain es `Estadio_Diego_Armando_Maradona` is a disambiguation page. es `Club_Deportivo_Italiano` is the Uruguayan club (discarded).

**Main finding (as in A):** no page prints a whole-ground capacity for a 1965-72 year, so `capacity` stays null everywhere. Dated capacity anchors found: Morón (Francisco Urbano) 1,500 (1956-57), 5,000 (1958), cement stands for 10,000 (1961); El Porvenir 10,000 (1943); San Telmo end stands for 15,000 (1957-58). Dated lights found: Morón 30 Dec 1968; Temperley 2005 and All Boys 2008 are the dates printed (no earlier date, none inferred).

## Per club (Targets 1 and 2)
| Club | Source | Found | Status |
|---|---|---|---|
| Argentinos Jrs | es Estadio Diego Armando Maradona (Argentina) x2 | opened 27 Apr 1940 v Barracas Central 2-1; "Estadio AA Argentinos Juniors 1940-1983"; Villa General Mitre / La Paternal; plank stadium demolished 1996; nothing on 1960s-70s capacity, lights, record | verified |
| Deportivo Morón | es Estadio Francisco Urbano x2 | opened 21 Apr 1956; cement stands 10,000 (9 Jul 1961); stand 16 May 1964; lights 30 Dec 1968; Almirante Brown stand 21 May 1969; used 1956-2013 | verified |
| Los Andes | es club x1 | Eduardo Gallardón, opened 28 Sep 1940; nothing dated for the window | one read, first 100k chars |
| All Boys | es Islas Malvinas x1 | "Estadio All Boys 1963-1982", opened 28 Sep 1963; lights only 2008 printed | one read |
| Arsenal | es Grondona x1 | first stadium opened 22 Aug 1964 (built from 11 Oct 1962), 5,900 undated | one read |
| Temperley | es Beranger x1 | opened 13 Apr 1924; lights 2005 | one read |
| Talleres RE | es club x1 | Pablo Comelli, 1926; nothing dated | one read, first 100k chars |
| Dock Sud | es club x1 | Estadio de los Inmigrantes opened 12 Dec 1926; capacities 6,500/9,500 conflict, undated | one read |
| El Porvenir | en club x1 (es 404) | Ghersinich opened 4 Apr 1942, 10,000 in 1943, used until 1968, new stadium 24 Apr 1971 | one read |
| Excursionistas | es club x1 | La Pampa 1376, opened 14 Apr 1912; capacities undated | one read, first 100k chars |
| Defensores de Belgrano | es club x1 | Juan Pasquale, opened 25 May 1910; capacities undated | one read, first 100k chars |
| Deportivo Español | es club x1 | no pre-1981 ground printed; España opened 11 Feb 1981 | one read; window ground open |
| Deportivo Italiano | es Sportivo Italiano x1 | no own ground in window (1968 Bella Vista land); República de Italia 2005 | one read; identity by 1978 name only |
| San Telmo | es club x1 | Baletto 1929; wooden ends for 15,000 (1957-58); platea 1963 | one read |
| Sarmiento (Junín) | es club x1 (ground page 404) | Estadio Eva Perón opened 9 Jul 1951; 17,556 "hasta 2016" | one read |
| Villa Dálmine | es club x1 | Mitre y Puccini, 1961, 11,000 undated | one read |
| Central Córdoba (Ros.) | es club x1 | Gabino Sosa name since 7 Nov 1969; remodelación 1959 | one read |
| Argentino de Quilmes | es club x1 | Iriarte; platea principal 10 Apr 1927 | one read |
| Comunicaciones | es club x1 | Alfredo Ramos opened 29 Sep 1962, 3,500 undated | one read |
| Almirante Brown, Estudiantes (BA) | es club | 404, dead, not retried | NOT found |
| Liniers | es Club Atlético Liniers x1 | page is the Bahía Blanca club (Dr. Alejandro Pérez, lights 1980); identity with the roster's Primera B Liniers not established, not used | unmatched |
| Colegiales, Atlanta | not searched this batch (Atlanta done in A; Colegiales not in the B roster years read) | | gap |

## Dated crowds (Target 3), all "at least N, v X, date", each read twice
Libertadores 1964, 1965, 1966, 1968, 1970, 1971, 1972 and Intercontinental 1967, 1968, 1969, 1970, 1972 (es Wikipedia match infoboxes). 23 crowds in the JSON, on Monumental (7), Doble Visera (5), Cilindro (3), Hirschi (5), Bombonera (3). Libertadores 1967 and 1969 were read in A. Neutral-venue semifinals are labelled. Other Argentine matches on these pages print no figure. Intercontinental 1969 date line prints "22 de octubre" without a year (year from the page title). Intercontinental 1970/1972 print the figure on the stadium line.

**AFA "Crónicas y Estadísticas" PDFs (historical-lineups.com), 1965 (69 pp) and 1966 (84 pp), text extracted with PyMuPDF and searched for espectadores, público, asistencia, concurrencia, recaudación, capacidad:** they print per match the venue ("CANCHA: Atlanta"), referee and a gate receipt in pesos ("RECAUDACION: $ 3.226.640", 1965 text), never a spectator count. No crowd taken from them; 1965 has about 300 receipt lines, 1966 none. The 1972 PDF was not fetched. (Gate receipts could feed a revenue field, not a crowd; not mapped here.)

Not done (time): RSSSF match pages, Nacional/Metropolitano match articles, the 1972 PDF, further capacity anchors for Primera A grounds. Target 4 found only the Primera B anchors above.

## Fold (RES-ARG-GROUNDS-A2, 2026-12-09)
- `incoming/RES-ARG-GROUNDS-A2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_arg_afa_1965_72_RES-ARG-GROUNDS-A2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
