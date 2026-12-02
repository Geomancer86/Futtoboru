# R-133: Spain 1929-40 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-133`: 0 errors. Model: Sonnet. Fetch tool only (no curl), no bot check or refusal met.
Counts: people 110 (53 with a Wikidata birth, 57 placeholders: surname/nickname-only men of the Copa XIs), clubs 11, grounds 11, events 29, squads in `seasons/1929` ... `1936`, `1939` (the 9 Copa finals' XIs, 2 per season) and `seasons/1929-30` ... `1939-40` (league top scorers per club, with `ground`), en + es histories for the 11 new clubs.

## Sources
en.wikipedia: La Liga 1929-30 to 1939-40 (seven seasons), Segunda División 1929-30 to 1935-36 and 1939-40, "1939 Copa del Generalísimo", club pages (Real Betis, Valencia CF, Real Oviedo, Deportivo Alavés, CE Sabadell, Racing de Ferrol, RC Celta de Vigo, Hércules CF, CA Osasuna, Real Zaragoza, Real Murcia, Atlético Madrid). es.wikipedia: "Copa del Rey de Fútbol 1929/1930", "Copa de España de Fútbol 1931/1933/1934/1935/1936", "Copa del Presidente de la República de Fútbol 1932", "Copa del Generalísimo de fútbol 1939" (full final XIs, scorers, referee, attendance), "Primera División de España" (+ 1930-31, 1939-40), "Copa de la España Libre", "Liga Mediterránea de fútbol". Births: Wikidata SPARQL (query.wikidata.org through the fetch tool; club-label query, name filter on the club's players, club list checked).
404: es "Copa del Rey de Fútbol 1931/1932/1939", "Copa del Generalísimo 1939", "Copa de España de Fútbol 1939", en "1936-37 La Liga" (no such page). The fetch tool summarises pages, so every table was checked in code (below).

## Tables checked in code (rows balance, 2W+D = points, points order, GF = GA)
Seven La Liga tables (1929-30 ... 1935-36 and 1939-40: Athletic 1930, 1931, 1934, 1936; Madrid 1932, 1933; Betis 1935; Atlético Aviación 1940) and the 1937 Liga Mediterránea (Barcelona) all balance after one correction: the en 1930-31 page prints Real Madrid 24-32, which leaves the table 5 goals out; es prints 24-27 and balances (27 staged, conflict in the event). The 1937 Copa de la España Libre standings balance (53 goals each way).

## Conflicts and flags
- 1930-31: three clubs on 22 points (Athletic, Racing, Real Sociedad), tie-break not on the pages; Zamora Trophy: es ranks Zamora first (1.08) but its infobox names Tomás Zarraonandia (-27).
- Top-scorer figures differ between the match-report list and Marca's Pichichi list on most pages (1929-30 Gorostiza 20/19; 1933-34 Lángara 26/27; 1934-35 27/26; 1935-36 28/27; 1939-40 Unamuno 20 en / 19 es); all printed in the event notes.
- 1939-40: Atlético Aviación's ground is Chamartín (en) or Campo de Vallecas with some matches at Chamartín (es); the playoff against Osasuna is dated 26 Nov 1939 by es (Mestalla), no date on en 1935-36, and the pages disagree on whether it settled 1935-36 or the 1939-40 places.
- 1939 Copa: es says 10 clubs and 23 matches, en says 14 clubs and 25 matches from 14 May 1939.
- The en Valencia page says the war halted Valencia 'until 1941', yet Valencia played 1939-40.
- Wikidata birth conflicts left as year-only or placeholder: Pachuco Prats and Andrés Aranda (1 January default, year only), Guillermo Eizaguirre (17 vs 27 May, year only), Esteban Pedrol (three years) and José Padrón (1906 vs 1907) left as placeholders.
- Page spellings kept: 'Torregrozo' (Torregrosa), 'Ildefonso' (Fernando?) Sañudo, 'Jesús (Pedrosa)'.

## Unsure id pairs (not merged)
`arnau-barcelona-1865` (Barcelona 1925, surname-only) vs `patricio-arnau-1907` (Barcelona 1932; probably the same man); `lafuente-1907` (R-120, Athletic) reused for Lafuente 1930/32/33 and unsure vs `ramon-lafuente-1865` (R-108 Athletic 1929); `eugenio-1865` vs `hilario-1905` and Wikidata's 'Eugenio Hilario' b. 1909 (Q5408290); `leoncito-1909` (Real Madrid 1934) reused for Sevilla 1939; `pepillo-1865` vs Wikidata José Padrón Martín (Sevilla); `fede-1865` vs Federico Sáiz; Torredeflot (Valencia 1934) vs Wikidata Domènec Torredeflot (Barcelona list only); Conde vs Manuel Conde Aja / Tonín Conde; Adolfo I/II vs Adolfo Martín González; Edelmiro Lorenzo (Racing de Ferrol 1939) vs Wikidata Q4449395 (Español, Oviedo); `vicente-piera-1865` and `ramon-guzman-1865` (R-108 placeholders) now have Wikidata births (Piera 1903-06-11, Guzmán 1901 or 1907) that a corrections pass could apply.
Name differences to check: Atlético Aviación is the 1939-40 table's name (en); es prints 'Athletic-Aviación'; the Atlético page says the foreign-name ban came mid-1940. `athletic-club-de-madrid` could get a `nameHistory` entry (Athletic Aviación 1939, Atlético Aviación 1940, Club Atlético de Madrid January 1947).

## Gaps and next
1. Semi-finals and earlier rounds of the Copa 1929-39 (the es pages' brackets were illegible to the fetch tool); full fixture lists and squads of the La Liga seasons (only top scorers are named on the season pages); La Liga top-scorer clubs for the 1931-33 men without a club on the page.
2. Spain internationals 1930-36 with line-ups (only the 1931 and 1934-35 matches already in staging) and club squads of the 1934 World Cup men.
3. Birth dates for the 57 placeholders (Basque and Catalan club sites such as athletic-club.eus, fcbarcelona.cat; BDFutbol was not tried), more first names for surname-only men; Regional championships 1930-36 (Catalonia, Centro, Sur, Vizcaya) as R-108 did to 1929; Deportivo, Racing de Ferrol, Baracaldo Oriamendi clubs/grounds not staged.

Fold: not yet folded (PM runs `staging.py fold R-133`).

## Fold (R-133, 2026-12-02)
- `incoming/R-133/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 110 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1930-31/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931-32/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932-33/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933-34/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934-35/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1935-36/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1935/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1939-40/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1939/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1929/squads.json: `rcd-espanyol` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1929/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1934/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
