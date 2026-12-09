# RB3-ARGBIRTH2: sourced births for the 1865-placeholder men of the B3 Argentina incoming people files (SPARQL per club)

## Scope and counts
- Men on the 1865 placeholder across the people.json of RB3-ARG65SC, ARG66SQ, ARG67F, ARG67SQ, ARG67SQ2, ARG69SQ, ARG71SQ (origin/research): **2550** distinct ids (a man in two files is counted once, under the first file in that order).
- Skipped: **186** ids = the 33 found + conflicts of RB3-ARGBIRTH, plus the men of ARG66SQ/ARG69SQ/ARG67F whose person note prints 11 or more starts (a rebuild of the top-201 the first batch tried; its RESEARCH.md lists no ids for the unmatched men, so the rebuild is approximate: 158 men).
- Tried here: **2364** men; **found 199 births** in `proposed/staging_corrections.json` (`applied: false`): 95 `medium`, 104 `low`.
- Confidence: `medium` = a dated P54 statement for the staged club whose period holds the staged season and a day-precision birth; `low` = the P54 statement has no dates (name + club only) or the birth is year precision.
- Yield is low (about 8%) because Wikidata holds few 1965-72 players with a P54 statement for these clubs; the rest of the men have no Wikidata item (or no P54 for that club).

## Found / tried per batch (tried counts the men not skipped; found = a birth staged)
| Batch | tried | found | medium | low |
|---|---|---|---|---|
| RB3-ARG65SC | 196 | 23 | 17 | 6 |
| RB3-ARG66SQ | 150 | 12 | 7 | 5 |
| RB3-ARG67F | 34 | 4 | 3 | 1 |
| RB3-ARG67SQ | 1041 | 82 | 26 | 56 |
| RB3-ARG67SQ2 | 59 | 0 | 0 | 0 |
| RB3-ARG69SQ | 324 | 36 | 19 | 17 |
| RB3-ARG71SQ | 560 | 42 | 23 | 19 |

## Method
For each staged club one SPARQL query on query.wikidata.org listing every human with a `p:P54/ps:P54` statement for the club entity (not `wdt:P54`), with P580/P582 qualifiers, P569 with `psv` precision, P19 (es label), labels and aliases (es, en) and the es Wikipedia sitelink; births limited to 1900-1958. Matching was done locally: the label (or alias) surname equals the staged surname, and the given names agree token by token up to the shorter list (so "Abel Pacheco" matches staged "Abel Alberto Pacheco"); the staged season (squads of the same folder) falls in a P54 period or the period has no dates; age at the staged season 16-42 (two failures dropped). The men of ARG65SC have no squad: their club is the one printed in their note (exact club display name), any season 1965-72. A staged man with two P569 values (different days or years) is a conflict (below), no birth set. Club QIDs were resolved from one SPARQL list of Argentine football clubs plus label lookups and checked by name; they are in the table below.
The es Wikipedia article was not opened: the club tie is the Wikidata statement. Two entities that match two staged ids (one man under two ids) are staged for both with a note.

## Queries run (query.wikidata.org/sparql, honest UA `futtoboru-research/1.0`, 6-8 s between queries)
- 56 SPARQL requests: 50 club queries (table below), 1 list of Argentine football clubs (356 clubs), 1 label lookup, 2 QID checks, 1 zero-row check, 1 label CONTAINS scan for San Lorenzo de Mar del Plata (HTTP 500, dropped). Plus 4 wbsearchentities calls on api.php (Kimberley, Guzman answered; San Lorenzo MdP and Defensores de Belgrano answered a non-JSON body, almost surely a 429; not retried, no further api.php calls).

| club id | Wikidata | humans with a P54 (born 1900-58) |
|---|---|---|
| newells-old-boys | Q221882 | 92 |
| banfield-athletic-club | Q692646 | 71 |
| club-atletico-atlanta | Q1022904 | 121 |
| argentinos-juniors | Q220621 | 96 |
| huracan-corrientes | Q5946339 | 1 |
| club-deportivo-moron | Q2318771 | 15 |
| club-atletico-los-andes | Q2317584 | 17 |
| club-atletico-belgrano | Q59962 | 24 |
| club-sportivo-desamparados | Q2638852 | 3 |
| gimnasia-y-esgrima-de-mendoza | Q2707037 | 6 |
| rosario-central | Q318307 | 286 |
| ferro-carril-oeste | Q910444 | 85 |
| club-atletico-lanus | Q324589 | 79 |
| gimnasia-y-esgrima-de-jujuy | Q1022923 | 7 |
| colon-santa-fe | Q80897 | 42 |
| club-huracan-ingeniero-white | Q5136140 | 0 |
| san-lorenzo-de-almagro | Q218282 | 146 |
| estudiantes-la-plata | Q214940 | 115 |
| club-atletico-san-martin-mendoza | Q603223 | 2 |
| club-atletico-san-martin-san-juan | Q80921 | 0 |
| talleres-cordoba | Q1022939 | 39 |
| club-atletico-union-santa-fe | Q80899 | 56 |
| velez-sarsfield | Q215163 | 112 |
| gimnasia-y-esgrima-la-plata | Q18640 | 112 |
| guarani-antonio-franco-posadas | Q5613945 | 3 |
| chacarita-juniors | Q853053 | 77 |
| club-atletico-san-martin-tucuman | Q1022938 | 8 |
| club-atletico-huracan | Q327172 | 142 |
| quilmes-cricket-club | Q775966 | 95 |
| huracan-comodoro-rivadavia | Q5946355 | 0 |
| platense | Q151907 | 87 |
| boca-juniors | Q170703 | 248 |
| racing-club-avellaneda | Q276533 | 180 |
| club-atletico-independiente | Q214978 | 155 |
| river-plate-buenos-aires | Q15799 | 280 |
| kimberley-mar-del-plata | Q2979816 | 3 |
| club-sportivo-independiente-rivadavia | Q2454482 | 11 |
| chaco-for-ever | Q3781627 | 1 |
| club-almagro | Q1102935 | 23 |
| racing-cordoba-1965 | Q632805 | 6 |
| club-atletico-olimpo | Q1074980 | 6 |
| deportivo-espanol-buenos-aires | Q1191661 | 15 |
| club-atletico-central-cordoba-santiago-del-estero | Q5060684 | 0 |
| club-atletico-tigre | Q80886 | 85 |
| independiente-trelew | Q5773143 | 0 |
| club-atletico-defensores-de-belgrano | Q5251499 | 0 |
| nueva-chicago | Q744555 | 25 |
| sportivo-guzman-1965 | Q9340450 | 1 |
| juventud-antoniana-salta | Q2706716 | 4 |
| bartolome-mitre-posadas | Q8346999 | 0 |

