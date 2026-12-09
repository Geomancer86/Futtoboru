# RP-KITS-ARG2: kit colours, second pass (Argentine lower-division clubs, 1965)

Output: `proposed/kits_1965_RP-KITS-ARG2.json` (RP-KITS-ARG row shape plus an optional `note`). 25 rows over 23 clubs (Defensores Unidos and Union have two sources each, both kept).

## Method and caveats
- The fetch tool **summarises** the page (first 100,000 characters only); quotes are the summariser's verbatim claims, not independently re-read. Search tool answers are summaries too; only pages the search returned were fetched.
- RSSSF colour list (`rsssf.org/colours/argentina.html`, "last updated 14 Mar 2026"): current kits, abbreviated format "shirt shorts socks"; relayed by the summariser; era = current, no 1965 date. Confidence low.
- Nothing inferred from crest, nickname or kit image. Rows with null colours (Lujan, Leandro N. Alem) record that the page prints a comparison only.
- Dead, not retried: elgrafico.com.ar 403 (raras-casacas-viejas), footballkitarchive.com 403. No Wikidata, no curl. One request at a time.

## Targets
1. The 9 not tried: rows for jj-urquiza (RSSSF, Caseros entry), pirana (en wiki, medium), san-lorenzo-mar-del-plata (RSSSF + a 2015 reader comment, low), sportivo-palermo (en wiki 1908 "blue", identity/location unconfirmed, low), victoriano-arenas (RSSSF), pilar (RSSSF, low, club identity unconfirmed). Searched, no kit text found, no row: luz-y-fuerza-villa-udaondo (search found no page), macabi (no page; snippet only: Organizacion Hebrea Argentina Macabi, AFA 1953-1968), porteno-ac (search returned only Club Atletico Porteno, a rugby club in San Vicente: different club).
2. The 18 dead es titles, via search results: rows for tristan-suarez, villa-dalmine, estudiantes-buenos-aires (es "Club_Atlético_Estudiantes"), deportivo-italiano (es "Club_Sportivo_Italiano", identity likely not confirmed), la-paternal, sacachispas (es "Mercado_Central_Sacachispas_Fútbol_Club"), lujan (no colour printed), leandro-n-alem (none printed), defensores-de-almagro, deportivo-paraguayo, juventud-de-bernal, juventud-unida, san-martin-mendoza, centro-espanol (RSSSF, locality mismatch). Searched, no usable page or no kit text, no row: huracan-ingeniero-white (en wiki page has labels only), defensores-de-corrientes (no page), general-mitre-sarandi (no page), general-san-martin-avellaneda (no page; RSSSF does not list it). Not in RSSSF: general-mitre, defensores de almagro/corrientes, general-san-martin, huracan IW, porteno, macabi, luz y fuerza, sportivo palermo, piraña.
3. Defensores Unidos: the pack/staging id is the Zarate club (staging clubs.json R-357 notes; 1966 season list uses `club-atletico-defensores-unidos`). Page: "Tiene su sede en la ciudad de Zárate". Row: celeste / blanca / gris kits, current, undated. Pack clubs.json (season-1965) has no row for it yet; the pack location is from the staging record.
4. Union de Santa Fe: dated source = es.wikipedia "Historia del Uniforme del Club Atlético Unión (Santa Fe)": red and white vertical stripes chosen 30 July 1907; the only home shirt not striped was 1978. The page's 1960-1969 entries are image-only (no text). Recorded, not decided; the first-pass "camisa blanca, pantalón y medias negras" is not supported by this page.
5. Atlas: RSSSF "Atlas Buenos Aires brown, white edges"; city unresolved (first pass said General Rodriguez).

## Counts
Neutral targets: 9 untried -> 6 rows, 3 searched no text; 18 dead -> 14 rows, 4 searched no usable text. Plus Defensores Unidos (2), Union (2), Atlas (1). Rows with colours: 21 of 25; era dated 1965-ish: none (all current, undated, or founding-year).

## Fold (RP-KITS-ARG2, 2026-12-08)
- `incoming/RP-KITS-ARG2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/kits_1965_RP-KITS-ARG2.json`: 23 new, 0 identical, 2 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/kits_1965_RP-KITS-ARG2.json: `club-atletico-defensores-unidos` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/kits_1965_RP-KITS-ARG2.json: `club-atletico-union-santa-fe` differs from the top-level record (top-level kept, sources/notes merged)
