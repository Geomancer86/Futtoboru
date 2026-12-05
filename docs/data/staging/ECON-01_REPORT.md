# ECON-01 report: money by season 1888-89..1899-1900

Built by `python tools/data/economy_build.py --all`. S = sourced for the season, I = inherited from the latest earlier season, M = missing, R = rule-in-force, and (D67, L1/L2 only) the 3 levels `inherit-sourced` = taken from the nearest sourced season, `generated` = an era baseline (placeholder). Gate items (league standing): wage min/max (contracts.json), admission and prize money (economy.json). G2 season economy is `sourced` (L3) when all four are S or R; `L1/L2 fill` also counts inherit-sourced and generated. `evidence` = rows kept in the build only (club accounts, gate receipts, season crowd averages, rules, R-704 club rows).

| Season | wage min | wage max | admission | prize money | G2 | evidence |
|---|---|---|---|---|---|---|
| 1888-89 | S | S | S | G | L1/L2 fill | 7 |
| 1889-90 | I | I | I | G | L1/L2 fill | 8 |
| 1890-91 | I | S | S | G | L1/L2 fill | 4 |
| 1891-92 | I | I | R | G | L1/L2 fill | 8 |
| 1892-93 | I | I | R | G | L1/L2 fill | 3 |
| 1893-94 | I | I | R | G | L1/L2 fill | 4 |
| 1894-95 | I | I | R | G | L1/L2 fill | 3 |
| 1895-96 | I | I | R | G | L1/L2 fill | 2 |
| 1896-97 | I | I | R | G | L1/L2 fill | 0 |
| 1897-98 | I | I | R | G | L1/L2 fill | 1 |
| 1898-99 | I | I | R | G | L1/L2 fill | 1 |
| 1899-1900 | I | I | R | G | L1/L2 fill | 0 |

## Top missing / inherited items

| Item | sourced | rule-in-force | inherit-sourced | generated | other |
|---|---|---|---|---|---|
| prizeMoneyPence | 0 | 0 | 0 | 12 | 0 |
| seasonWageMin | 1 | 0 | 11 | 0 | 0 |
| seasonWageMax | 2 | 0 | 10 | 0 | 0 |
| leagueAdmissionPence | 2 | 9 | 1 | 0 | 0 |

Notes: 1888-89 wage and admission are the core's sourced values (RECRUITMENT_1888-1900.md 4.2, GROUNDS_1888-89.md). Admission 6d from 1890-91 is the League minimum-admission rule (R-411, unverified, a floor, not a price). Wage max 1890-91 is the 'best players 5 pounds a week' fact (R-418, unverified). Prize money is in no proposal yet: it needs R-704 rows (item `prize-money`, club `league`). The `other` and `amateur` standings stay inherited from the core placeholders.
