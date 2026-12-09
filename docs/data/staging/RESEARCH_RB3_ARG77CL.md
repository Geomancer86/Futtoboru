# RB3-ARG77CL: the 120 `-ar-unresolved` club ids of RB3-ARG77R (Argentina 1977-80 Metropolitano/Nacional/Regional)

## Result
- 120 ids in, 120 resolved (`proposed/club_resolutions_RB3-ARG77CL.json`, shape of RB3-ARG67F/ARG73CL).
- **34 share an id with the sister lane RB3-ARG73CL** (same club, one id, taken from its resolution file; its `clubs.json` holds the record, none is duplicated here). One of them (`el-ciclon-viedma`) is folded into its `el-ciclon-carmen-de-patagones` (probable, its call).
- **1 same-club fold**: `concepcion-tucuman` (Nacional 1980 group C) into `atletico-concepcion-tucuman` (probable).
- **85 new club records** in `clubs.json`: **25 with an es Wikipedia club article** (`unverified`: one source each, founding year and colours where the infobox/lead prints them) and **60 stubs** (`placeholder`: name and town from RSSSF's printed form, no article found).
- **0 map to an already staged club** (checked against top-level staging on origin/research and develop, core, 1965 packs, RB3-ARG67F and RB3-ARG73CL by name tokens, then by hand). Look-alikes that are other clubs are named in the notes (Ferrocarril Sud Buenos Aires, Quilmes BA, Defensores de Belgrano Núñez, Atlético Paraná of Paraná).
- Nacional guests first (all nine done): Atlético Ledesma, Altos Hornos Zapla (Palpalá), Sarmiento (Resistencia), Deportivo Roca (= Club Social y Deportivo General Roca, 1974 merger), Alvarado (Mar del Plata, 21 Jun 1928) and Atlético Concepción (Banda del Río Salí, 27 Dec 1909) have articles; **Círculo Deportivo (Mar del Plata), Los Andes (San Juan) and Alianza Juventud Unida-Pringles (San Luis) have none found** (stubs).

## Sources
- es Wikipedia through the public MediaWiki API (search, then page wikitext by title), plain GET with a descriptive User-Agent. It answered HTTP 429 on the first fast burst: the lane stopped, then ran serially, waited `retry-after` and paced to one request about every 2-3 s. Nothing was circumvented. ~1,300 title guesses were fetched in batches of 20 (a missing title costs nothing) plus 120 searches.
- RSSSF `arg77..arg80.html` / `argint77..argint80.html` (via RB3-ARG77R) for the printed forms; uses and seasons per id are counted from its CSVs.
- RB3-ARG73CL (`origin/b3/R-RB3-ARG73CL`, resolutions + clubs) for shared ids.
- Confidence: `unverified` for article rows (a single es Wikipedia article), `placeholder` for stubs, `probable` for the folds.

## Method and conventions
- Candidate matching against the staged clubs by name tokens, then article search; an article is taken only when its lead names the same town/province as RSSSF's bracket. Articles that matched only a namesake were rejected: `Club Atlético Argentino de Quilmes` (Quilmes, Buenos Aires, not Rafaela), `Club Atlético Peñarol` (Montevideo), `Club Guaraní` (Asunción), `Club Pucará` (Burzaco), `Club Atlético Libertad` (Ecuador), `Alem`/`Atenas`/`Engranaje` (not clubs), `Villa Montoro (La Plata)` (a barrio), `Benjamín Matienzo` (the aviator), `Almafuerte (Córdoba)` (a town).
- New ids = the unresolved id without the suffix (ARG67F rule); shared ids follow ARG73CL.
- Stub `province` is the province of the printed town (geography), flagged in each note; where the town alone is ambiguous (Mercedes, Colón, San Pedro/Colonia Velaz) the province is `null`. `General Belgrano (La Pampa)` has no town (RSSSF prints only the province).
- Founding conflicts kept in `foundedText`: Andes (25 vs 21 May 1916), Boca Unidos (17 Jul vs 4 Mar 1927), La Emilia (1919 / 1930 / 1981, year left open), Gimnasia y Esgrima de Santa Fe (1941 as independent institution; football from 1924), San Lorenzo de Alem (1936 only from the article category).
- Atlético Macachín: article places the club in Macachín (La Pampa); RSSSF brackets "Santa Rosa" (kept as the town of the Regional entry; note says so).

## Unsure pairs (file `proposed/unsure_pairs_RB3-ARG77CL.json`)
Concepción (Tucumán) Atlético vs Concepción F.C. of ARG73CL; Alianza Juventud Unida-Pringles vs `juventud-unida-universitario-san-luis`; Plaza Huincul vs Petroleros de Huincul; Atlético Corrientes vs Huracán Corrientes; Unión Pampa Alegría vs Defensores Unidos de Pampa Alegría; Argentino de Quilmes (Rafaela) vs the Quilmes club; La Emilia; Huracán San Rafael (1925 vs 1990).

## Gaps
- 60 stubs: no article found (search plus title guesses, not exhaustive). Next: league/regional federation pages (Liga Cordobesa, Liga Santafesina, Liga Pampeana, Liga Mendocina...) and es Wikipedia `Torneo Regional 1977..1980` participant tables (town and province per club, as ARG73CL did with 1973-76) were not read in this lane (rate budget); they would settle the province of the stubs and several town doubts.
- Grounds, places and colours not staged (only where the infobox printed them, in the notes).
- Los Andes (San Juan) and Círculo Deportivo (Mar del Plata) are Nacional 1977 guests with no article found.

## Fold (RB3-ARG77CL, 2026-12-09)
- `incoming/RB3-ARG77CL/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 83 new, 0 identical, 2 differing, 0 squads unioned
- `proposed/club_resolutions_RB3-ARG77CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/unsure_pairs_RB3-ARG77CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `los-andes-san-juan` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `quilmes-mar-del-plata` differs from the top-level record (top-level kept, sources/notes merged)
