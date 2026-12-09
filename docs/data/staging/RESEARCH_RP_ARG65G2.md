# RP-ARG65G2: Argentine grounds 1965, second pass (Q-6)

Builds on RP-ARG65G (branch `ws/R-RP-ARG65G`, not yet on `research`; its pages are not refetched). Fetch tool, plus WebSearch for URL discovery only.
Result: **no 1965-dated capacity found for any club.** Gains: Los Andes ground and opening, Platense 1917-1971 use.

## Dead or empty (not retried)
403: stadiumdb.com (Gasometro), elgrafico.com.ar (Gasometro reportaje, Talleres Remedios), medium.com/lostgrounds (Doble Visera).
404: bocajuniors.com.ar/estadio, racingclub.com.ar/en/estadio. Fetched, no capacity/year: lanacion Gasometro article, buenosaires.gob.ar Deportivo Espanol,
442.perfil Platense, tiempoar Platense, infobae Independiente.

## Primera A
| Club | Searched (non-Wikipedia) | Found |
|---|---|---|
| San Lorenzo | web search; stadiumdb 403; El Grafico 403; lanacion "Wembley porteno" fetched | nothing dated; ground used 63 years 6 months 25 days, last match 2 Dec 1979 |
| Boca | web search x2 (Bombonera 1960s capacity); bocajuniors.com.ar/estadio 404 | nothing for 1960-70 (current figures only) |
| Racing | web search; billiken fetched; racingclub.com.ar 404 | "mas de 50.000" undated (note only); a search summary says StadiumDB lists a 1966 renovation (page not fetched, unverified) |
| Independiente | web search; c5n and infobae fetched; medium 403 | opened 4 Mar 1928; 30,000 (main stand) / up to 90,000 undated; early-1960s rebuild gave "Doble Visera" |
| Huracan | web search only; no non-Wikipedia page fetched | nothing; a search summary (Wikipedia-derived) says the ground was called Jorge Newbery until 27 Sep 1967: unverified here |
| River, Velez, Estudiantes, Gimnasia, Newell's, Central, Argentinos, Atlanta, Banfield, Chacarita, Ferro, Lanus | one general web search (Monumental/Bombonera only); no club-specific search or fetch | **not searched** |

## Primera B and Platense
| Club | Searched | Found |
|---|---|---|
| Platense | web search; La Capital, La Nacion, Tiempo Argentino, 442.perfil fetched | played Manuela Pedraza y Cramer 1917-1971 (1965 ground confirmed); no opening date, no capacity printed |
| Los Andes | web search; lomasconectado.com fetched | ground opened 28 Sep 1940 (named Gallardon later); 38,000 printed for both 1940 and now: not used for 1965; stands 1950-51, c.1960 |
| Deportivo Espanol | web search; buenosaires.gob.ar page fetched | club founded 1956; own stadium opened 12 Feb 1981 (search summary of Wikipedia); city page names no pre-1981 ground. 1965 ground UNKNOWN |
| Deportivo Italiano (now Sportivo Italiano; 1978 merger) | web search only | today Estadio Republica de Italia, Ciudad Evita; no opening/1965 data; nothing fetched |
| Talleres de Remedios de Escalada | web search; El Grafico 403 | Pablo Comelli ground, 15,000-18,000 (current listings); no opening year |
| Excursionistas | web search only | Pampa y Minones ground; "A 111 anos de la inauguracion" seen only as a search title (c.1912), not fetched; 12,500 in an El Grafico note, undated, unfetched |
| Quilmes Cricket Club, Argentino de Quilmes, Sportivo Dock Sud, El Porvenir | **not searched** | - |

## Rules kept
No Wikidata, no curl, nothing inferred. Output: `proposed/grounds_1965_RP-ARG65G2.json` (4 rows, capacity null).

## Fold (RP-ARG65G2, 2026-12-08)
- `incoming/RP-ARG65G2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_1965_RP-ARG65G2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
