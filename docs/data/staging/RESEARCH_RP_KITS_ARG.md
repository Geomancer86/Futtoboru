# RP-KITS-ARG: sourced 1965 kit colours, Argentine lower-division clubs

Output: `proposed/kits_1965_RP-KITS-ARG.json` (rows {club, shirt, shorts, socks, pattern, era, quote, source, confidence}). 76 clubs in scope (51 neutral placeholders + 25 "commonly known"; the 18 Primera A clubs are out of scope). Partial run (~45 min).

## Method and caveats
- Source: es.wikipedia club articles read through the fetch tool, which **summarises** the page and read only the first 100,000 characters (kit sections sit later on several pages). Quotes are the summariser's verbatim claims, not independently re-read.
- Colours are as printed. Almost every Uniforme section is the **current** kit with no date: era = "current (no date printed)". Nothing is claimed for 1965 except where the page dates the colours across it (Quilmes 1912 to today, Central Cordoba Rosario 1914-presente, Temperley 1933, Tigre from 1940, Colegiales from 1925, Los Andes 1921, Excursionistas 1919, Independiente Rivadavia 1919, Arsenal de Llavallol 1948-62 / 1962-68, General Lamadrid mid-1950s diagonal band and 1960s alternate, Nueva Chicago 1927 AFA form, Ferrocarril Midland 1933-presente, Dock Sud 1917, Union 1907).
- No crest, nickname or kit-image inference. Two disagreeing passages are both kept (Union de Santa Fe: the summary printed both "camisa blanca, pantalon y medias negras" and red-white vertical stripes; low confidence; Arsenal de Llavallol change date 1962 vs about 1964).
- 404 = dead, never retried or varied. One request at a time (an early stretch of the run sent a few pairs in parallel by mistake, before the rule was re-read; no request was repeated).

## Result
- Neutral 51: 23 with sourced colour text, 18 dead (404), 10 without a row (Atlas: page has no kit text; 9 not tried).
- "Commonly known" 25: 25 of 25 have a row (Central Argentino San Martin, Belgrano, San Martin Tucuman, Moron, Colon, Gimnasia de Mendoza, Talleres Cordoba carry colour names only or none: low).
- Dated (era is not just "current"): see json (about 20 rows).

## Per club: found / searched / dead
Found (row in json): everything listed in the json.
Searched, page has no kit text: atlas-buenos-aires-1965 (Club Atletico Atlas, General Rodriguez: only crest text, kit captions 2005-2021 images; location may differ from the 1965 club).
Dead, 404 on the guessed es.wikipedia title (not retried): centro-espanol-villa-sarmiento-1965 (also one web search: no page found), club-atletico-san-martin-mendoza, club-huracan-ingeniero-white, club-tristan-suarez, defensores-de-almagro-1965, defensores-de-corrientes-1965, deportivo-italiano-buenos-aires (the plain "Club Deportivo Italiano" page is the Montevideo club: wrong club, not used), deportivo-paraguayo-1965, estudiantes-buenos-aires, general-mitre-sarandi-1965, general-san-martin-avellaneda-1965, juventud-de-bernal-1965, juventud-unida-san-miguel-1965, la-paternal-1965, leandro-n-alem-1965, lujan-1965, sacachispas-1965, villa-dalmine.
Central Argentino: the plain title is the Santiago del Estero club (wrong club); the San Martin (Buenos Aires) page gives colour names only.
Not searched (time): jj-urquiza-1965, luz-y-fuerza-villa-udaondo-1965, macabi-buenos-aires-1965, pilar-1965, pirana-buenos-aires-1965, porteno-ac-1965, san-lorenzo-mar-del-plata-1965, sportivo-palermo-villa-lynch-1965, victoriano-arenas-1965. Not "not found": not looked for.
Also not tried: en.wikipedia and club official sites for any club.

## Fold (RP-KITS-ARG, 2026-12-08)
- `incoming/RP-KITS-ARG/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/kits_1965_RP-KITS-ARG.json`: 48 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
