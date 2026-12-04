# ECON-01 report: money by season 1888-89..1899-1900

Built by `python tools/data/economy_build.py --all`. S = sourced for the season, I = inherited from the latest earlier season, M = missing (no value anywhere). Gate items (league standing): wage min/max (contracts.json), admission and prize money (economy.json). G2 season economy is `sourced` only when all four are S. `evidence` = rows kept in the build only (club accounts, gate receipts, season crowd averages, rules, R-604 club rows).

| Season | wage min | wage max | admission | prize money | G2 | evidence |
|---|---|---|---|---|---|---|
| 1888-89 | S | S | S | M | inherit | 5 |
| 1889-90 | I | I | I | M | inherit | 3 |
| 1890-91 | I | S | S | M | inherit | 4 |
| 1891-92 | I | I | I | M | inherit | 4 |
| 1892-93 | I | I | I | M | inherit | 1 |
| 1893-94 | I | I | I | M | inherit | 1 |
| 1894-95 | I | I | I | M | inherit | 0 |
| 1895-96 | I | I | I | M | inherit | 0 |
| 1896-97 | I | I | I | M | inherit | 0 |
| 1897-98 | I | I | I | M | inherit | 0 |
| 1898-99 | I | I | I | M | inherit | 0 |
| 1899-1900 | I | I | I | M | inherit | 0 |

## Top missing / inherited items

| Item | sourced seasons | inherited | missing |
|---|---|---|---|
| prizeMoneyPence | 0 | 0 | 12 |
| seasonWageMin | 1 | 11 | 0 |
| seasonWageMax | 2 | 10 | 0 |
| leagueAdmissionPence | 2 | 10 | 0 |

Notes: 1888-89 wage and admission are the core's sourced values (RECRUITMENT_1888-1900.md 4.2, GROUNDS_1888-89.md). Admission 6d from 1890-91 is the League minimum-admission rule (R-411, unverified, a floor, not a price). Wage max 1890-91 is the 'best players 5 pounds a week' fact (R-418, unverified). Prize money is in no proposal yet: it needs R-604 rows (item `prize-money`, club `league`). The `other` and `amateur` standings stay inherited from the core placeholders.