San Lorenzo de Mar del Plata (`san-lorenzo-mar-del-plata-1965`, 90 staged men) has **no entity found**: no query was run for it. Huracan Ingeniero White, Independiente Trelew: entity found, 0 P54 statements. San Martin de San Juan Q80921 holds 140 P54 statements, none for a man born 1900-58.

## Rate limits and 429 history
- SPARQL endpoint: **no 429 and no Retry-After** in 56 requests (6-8 s between queries, every query under 5 s). The only HTTP error was one 500 (query timeout of an unindexed label scan), not retried.
- api.php: 2 non-JSON answers after two good calls with 6 s between them (taken as a rate limit); no retry, no other host or mirror.

## Conflicts (no birth set): 8
- `jose-francisco-sasia-1865` (RB3-ARG65SC): Q2628435 ['1933-12-27', '1934-01-01']
- `joao-cardoso-1865-2` (RB3-ARG67SQ): Q10311258 ['1939-11-25', '1939-12-25']
- `jorge-hugo-fernandez-1865` (RB3-ARG67SQ): Q6453637 ['1942-02-24', '1943-02-24']
- `daniel-pedro-killer-1865` (RB3-ARG69SQ): Q714544 ['1949-01-31', '1949-12-21']
- `eugenio-felix-morel-1865` (RB3-ARG71SQ): Q1373342 ['1950-01-01', '1950-02-02']
- `rafael-tomas-pavon-1865` (RB3-ARG71SQ): Q17651767 ['1951-02-05', '1953-11-04']
- `roberto-marcos-saporiti-1865` (RB3-ARG71SQ): Q1341451 ['1939-04-11', '1939-04-16']
- `ruben-horacio-galletti-1865` (RB3-ARG71SQ): Q6113269 ['1950-09-10', '1952-09-18']

## Names with a club-tied entity whose P54 period excludes the staged season (not staged): 10
- `jose-barreiro-1865`: Q5938411
- `carlos-maria-garcia-cambon-1865`: Q5042118
- `juan-carlos-montes-1865`: Q6300547
- `juan-victor-guzman-1865`: Q3810796
- `marcelo-pagani-1865`: Q984584
- `oscar-pezzano-1865`: Q7106208
- `pedro-de-ciancio-1865`: Q7160030
- `elvio-esteban-mana-1865`: Q12872394
- `ruben-baltasar-astigarraga-1865`: Q7376451
- `roberto-osvaldo-diaz-1865`: Q17651990

## Implausible age (not staged): 2
- `antonio-manillo-1865`: Q56317332 born 1901-01-01
- `juan-carlos-bravo-1865`: Q5948205 born 1901-01-01

## One entity, several staged ids (staged for each, dedupe decision for the PM)
- Q23842925: `oscar-lopez-club-atletico-los-andes-1865`, `oscar-tomas-lopez-1865`
- Q7108079: `osvaldo-sosa-1865`, `osvaldo-alberto-sosa-1865`
- Q4776716: `antonio-alcibar-1865`, `antonio-justo-alcibar-1865`
- Q18052363: `ricardo-perez-1865-2`, `ricardo-ramon-perez-1865`, `ricardo-santiago-perez-1865`
- Q26924469: `alberto-poletti-1865`, `alberto-poletti-1865-2`
- Q5750138: `carlos-alberto-della-savia-1865`, `carlos-alberto-della-savia-1865-2`
- Q18644196: `enzo-gennoni-1865`, `enzo-gennoni-1865-2`
- Q5790444: `hector-pignani-1865`, `hector-raul-pignani-1865`
- Q20012956: `jorge-ainsa-1865`, `jorge-ainsa-1865-2`
- Q6455758: `juan-echecopar-1865`, `juan-echecopar-1865-2`
- Q20015260: `luis-giribet-1865-2`, `luis-giribet-1865-3`
- Q20018205: `ricardo-palma-1865`, `ricardo-palma-1865-2`
- Q16625664: `roberto-eulogio-lopez-1865`, `roberto-eulogio-lopez-1865-2`
- Q6109772: `roberto-gramajo-1865`, `roberto-gramajo-1865-2`
- Q60173872: `tomas-rodolfo-cuellar-1865`, `tomas-rodolfo-cuellar-1865-2`
- Q20015211: `jorge-alberto-garello-1865`, `jorge-carlos-garello-1865`

## Next
1. The ~2,150 men with no match: a Wikipedia/club-history pass (laferropedia, historiadeboca, es Wikipedia squad pages) rather than Wikidata; the Argentine second-tier and interior clubs have almost no P54 data.
2. Confirm the `low` rows (undated P54) by opening the es article and reading the club years.
3. Find the entity of San Lorenzo de Mar del Plata (a regional club; maybe no item exists).
