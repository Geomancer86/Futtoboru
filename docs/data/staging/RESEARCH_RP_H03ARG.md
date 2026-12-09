# RP-H03ARG: Argentina 1965 Primera A grounds (FUT-05 H-03-ARG)

Method: es (en for Argentinos Juniors) Wikipedia ground articles via WebFetch, one request per step. Each page was asked once for name / dated capacity / record / opening and rebuilds, then a second time for the verbatim cells and sentences. No Wikidata, no curl. Pages over 100,000 characters were read to 100,000 only (Boca, River, Vélez, Rosario Central, Racing's last 270). Dead, not retried: `es.wikipedia.org/wiki/Estadio_Diego_Armando_Maradona_(Buenos_Aires)` (404); `es.wikipedia.org/wiki/Estadio_Diego_Armando_Maradona` is a disambiguation page. Earlier dead URLs of RP-ARG65G/G2/PR01B (elgrafico.com.ar, stadiumdb.com, medium.com/lostgrounds, bocajuniors.com.ar/estadio, racingclub.com.ar/en/estadio) not touched. No non-Wikipedia source was fetched in this batch. Status words: verified = both reads give the same text/number; one read = second read did not return it.

## 1. What the 1965 pack holds (`season-1965/grounds.json`, origin/develop)

All 18 pack grounds carry **capacity = generated** (strength band 1-4 placeholder, D30; `floodlights` 1960-01-01 placeholder). No ground has an `opened` or a record-attendance field (absent, not generated). Name: generated ("<Club> ground") except three sourced from RP-ARG65G.

| Club | Pack name | Pack capacity | Opened | Record |
|---|---|---|---|---|
| Argentinos Juniors | Argentinos Juniors ground (generated) | 31,500 generated | none | none |
| Banfield | Banfield ground (generated) | 53,000 generated | none | none |
| Boca Juniors | Estadio de Boca Juniors (sourced, PR01b) | 61,500 generated | none | none |
| Chacarita Juniors | Chacarita Juniors ground (generated) | 28,000 generated | none | none |
| Atlanta | Atlanta ground (generated) | 32,000 generated | none | none |
| Huracán | Huracan ground (generated) | 52,000 generated | none | none |
| Independiente | La Doble Visera (sourced, ARG65G) | 63,000 generated | none | none |
| Lanús | Lanús ground (generated) | 29,500 generated | none | none |
| Estudiantes LP | Estudiantes (La Plata) ground (generated) | 61,500 generated | none | none |
| Ferro Carril Oeste | Ferro Carril Oeste ground (generated) | 57,000 generated | none | none |
| Gimnasia LP | Gimnasia y Esgrima La Plata ground (generated) | 35,000 generated | none | none |
| Newell's Old Boys | Newell's Old Boys ground (generated) | 48,000 generated | none | none |
| Platense | Platense ground (generated) | 49,000 generated | none | none |
| Racing Club | Racing Club ground (generated) | 48,000 generated | none | none |
| River Plate | Monumental (sourced, ARG65G) | 60,500 generated | none | none |
| Rosario Central | Rosario Central ground (generated) | 60,500 generated | none | none |
| San Lorenzo | San Lorenzo ground (generated) | 59,000 generated | none | none |
| Vélez Sarsfield | Vélez Sarsfield ground (generated) | 55,000 generated | none | none |

## 2. Result in one table

No page prints a whole-ground capacity tied to a 1960-70 year. Every capacity in the JSON is therefore null; undated or modern numbers are notes only (no capacity inferred from a crowd).

| Club | Ground name as of 1965 | Opened | Capacity 1960-70 | Record | Rebuilds before 1966 | Status |
|---|---|---|---|---|---|---|
| Boca | Estadio del Club Atlético Boca Juniors (es infobox 1940-86; "Estadio de Boca Juniors" en, PR01B) | 25 May 1940 | not printed | not printed | 1941 second tier; 3rd tier begun 1951, done 1953 | verified; name one read |
| River | Estadio Monumental (1938-86) | 25 May 1938 (26 May in infobox) | not printed (30,000 undated) | none for 1965 (17 Aug 1975 river v Racing, no figure) | horseshoe 1938; closed partly 1958 | verified |
| Racing | Estadio Presidente Perón (el Cilindro); 1965 name not stated | 3 Sep 1950 | not printed (undated 120,000+ "originally") | ~120,000, 1 Nov 1967 v Celtic (estimate, after 1965) | none dated before 1966; lights 19 Dec 1966 | verified |
| Independiente | La Doble Visera (no 1965 name printed) | 1928 (year only, inferred by page) | not printed | not printed | none before 1966 (Sande stand 1971) | verified |
| San Lorenzo | Estadio del C.A. San Lorenzo de Almagro (Gasómetro) | 7 May 1916 | not printed (75,000 undated) | not printed | Ampliación 6 Jun 1928 (infobox) | verified |
| Vélez | no name printed until José Amalfitani 7 Dec 1968 | 22 Apr 1943 | not printed | not printed | 1944 stand; 1951 concrete stadium | verified |
| Huracán | Estadio Jorge Newbery (1947-67) | 7 Sep 1947 first match; official 11 Nov 1949 | not printed | not printed (80,000+ first match) | none 1949-66 | verified |
| Estudiantes | Estadio del Club Estudiantes de La Plata (1907-70) | 25 Dec 1907 | not printed | not printed | 1960 fire; concrete platea 1962 | verified |
| Gimnasia | Estadio del Club de Gimnasia y Esgrima La Plata (1924-74) | 26 Apr 1924 | not printed | not printed | 1931 official stand; 1959 stand collapse | verified |
| Newell's | Estadio Newell's Old Boys (1911-2009) | 23 Jul 1911 | not printed (30,000 in 1930; ~32,000 after 1971-73) | not printed | 1918, 1919, 1925, 1929, 1930 | verified |
| Rosario Central | Estadio del C.A. Rosario Central (1926-92) | 14 Nov 1926 | not printed (36,000+ for 1927-29) | not printed | 1927-29; 1939/1948 stand; codos 1957, 1963 | verified |
| Argentinos Jrs | Estadio Argentinos Juniors (1940-83) | 27 Apr 1940 | not printed | not printed | none 1941-66 | verified |
| Atlanta | Estadio del Club Atlético Atlanta (1960-2000) | 25 May 1960 ceremony, 5 Jun first official match | not printed | not printed | floodlights decided 1962, lit Jan 1963 | verified |
| Banfield | Estadio del Club Atlético Banfield (1940-77) | 6 Oct 1940 | not printed | not printed | none 1941-66 | verified |
| Chacarita | no dated name printed | 8 Jul 1945 | not printed | not printed | none before 1966 | verified |
| Ferro | Estadio del Club Ferro Carril Oeste (1905-95) | 8 Dec 1904 | not printed | not printed | 1931 fire and rebuild | verified |
| Lanús | Estadio Ciudad de Lanús (1929-2004) | 24 Feb 1929 | not printed | not printed | none before 1990 | verified |
| Platense | Manuela Pedraza y Crámer (street; tenure 1917-71) | not printed (1917 = rental start) | not printed | not printed | none printed | verified |

## 3. Per ground (all quotes are from the page named in the JSON)

- **Boca.** Read 1: "Estadio del Club Atlético Boca Juniors (1940-1986)"; "Apertura 25 de mayo de 1940"; "En 1951 se empezó a construir la tercera bandeja"; "culminando las obras en el año 1953"; first modification 16 Nov 1941. Read 2: Remodelación "1941, 1953 y 1996"; infobox capacity "58 840" (modern); no record sentence. The third tier is therefore finished 1953, begun 1951 (the brief's "1953" is the completion). Build: lighting installed in the same 1951-53 works.
- **River.** "Estadio Monumental (1938-1986)" both reads; "La herradura se cerró parcialmente en 1958"; "Con la conclusión de la tribuna, la capacidad era de 30 000 personas" (no year in the sentence); record: only "17 de agosto de 1975", "No existe una cifra exacta y confiable", "habrían acercado la cifra... a los 100 000": not recorded as a number.
- **Racing.** "tuvo lugar la inauguración del Estadio Presidente Perón" 3 Sep 1950; "Originalmente, el Cilindro podía albergar a más de 120 000 espectadores" (undated); infobox "55 880"; "cerca de 120 000 espectadores" for Racing v Celtic 1 Nov 1967 (an estimate credited to Revisionismo Fútbol: a post-1965 figure, so no record is known for 1965); 19 Dec 1966 new light towers. Matches RP-ARG65G/G2 (both reads agree).
- **Independiente.** Old Doble Visera 1928-2009; "En ese año [1928], Independiente inauguró su estadio conocido como la Doble Visera"; no 1960s rebuild text on this page (the early-1960s rebuild noted in RP-ARG65G2 came from other reads: not confirmed here). New-stadium capacities (48,069, 43,187) are a note only.
- **San Lorenzo.** "inaugurado el 7 de mayo de 1916"; capacity "75 000 espectadores" with no year (both reads); infobox Cierre 2 Dec 1979; Ampliación 6 Jun 1928 is a land purchase date.
- **Vélez.** Name "José Amalfitani" imposed 7 Dec 1968 (both reads), no earlier official name printed; opened 22 Apr 1943 (or 11 Apr, page prints both); 1951 concrete stadium.
- **Huracán.** "Estadio Jorge Newbery (1947-1967)"; "Fue inaugurado oficialmente el 11 de noviembre de 1949" (v Peñarol); first match 7 Sep 1947 v Boca with "más de 80 000" (not a labelled record); rebuilt 1977.
- **Estudiantes.** "Estadio del Club Estudiantes de La Plata (1907-1970)"; opened 25 Dec 1907; official stand burnt 1960, concrete platea "desde 1962"; capacity 28,000 (initial, undated) reduced to "23 200" (undated).
- **Gimnasia.** "(1924-1974)"; opened 26 Apr 1924; "En 1931 se concluyó la tribuna techada oficial"; collapse of the wooden visitors' stand in 1959; infobox "30 973".
- **Newell's.** "(1911-2009)"; 23 Jul 1911; capacity 30,000 in 1930 (outside the window) and "aproximadamente 32.000" after the 1971-73 works.
- **Rosario Central.** "(1926-1992)"; 14 Nov 1926; "en 1957, Central construyó el primer codo"; "El segundo codo se terminó de construir en 1963"; joined 1968.
- **Argentinos Juniors.** en infobox "Estadio Argentinos Juniors (1940-1983)"; opened 27 Apr 1940 v Barracas Central 2-1; capacity "25,110" modern.
- **Atlanta.** "(1960-2000)"; ceremony 25 May 1960; floodlights Jan 1963; infobox "9.390".
- **Banfield.** "(1940-1977)"; "Apertura 6 de octubre de 1940"; capacity "34901" modern.
- **Chacarita.** "Apertura 8 de julio de 1945"; no other 1960s data.
- **Ferro.** "(1905-1995)"; infobox Apertura 8 Dec 1904; 1931 fire; project of 20 Jul 1967.
- **Lanús.** "(1929-2004)"; 24 Feb 1929; rebuilt 1990-2003.
- **Platense.** "En 1917 Platense alquiló el terreno de la calle Manuela Pedraza y Crámer, estableciéndose allí hasta 1971." Nothing else for the 1960s.

## 4. Not done

Club history sites, Clarín/La Nación archive articles and stadium sites were not fetched, so 1960-70 capacities are still unsearched there (the Wikipedia pages print none). Ground names "as of 1965" rest on infobox former-name ranges (Boca, River, Huracán, Estudiantes, Gimnasia, Newell's, Rosario Central, Argentinos Jrs, Atlanta, Banfield, Ferro, Lanús); the pages do not state a 1965 name in prose. Pages past 100,000 characters: tails unread.

## Fold (RP-H03ARG, 2026-12-08)
- `incoming/RP-H03ARG/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_1965_RP-H03ARG.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
