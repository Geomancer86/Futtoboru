# RP-ARG65B: Argentina 1965 Primera B squads (research record only)

Output: `proposed/squads_1965_RP-ARG65B.json` (club ids = pack club ids of edition argentine-primera-b-1965). No identity rows, no person ids. Result is thin: no printed squad source for most Primera B clubs was reachable.

## Found
| Club | Men | Source | What it prints |
|---|---|---|---|
| colon-santa-fe | 13 (+DT Etchegoyen) | airedesantafe.com.ar "Sabalero, sangre de campeones" (n138518); ellitoral.com Orlando Medina article (KHuEYfVeoQ) | the promotion XI (Tremonti, Raul Cardozo, Sanita, Gisleno Medina, Nestor Cardozo, Rios, Sebastian Garcia, Orlando Medina, Pepe Canevari, Obberti, Alejo Medina), Revista "Asi" match report of the 18 Dec 1965 title match, El Litoral photo caption also naming Nerbutti, Dumas Rodriguez, Etchegoyen, Arauz. Surnames partly only. No apps. |
| club-almagro | 11 surnames + Sosa | elsitiodealmagro.com.ar/torneo/23341/ | XI of the 23/06/1965 friendly vs Seleccion Argentina (surnames only; friendly, not a league XI). The page's 1965 scorers table is an image (unreadable). |
| deportivo-espanol-buenos-aires | 1 | national-football-teams.com/club/82/1965_2 | Veglio, Carlos, CF, born 27 Aug 1946, 1965: 23 apps, 6 goals (one site, unverified). |
| nueva-chicago, club-atletico-temperley, villa-dalmine, talleres-remedios-de-escalada, club-atletico-los-andes, central-cordoba-rosario, all-boys, (Almagro Sosa, Colon A. Medina) | 1 each | es.wikipedia "Campeonato de Primera Division B 1965 (Argentina)" Goleadores table (verbatim re-read) | scorer name + club + goals only. |

## Searched, nothing printed
- historical-lineups.com: home page read; Argentina section = Liga Argentina de Futbol top flight 1931-89 only. No Primera B / Ascenso chronicle there. The AFA series for Primera B was not found.
- es.wikipedia season article: headings Ascensos y descensos, Equipos, Formato, Tabla, Resultados, Goleadores; no plantel/formacion sections.
- es.wikipedia Anexo Estadisticas Colon: no 1965 section in the first 100000 chars (rest unread).
- Searches (WebSearch only) for Quilmes, Nueva Chicago, Temperley, Union de Santa Fe (its Primera B title was 1966), Villa Dalmine, Deportivo Espanol: no 1965 squad page. Laferropedia-style search: no hit.
- Searched with no result, not exhausted: Quilmes, Nueva Chicago, Temperley, Union Santa Fe, Villa Dalmine, Deportivo Espanol, Colon, Almagro. NOT searched at all: Argentino de Quilmes, Arsenal, Central Cordoba beyond scorer, Defensores de Belgrano, Deportivo Moron, Sportivo Dock Sud, El Porvenir, Excursionistas, Deportivo Italiano, Los Andes beyond scorer, San Telmo, Sarmiento (Junin), Talleres beyond scorer, Tigre, Primera C and D clubs (all 39).
- elgrafico.com.ar "1964. Los cracks de los sabados" appears in results (names Parenti, Rzotkiewicz, Guzman, Bilardo for 1964) but is 1964 and El Grafico was 403 before: not fetched.

## Dead sources (never retried)
- es.wikipedia `Campeonato_de_Primera_B_1965`: 404.
- elsitiodealmagro.com.ar: 429 (Retry-After 3600) on a 1965 match page `partido/club-almagro-all-boys-1965-07-03/`. This site has per-match 1965 pages with line-ups (search snippets) and per-player pages (e.g. `jugador/lopez-arturo/`: 1965 Primera B row 23 | 23 | 2069' | 1 | 1 (1), column labels not extracted so not recorded); a later lane could mine it once the limit lifts, one page at a time.

## Notes
Colon names as printed by the articles (accents dropped); "Sanlta" is an OCR form inside the Revista quote. Veglio's birth date rests on one aggregator page: do not promote without a second source.

## Fold (RP-ARG65B, 2026-12-08)
- `incoming/RP-ARG65B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/squads_1965_RP-ARG65B.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
