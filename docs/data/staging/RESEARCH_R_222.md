# R-222: Rest of the world 1982-86

Validated: `python tools/data/staging.py validate --incoming R-222` -> 0 errors.

## Counts
- events 184 (all `press`, news-only):
  - 1984 Los Angeles Olympic football: all 32 matches (24 group, 4 quarter-finals, 2 semi-finals, bronze, final), the four group tables, medals/fourth place with the boycott in one neutral line, and the gold-medal match France 2-0 Brazil with both XIs and substitutes.
  - AFCON 1984 (16 matches, 2 tables, standings) and AFCON 1986 (16 matches, 2 tables, standings).
  - AFC Asian Cup 1984 (24 matches, 2 tables, standings); 1986 Asian Games football (40 matches, 4 tables, standings).
  - Mexican Primera 1982-83 to 1984-85 (tables, 1982-83 relegation play-off and quarter/semi-finals with scorers, 1982-83 final legs, 1983-84 and 1984-85 liguillas as read, 1984-85 final), Prode 85 and Mexico 86 (tables, champions).
  - NASL 1983 and 1984 (tables, play-offs, Soccer Bowls) and the folding (28 March 1985); U.S. Open Cup finals 1983-86; African Cup of Champions Clubs finals 1982-86 and Cup Winners' Cup finals 1982-86.
  - JSL Division 1 1982, 1983, 1984, 1985-86; Turkish 1. Lig 1982-83 to 1985-86; Israeli Liga Leumit 1982-83 to 1985-86 (one table event per season).
- clubs 4 (Puebla, Tulsa Roughnecks, Al Mokawloon, Africa Sports), each with en + es history.
- people 20: the France and Brazil men of the 1984 Olympic final not yet staged (birth dates as printed on the squads page, not Wikidata).

## Checks done in code
- Olympic 1984, AFCON 1984 and 1986, Asian Cup 1984 and Asian Games 1986: every printed group table recomputed from the staged match scores (2 points a win); all rows agree (0 mismatches).
- Mexico (five seasons): W+D+L = P, 2W+D = Pts, season GF = GA over the groups (983, 1071, 995); Prode 85 and Mexico 86 balance within each group. The pages' own season goal totals (1,029 and 1,102) do not match the tables.
- JSL (4), Turkey (4), Israel (4): W+D+L = P, points rule (2 or 3 a win), GF = GA, no deductions shown.

## Sources read (fetch tool)
en.wikipedia pages only: the 1984 Olympic football page and its squads page, 1984 and 1986 African Cup of Nations, 1984 AFC Asian Cup, Football at the 1986 Asian Games, Mexican Primera season pages 1982-83 to 1985-86, 1983 and 1984 NASL season pages, the NASL (1968-1984) page, List of U.S. Open Cup finals, the African Cup of Champions Clubs season pages 1982-86 and the Cup Winners' Cup season pages 1982-86, JSL pages 1982-84 and 1985-86, Turkish 1.Lig 1982-83 to 1985-86, Liga Leumit 1982-83 to 1985-86, and the club pages of Puebla, Tulsa Roughnecks, Al Mokawloon, Africa Sports and AS Bilima. No bot checks hit. Dead (404): `Prode_85`, the `1._Lig` spelling (page is `1.Lig`), no others. Wikidata SPARQL not used.

## Conflicts and unsure
- The fetch tool returns a model's read of each page: scorers, venues and bracket figures may carry small misreads. Wikipedia's bracket graphics (Mexico 1983-84, 1984-85, Prode 85, Mexico 86) are flattened, so only what is explicit (champions, finals, aggregates) is firm; 1983-84 legs are the figures in printed order, 1984-85 legs unclear, Prode/Mexico 86 legs not staged.
- Olympic 1984: the quarter-final France 2-0 Egypt has no date on the page (staged month-level, August 1984); the match box repeats shirt number 4 (Bibard and Bijotat) so numbers are not staged; the page prints two attendances with a period (23.228, 63.624), quoted as printed. Brazil's clubs on the squads page are mostly Internacional (the Brazil table was read in two chunks; Pinga's number was cut off).
- AFCON 1984/1986: no starting XIs printed on either page (final or other matches). 1986 third-place goals are listed without sides. 1984 semi-final home sides follow the page.
- Asian Games 1986: the page has few attendances/referees and "unknown" scorers (staged as "not read"); quarter-final shoot-out winners are the teams that appear in the semi-finals; the SF Saudi Arabia-Kuwait venue is not printed; infobox dates (to 5 Oct) differ from the lead (to 2 Oct).
- CAF Cup Winners' Cup 1982-86: leg scores only, home order not given; 1985 legs total 3-0 but the page's aggregate reads 2-1 (both quoted). CCC 1985: the AS Bilima club page places the final against FAR Rabat in 1984, the season page in 1985 (season page followed). 1986 final shoot-out score printed 2-4 without sides.
- Tulsa 1983 Soccer Bowl attendance: 53,326 (season page) v 60,051 (club page), both quoted.
- Existing staged men with placeholder-style ids that may be the same people: `ronaldo-1865`, `ademir-1865`, `andre-luis-1865`, `chicao-1865`; new ids `ronaldo-1962`, `ademir-1960`, `andre-luis-1959`, `chicao-1962` were added because the 1865 rows carry no birth year to compare. Reused (already staged, birth dates agree): `albert-rust-1953`, `william-ayache-1961`, `michel-bibard-1958`, `daniel-xuereb-1959`, `mauro-galvao-1961`; `tonho-1957` (born only 1957 there; the squads page prints 18 August 1957) is reused for Tonho. `pinga-1865` (born 1924) and the older `ademir-1922` are different men.
- Copa Mexico was not held 1976-87 per R-208, so nothing staged; the Mexican Campeon de Campeones and the Segunda Division were not read. Toronto Blizzard is the later name of the staged `toronto-metros-croatia` and was not given a new club record.

## Gaps
- No squads, no Wikidata births for AFCON, Asian Cup, Asian Games, NASL or Mexican players (no starting XIs printed).
- Only the Olympic gold-medal match has line-ups; the Olympic squads of the other 14 teams, AFCON and Asian squads pages not read.
- Mexican Copa/Campeon de Campeones, Emperor's Cup, JSL Division 2, Turkish and Israeli cups, Iranian and other African leagues not read.

## Next
1. Squads pages: Olympics 1984 (all teams), AFCON 1984/1986, Asian Cup 1984 with Wikidata births; Mexican and NASL title rosters.
2. Mexican Segunda Division, Campeon de Campeones, Emperor's Cup and JSL Division 2, Turkish/Israeli cups.
3. Iran, Egypt, Ghana, Nigeria and Algeria leagues 1982-86; CAF Cup (1992-) predecessors; OFC and CONCACAF club events.

## Fold (R-222, 2026-12-02)
- `incoming/R-222/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 184 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
