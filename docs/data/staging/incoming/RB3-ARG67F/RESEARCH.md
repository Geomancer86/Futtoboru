# RB3-ARG67F: Argentine finals and deciders 1967-72, plus the unresolved clubs

## Sources
- RSSSF, O. J. Gorgazzi: https://www.rsssf.org/tablesa/arg67.html .. arg72.html (plain GET, HTTP 200, parsed by script; scorers with minutes, both XIs, referee, tickets as printed). Same pages as RB3-ARG67R / RB3-ARG69R.
- RSSSF Torneo Regional pages argint67..argint72 (printed club names with town/province, used for the club resolutions).
- es Wikipedia, read through the plain MediaWiki raw/API endpoints (no bot check, descriptive User-Agent): the six final annexes
  `Anexo:Final del Campeonato Metropolitano 1967/1968/1969` and `Anexo:Final del Campeonato Nacional 1970/1971/1972 (Argentina)` (attendance, referee, scorer minutes, Ficha line-ups with article names), the season pages `Campeonato Metropolitano/Nacional 1967..1972 (Argentina)` (semifinal venues, Regional qualifiers with towns), and the club articles of the resolutions (founding dates).
- Births: es Wikipedia article -> Wikidata item (P569, P106 footballer, P54 club list holds the man's club), through the Wikipedia/Wikidata action APIs. The Wikidata SPARQL endpoint answered HTTP 429 ("1 req / min, active wdqs outage") after the first queries, so it was not used (not circumvented).
- Not used: historical-lineups.com 1967-72 PDFs (not tried this batch, see Next).

## Files
| File | Count |
|---|---|
| proposed/finals_1967_72_RB3-ARG67F.json | 28 matches (12 with both XIs), one record per match, source URLs, `confidence` verified only where RSSSF and es Wikipedia both print attendance (5 finals) |
| people.json | 62 new men: 26 with a sourced birth (Wikidata/es Wikipedia, `unverified`), 36 on the 1865 placeholder |
| seasons/1967..1972/squads.json | 20 squad entries, 249 places (men of those matches only, not full squads) |
| clubs.json | 48 new club records (founding year where an es Wikipedia club article prints it) |
| proposed/club_resolutions_RB3-ARG67F.json | 53 unresolved ids: 48 `new club`, 2 `staged club`, 3 `same club as another unresolved id` |
| proposed/unsure_pairs_RB3-ARG67F.json | 94 reused-id pairs that were not an exact name at the same club |

Matches: Metropolitano 1967-68-69 semifinals and finals, 1970-71-72 last-round deciders (the title was decided there; no final was played);
Nacional 1967 last round (Independiente-Racing), 1968 three-way playoff (3 matches), 1969 last round and the second-place playoff (2 legs),
1970 semifinals + final, 1971 semifinals + final + the Pre-Libertadores match, 1972 semifinal + final. XIs are printed by RSSSF only for 12 of them
(finals, the 1967/1969 Nacional deciders, the 1968 playoff decider, the 1970-72 Metropolitano deciders); semifinals and the other playoff matches have no XIs or scorers on RSSSF.

## Source disagreements kept (not smoothed)
- 1970 Nacional final: RSSSF Rojas 79, Coch 109, Landucci 40; es Wikipedia 80, 108, 41. 1972 final: Figueroa 102 (RSSSF) v 100 (es Wikipedia). RSSSF is stored; the other number is in `notes`.
- 1967 final: es Wikipedia infobox says 23 December, its own text and RSSSF say 6 August (August stored).
- 1971 Nacional final: RSSSF prints no minutes (17, 23, 5 are es Wikipedia) and names the referee "Veiro"; es Wikipedia names Arturo Ithurralde in the match box and Oscar Antonio Veiro in the Ficha.
- 1967 Metropolitano semifinal 2 (Racing 2-0 Independiente): es Wikipedia marks "(t.s.)" (extra time), RSSSF does not.
- 1969 final: RSSSF spells Frassoldatti (score line) and Frassoldati (XI); es Wikipedia Frasoldatti. RSSSF "Conigliario" (1967, 1968 XIs) is Marcos Conigliaro (es Wikipedia, staged `marcos-conigliaro-1942`).
- es Wikipedia Ficha line-ups were compared by surname with RSSSF; where my link parser found fewer names (1969, 1972 River/San Lorenzo, 1970 Palacios/Cabrera) the names are unlinked in the wikitext, not conflicts. Not all Ficha lines were read; only RSSSF's XI is staged (es Wikipedia's for 1971).
- The 1970 Metropolitano decider carries the date 27 July from the "[Jul 27]" block heading on the page; the match line itself has no date.

