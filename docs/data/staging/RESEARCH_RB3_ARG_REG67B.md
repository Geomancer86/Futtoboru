# RB3-ARG-REG67B: second reads, more provincial leagues and Mendoza tables (1967-72)

Builds on `incoming/RB3-ARG-REG67/` (on origin/research). No Wikidata. All pages read with the fetch tool (small-model summaries, so every new row is `unverified`; a second page only lifts a REG67 row).

## Files
- `champions_second_read.csv`: 54 rows, key = `league_id` + `season` of the REG67 champions file. 34 `sourced`, 0 `differs`, 20 `no_second_read`.
- `new_leagues_champions_1967-72.csv`: 75 rows, 12 leagues REG67 did not cover (champions only, no runners-up printed).
- `regional_members_1967-72.csv`: 71 rows, Liga Mendocina top division tables 1967, 68, 69, 71, 72 (full) and 1970 (championship group of 8 only).
- `proposed/new_clubs.json`: 9 clubs (`-ar-unresolved` ids).

## Second reads (what lifted what)
- Córdoba 6/6: Liga Cordobesa's own champions PDF (ligacordobesafutbol.org.ar), 1968 reads "Sp. Belgrano" (Sportivo Belgrano). Runners-up not in it.
- Tucumán 6/6: en Wikipedia table. San Juan 6/6: en Wikipedia table (the es page's double 1971 entry is not repeated; no reason given).
- Mendoza 6/6 with runners-up: RSSSF champions list (independent of Wikipedia).
- Santa Fe 1970: El Litoral (Colón de San Justo's first title, 21 Nov 1970). Salta 1967/70/72: en Wikipedia Juventud Antoniana honours. Liga del Sur 1967/70: en Wikipedia Huracán page.
- Mar del Plata 1967-70: La Capital MdP (+ elmarplatense.com for Kimberley 1969-70). A further La Capital article was summarised as "Kimberley hexacampeón 1963-68", marked an inference by the tool and contradicted by two pages: kept `sourced`, flagged in the row note for a human read.
- Not lifted: Santiago 6, Santa Fe 5 (1967-69, 71, 72), Salta 3 (1968, 69, 71), Liga del Sur 4 (1968, 69, 71, 72), Marplatense 2 (1971, 72).

## New leagues (one read each, es Wikipedia unless noted)
Rosario (RSSSF, "Professional - Copa Gobernador Luciano Molinas": Central Córdoba 1967, Rosario Central 1968/69/71, Newell's 1970/72), Chaco, Jujuy (1970 and 1971 not printed: `gap` rows), Corrientes (1972 has Oficial and Preparación), Posadas (Misiones), Paraná (Entre Ríos), Catamarca (Anual row taken; other tournaments in the note), La Rioja, San Luis, La Pampa, Río Negro (Viedma), Valle del Chubut.
Not reached: Neuquén (the es page for the Liga de Fútbol del Neuquén gives a 1979 founding, nothing earlier was read), Comodoro Rivadavia, Alto Valle / Cipolletti, other Entre Ríos leagues (Concordia, Gualeguaychú).

## Member lists
Only RSSSF's Liga Mendocina season pages print them. 1970: the page also holds Zona A/B and a reclassification group, not read. Playoff notes seen: 1968 Torneo de los 4 final Godoy Cruz 3-2 Maipú; 1971 Atlético San Martín won the playoff vs Andes Talleres and "qualified to Nacional 1972"; 1972 Atlético Argentino "qualified to final match vs champion"; Independiente Rivadavia to Nacional 1973. No other league page read prints a member list.

## Ids and unsure pairs
League ids for new leagues are minted (`liga-chaquena-de-futbol` and so on; `asociacion-rosarina-de-futbol` and `liga-paranaense-de-futbol` exist). Unsure: Don Orione (three staged ids, used `don-orione-resistencia`), El Ciclón (Viedma league vs Patagones town), Juventud Unida Universitario = `juventud-unida-san-luis`, Mendoza Atlético San Martín = `club-atletico-san-martin-mendoza` (as REG67; `atletico-san-martin-mendoza` also exists), Peñarol/Belgrano of Paraná by league.

## Next
1. Santiago, Santa Fe, Liga del Sur second reads (club pages of Mitre, Central Córdoba, Unión, Colón, Olimpo, Rosario Puerto Belgrano).
2. Neuquén, Alto Valle, Comodoro, Concordia, Gualeguaychú; runners-up for the new leagues.
3. Mendoza 1970 Zona tables and the other season pages of Santa Fe / Córdoba for member lists.

## Fold (RB3-ARG-REG67B, 2026-12-09)
- `incoming/RB3-ARG-REG67B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/new_clubs.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
