# RP-ARG65G: Argentine grounds in 1965 (Q-6, stadiums first)

Scope: Primera A 1965 (18 clubs) and Primera B (23). Method: one fetch per ground page (es Wikipedia; en for Argentinos Juniors and
Independiente), asked for opening year, dated capacities, record attendance and floodlight year. Output: `proposed/grounds_1965_RP-ARG65G.json`
(RP-30 shape, 32 rows).

## Result
- **No page prints a capacity for a year covering 1965**, so `capacity` is null in every row. Nearby dated figures sit in the notes only
  (Sarmiento Junin 15,514 stands / 21,180 total in 1951 and 13,574 / 19,240 in 1980; Colon 20,000 in 1952; Newell's 30,000 in 1930 and
  about 32,000 c. 1973; Rosario Central about 36,000 after 1927-29 and 46,755 in 1978; Union about 30,000 "in the 1940s-1970s", undated).
- Existing season-1965 grounds are all generated (ARG65-03, strength band); no source here supports Boca 61,500 or River 60,500.
- Floodlight first-use years found: Union 1931, Estudiantes 1937, Colon 1949, Sarmiento 1951, Nueva Chicago 1956, Atlanta 1963, Velez 1969.
- Records: Racing about 120,000 (1 Nov 1967, estimate), Sarmiento 22,000 (8 Sep 1974, "record up to that moment"). River's "about 100,000"
  (17 Aug 1975) is a page-stated estimate with no reliable figure: left null.
- Conflicts kept: opening dates inconsistent inside the pages for River, Velez, Gimnasia, Ferro, Nueva Chicago, Defensores de Belgrano, San Telmo.
- Boca, River, Velez, Rosario Central, Colon pages were truncated by the tool (read 0-100000 of the length noted in each row's note).

## Per club (Primera A)
| Club | 1965 ground | Searched | Found |
|---|---|---|---|
| Boca Juniors | Estadio Alberto J. Armando, opened 25 May 1940 | es wiki ground page chars 0-100000 | no 1965 cap (57,000 in 1996); lights works 1951-53 |
| River Plate | Monumental, opened 25/26 May 1938 | es wiki ground page chars 0-100000 | no 1965 cap; 30,000 (1958, a stand); record only an estimate |
| Racing | Presidente Peron, opened 3 Sep 1950 | es wiki page | no dated cap; ~120,000 on 1 Nov 1967; new lights 19 Dec 1966 |
| Independiente | La Doble Visera, opened 1928 | es + en wiki Libertadores de America; es 1928/Doble Visera pages 404 | no cap, record, lights |
| San Lorenzo | El Gasometro, 7 May 1916 to 2 Dec 1979 | es wiki Gasometro page; Bidegain page | infobox 75,000 undated; nothing else |
| Velez | Jose Amalfitani, opened 1943 | es wiki chars 0-100000 | no 1965 cap; lights 6 Dec 1969 |
| Huracan | Tomas A. Duco, 1947 first match / 11 Nov 1949 official | es wiki | no dated cap; 80,000+ on 7 Sep 1947 |
| Estudiantes LP | 1 y 57 ground, opened 25 Dec 1907 | es wiki Hirschi page | cap 28,000 then 23,200 undated; lights 1937 |
| Gimnasia LP | Juan C. Zerillo, 26 Apr 1924 | es wiki | >20,000 late 1940s; nothing for 1965 |
| Newell's | Marcelo Bielsa (Coloso), 23 Jul 1911 | es wiki | 30,000 (1930), ~32,000 (c. 1973); no 1965 |
| Rosario Central | Gigante de Arroyito, 14 Nov 1926 | es wiki chars 0-100000 | 36,000+ (1927-29), 46,755 (1978); no 1965 |
| Argentinos Juniors | Medanos y Boyaca, 27 Apr 1940 | en wiki; es title disambiguation, es (Buenos_Aires) 404 | only current 25,110 |
| Atlanta | Don Leon Kolbowski, ceremony 25 May 1960 | es wiki | no cap; lights Jan 1963 |
| Banfield | Florencio Sola, 6 Oct 1940 | es wiki | only 34,901 now |
| Chacarita | Estadio Chacarita, 8 Jul 1945 | es wiki | 18,000 pre-2005; nothing for 1965 |
| Ferro Carril Oeste | Ricardo Etcheverri, 1904 or 1905 | es wiki | undated only |
| Lanus | Ciudad de Lanus, 24 Feb 1929 | es wiki | page silent on 1965 use; no old cap |
| Platense | Manuela Pedraza y Cramer (until 1971, per Vicente Lopez page) | es wiki Vicente Lopez page; guessed old-ground URL 404 | opening year/cap of the old ground not found; NOT searched: club history pages, official site |

## Primera B
| Club | Ground | Searched | Found |
|---|---|---|---|
| All Boys | Islas Malvinas, 28 Sep 1963 (1965 use not stated) | es wiki | no 1960s cap |
| Almagro | Tres de Febrero, 7 Apr 1956 | es wiki | 19,000 after 2000 only |
| Colon | Brigadier Lopez, 9 Jul 1946 | es wiki chars 0-100000 | 20,000 (1952); lights 2 Apr 1949 |
| Union | 15 de Abril, 28 Apr 1929 | es wiki | ~30,000 "1940s-1970s"; lights 1931 |
| Temperley | Alfredo Beranger, 13 Apr 1924 | es wiki | undated only |
| Tigre | Jose Dellagiovanna, 20 Sep 1936 | es wiki | current only |
| Nueva Chicago | Nueva Chicago, 1940 or 1969 | es wiki | 15,000 (1942); lights Dec 1956 |
| Sarmiento Junin | Eva Peron, 9 Jul 1951 | es wiki | 1951 and 1980 caps; record 22,000 (1974) |
| Deportivo Moron | Estadio Francisco Urbano, 21 Apr 1956 (1965 use implied) | es wiki Nuevo Francisco Urbano page | no cap for old ground |
| Central Cordoba Rosario | Gabino Sosa, on site 1907, reopened 25 Apr 1959 | es wiki | 17,000 undated |
| Defensores de Belgrano | Juan Pasquale, 1910 or 1912 | es wiki | 9,000 since 2007 |
| San Telmo | Osvaldo Baletto, 1929 | es wiki | current only |
| Arsenal Sarandi | first stadium, 22 Aug 1964 | es wiki Grondona page | 5,900 undated |
| Villa Dalmine | Villa Dalmine, 20 Jun 1961 | es wiki | undated only |

Searched with no usable page (dead, not retried): es `Estadio_Tres_de_Febrero_(Almagro)`, `Estadio_Mario_Alberto_Kempes_(Quilmes)` (a wrong
guess), `Estadio_Eva_Peron_(Junin)`, `Estadio_Eduardo_Gallardo` (Los Andes), all 404. Estadio Centenario (Quilmes) was fetched but it
belongs to Quilmes Atletico, not Quilmes Cricket Club: not used.

## NOT searched (no claim of "not found")
Primera B: **Los Andes** (one dead URL only), **Quilmes Cricket Club**, **Deportivo Espanol**,
**Deportivo Italiano**, **Sportivo Dock Sud**, **El Porvenir**, **Excursionistas**, **Talleres de Remedios de Escalada**, **Argentino de
Quilmes**: no ground page fetched. Also not searched for any club: club official sites, club history pages, newspaper archives, and the
second halves of the truncated pages. Primera B clubs' record attendances were not searched beyond the ground pages. No Wikidata, no curl.

## Fold (RP-ARG65G, 2026-12-08)
- `incoming/RP-ARG65G/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_1965_RP-ARG65G.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
