# RES-ARG-GROUNDS-B: interior club grounds 1965-72 (2026-12-09)

Output: `proposed/grounds_arg_interior_1965_72_RES-ARG-GROUNDS-B.json` (one row per club; `verified` per field).
Pack club ids: none of these clubs exist in the 1965 pack, so `pack_club_id` is null.

## Method and honesty notes
- Sources: es/en Wikipedia stadium and club articles, estadiosdeargentina.com.ar, one local blog (Fotos Viejas de Mar del Plata). No Wikidata, no curl.
- "Second read" = a second independent source where one loaded; otherwise a second extraction of the same article (marked "same page").
- Wikipedia prints almost no capacity dated 1965-72. Dated figures found: San Martín (Tucumán) 12,000 -> 20,000 end of 1968 (verified twice); Sportivo Guzmán 7,155 in 1970 (technical estimate, twice). Undated "current" capacities are recorded as undated and never used as a 1965-72 value.
- Floodlights found: Belgrano 5 Dec 1945, Talleres 1961, Instituto 27 Dec 1957, Gimnasia Mendoza 13 Feb 1943, Godoy Cruz 7 Feb 1969, San Martín Tucumán 1968 (en only). Desamparados had none until 2007.
- Dead (not retried): es `Club_Andes_Talleres_Sport_Club`, `Club_Atlético_San_Martín_(Mendoza)`, `Club_Social_y_Deportivo_Don_Orione`, `Club_Atlético_San_Lorenzo_de_Mar_del_Plata` (all 404).

## Second reads (es + en agree)
Atlético Tucumán (opened 21 May 1922, 5,000 in 1922), Independiente Rivadavia (5 Apr 1925; 1965 stand), Gimnasia Mendoza (25 Mar 1934; floodlights 13 Feb 1943), Godoy Cruz (3 Oct 1959; floodlights 1969), San Martín Tucumán (24 Mar 1932), Mar del Plata General San Martín (4 May 1952). Differences: Ind. Rivadavia capacity en 16,000 vs 24,000; Gimnasia Mendoza en 11,000 undated vs es 21,000 in 1934; San Martín SJ en 19,000/25,000 vs es 13,000 (all undated).

## Differences kept
- Guaraní Antonio Franco opening: 15 Aug 1963 (infobox) vs 1961 ("Fue inaugurado en el año 1961").
- Atlético Tucumán capacity on one page: 20,000 (lead), 35,000 (infobox), 35,200 (text), old 29,200.
- San Martín (Mendoza): 12,000 vs 8,782 (same article).
- General Paz Juniors: 11,000 vs 12,000.
- Don Orione: 10,000 (es wp) vs 5-6,000 (search summaries only).
- Desamparados 13,000 is printed in the present tense beside the 1968 opening: not a dated 1968 figure.

## Shared/away grounds 1965-72
- Mar del Plata: Estadio General San Martín (opened 4 May 1952, 22,000 undated, closed Jan 1996) was home for San Lorenzo and Kimberley (also Aldosivi, Alvarado). Kimberley's own José Alberto Valle (2,000) has no opening year.
- Gimnasia (Jujuy): La Tablada in 1970; 23 de Agosto only from 18 Mar 1973.
- Huracán (Comodoro Rivadavia): first ground in Pietrobelli (1930, dismantled Nov 1980); 1971 Nacional at YPF's pitch and the Estadio Municipal.
- Independiente (Trelew): 1972 Nacional home matches in its own ground (opened 26 Nov 1954, earth pitch).
- Don Orione: Villa Forestación ground (1950) until 1984.

## Not searched yet (no claim made)
Sportivo Belgrano (San Francisco), Racing/Instituto capacities, Sportivo Guzmán floodlights, Mendoza and Tucumán lesser clubs, club official history pages, RSSSF, period press, Kimberley's Valle ground opening, Huracán IW 1968 venue, all record crowds (none printed anywhere read).

## Per club (see JSON)
Belgrano C. 1929 Alberdi, lights 1945. Talleres 1931 Jardín Espinosa, lights 1961. Instituto 1951 Alta Córdoba, lights 1957. Racing C. 1948. General Paz Juniors 1948. Atlético Tucumán 1922. San Martín T. 1932, 20,000 end 1968. Guzmán 1962, 7,155 in 1970. Ind. Rivadavia 1925, Iúdica stand 1965. Gimnasia M. 1934, lights 1943. Godoy Cruz 1959, lights 1969. Andes Talleres 1962. San Martín M. 1956. Central Córdoba 1946. Chaco For Ever 1960. San Lorenzo/Kimberley MdP shared San Martín 1952. Huracán IW Bruno Lentini. Desamparados 1968. San Martín SJ 1951. Gimnasia Jujuy La Tablada. Guaraní AF 1961/1963. Don Orione 1950 old ground. Juventud Antoniana 1931. Huracán CR 1930 Pietrobelli. Bartolomé Mitre 1968. Independiente Trelew 1954.

## Fold (RES-ARG-GROUNDS-B, 2026-12-09)
- `incoming/RES-ARG-GROUNDS-B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_arg_interior_1965_72_RES-ARG-GROUNDS-B.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
