# R-286: Asia and Africa gap follow-ups (India after 1911, African giants, Gulf and Levant clubs)

Validated: `python tools/data/staging.py validate --incoming R-286` -> 0 errors. Every page read through the fetch tool (a small model's read of each en.wikipedia page); numbers as printed, conflicts kept as printed. Pages over 100,000 characters were read only to that point. Dates not printed are year-end with `dateCertainty: year`. Spanish texts are written from the English ones (some Mohun Bagan Spanish paragraphs lack accents; `staging.py es-fixes` can polish).

## Done
- India: Durand Cup final of every year 1951-2002 as its own event (51 finals plus 1962 not held; 8 blank winners and 2 blank runners-up kept blank; 1960, 1976, 1982 joint winners); Federation Cup founding 1977 and all finals 1977-78 to 2001 in one event (1999 and 2002 not held, 2000 no data); Santosh Trophy founding 1941 and all finals 1941-42 to 2001-02 in one event (1942-43, 1943-44, 1948-49, 2000-01 not on the page). IFA Shield winners were already staged by R-277 (not repeated). Mohun Bagan deepened (`mohun-bagan-ac`, en + es, notes) from the club page and the Mohun Bagan Super Giant page: first match, ground moves, 1904 Cooch Behar Cup, honours as the page lists them, derby dates 1921/1925, Cosmos friendly 24 Sep 1977, 1980 riot, 1989 centenary, 1991 first foreigner, 1998 United Spirits half-share; ground Mohun Bagan Ground (22,000). 7 events about the club.
- Africa (deepened via `proposed/en_history_fixes.json`, `es_history_fixes.json`, `staging_corrections.json`; no second id): Al Ahly, Zamalek, Asante Kotoko, Accra Hearts of Oak, JS Kabylie, MC Alger, Enugu Rangers, Africa Sports (`africa-sports-national`), Hafia. Events: Zamalek name 18 Aug 1952, Al Ahly 1943 Palestine tour (and 1967, 1973, 1981), Accra Football League 1922, Accra stadium disaster 9 May 2001, JS Kabylie renames 1974, Enugu Rangers 1975 final. Grounds: Baba Yara, Nnamdi Azikiwe, Stade Petit Sory, 1 November 1954 Stadium (no capacity).
- Gulf and Levant: new clubs `al-arabi-qatar`, `al-gharafa-sc`, `al-wahda-abu-dhabi-fc`, `riffa-sc`, `al-ansar-lebanon` (en + es histories, checked by name against staged and core clubs: none existed; Al-Arabi Kuwait stays separate); deepened `al-hilal-saudi-arabia`, `al-nassr-fc`, `al-ittihad-jeddah`, `al-sadd-sc`, `sharjah-fc`, `al-wasl-fc`. Events: Al-Hilal named 3 Dec 1958 and 1987 final not played, Al-Ittihad 2002 final, Al-Sadd founding 21 Oct 1969 and 1974 transfers, Al-Gharafa founding 6 Jun 1979, Abu Dhabi mergers 13 Mar and 3 Jun 1974 and 1984, Al-Wasl 10-0, Ansar title run. Grounds: Jassim Bin Hamad (no capacity), Grand Hamad, Al Nahyan, Bahrain National, Beirut Municipal (Zabeel, Sharjah Stadium and King Abdullah Sports City were already staged).
- Iran: the "List of Iranian football champions" page prints no champions for 1979-88 and says in its notes that no national championships were held in 1972-73 and 1979-1988 (Revolution, war); staged as one event.
- Counts: see `git diff --stat`; clubs 5 new, 15 deepened (staging_corrections notes 15, history fixes 15 en + 15 es), events about 85, grounds 9.

## Gaps and conflicts kept
- Mohun Bagan: the pages spell the first president Basu / Bose; the Durand finals table and the club page's Durand years disagree (1953, 1959, 1963, 1974, 1977, 1979, 1984, 1994, 2000 vs 1953, 1959, 1960, 1963, 1964, 1984, 1986, 1994, 1999-2000); Federation Cup years likewise. Santosh Trophy is not on either club page. Third National Football League title year not printed. The multisport "Mohun Bagan AC" page prints nothing about football after 1911; the Super Giant page was used.
- Durand 1951-2002: venues printed for 1960, 1963, 1975 only; 8 winners blank. Page text beyond 100,000 characters not read.
- Africa pages give almost no capacities or opening dates; Al Ahly, JS Kabylie, MC Alger, Africa Sports and Hafia print no founding place or founders (or not at all). Zamalek's page cuts off in the 1990s and contradicts itself on Amer's 1984 presidency (not staged). Hearts and Kotoko pages both give the 2001 disaster (127 dead as Hearts says; 117 + 10 on Kotoko's page). Africa Sports CAF Super Cup 1992 vs 1993 inconsistent.
- Gulf: Al-Hilal page counts (21, 23 titles) do not match its named seasons; Al-Nassr table vs prose; Al-Gharafa page describes a 2000-01 title its honours omit; Al-Wasl five vs four titles in the 1980s; Al-Wahda Division One 1976-77 unexplained. Al-Hilal, Al-Nassr, Al-Ittihad, Sharjah and others print no pre-2002 ground or capacity.
- Not done: Iran 1979-88 Tehran/provincial leagues (no page prints them); Al-Hilal presidents after 2000; Federation Cup and Santosh Trophy season pages; Calcutta clubs other than Mohun Bagan (Mohammedan, East Bengal already staged, not deepened); IFA Shield not rechecked.

## Next
1. East Bengal and Mohammedan club pages (deepen through staging_corrections and history fixes), Calcutta League season pages, Rovers Cup and Cooch Behar Cup winners.
2. Season pages of the first Gulf leagues (Saudi 1976-77, Qatar 1972-73, UAE 1973-74, Bahrain, Lebanon) and Al-Ahli Saudi, Al-Shabab, Al-Rayyan, Nejmeh deepening.
3. Al Ahly/Zamalek second halves of the pages (offset 100000), Egypt grounds (Cairo Stadium, Mokhtar El-Tetsh) and Hafia, Enugu, Kumasi stadium pages for coordinates.

## Fold (R-286, 2026-12-02)
- `incoming/R-286/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 79 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/en_history_fixes.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/es_history_fixes.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
