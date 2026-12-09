# POOL-LATAM: second-tier club pools, 1965 and 1966

Calendar-year leagues; no results staged (pool + printed table only). Goes with W65-09 (relegation swap).

## Staged
| Country | Competition id | 1965 | 1966 | Table |
|---|---|---|---|---|
| Uruguay | uruguayan-segunda-division (RSSSF "Primera B") | 10 clubs, 3 new ids | 10 clubs | printed, both years (RSSSF uru65 / uru2-66) |
| Chile | chilean-segunda-division | 13 clubs, 9 new ids | 16 clubs | printed, both years (es Wikipedia) |
| Peru | peruvian-segunda-division | 10 clubs, 5 new ids | 10 clubs | printed, both years (RSSSF peru2hist); goals not printed (gf/ga empty) |

New ids carry a `-1965` suffix; cities are in notes. `table_exceptions_POOL-LATAM.json` is `[]` (every printed table is self-consistent at 2-1-0).

## LATAM_LEAGUES lines the PM must add (tools/data/pack_ready.py)
```
"uruguayan-segunda-division": "_uruguay-b",
"chilean-segunda-division": "_chile-b",
"peruvian-segunda-division": "_peru-b",
```
Peru note: POINTS in pack_ready.py is keyed on "peruvian-primera-division" (3-2-1); the Segunda printed 2-1-0, so no entry needed for the new id.

## Identity notes for the PM
- Uruguay: Central (RSSSF) = central-espanol-montevideo; staging also has central-football-club-montevideo whose note calls it the same club (fold?). River Plate = ca-river-plate-montevideo (post-1932). Defensor 1965 got a new id (defensor-montevideo-1965): the staged defensor-montevideo note says the 1913 club dissolved in 1918, so identity was not inferred.
- Chile: Deportes Ovalle new id, possibly ovalle-chile; Iberia-Puente Alto is not iberia-santiago; Luis Cruz Martinez is not Curico Unido. Es Wikipedia 1966 page lists Ferrobadminton in its "Ascendidos" table, contradicting its own table (Huachipato champions); table kept as printed.
- Peru: reused ids on exact name within Peru (Porvenir Miraflores, Union America, KDT Nacional, Atletico Deportivo Olimpico, Chalaco, Ciclista Lima, Mariscal Sucre).

## Not found
- Colombia: no second tier in 1965-66 (es Wikipedia Categoria Primera B: founded 1991; a proposed Division B failed in 1962; a 1966 "Torneo Especial" of 8 amateur clubs plus reserve teams of 12 Primera clubs, America de Cali reserves won). Not a club pool; nothing staged.
- Paraguay: RSSSF/es Wikipedia list only champions (Intermedia 1965 Sol de America, 1966 Resistencia; 1966 runner-up Sportivo Luqueno per a search summary); no participants or table found. Not found.
- Ecuador: national Serie B starts 1971 (es Wikipedia); a provincial second division 1967; nothing for 1965-66. Not found.
- Bolivia: no national second tier in the period; regional "Primera B" headings (La Paz from 1914, Chuquisaca from 1963) carry no 1965-66 tables or participants on the page read. Not found.
- Venezuela: es Wikipedia Segunda Division historial jumps from 1962 (Canarias) to 1979; no 1965-66 table. Not found.

Sources fetched: RSSSF uru65, uru2-66, uru2champ, peru2hist, para2champ; es Wikipedia Segunda Division de Chile 1965/1966, Categoria Primera B (Colombia), Segunda Division de Uruguay, Segunda Division de Venezuela, Serie B de Ecuador, Campeonato Boliviano, Mar de Fondo; Peru 1966 es page and Paraguay 1966 detail were seen only as search summaries (no fetch).

## Fold (POOL-LATAM, 2026-12-06)
- `incoming/POOL-LATAM/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
