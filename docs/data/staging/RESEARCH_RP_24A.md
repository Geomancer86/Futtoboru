# RP-24a: first 12 European T3 leagues, 1965 / 1965-66 (club lists + final tables, no results)

Pages read, one request at a time through the fetch tool, Wikipedia only (each page cites RSSSF for its table; the RSSSF pages were not fetched in this batch, so every table has one fetched source): 1965-66 Irish League, League of Ireland, Belgian First Division, Austrian football championship (Nationalliga), Nationalliga A; 1965 Allsvenskan, Norwegian First Division, Danish 1st Division, Mestaruussarja, Soviet Top League (Class A; the `1965_Soviet_Class_A_First_Group` URL is 404); 1965-66 Ekstraklasa, Czechoslovak First League. Wikidata not used.

| League | Table file | Clubs | Existing ids | New ids | Balances | Exceptions |
|---|---|---|---|---|---|---|
| Irish League | `league_table_1965-66_ireland.csv` | 12 | 12 | 0 | 12/12 | none |
| League of Ireland | `..._republic-of-ireland.csv` | 12 | 11 | 1 | 12/12 | none |
| Belgian First Division | `..._belgium.csv` | 16 | 14 | 2 | 16/16 | none |
| Austrian Nationalliga | `..._austria.csv` | 14 | 10 | 3 + 1 staged placeholder | 14/14 | none |
| Nationalliga A | `..._switzerland.csv` | 14 | 14 | 0 | 14/14 | none |
| Allsvenskan 1965 | `league_table_1965_sweden.csv` | 12 | 12 | 0 | 12/12 | none |
| Norwegian First Division 1965 | `..._norway.csv` | 10 | 8 | 2 | 10/10 | none |
| Danish 1st Division 1965 | `..._denmark.csv` | 12 | 11 | 1 (B 1901) | 12/12 | none |
| Mestaruussarja 1965 | `..._finland.csv` | 12 | 7 | 5 | 12/12 | none |
| Soviet Class A 1965 | `..._soviet-union.csv` | 17 | 16 | 1 | 17/17 | none |
| Polish I Liga | `..._poland.csv` | 14 | 13 | 1 | 14/14 | none |
| Czechoslovak First League | `..._czechoslovakia.csv` | 14 | 14 | 0 | 14/14 | none |

Every row has W+D+L=P and 2W+D=Pts; goals for equal goals against in every league. `table_exceptions_RP-24a.json` is `[]`.

Notes:
- Reused ids are continuous clubs by the staged records' own notes: `ballymena-united-fc` (the 1934 successor, not `ballymena`), `crusaders-fc`, `bangor-ni`, `dundalk-gnr` (not the 1897 placeholder `dundalk`), `kaa-gent` for La Gantoise (the staged `la-gantoise` is a thin 1913-14 record), `tilleur-fc` (R. Tilleur FC), `rfc-liege`, `fk-austria-wien`, `lask`, `sv-austria-salzburg` (record founded 1933; its note says the page is the 2005 refounding, so a reviewer may want to confirm), `sc-wiener-neustadt-1965` and `reipas-lahti-1965` and the Danish `-1965` placeholders (existing staged records), `neftchi-baku` for Neftyanik, `pfc-krylia-sovetov-samara` for Krylya Sovetov Kuybyshev, `fc-zenit-saint-petersburg`, `fc-hradec-kralove` (Spartak), `fc-zbrojovka-brno` (Spartak ZJS Brno), `fk-teplice` (Slovan), `tts-trencin` (Jednota), `fk-inter-bratislava`, `slovan-bratislava`. Not verified beyond the staged notes.
- New `-1965` ids (16, none merged on the name alone): `drogheda-fc-1965` (the 1962 Drogheda FC, not Drogheda United 1919), `racing-white-1965`, `beringen-fc-1965`, `sk-austria-klagenfurt-1965` (staged `sk-austria-klagenfurt` is 2007), `wacker-innsbruck-1965` (staged one is 2002), `schwechater-sc-1965`, `steinkjer-fk-1965`, `sandefjord-bk-1965` (staged one is 1998), `b1901-1965`, `gbk-kokkola-1965`, `ikissat-tampere-1965`, `tapa-tampere-1965`, `upon-pallo-1965`, `aifk-turku-1965`, `ska-odessa-1965`, `gwardia-warszawa-1965`. City in the record note only. Modern country on every club (USSR: russia/ukraine/georgia/belarus/uzbekistan/azerbaijan by city; Czechoslovak: czech-republic/slovakia by city).
- Northern Irish clubs keep the staged convention `country: ireland`; the new League of Ireland club uses `republic-of-ireland`.
- Competitions: `irish-league` and `league-of-ireland` already staged; ten new records (level 1, country as the manifest: `soviet-union`, `czechoslovakia` for the two historical states). Editions in `seasons/1965/season.json` (Sweden, Norway, Denmark, Finland, Soviet Union) and `seasons/1965-66/season.json` (the other seven); both files keep all existing content, and every country was already in their `countries` lists.
- Spot checks of the pages: Soviet 1965 has 17 clubs and 32 games each as printed; the Swiss and Austrian pages print no goal average column; Irish League page prints a goal-ratio column (not staged).

## Fold (RP-24a, 2026-12-06)
- `incoming/RP-24a/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
