# RP-13: Argentina Primera B 1965, real men in squads

Method as RP-09c: a man is staged only when a fetched page ties him to the club for 1965 and his own es.wikipedia article prints a full birth date; reuse an existing person only on exact name + same full birth date. No Wikidata. Session stopped early (tool/classifier failures, low article hit rate).

## Staged (3 men, 1 club)
- colon-santa-fe (3): Luis Tremonti (new, b. 2 Jun 1938, goalkeeper, Colon 1965), Alfredo Obberti (new, b. 12 Aug 1945, forward, Colon 1965-66), Agustin Balbuena (reused agustin-balbuena-1945, b. 1 Sep 1945 exact, forward, Colon 1964-69). Source of the tie: es.wikipedia Club Atletico Colon "El plantel Campeon que logro el ascenso" table (24 names) plus each man's own article.

## Not staged
- Colon squad names with no es.wikipedia article under the guessed title (404): Carlos Larpin, Juan Castro, Dumas Rodriguez, Nestor Canevari, Jorge Sanita, Jose Broggi. Pedro Rosso: the page is a different man (Chilean paediatrician). Not tried: Burtovoy, Edilberto Perez, Poncio, Gisleno Medina, Raul Cardozo, Orlando Medina, Rosa Cabanas, Sebastian Garcia, Hugo Martinez, Colman, Luis Lopez, Alejo Medina, Alberto Rios; Cardoso (RP-09c: no club years).
- Quilmes: es article prints no 1965 squad in the first 100,000 characters.

## Clubs left
All other 22 Primera B 1965 clubs (all-boys, club-almagro, argentino-de-quilmes, arsenal-de-sarandi, central-cordoba-rosario, club-atletico-defensores-de-belgrano, deportivo-espanol-buenos-aires, club-deportivo-moron, sportivo-dock-sud, club-el-porvenir, excursionistas-buenos-aires, deportivo-italiano-buenos-aires, club-atletico-los-andes, nueva-chicago, quilmes-cricket-club, club-atletico-san-telmo, club-atletico-sarmiento-junin, talleres-remedios-de-escalada, club-atletico-temperley, club-atletico-tigre, club-atletico-union-santa-fe, villa-dalmine): generated fill stays. Colon remains partial.

## Fold (RP-13, 2026-12-07)
- `incoming/RP-13/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_RP-13.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1965/squads.json: `colon-santa-fe` differs from the top-level record (top-level kept, sources/notes merged)
