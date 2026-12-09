# RB3-ARG-LIB: Argentine clubs in the Copa Libertadores 1965-80

Lane: b3/R-RB3-ARG-LIB. Files: `libertadores_arg_entrants_1965-80.csv` (41 rows), `results_libertadores_arg_1965-80.csv` (305 rows), `proposed/new_clubs.json` (1 club).

## What already existed (not redone)
- develop/research: `docs/data/copalibertadores_1962..1966.csv` (full 1965 and 1966 editions, RP-26 lane) and `core/continental/copa-libertadores.json` + `season-1965/qualification.json` (Argentine edges 1966-72: holder + champion/runner-up; 1969 holder only). No results and no qualification edges exist for 1967-80 or for 1973-80 entrants. 1965/66 Argentine rows are copied here (confidence `sourced`, note says already staged) so the file is a full 1965-80 set.
- `docs/data/results_197x_*_playoff.csv` are other countries' league play-offs, not Libertadores.

## Sources
RSSSF `sacups/copa65..80.html` (all 1967-80 read; one read each) and en Wikipedia edition articles 1965-80 (qualification route; some finals). es Wikipedia 1977 and 1980 (play-off route). Plain fetches only; no 403s; no Wikidata. RSSSF text has corrupted accents in fetch output; names normalised.

## Entrants and route (as printed)
1965 Boca (1964 champion), Independiente (holder). 1966 Independiente (holder), Boca (1965 champion), River (runner-up). 1967 Racing (1966 champion), River (runner-up). 1968 Racing (holder), Independiente (1967 champion), Estudiantes (runner-up). 1969 Estudiantes (holder) only (two berths printed "None", no reason). 1970 Estudiantes (holder), Boca (1969 champion), River (runner-up). 1971 Estudiantes (holder), Boca (1970 Nacional winners, removed after the abandoned game), Rosario Central (runners-up). 1972 Independiente (1971 Metropolitano), Rosario Central (1971 Nacional). 1973 Independiente (holder), San Lorenzo (1972 Nacional champion), River (runner-up). 1974 Independiente (holder), Rosario Central (1973 Nacional), Huracan (1973 Metropolitano). 1975 Independiente (holder), Rosario Central (1974 "Torneo Reducido" winner), Newell's (runner-up). 1976 Independiente (holder), River (1975 Metropolitano + Nacional), Estudiantes (1975 Metropolitano runner-up). 1977 Boca (1976 both titles), River ("1976 Copa Libertadores Play-off winner"; es: winner of the match between the runners-up of the Metropolitano and Nacional). 1978 Boca (holder), River (1977 Metropolitano), Independiente (1977 Nacional). 1979 Boca (holder), Independiente (1978 Nacional), Quilmes (1978 Metropolitano). 1980 River (1979 both titles), Velez (series between the runners-up; es Wikipedia).
Argentina's own rule (AFA decision) is not printed in any page read; the pages print only the berth count (1-2) and the route. Opponent/date/score of the 1976 and 1979 runners-up play-offs were not read (both es pages link to a "Partido para clasificar" section of the Nacional article: next batch).

## Group compositions (Argentine groups)
Printed in the results file notes and derivable from the rows. Groups: 1967 R1 G2 Racing, River, Independiente Santa Fe, Bolivar, Medellin, 31 de Octubre; 1968 G1 Estudiantes, Independiente, Deportivo Cali, Millonarios, then QF G1 + Universitario; 1970 G1 Boca, River, Bolivar, Universitario; 1971 G1 Boca, Rosario Central, Universitario, Sporting Cristal; 1972 G1 Independiente, Rosario Central, Santa Fe, Atletico Nacional; 1973 G1 San Lorenzo, River, Wilstermann, Oriente Petrolero; 1974 G1 Rosario Central, Huracan, Union Espanola, Colo Colo; 1975 G1 Rosario Central, Newell's, Olimpia, Cerro Porteno; 1976 G1 River, Estudiantes, Portuguesa, Deportivo Galicia; 1977 G1 Boca, River, Defensor, Penarol; 1978 G1 River, Independiente, LDU Quito, El Nacional; 1979 G1 Independiente, Quilmes, Millonarios, Deportivo Cali; 1980 G1 Velez, River, Sporting Cristal, Chalaco. Semi-final groups are in the rows.

