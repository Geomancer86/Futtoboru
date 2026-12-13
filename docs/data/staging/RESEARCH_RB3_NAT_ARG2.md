# RB3-NAT-ARG2: Argentina line-ups 1965-72 (69 matches of RES-NAT-ARG6572)

Files: `internationals/argentina_lineups_1965-72.json` (69 matches, key `matchId` = the `id` of `proposed/nat_arg_matches_1965_72_RES-NAT-ARG6572.json`), `people.json` (49 new men). No Wikidata used.

## Sources
- **Main read (all 69):** albicelestes.com match pages (plain GET, one per match, linked from its year index pages /1965 to /1972). Each prints the Argentina XI, substitutions with minute and the coach, and cites El Gráfico, "South American Football International Line-Ups & Statistics 1902-2013" and (some) "Partidos de la Roja". A table per page gives each man's club for that match. Shirt numbers and positions are not printed. Chile/opponent side not staged.
- **Second reads (24 matches):** RSSSF Copa Carlos Dittborn match details (8: 1965 x2, 1968 x2, 1971 x2, 1972 x2; surnames, subs without minutes); RSSSF Argentina unofficial match details (2: 7 and 11 Aug 1968, full names); en Wikipedia 1966 World Cup Group 2 and knockout stage (4, no substitutes printed); RSSSF Brazil Independence Cup 1972 additional details (6, surnames, subs in brackets only for some games); abrilacancha.com.ar "Argentina 69" (4 qualifiers of 1969, XI by sector, no substitutes).
- Dead or unusable: 11v11.com (403, not retried), es Wikipedia Campeonato Sudamericano 1967 and en 1967 South American Championship (no line-ups), worldfootball.net (402), El Gráfico site (403), athlet.org (no line-ups), RSSSF arg-intres (matches only, no line-ups), RSSSF "Argentine squads in the Copa Américas" (1967 squad of 18 with clubs and births, no per-match use).

## Status counts (field `status` = the XI; `subsStatus` = the substitutions)
| status | matches |
|---|---|
| sourced (XI agrees in two reads) | 22 |
| unverified (albicelestes only) | 45 |
| differs (both kept) | 2 |

- Substitutions: agree in 16 of the 22 sourced matches; in 6 the second read prints no substitutes (albicelestes' subs are one read: 1969-07-27, 08-24, 08-31, 1972-06-29, 07-02, 07-09).
- **differs:** 1969-08-03 Peru in Lima (abrilacancha: Rattín and Cocco in the XI; albicelestes: Pachamé and Rulli, with Rattín and Cocco absent); 1972-06-22 Colombia (XI agrees; albicelestes has Pastoriza off for Landucci at 46', RSSSF has Semenewicz off for Landucci).
- 1972-09-27 v Chile: RSSSF prints the date 25.09.1972 (Estadio José Amalfitani), the match list has 27 Sep; XI and subs agree. Not resolved here.
- 1968-08-07 and 11-08: both reads agree on the Argentina XI and subs; the opponent is Rio de Janeiro Combined / Minas Gerais Select on RSSSF unofficial, Brazil on albicelestes (the status of those two as full matches stays with RES-NAT-ARG6572).

## Identity
- 134 distinct men (one albicelestes player page = one man). 865 appearances (XI + subs).
- **Linked:** 661 appearances to 197 existing staged ids, only where the page prints the man's club for that match and the squad of that club-season (RB3-ARG66SQR, 67SQR, 69SQR, 71SQR for 1966-72, the SQR files on research) holds one man with the same name (full name equal, or first and last word equal; unique candidate only). Basis written on each row (`linkBasis`). Printed club to club id map is in the table of this lane's script (San Lorenzo to san-lorenzo-de-almagro, Racing Club to racing-club-avellaneda, ...). No SQ (held) batch used.
- **New:** 204 appearances to 49 new records `<name>-argentina-<year>` (year = his first unlinked appearance), in `people.json` (born 1865-01-01 placeholder, country argentina, sources = his albicelestes player page). Reasons: all 1965 matches (no 1965 squads staged), a club with no staged squad or no printed squad club (Botafogo, All Boys, a club-season squad missing him), and a man appearing in a year his club squad lacks him.
- Name-only matching was not used outside a printed club-season squad. A man linked in one year and new in another has two ids (the staging convention is one record per club-season).
- first/last name split of new men is a rule (last word, with particles; "Ramos Delgado" kept together); the middle names are in firstName as printed.

## Gaps
- 45 matches rest on one read (albicelestes): 1966 Poland/Italy, the 1967 Sudamericano (5), 1967 friendlies, 1968 non-Dittborn, 1969 friendlies, 1970, 1971 non-Dittborn, 1972 non-Dittborn/Independence.
- Positions/shirt numbers not printed (only the 1966 World Cup en Wikipedia page prints numbers; not copied).
- A few appearances print the club Botafogo (no staged Argentine squad): those are new records.

## Next
- A second read for the 1967 Sudamericano, 1970 and 1971 Copa Roca/Boutell/Lipton matches (es Wikipedia tournament pages did not print line-ups).
- Births from non-Wikidata pages for the 49 new men (placeholders now).

## Fold (RB3-NAT-ARG2, 2026-12-09)
- `incoming/RB3-NAT-ARG2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/nat_arg_lineups_1965_72_RB3-NAT-ARG2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