## Method of identity (one man = one id)
Printed full names were matched to staged people on develop, the RB3-ARG66SQ people on origin/research and core (generated fillers never reused): exact name at the same club (62 uses), same club + surname with first initial (59 + 14), same first+last at another club (probable, 19 + 16), else a new man. Several staged men exist under two ids (1965 pack vs Copa Libertadores/Intercontinental lanes): where all ids share the birth the id with most squad places was taken and the others are listed after `dupes:` in the unsure file (e.g. Malbernat, Pachame, Veron, Pavoni, Fischer, Savoy, Bilardo, Diaz). By hand: Poletti -> `alberto-jose-poletti-1946` (his own-article birth 1946-06-20; Wikidata via es Wikipedia says 1946-07-21, as the duplicate `alberto-jose-poletti-1865` also carries; PM to settle), Spadaro -> `hugo-spadaro-1865`, Savoy (Boca 1969-70) = `raul-savoy-1940` (same man, Independiente to Boca), Conigliario = Conigliaro. Forced to new (a staged match was wrong): the Rosario Central Gonzalez (RSSSF "Jorge Jose", es Wikipedia "Jose Jorge Gonzalez", Uruguayan, Wikidata Q5935352, `jose-jorge-gonzalez-1944`; the staged `jose-tristan-gonzalez-1865` is a 1906 man), Alberto Jesus Gomez (staged `alberto-gomez-1944` is Uruguay's 1970 World Cup man), Carlos Alberto Colman (staged `carlos-colman-1865` is a Colon 1966 man; one RB3-ARG66SQ pair left open).
Most doubtful reused pairs (see the file): `angel-landucci-1865` (staged from Deportivo Cali 1978 pages, country colombia), `jorge-coch-1865` (Argentinos Juniors 1966 to Boca), `carlos-m-rodriguez-1944` not used for Carlos Manuel Rodriguez (River 1969, new man), `antonio-cabrera-1943` not used for Antonio Roberto Cabrera (Boca 1970, new man).
1971 Metropolitano decider (Independiente 2-0 Gimnasia LP, 3 Oct): RSSSF prints surnames only. Independiente's men are staged only where one staged man of that club has the surname (Lopez, Pavoni, Sa, Raimondo, Garisto, Balbuena, Pastoriza, Maglioni, Semenewich = `alejandro-semenewicz-1949` (spelling differs), Mircoli, Giachello); Medina and Adorno are not staged; no Gimnasia LP man is staged (no staged squad match). All surnames are in the match record.

## Club resolutions (53 -> 48 new records, 2 staged, 3 merges)
Key finds: `huracan-bahia-blanca` = staged `club-huracan-ingeniero-white` (es Wikipedia Nacional 1971 lists the Regional qualifier as Huracan of Ingeniero White; RSSSF prints Huracan (Bahia Blanca)/(IWh)); `huracan-cnq` = Huracan (Corrientes) (CNQ is Corrientes' airport code; argint67/68 print "Huracan (Corrientes)"), merged with `huracan-corrientes`; `mandiyu-corrientes` = staged `deportivo-mandiyu` (original 1952 club); `mitre-misiones` = Bartolome Mitre (Posadas) (probable); the two Juventud Unida San Luis ids = one club (probable); `atletico-de-la-juventud` = Atletico de la Juventud Alianza (Santa Lucia, San Juan, 1905).
18 clubs have no es Wikipedia article found by title guess/search (Coronel Aguirre, Del Progreso (Mercedes), Defensores del Oeste, Estrella (Berisso), Estudiantes (La Rioja), Ferrocarril YCF, Independiente (Jujuy), J. M. Estrada, Juventud Unida (Concordia), Comunicaciones (Paso de los Libres), El Chocon, Comferpet, Pacifico (Neuquen), Petroleros de Huincul, Rivadavia (Estacion America), Talleres de Canadon Seco, Talleres Juniors, Villa Congreso): they are stub records (`placeholder`, no founding year, province only where RSSSF's bracket implies it). Mercedes and Estacion America province is not printed. Luis Jorge Fontana: es Wikipedia prints 1914 in the infobox and 1916 in the text, year left open. New club ids are the unresolved id without the suffix, except 4 renamed for clarity (`atletico-de-la-juventud-alianza-san-juan`, `huracan-corrientes`, `bartolome-mitre-posadas`, `juventud-unida-universitario-san-luis`); fold must rewrite the sister CSV ids by the resolution file.

## Gaps
- 36 of 62 new men have no birth (1865 placeholder): Wikipedia/Wikidata had no footballer item with a club match. 94 reused pairs need the PM's eye (file).
- No scorers/XIs on RSSSF for the 15 semifinals and playoff matches without lines; attendance only where RSSSF prints tickets or the es Wikipedia annex exists (finals 1967-69, 1971, 1972; 1970 final has none in either).
- Positions not staged (the pages print none). Coaches are named in the match records (`coaches`), not staged as officials. Referee/linesmen names are in the match records only.
- Venues missing for the six last-round deciders (RSSSF prints none).
- Not done: the Interior final 1970 (Gimnasia Mendoza v Kimberley), Petit finals, Regional finals, Top scorers lists; Gimnasia LP 1971 XI; second source for 1967-68 Nacional deciders beyond the season pages.
- Validator: see the end of this file.

## Next
1. historical-lineups.com 1967-72 PDFs (the 1965/1966 chronicle source of ARG65/RB3-ARG66SQ, if the later volumes exist) for first names of the surname-only 1971 XIs and for all semifinal XIs.
2. Torneo Regional 1967-72 es Wikipedia pages and the club articles (Liga/provincial histories) for the 18 stub clubs, plus places (towns, coordinates) for the 48 new clubs.
3. Dedupe pass on the `dupes:` pairs and the Poletti birth conflict (1946-06-20 v 1946-07-21).

## Validator
`python tools/data/validate_staging.py --incoming RB3-ARG67F` ran to the end (about 25 min): 18 errors, 111,422 warnings (the warnings are the existing staging's). All 18 errors are `unknown person` for 15 distinct ids that exist only in origin/research's RB3-ARG66SQ `people.json` (research must be merged before the fold): angel-bargas-1865, antonino-rodolfo-spilinga-1865, aurelio-pascuttini-1865, eliseo-jorge-petrocelli-1865, horacio-neumann-1946, hugo-raul-carballo-1865 (2 uses), iselin-ovejero-1865, jorge-coch-1865, jose-solorzano-1865, luis-gallo-1865, pedro-gonzalez-1865, roberto-salomone-1865, roberto-tarabini-1865 (2 uses), rodolfo-fischer-1944 (2 uses), ruben-omar-sanchez-1865. No other error: clubs, people shapes and sources pass.