## Ties by confidence (results file)
- `sourced` 53 (1965/66 copies, 1968-70 finals and the 1969 semi-final: RSSSF + en Wikipedia agree).
- `unverified` 249: one RSSSF read; all group matches, play-offs and finals 1967, 1971-80. Venues blank unless printed (finals, play-offs).
- `differs` 3: 1970 semi-final River v Estudiantes (RSSSF order/dates May 7 & 15 vs en Wikipedia 5 May Estudiantes 3-1 River, 7 May River 0-1 Estudiantes; staged per Wikipedia); 1980 Velez-River play-off (RSSSF 8 May, es Wikipedia 28 April).
Other flags: 1968 semi-final Racing-Estudiantes home order and dates inferred from RSSSF layout/footnote (2-0, 0-3, play-off 1-1 on 27 Apr at River's ground); two-leg home order is RSSSF's "first-named team home first". 1971 two matches awarded (goals not printed, left blank). 1967 group round label: RSSSF fetch printed both "First" and "Second Round"; Wikipedia says First round. 1970 RSSSF calls a group member "Universitario (La Paz)" (Universitario Lima assumed). 1980 "America" assumed America de Cali. 1971 holder stage: RSSSF "bye to the second round", Wikipedia "semifinals".

## Finals reached
1965 Independiente (won), 1966 River (lost to Penarol), 1967 Racing (won, play-off 2-1 v Nacional), 1968 Estudiantes (won, play-off 2-0 Palmeiras), 1969 Estudiantes (won 3-0 Nacional), 1970 Estudiantes (won, Penarol 1-0, 0-0), 1971 Estudiantes (lost, play-off 0-2 Nacional), 1972 Independiente (won), 1973 Independiente (won, play-off 2-1 aet Colo Colo), 1974 Independiente (won, play-off 1-0 Sao Paulo), 1975 Independiente (won, play-off 2-0 Union Espanola), 1976 River (lost, play-off 2-3 Cruzeiro), 1977 Boca (won, penalties 5-4), 1978 Boca (won 4-0 at home after 0-0 away v Cali), 1979 Boca (lost to Olimpia 0-2, 0-0). No Racing/Boca/River final other than those; Rosario Central, Huracan, Newell's, San Lorenzo, Velez and Quilmes never reached one.

## Club ids
Reused: boca-juniors, club-atletico-independiente, river-plate-buenos-aires, racing-club-avellaneda, estudiantes-la-plata, rosario-central, newells-old-boys, club-atletico-huracan, san-lorenzo-de-almagro, velez-sarsfield; foreign ids from core/staging (curcc = Penarol, palestra-italia-sao-paulo = Palmeiras, nacional-uruguay, colo-colo, universidad-catolica, union-espanola, universitario-de-deportes, sporting-cristal, atletico-chalaco, cruzeiro-esporte-clube, sao-paulo-futebol-clube, atletico-mineiro, sport-club-internacional-porto-alegre, deportivo-cali, millonarios, santa-fe (Independiente Santa Fe, assumed), independiente-medellin, atletico-nacional, america-de-cali, bolivar-la-paz, 31-de-octubre-la-paz, jorge-wilstermann-cochabamba, oriente-petrolero, olimpia-asuncion, libertad-asuncion, cerro-porteno, barcelona-sc, ldu-quito, el-nacional-quito, defensor-montevideo, deportivo-galicia, portuguesa-fc-araure (Portuguesa of Acarigua assumed same club)).
New: `quilmes-atletico-club` (proposed/new_clubs.json). No new foreign club ids needed.

## Gaps and next
1. Second read for the 249 `unverified` rows (es Wikipedia edition pages, or the Spanish tournament articles); venues of group matches.
2. 1976 and 1979 AFA play-offs for the second berth (who, when, score) and the AFA rule: es Wikipedia "Campeonato Nacional 1976 / 1979, Partido para clasificar a la Copa Libertadores".
3. Argentine 1965 entrants in 1967-72 vs core qualification.json: 1968 Wikipedia says "Primera Division" champion/runner-up where core cites Nacional; check which tournament; add edges for 1973-80 once the data model needs them.

## Fold (RB3-ARG-LIB, 2026-12-09)
- `incoming/RB3-ARG-LIB/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/new_clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): results and entrants fold as CSVs; quilmes-atletico-club proposed in new_clubs.json (check against quilmes-club / quilmes-cricket-club: PM).
