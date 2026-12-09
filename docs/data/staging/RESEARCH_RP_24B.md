# RP-24b: last 12 European T3 leagues, 1965 / 1965-66 (club lists + final tables, no results)

Pages read, one request at a time through the fetch tool, Wikipedia only (each cites RSSSF or a national source for its table; RSSSF was not fetched, so every table has one fetched source): 1965 Nemzeti Bajnokság I, 1965-66 Divizia A, A Group, DDR-Oberliga, Yugoslav First League, Alpha Ethniki, 1. Lig, Albanian National Championship, Cypriot First Division, Maltese Premier League, Luxembourg National Division, and 1965 Úrvalsdeild. Wikidata not used. Failed URLs (404, not data): `1965_Kategoria_Superiore`, `1965-66_Kategoria_Superiore`, `1965-66_National_Division_(Luxembourg)`.

| League | Table file | Clubs | Existing ids | New ids | Balances | Exceptions |
|---|---|---|---|---|---|---|
| Hungarian NB I 1965 | `league_table_1965_hungary.csv` | 14 | 11 | 3 | 14/14 | none |
| Romanian Divizia A | `..._1965-66_romania.csv` | 14 | 12 | 2 | 14/14 | none |
| Bulgarian A Group | `..._bulgaria.csv` | 16 | 14 | 2 | 16/16 | none |
| East German Oberliga | `..._east-germany.csv` | 14 | 13 | 1 | 14/14 | none |
| Yugoslav First League | `..._yugoslavia.csv` | 16 | 14 | 2 | 13/16 | 3 (points deducted, Planinić affair) |
| Greek Alpha Ethniki | `..._greece.csv` | 16 | 15 | 1 | 14/16 | 2 (AEK -2, Panionios -1) + 3-2-1 points system |
| Turkish 1. Lig | `..._turkey.csv` | 16 | 12 | 4 | 16/16 | none |
| Albanian championship | `..._albania.csv` | 12 | 6 | 6 | 12/12 | league GF 313 != GA 319 as printed |
| Cypriot First Division | `..._cyprus.csv` | 11 | 9 | 2 | 10/11 | 1 (AEL -1) |
| Maltese Premier League | `..._malta.csv` | 6 | 6 | 0 | 6/6 | none |
| Luxembourg National Division | `..._luxembourg.csv` | 12 | 6 | 6 | 12/12 | none |
| Icelandic 1965 | `league_table_1965_iceland.csv` | 6 | 5 | 1 | 6/6 | none |

Calendar: Hungary and Iceland are calendar-year 1965 (`seasons/1965`); the rest are 1965-66. Albania: the manifest said "1965 or as printed"; the page read is titled 1965-66 (28th season), so it is staged as 1965-66 (a 1964-65 page also exists, not read).

Notes:
- Table rows are as printed. Points deducted (Yugoslavia Željezničar -6, Hajduk -5, Trešnjevka -5; AEK -2, Panionios -1; AEL Limassol -1) keep the printed points and are listed in `table_exceptions_RP-24b.json`. Greece prints 3 points a win, 2 a draw, 1 a loss. Title play-offs: Albania (17 Nëntori beat Partizani 2-1, level on 38), Iceland (KR beat ÍA 2-1, level on 13); positions follow the page. Greece 13th-15th level on 55, order by play-out as printed.
- Reused ids are continuous clubs by the staged notes: `fc-arges-pitesti` (founded 1953 as Dinamo Pitești), `fc-politehnica-iasi-1945` (note prints CSMS Iași 1962-67), `fc-universitatea-cluj` (Știința Cluj 1950-66), `fc-politehnica-timisoara` (Știința Timișoara from 1950), `fc-bihor-oradea` (founded 1958 as Crișul Oradea), `fc-vorwaerts-frankfurt` (same club as Vorwärts Berlin, note), `carl-zeiss-jena`, `1-fc-lokomotive-leipzig`, `fc-erzgebirge-aue` (Wismut Aue), `chemnitzer-fc` (FC Karl-Marx-Stadt), `bfc-dynamo`, `hallescher-fc`, `fc-rot-weiss-erfurt`, `magdeburg`, `fsv-zwickau` (page links Motor Zwickau here; the note's name list omits Motor), `kf-tirana` (17 Nëntori 1946-91), `kf-elbasani` (Labinoti 1958-91), `kf-teuta-durres` (Lokomotiva Durrës 1958-91), `apollon-smyrnis` (also called Apollon Athens), `nk-olimpija-ljubljana` (1945-2005), the Yugoslav clubs by their staged ids. The East German clubs founded in 1966 from earlier sports clubs (BFC Dynamo, Halle, Erfurt, Karl-Marx-Stadt, Lok Leipzig) are the pages' own names for the 1965-66 table; a reviewer may want to confirm.
- Judgement calls staged as new ids, not merged: `pecsi-dozsa-1965` (staged `pecsi-mfc` says founded 1950 as Pécsi Dózsa but established by merger in 1973), `steagul-rosu-brasov-1965` (not `fc-brasov-1936`), `siderurgistul-galati-1965` (maybe an early name of `asc-otelul-galati`, not in its note), `pezoporikos-larnaca-1965` and `epa-larnaca-1965` (`aek-larnaca` is the 1994 merger), `us-dudelange-1965` and `alliance-dudelange-1965` (`f91-dudelange` is 1991), `cs-petange-1965` (`union-titus-petange` is 2015), `fa-red-boys-differdange-1965` (`fc-differdange-03` is 2003), `ankara-demirspor-1965` (not `adana-demirspor`), `flamurtari-1965` (the staged `kf-flamurtari` is Kosovo).
- All 30 new ids end in `-1965`, carry a `sources` list and no city field (place in notes). Modern country on every club: Yugoslav clubs by city (`serbia`, `croatia`, `bosnia-and-herzegovina`, `slovenia`, `north-macedonia`), East German clubs `germany`. Albanian new clubs: country by league, city not printed.
- Competitions: twelve new level-1 records with the manifest ids and countries (`east-germany`, `yugoslavia` as historical states). Editions in `seasons/1965/season.json` (Hungary, Iceland) and `seasons/1965-66/season.json` (ten others), both keeping all existing content; every country was already in their `countries` lists.

## Fold (RP-24b, 2026-12-06)
- `incoming/RP-24b/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 30 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
