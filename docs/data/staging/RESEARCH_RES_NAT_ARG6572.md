# RES-NAT-ARG6572: Argentina national side 1965-72, match list and coaches (D88 + D85)

Rows: `proposed/nat_arg_matches_1965_72_RES-NAT-ARG6572.json` (69), `proposed/nat_arg_coaches_1965_72_RES-NAT-ARG6572.json`. Scores are Argentina first, reference data (D17). No line-ups.

Sources (WebFetch only, one request per step): en Wikipedia "Argentina national football team results (1960-1979)" (first 100000 chars; covers all 1965-72); RSSSF Argentina national team archive (arg-intres, matches 368-436); RSSSF unofficial matches detail (offset 100000 part); en Wikipedia List of Argentina national football team managers; es Anexo:Estadisticas yearly totals (PJ/GF/GC, used as count check).
Dead / unusable: es Anexo:Partidos_de_la_seleccion_de_futbol_de_Argentina 404 (not retried); es Anexo:Estadisticas page: fetch tool never returned the 1960s/70s match tables (only the yearly summary table), and the RSSSF unofficial page's first part stopped in 1964. Existing `internationals_1965-66.json` (earlier batch, en page) matched on all 11 rows for 1965-66 and was treated as the same read as en, not a second.

## Matches per year (verified = en results page and RSSSF official list agree on date, city, opponent, score; plus es yearly totals match)
| Year | matches | verified | differs | one read |
|---|---|---|---|---|
| 1965 | 9 | 9 | 0 | 0 |
| 1966 | 6 | 6 | 0 | 0 |
| 1967 | 9 | 8 | 1 | 0 |
| 1968 | 9 + 2 disputed | 9 | 2 | 0 |
| 1969 | 8 | 8 | 0 | 0 |
| 1970 | 5 | 5 | 0 | 0 |
| 1971 | 10 | 10 | 0 | 0 |
| 1972 | 11 | 11 | 0 | 0 |
Match counts, goals for and against per year equal the es yearly totals in every year (1967 incl. the 13 Oct row).

Differs, both kept:
- 1967 v Paraguay in Asuncion: en 13 Oct, RSSSF 12 Oct.
- 7 Aug 1968 Rio de Janeiro 1-4 and 11 Aug 1968 Belo Horizonte 2-3: RSSSF official list has them as friendlies v Brazil (nos. 395, 396); RSSSF unofficial list has the same dates and scores v Rio de Janeiro Combined / Minas Gerais Select; en results page and es yearly totals leave them out; en managers list gives Minella 1968 "8 played, 2-3-3", which only works if they count. Status unresolved; rows carry `verified: differs`.
- Stadium names: only en prints them (RSSSF prints cities only); a blank venue means en printed the city only.

Competition names as printed (en/RSSSF): Copa Carlos Dittborn (Chile, 1965, 68, 71, 72), 1966 World Cup qualifying (1-29 Aug 1965, v Paraguay and Bolivia, W 3-0, D 0-0, W 4-1, W 2-1), 1966 World Cup, Campeonato Sudamericano 1967 (South American Championship, Montevideo, 18 Jan-2 Feb: four wins, then 0-1 v Uruguay on 2 Feb), 1970 World Cup qualifying (27 Jul-31 Aug 1969: L 1-3 La Paz, L 0-1 Lima, W 1-0 and D 2-2 at Boca Juniors Stadium v Bolivia/Peru; the 2-2 v Peru on 31 Aug ended it), Copa Lipton (5 Jun 1968; 14 and 18 Jul 1971), Copa Newton (20 Jun 1968), Copa Rosa Chevallier Boutell (Jul 1971), Copa Julio Argentino Roca (28 and 31 Jul 1971, second 2-2 a.e.t.), Brazil Independence Cup (Jun-Jul 1972), Copa Hispanidad (Madrid 11 Oct 1972), Copa Ramon Castilla (Lima 25 Oct 1972). Lipton/Newton 1968 both attested again here (Lipton home 2-0, Newton away 1-2).
## 1966 Europe tour (real dates)
Printed European matches: Copenhagen 17 Jun (v Copenhagen Combined 2-0, RSSSF unofficial), Turin 22 Jun (v Italy 0-3, official), Vienna 25 Jun (v FK Austria 0-1, unofficial), Krems 29 Jun (v Krems FC 3-1, unofficial). Before leaving: Poland 11 Jun 1966 in Buenos Aires. World Cup opener 13 Jul. So the tour spans at least 17-29 Jun 1966 (first departure date not printed; the game's placeholder 1 May-21 Jun is wrong at the end: 22 Jun Turin and 25/29 Jun are later). Buenos Aires matches of Mar-Jun 1966 (Eintracht Frankfurt, Fiorentina, Cagliari, Botafogo) are home friendlies against visiting clubs, not part of the tour. One read each for the unofficial tour matches (RSSSF unofficial list only).

## Coaches (en list, this batch; earlier-batch es table/en list cross-read)
Minella 1964-65; Zubeldia 1965; Lorenzo 1966; Jim Lopes 1967; Faraone 1967; Cesarini 1967-68; Minella 1968; Maschio 1969; Pedernera 1969; Pizzuti 1970-72; Sivori 1972-73. Played/W-D-L counts printed in the en list fit the match rows by arithmetic for 1965 (Zubeldia = 1 Dec), 1966, 1967, 1968, 1969 (see coach file) - an arithmetic check, not a printed link. Month dates of handovers: not printed. Commission vs manager: not printed; the list shows no commission entries. 

## Call-up rule
NOT FOUND in this batch (no new request spent on it; earlier RES-NAT-ARG and AFA Cronicas RES-NAT-ARG2: nothing printed; only the 1966 camp from 1 Feb).

## Not done
Per-match coach column from es Anexo:Estadisticas (tool never reached it); es-wiki per-row second read (counts only); Sudamericano 1967 group structure beyond the five printed results; 1965 qualifying group table.

## Fold (RES-NAT-ARG6572, 2026-12-09)
- `incoming/RES-NAT-ARG6572/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/nat_arg_coaches_1965_72_RES-NAT-ARG6572.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/nat_arg_matches_1965_72_RES-NAT-ARG6572.json`: 69 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
