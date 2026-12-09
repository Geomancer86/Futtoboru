# RB3-ARG73CL: the 84 `-ar-unresolved` club ids of RB3-ARG73R (Argentina 1973-76 Metropolitano/Nacional/Regional)

## Result
- 84 ids in, 84 resolved: **83 new clubs** (`clubs.json`) + **1 same-club fold** (`el-ciclon-viedma` into `el-ciclon-carmen-de-patagones`, probable).
- **0 map to an already staged club**: checked every one against the top-level staging clubs.json (5,311 rows, 244 Argentine) and RB3-ARG67F `clubs.json`; none of the 84 is there.
  (Staged look-alikes that are different clubs are named in each club's notes: Colón de Santa Fe, Excursionistas BA, Nacional BA, Atlético Paraná of Paraná, Santa Rosa of La Pampa, Alumni Athletic, Pacífico Neuquén, Sarmiento Catamarca...)
- Of the 83 new clubs: **38 have an es Wikipedia club article** (confidence `unverified`, founding year and, where printed, colours/ground) and **45 are stubs** (`placeholder`: town, province, league and the printed name come from the es Wikipedia "Torneo Regional <year>" participant tables, no article exists or was found, founding year unknown).
- Files: `clubs.json` (83), `proposed/club_resolutions_RB3-ARG73CL.json` (84 rows, same shape as RB3-ARG67F: unresolvedId, uses, seasons, resolution, clubId, name, town, province, founded, foundedText, confidence, sources, notes).
- New ids follow the club, not the RB3-ARG73R slug where the pages disagree with the slug (see below); the PM maps `unresolvedId` -> `clubId`.

## Sources (all plain GETs, no bot check met)
- es Wikipedia `Torneo_Regional_1973` .. `Torneo_Regional_1976`: the "Equipos participantes" tables (club, town, province, 1975/76 also league of origin) are the main source for towns and provinces. Read by script (HTML stripped), not summarised.
- es Wikipedia club articles, one per club where one exists (infobox: fundación, colores, estadio; lead for conflicts), fetched by title from search results.
- RSSSF `tablesa/argint73..76.html` (already the base of RB3-ARG73R) for the printed forms, re-read to compare with the Wikipedia tables.
- es Wikipedia place pages for `Gardey`, `Álvarez (Santa Fe)`, `Las Paredes (Mendoza)`, `Tancacha` (to say where a locality is).
- Wikipedia's API returned HTTP 429 at once when queried quickly; the lane paced to one request every ~3 s and waited the `retry-after`. The search was the MediaWiki search/prefixsearch (public API); no other route was used.
- Confidence is `unverified` for article-backed rows because each rests on one es Wikipedia article (as in RB3-ARG67F); stubs are `placeholder`.

## Where a page settles an RB3-ARG73R assumption (confirmed) or differs
Confirmed by es Wikipedia tables:
- Atlético Ledesma (GSM/LGSM/Jujuy), Ledesma (GSM), bare Atlético Ledesma = one club: 1975/76 tables list one `Club Atlético Ledesma, Libertador Gral. San Martín`.
- `Huracán (SR)` = Huracán of San Rafael (Mendoza); `Estación Quequén (Neuquén)` (RSSSF 1975 typo) = the Quequén/Necochea club (1975 group D: Quequén, Liga Necochense); `Junín (Mendoza)` = Atlético Junín (Mendoza): supported by RSSSF's own use of both forms on the 1974 page, but the Wikipedia table prints only `Junín`, so the club's full name is not found.
- Comunicaciones (Concordia) is not Comunicaciones (Paso de los Libres): kept separate. Atlético Paraná (San Nicolás) is the Buenos Aires club, not Paraná's (1973/74 tables print `San Nicolás de los Arroyos, Buenos Aires`).

Settled differently or corrected (id and place differ from the RB3-ARG73R slug):
- **Deportivo Huracán (Río Tercero)** is `Club Deportivo Huracán, Tancacha` (Córdoba); Río Tercero is only its league (Liga Regional Riotercerense). Id `deportivo-huracan-tancacha`.
- **Rivadavia (Villa María)** is `Club Atlético y Biblioteca Rivadavia, Arroyo Cabral` (Liga Villamariense). Id `rivadavia-arroyo-cabral`.
- **Agua y Energía (Santiago del Estero)**: the 1973 table puts it in La Banda (province Santiago del Estero). Id `agua-y-energia-la-banda`.
- **Puerto Comercial (Bahía Blanca)** is of Ingeniero White (1974 table and article). Id `puerto-comercial-ingeniero-white`; not the staged `club-huracan-ingeniero-white`.
- **Racing (Tandil)** is `Racing Club, Gardey` (a locality of Tandil partido). **Gaiman F.C. (Trelew)** is Gaiman. **Atenas (Río IV)** = Río Cuarto. **El Ciclón (Viedma)** = the Carmen de Patagones club (same name and league slot; probable).
- **Santa Rosa (Concepción)** (1976) is `Club Atlético Santa Rosa, Santa Rosa y Los Rojo`, Tucumán (group H with Concepción F.C.; the article `Club Atlético Santa Rosa` is the La Pampa club, not this one). Town taken from the table only.
- **Loma Negra**: the 1973 Wikipedia table says `Barker (Tandil)`, RSSSF 1973 and the 1976 table/article say Olavarría. Folded to one club as RB3-ARG73R did; the 1973 identity is unresolved (see unsure below).
- **Centenario (Neuquén)**: the 1976 table links `Asociación Deportiva Centenario`, whose article gives founding 13 Jun 1977, after the 1973-76 entries; stub, no founding year staged.

## Unsure pairs (for the PM)
1. `union-roque-saenz-pena` (1975, `Unión, Sáenz Peña`) and `defensores-unidos-pampa-alegria` (1976, RSSSF `Defensores Unidos de Pampa Alegría`; Wikipedia 1976 table prints `Club Deportivo Unión, Pampa Alegría`), same Liga Saenzpeñense: possibly one club. Kept as two.
2. `loma-negra-olavarria` 1973 (Barker vs Olavarría, above).
3. `huracan-san-rafael`: infobox founding 1925 vs article lead "25 November 1990"; 1925 kept (a refounding is possible, not stated).
4. `pacifico-general-alvear`: 22 vs 24 Sep 1922 (year agrees).
5. `jorge-newbery-junin`, `jorge-newbery-comodoro-rivadavia` and the 1976 `Jorge Newbery` (Villa Mercedes, a third club found in search, not in these ids) are different clubs.

## Gaps
- 45 stubs have no founding year, ground or colours: no es Wikipedia club article found by search or prefix search (Ferrocarril Concordia, Boca Juniors Azul/Tres Arroyos, Racing Gualeguaychú, Defensores de Formosa, Sportivo Álvarez, Juan Manuel Terán, Gaiman, Nacional SF, Black River, etc.). Their next source is club-history pages, league (liga) pages and El Gráfico, not read.
- es Wikipedia was the only source for towns and founding years; founding dates are `unverified` (one article each). Provinces of stubs come from the Regional tables (a few from the group context: Juan Manuel Terán, Santa Rosa, Defensores Unidos).
- Not staged: grounds, places records and colours as separate files (colours printed in the notes where the infobox gave them).
- `Colegiales (Villa Mercedes)`: only the disambiguation page was read.

## Next ideas
1. Club-history and liga sources for the 45 stubs (Liga Concordiense, Liga Goyana, Liga Nicoleña, Liga Tresarroyense, Liga de Azul).
2. Places for the new clubs' towns (Palpalá, Ingeniero White, Villa Regina, Gardey, Tancacha, Arroyo Cabral...) with provinces, for `places.json`.
3. Check the 1973 Loma Negra (Barker) and Unión/Defensores Unidos pairs against El Gráfico or the liga pages.

## Fold (RB3-ARG73CL, 2026-12-09)
- `incoming/RB3-ARG73CL/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 82 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/club_resolutions_RB3-ARG73CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `sporting-punta-alta` differs from the top-level record (top-level kept, sources/notes merged)
