# R-263: Continental Europe 2006-07 to 2009-10 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-263`: 0 errors; `squad_age_check.py`: 0. Sonnet. Fetch tool only (no curl); no bot check or refusal met (two La Liga pages first came back as a refusal of my own prompt, read again with a plainer prompt). Pages came through the fetch tool's small summariser, so every figure is `unverified`. Scratch builders stayed in `.scratch/` (untracked).

## Counts (incoming/R-263)
- `era/events.json` 114, all `press`, news-only:
  - Champions League 2006-07 to 2009-10: non-British first/second/third qualifying rounds (2009-10 also the play-off round), every group (groups with a British or Irish club carry only the matches between the others, no table; the other groups carry tables recomputed in code, all equal to the printed ones), non-British round-of-16, quarter-final ties. Leg orientation of a second leg is fixed by the printed aggregate (the summariser sometimes printed the second leg home-first). 49 events; the semi-finals and finals of 2007-09 involve English clubs.
  - 2010 final Internazionale 2-0 Bayern Munich (22 May 2010, Bernabeu, Milito 2) with both XIs; UEFA Cup finals 2007 (Espanyol 2-2 Sevilla, penalties) and 2009 (Shakhtar 2-1 Werder, extra time) with XIs; Super Cups 2006 (Sevilla 3-0 Barcelona), 2007 (Milan 3-1 Sevilla), 2009 (Barcelona 1-0 Shakhtar, extra time) with XIs (2008 involves Manchester United).
  - Euro 2008: qualifying groups A, C, G in full with tables (recomputed, equal to printed), groups B, D, E, F without the matches of Scotland, Wales, England, Northern Ireland and the Republic of Ireland; finals groups A-D with scorers, venues, attendances and tables (recomputed, equal), quarter-finals and semi-finals, and the final Germany 0-1 Spain (29 Jun 2008, Vienna, Torres 33') with both XIs. No British side qualified.
  - 42 league events (champions, relegated, top scorer, dates, deductions as printed, full table with the code check: W+D+L = matches, points in order, wins = losses, GF = GA, points = 3W+D): Serie A, La Liga, Bundesliga, Ligue 1, Eredivisie, Primeira Liga, Greek Super League 2006-07 to 2009-10, Turkish Super Lig 2006-07 to 2009-10, Russian Premier League 2006-2009.
- `people.json` 105 new men (96 Wikidata births, 2 births from the Euro 2008 squads page, 7 placeholders) for the finals XIs; 81 men already staged were reused by name + a single candidate in the birth range 1966-1992 (a dated id beats a placeholder; a same-name man of another era is never reused: Julio Cesar 1963 and Pedro (Sporting Gijon) were rejected and re-queried). Euro 2008 births are also cross-checked against the printed UEFA Euro 2008 squads page (Ramos 1986-03-30 and Guiza 1980-08-17 come from that page only).
- `seasons/2006-07..2009-10/squads.json`: 11 club-season entries (Espanyol, Sevilla x2, Barcelona x2, Milan, Shakhtar x2, Werder, Bayern, Internazionale); national sides are events only.

## Left as printed / defects
- Serie A 2006-07: rows differ from 3W+D exactly by the printed deductions (Fiorentina 15, Milan 8, Lazio 3, Reggina 11, Siena 1); Juventus (9, Serie B) is not in the table. Portugal 2007-08: Belenenses +3 equals the printed deduction; the Porto 6-point item printed on the page does not show in its row (24-3-3 = 75), left as printed. Greece 2006-07 Ionikos +5 and 2007-08 Apollon Kalamarias +1 equal the printed deductions. Turkey 2009-10 Ankaraspor row is 0-0-34, 0-102, 0 points (matches scratched), as printed.
- Page conflicts left open: Eredivisie 2007-08 end date (infobox 20 April vs lead 18 May 2008, end date not staged), Eredivisie 2009-10 (16 May vs 2 May), La Liga 2006-07 start (26 vs 27 Aug), Portugal 2006-07 and 2009-10 start dates, Greece 2007-08 and 2008-09 dates, Russia 2007 top scorer (infobox 20 vs table 14). Turkey 2006-07 and 2007-08 pages print no end date.
- Group and knockout events carry a year-certainty placeholder date (pages print no match dates); qualifying rounds use 31 Aug.
- Daniel Jarque: Wikidata's only exact-label row says born 2001 (an error); he is a placeholder, as are Luis Garcia (Espanyol; the only exact-label rows hold other clubs), David Garcia, Javi Chica, Jonatas, Javier Chevanton and Anatoliy Tymoshchuk (no row returned).
- The first Wikidata batch returned no row for a few labels the summariser may have dropped; they were queried again by name before being made placeholders.
- `faroe-islands` is not a core country id, so it is dropped from event scopes (B36, NSI, Faroe Islands v Georgia etc. stay in the notes).
- The 2007 UEFA Cup final penalty kicks are listed per side as printed (interleaved order not printed); the 2006 Super Cup page does not say who each substitute replaced (minutes only).

## Gaps (not staged)
- Belgium, Ukraine and the smaller leagues (Scandinavia, Eastern Europe, Switzerland, Austria, Scotland skipped) 2006-10; national cup finals (no pages read); 2009-10 Champions League semi-finals other than the listed events; Sweden/Norway calendar-year leagues.
- Champions League scorers and dates for group matches; UEFA Cup rounds before the finals; Euro 2008 qualifying group matches of the five British/Irish sides; Euro 2008 squads beyond the final XIs.

## Next
1. Belgium, Ukraine, Scandinavia, Switzerland, Austria, Eastern Europe leagues 2006-07 to 2009-10, and the national cup finals with XIs where printed.
2. UEFA Cup / Europa League rounds 2006-10 (non-British) and the 2008 Super Cup context; Euro 2008 squads and group-match XIs.
3. 2010-11 onward continental season (Champions League 2010-11, Euro qualifying).

## Fold (R-263, 2026-12-02)
- `incoming/R-263/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 114 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 72 new, 0 identical, 33 differing, 0 squads unioned
- `seasons/2006-07/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2007-08/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2008-09/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2009-10/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `alberto-gilardino-1982` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andriy-pyatov-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arjen-robben-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `arne-friedrich-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bastian-schweinsteiger-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `darijo-srna-1982` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dmytro-chyhrynskyi-1986` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `eric-abidal-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fernando-torres-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gerard-pique-1987` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `igor-duljaj-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ivica-dragutinovic-1975` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-manuel-pinto-1975` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `julio-cesar-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `lionel-messi-1987` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `lukas-podolski-1985` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marc-muniesa-1992` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marcell-jansen-1985` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marek-jankulovski-1977` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mariusz-lewandowski-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `markus-rosenberg-1982` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `massimo-oddo-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `pedro-1987` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `per-mertesacker-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `philipp-lahm-1983` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sergio-busquets-1988` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sergio-ramos-1986` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `seydou-keita-1980` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sulley-muntari-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `thomas-hitzlsperger-1982` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wesley-sneijder-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `yaya-toure-1983` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `zeljko-kalac-1972` differs from the top-level record (top-level kept, sources/notes merged)
