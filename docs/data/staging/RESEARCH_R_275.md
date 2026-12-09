# R-275: North and West Africa domestic football to 2002 (partial)

Validated: `python tools/data/staging.py validate --incoming R-275` -> 0 errors. Every page read through the fetch tool (a small model's read of each en.wikipedia page); numbers as printed, conflicts kept as printed. Pages longer than 100,000 characters were read only to that point (champions tables are early in them). Dates not printed are year-end with `dateCertainty: year`.

## Done (34 events, 12 clubs en + es, 12 grounds, 6 deepened clubs)
- Egypt: Sultan Hussein Cup 1917 (first official tournament), Premier League founded 22 Oct 1948, champions 1948-49 to 2001-02 (unplayed seasons marked), Egypt Cup 1921-22 to 2001-02 with every score and runner-up.
- Algeria: first clubs under French rule (L'Oranaise 11 Apr 1882, CDJ Oran 1894, CAL Oran 1897, CS Constantine/Ikbal 1898), North African Championship 1911-1921, league founded 21 Oct 1962, champions 1963-64 to 2001-02 (gaps as printed), Algerian Cup winners 1963-2002. Clubs CR Belouizdad, USM Alger, ground Omar Hamadi.
- Tunisia: first championship 9 Jun 1907 (USFSA), champions 1907 to 2001-02, Tunisian Cup finals 1922-23 to 2000-01 with scores and runners-up. Clubs Stade Tunisien; deepened Esperance (founded 15 Jan 1919) and Club Africain (4 Oct 1920); grounds Hedi-Enneifer, Hammadi Agrebi.
- Morocco: championship launched 11 Jun 1915, champions 1927-28 to 2001-02 as compiled from the club table, Throne Cup winners 1957-2002; deepened Wydad (founded 8 May 1937) and Raja (20 Mar 1949); ground Stade Mohammed V (capacities conflict on the pages).
- Libya (slug `lybia`): league 1963-64, champions to 2001-02, Libyan Cup 1976-2002; clubs Al Ahli Tripoli, Al Ittihad Tripoli; Tripoli Stadium.
- Ghana: league 1958 and the Gold Coast Club Competition 1933-1953-54 (names only), champions 1958-2002, FA Cup 1958-2001; club Accra Great Olympics, Accra Sports Stadium.
- Nigeria: War Memorial Challenge Cup 1942 / Governor's Cup 1945 / FA Cup / Challenge Cup finals 1942-2002, league founded 1972, champions 1972-2002; club Heartland FC (Spartans, Iwuanyanwu Nationale); deepened Shooting Stars; grounds Dan Anyiam, Lekan Salami.
- Ivory Coast: league 1960, champions 1960-2002, cup finals 1960-2002; club Stade d'Abidjan; deepened ASEC Mimosas; Stade Robert Champroux.
- Guinea: league 1965, champions 1965-2002 (1997 and 1999 not held), cup winners 1985-2002; clubs AS Kaloum Star, Horoya AC; grounds Stade de la Mission, Stade du 28 Septembre.
- Mali: league 1966, champions 1966-2002 (1977-78 not held), cup finals 1961-2002; clubs Djoliba AC, Stade Malien; Stade du 26 Mars.
- Deepening goes through `proposed/staging_corrections.json` (notes, founded), `proposed/en_history_fixes.json` and `proposed/es_history_fixes.json` (whole entries) for wydad-ac, raja-ca, esperance-de-tunis, club-africain, shooting-stars-sc, asec-mimosas; apply with `staging.py corrections` and `es-fixes` (use `--lang en` for the English file).
- Champions and cups are one list event per league/cup (the pages print lists, not season pages).

## Skipped on purpose
- Clubs already staged: Al Ahly, Zamalek, Tersana, Al Masry, Ismaily, Olympic Club, Al Mokawloon, Ghazl El Mahalla, MC Alger, JS Kabylie, MC Oran, ES Setif, Africa Sports, ASEC (deepened only), Raja, Wydad (deepened only), AS FAR, KAC Marrakech, Hearts of Oak, Kotoko, Enugu Rangers, Bendel Insurance, BCC Lions, Hafia, Stella Club d'Adjame, Etoile du Sahel, CS Sfaxien (all kept; their ids reused). Al Ahly Benghazi: the English page read is the basketball club, no football facts staged. African league seasons already staged by earlier lanes (Egypt tables 1949-71, Ghana 1958-70, African club cup finals) were not repeated except as the full champions list.
- Enyimba (2003 skip, per the row).

## Gaps and conflicts
- No grounds coordinates read; capacities are today's infobox figures. CR Belouizdad's ground (20 August 1955 Stadium) not staged: infobox prints '40,784, 15,000' without assignment. Mohammed V, Tripoli Stadium, Robert Champroux capacities conflict inside or between pages (kept in descriptions).
- Algeria: first-season 1962-63, 1966-67, 1990-91, 1993-94 champions not printed on the league page; 1991-92 names both MO Constantine and MC Oran; the cup list was compiled by the reading from the 'by club' years (no scores); 1990 and 1993 editions not marked. Only the first 100,000 of 192,000 characters read.
- Morocco: champions list compiled from the club table with seasons absent from the table unexplained and a prose/table conflict for 1952-53 and 1958-60; Throne Cup runners-up inferred by the reading, so not staged; protectorate-era seasons and USM Casablanca titles (1916-1940, 10 titles) not named by season.
- Tunisia: table conflicts with the prose on 1944-46 and 1952-53; no champions for 1914-19, 1939-41, 1942-44, 1951-52.
- Libya: Al Ahly (Tripoli/Benghazi) rows on the Cup page unresolved; 1978-86 cup winner a single row; Al Ahli Tripoli founding 1950 or 1951 (both printed); no colonial-era Italian or British football printed.
- Ghana FA Cup list has many unexplained missing years; league 1965 and 1998 have no champion entry.
- Colonial first clubs: only Algeria's are printed (Football in Algeria). Egypt (Football in Egypt page): no Ottoman or pre-1917 data, no EFA founding date. Not read: Football in Tunisia/Morocco/Ghana/Nigeria/Ivory Coast/Guinea/Mali pages, Gold Coast Club Competition champions, Lagos colonial league, Ivorian/Mali AOF-era clubs.
- Club histories of JS Kabylie, MC Alger, Hearts of Oak, Kotoko, Enugu Rangers, Africa Sports, Zamalek, Al Ahly were not re-read or deepened (already carry founding facts from R-124/R-174/R-203/R-208/R-222).
- Horoya's founding year (1975) sits oddly with a 1978 Cup Winners' Cup 'champion' listing on its page; kept as printed, unreconciled.

## Next
1. Clubs not staged: Hafia history deepening, Real Bamako/AS Real, Cercle Olympique, Onze Freres de Bassam, SC Gagnoa, Ashanti Gold, Sekondi Hasaacas, Real Republicans, Stationery Stores, Julius Berger, Racing Club de Tunis, CA Bizertin, CS Hammam-Lif, AS Marsa, MAS Fes, FUS Rabat, Kenitra AC, MC Oujda, USM Casablanca, Al Madina, Al Tahaddi, Al Ahly Benghazi (football page), RC Kouba, USM El Harrach, CS Constantine.
2. Football in Tunisia/Morocco/Ghana/Nigeria/Mali/Guinea pages for colonial first clubs; season pages for the first seasons (Egypt 1948-49, Algeria 1962-63, Tunisia 1907, Libya 1963-64).
3. League tables of the first seasons and cup final venues; stadium pages for coordinates.

## Fold (R-275, 2026-12-02)
- `incoming/R-275/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 34 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/en_history_fixes.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/es_history_fixes.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
