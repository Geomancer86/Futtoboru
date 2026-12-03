# R-273: gap 2 — Northern Ireland, Honduras, Haiti, Cuba, Senegal, Slovenia

Validated: `python tools/data/staging.py validate --incoming R-273` -> 0 errors. Every page read through the fetch tool (a small model's read of each en.wikipedia page), numbers as printed; conflicts inside a page are kept and named in the notes. Dates not printed are year-end with `dateCertainty: year` (or `month`). No other site was used; the model's answers were checked against the page text it returned, nothing from memory.

## Done (282 events, 23 clubs en + es, 14 grounds, 1 man, 63 squad links)
- Northern Ireland (country `ireland`, one id per club): the Irish League champions 1890-2002 were already staged by earlier lanes except 1920-21 (Glentoran, 6 Nov 1920 to 9 May 1921; added). Added the Irish Cup finals 1880-81 to 1887-88 as printed (first final 9 Apr 1881, Moyola Park 1-0 Cliftonville), club moments (Linfield founded Mar 1886, Christmas Day 1888 FA Cup tie, Windsor Park 29 Aug 1905, seven trophies 1921-22, Bambrick's 94 goals; the Windsor Park riot of 27 Dec 1948, Belfast Celtic's last league match 21 Apr 1949, US tour, last match 24 Jun 1960; Distillery's floodlit firsts 1952-53, 1999 rename; Glentoran Vienna Cup 1914 and 1973 Cup Winners' Cup quarter-final; Cliftonville floodlights 1891, IFL meeting 14 Mar 1890, the 1999 Cup walkover). Deeper en + es histories for Glentoran, Belfast Celtic, Distillery, Cliftonville (fold keeps the longer text) and club-note corrections (`proposed/staging_corrections.json`). Windsor Park, The Oval, Celtic Park, Solitude, Grosvenor Park were already staged grounds (R-23/R-102): nothing new was printed that they lack.
- Linfield is a core club: its deepened en + es history is in `proposed/core_corrections.json` (text cannot be staged for a core id). The same file records the post-1921 country question: core has no `northern-ireland`, so no change was applied.
- Honduras: the league (founded 10 May 1964 infobox / 3-4 April 1964 congress; first round 18 Jul 1965; Platense first champion) and every champion 1965-66 to 2001-02 with Apertura/Clausura halves, the abandoned 1972-73; clubs Olimpia, Motagua, Real España, Marathón, Platense (Puerto Cortés), Vida, Universidad (name only); grounds Chelato Uclés, Francisco Morazán, Yankel Rosenthal, Excelsior, Nilmo Edwards; the 21 men of the 1982 squad with Honduran clubs linked in `seasons/1982` (Yearwood at Valladolid was already linked).
- Haiti: Ligue Haïtienne created 1937, champions 1937-38 to 2002 as printed (gaps listed on the page: 1949 interrupted, 1954, 1964-65, 1972-82, 1984-87, 1991-92); clubs Racing CH, Violette, Aigle Noir, Don Bosco, Victory SC (name only); Stade Sylvio Cator and Stade Pétion-Ville; the 21 men of the 1974 squad with Haitian clubs linked (Nazaire at Valenciennes was already linked).
- Cuba: champions 1912-1977 (1946, 1962, 1971 no tournament) and 1978-79 to 2001-02 with runners-up, from the league page; four 1938 squad clubs (Centro Gallego, Juventud Asturiana, Hispano América, Iberia) as name-only records; all 15 men of the 1938 squad linked, plus Mario Sosa added (not staged before; year of birth only, as printed).
- Senegal: league from 1960, champions as printed (1961-63 and 1965 unknown, not guessed); clubs ASC Diaraf (page title ASC Jaraaf; founded 9 May 1933 in the text, 20 Sep 1969 merger in the infobox), ASC Jeanne d'Arc; grounds Stade de Ngor, Stade Demba Diop; Kalidou Cissokho linked to Jeanne d'Arc in 2002.
- Slovenia: PrvaLiga from 1991 with champions and runners-up 1991-92 to 2001-02, the Yugoslav-era lines on the club pages (Maribor 1960-91, Olimpija/Enotnost 1945-2005, Koper from 1920, Gorica 1947, Mura 1924), the 2005 dissolution of Olimpija; clubs Maribor, Olimpija (1945-2005), Koper, Gorica, Mura; five grounds; the five 2002 squad men with Slovenian clubs linked.

## Gaps
- Irish Cup finals 1880-81 to 1887-88: scorers, teams and venues for 1884-85 and 1885-86 not printed. Irish League tables per season (only 1920-21 read) and the Irish Cup winners 1902 to 2002 were not re-read (events exist from earlier lanes).
- Cuban clubs: the Wikipedia pages for Centro Gallego, Juventud Asturiana and others returned 404; they are name-only. Marianao and the Havana amateur-era clubs (Rovers Athletic, Hatuey, Fortuna, Deportivo Español, Puentes Grandes...) are in events only. Cuban league format before 1978 not printed. Haiti: Victory SC, Etoile Haïtienne, Excelsior, FICA, Tempête not read; Honduras: Universidad, Victoria and others not read; Senegal: US Gorée, ASFA, AS Douanes, Olympique Thiès, SEIB/Sonacos no club pages read; Slovenia: Celje, Domžale, Primorje, Nafta and the Slovenian Republic League winners 1946-91 not printed (the PrvaLiga page does not cover them).
- Grounds: capacities are the figures printed today, not those of the years used; no coordinates read; no places staged. Real España's stadium name differs between the infobox and text; Racing CH, Violette and Aigle Noir print different Sylvio Cator capacities (20,000 kept).
- Page conflicts kept in the notes: Olimpia stadium (the brief's Olímpico Metropolitano is not on the page); Real España honours (1993 vs 1993-94); Racing CH 11 vs 14 titles; ASC Jaraaf 13 titles vs the text; Jeanne d'Arc stadium; Marathón capacity 15,000/7,000; Linfield's League Cup count and the date of the Celtic riot (Boxing Day vs 27 Dec 1948).
- The squads' clubs for non-staged sides in 2002 Senegal/Slovenia (France, Belgium etc.) are not part of this batch; Omar Diallo's Olympique Khouribga (Morocco) not staged.

## Next
1. Cuba and Caribbean: Cuban club pages on es.wikipedia / RSSSF, Haitian clubs (Etoile Haïtienne, Excelsior, FICA, Tempête), Haiti 1974 qualification.
2. Slovenia and Yugoslavia: Celje, Domžale, Primorje, Nafta; Slovenian Republic League champions 1946-91; Slovenian Cup finals.
3. Senegal and Honduras remaining clubs: US Gorée, ASFA, AS Douanes, ASEC Ndiambour; Victoria, Real Sociedad, Universidad (Honduras); Honduran Cup finals.

## Fold (R-273, 2026-12-02)
- `incoming/R-273/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 282 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1974/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1982/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2002/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 23 new, 0 identical, 4 differing, 0 squads unioned
- `text/es/history.json`: 24 new, 0 identical, 3 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - text/en/history.json: club `glentoran` differs (the longer text kept, sources unioned)
  - text/en/history.json: club `belfast-celtic` differs (the longer text kept, sources unioned)
  - text/en/history.json: club `distillery` differs (the longer text kept, sources unioned)
  - text/en/history.json: club `cliftonville` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `glentoran` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `distillery` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `cliftonville` differs (the longer text kept, sources unioned)
