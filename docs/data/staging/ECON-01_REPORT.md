# ECON-01 report: money by season (1888-89 onward: start seasons and staged seasons)

Built by `python tools/data/economy_build.py --all`. S = sourced for the season, I = inherited from the latest earlier season, M = missing (no value anywhere). Gate items (league standing): wage min/max (contracts.json), admission and prize money (economy.json). G2 season economy is `sourced` only when all four are S. `evidence` = rows kept in the build only (club accounts, gate receipts, season crowd averages, rules, R-704 club rows).

| Season | wage min | wage max | admission | prize money | G2 | evidence |
|---|---|---|---|---|---|---|
| 1888-89 | S | S | S | M | inherit | 7 |
| 1889-90 | I | I | I | M | inherit | 8 |
| 1890-91 | I | S | S | M | inherit | 4 |
| 1891-92 | I | I | I | M | inherit | 8 |
| 1892-93 | I | I | I | M | inherit | 5 |
| 1893-94 | I | I | I | M | inherit | 6 |
| 1894-95 | I | I | I | M | inherit | 3 |
| 1895-96 | I | I | I | M | inherit | 2 |
| 1896-97 | I | I | I | M | inherit | 0 |
| 1897-98 | I | I | I | M | inherit | 1 |
| 1898-99 | I | I | S | M | inherit | 1 |
| 1899-1900 | I | I | I | M | inherit | 0 |
| 1900-01 | I | I | I | M | inherit | 0 |
| 1901-02 | I | I | I | M | inherit | 0 |
| 1902-03 | I | I | I | M | inherit | 0 |
| 1903-04 | I | I | I | M | inherit | 0 |
| 1904-05 | I | I | I | M | inherit | 0 |
| 1905-06 | I | S | S | M | inherit | 0 |
| 1906-07 | I | I | I | M | inherit | 0 |
| 1907-08 | I | I | I | M | inherit | 0 |
| 1908-09 | I | I | I | M | inherit | 0 |
| 1909-10 | I | I | I | M | inherit | 0 |
| 1910-11 | I | I | I | M | inherit | 0 |
| 1911-12 | I | I | I | M | inherit | 0 |
| 1912-13 | I | I | I | M | inherit | 0 |
| 1913-14 | I | I | I | M | inherit | 0 |
| 1914-15 | I | I | I | M | inherit | 0 |
| 1915-16 | I | I | I | M | inherit | 0 |
| 1916-17 | I | I | I | M | inherit | 0 |
| 1917-18 | I | I | I | M | inherit | 0 |
| 1918-19 | I | I | I | M | inherit | 0 |
| 1919-20 | I | S | S | M | inherit | 0 |
| 1920-21 | I | I | I | M | inherit | 0 |
| 1921-22 | I | I | I | M | inherit | 0 |
| 1922-23 | I | I | I | M | inherit | 0 |
| 1923-24 | I | I | I | M | inherit | 0 |
| 1924-25 | I | I | I | M | inherit | 0 |
| 1925-26 | I | S | S | M | inherit | 0 |
| 1926-27 | I | I | I | M | inherit | 0 |
| 1927-28 | I | I | I | M | inherit | 0 |
| 1928-29 | I | I | I | M | inherit | 0 |
| 1929-30 | I | I | I | M | inherit | 0 |
| 1930-31 | I | I | I | M | inherit | 0 |
| 1931-32 | I | I | I | M | inherit | 0 |
| 1932-33 | I | I | I | M | inherit | 0 |
| 1933-34 | I | I | I | M | inherit | 0 |
| 1934-35 | I | I | I | M | inherit | 0 |
| 1935-36 | I | I | I | M | inherit | 0 |
| 1936-37 | I | I | I | M | inherit | 0 |
| 1937-38 | I | I | I | M | inherit | 0 |
| 1938-39 | I | I | I | M | inherit | 0 |

## Top missing / inherited items

| Item | sourced seasons | inherited | missing |
|---|---|---|---|
| prizeMoneyPence | 0 | 0 | 51 |
| seasonWageMin | 1 | 50 | 0 |
| seasonWageMax | 5 | 46 | 0 |
| leagueAdmissionPence | 6 | 45 | 0 |

Notes: 1888-89 wage and admission are the core's sourced values (RECRUITMENT_1888-1900.md 4.2, GROUNDS_1888-89.md). Admission 6d from 1890-91 is the League minimum-admission rule (R-411, unverified, a floor, not a price). Wage max 1890-91 is the 'best players 5 pounds a week' fact (R-418, unverified). Prize money is in no proposal yet: it needs R-704 rows (item `prize-money`, club `league`). The `other` and `amateur` standings stay inherited from the core placeholders.
