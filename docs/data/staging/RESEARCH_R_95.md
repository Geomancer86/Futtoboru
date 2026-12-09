# R-95: Germany 1888-1914 (new country, German seasons autumn-spring)

Validated: `python tools/data/staging.py validate --incoming R-95` -> 0 errors.
Counts: clubs 16, grounds 17, places 18 (coordinates; 1900 population for Hamburg and Dresden only), people 140 (Wikidata births for 77 (incl. Bensemann verified); 62 placeholders at 1865 (incl. Jestram, Weicz)), events 60 (11 championship finals/annulment, 5 regional associations, 14 club foundings, 30 internationals 1908-14), squads 18 (nine finals, 1905-06 to 1913-14), en + es histories for 16 clubs and 2 people. Reused: country `germany`, `bfc-germania-1888`, `ferdinand-hueppe-1865` (born 1852-08-24 already), `friedrich-wilhelm-nohe-1865`, `gottfried-hinze-1865`, place `berlin`, events `press-1888-germania-founded`, `press-1890-bdf-formed`, `press-1900-dfb-founded`, `press-1904-german-fa-joins-fifa`, `press-1911-fifa-congress`, the Olympic 1912 event. William Townley (coach of KFV 1910/12 and Fürth 1914) is core `william-townley-1866`, not staged again (staging also has the placeholder `william-townley-1865`: same man, to be merged).

Sources: English Wikipedia (German football championship; the twelve season pages 1902-03 to 1913-14; Germany national football team results 1908-1929; Karlsruher FV, Phönix Karlsruhe, Freiburger FC, VfB Leipzig, Holstein Kiel, SpVgg Greuther Fürth, 1. FC Nürnberg, Hertha BSC, Viktoria Berlin, Union 92 Berlin, Altonaer FC 93, Hamburger SV, Stuttgarter Kickers, MSV Duisburg, 1. FC Pforzheim; Southern, Western, Northern German football championship; German Football Association; Football in Germany; Gottfried Fuchs; Walther Bensemann; Altona, Hamburg) and the Wikidata SPARQL endpoint (births by exact German label plus the footballer occupation, birth years 1861-1895; coordinates). Normal fetch only; no bot checks or refusals. 404: Verband Berliner Ballspielvereine, Berlin football championship, List of Germany international footballers, German Wikipedia pages tried (Länderspiele lists), Football at the 1912 Olympics consolation page, List of cities by population.

## Championship format (for a later competitions.json entry)
- 1902-03 to 1913-14, knockout, one match per tie, no league phase. Qualification by winning a regional championship (Southern, Western, Northern from 1906, Central, Berlin/Brandenburg VBB, March (Tasmania Rixdorf), South-Eastern, Baltic); the holders were seeded in most years. Field: 6 clubs 1903 (about 150 clubs in 30 associations were eligible), 8 in 1904 (annulled), 11 in 1905 (preliminary rounds), 8 in 1906, 6 in 1907, 8 in 1908-09, 9 in 1910 (holders plus eight champions, a qualifying round), 8 in 1911-12 and 1914, 7 in 1913. Clubs from Bohemia (DFC Prag) were eligible before the 1904 exclusion of non-German clubs.
- Neutral venues were the rule (the final in a different city each year: Altona, Cologne, Nuremberg, Mannheim, Tempelhof, Breslau, Cologne, Dresden, Hamburg, Munich, Magdeburg); the 1903 DFB waived it for money, and Karlsruhe's 1904 protest annulled the competition.
- Finals: 1903 VfB Leipzig 7-2 DFC Prag; 1904 none; 1905 Union 92 Berlin 2-0 Karlsruher FV; 1906 VfB Leipzig 2-1 1. FC Pforzheim; 1907 Freiburger FC 3-1 Viktoria 89 Berlin; 1908 Viktoria 3-1 Stuttgarter Kickers; 1909 Phönix Karlsruhe 4-2 Viktoria; 1910 Karlsruher FV 1-0 a.e.t. Holstein Kiel; 1911 Viktoria 3-1 VfB Leipzig; 1912 Holstein Kiel 1-0 Karlsruher FV; 1913 VfB Leipzig 3-1 Duisburger SV; 1914 SpVgg Fürth 3-2 a.e.t. VfB Leipzig. Attendances 1,100 (1906) to 12,000 (1911).
- Regional champions (Wikipedia tables): Southern 1898-1914 (see the SFV event); Western 1903-14 and Northern 1906-14 in their events. Central, Berlin, March and Baltic champions are not staged (no page read for them).
- National team: 30 matches 1908-14 (first 5 Apr 1908 Basel, Switzerland 5-3). Only the results page was used; it lists scorers by surname, no XIs, so no international squads. Official matches began 1908; the 1899-1901 matches v English selections (no official status; Bensemann organised them) are named in people notes only.

## Conflicts and unsure
- 1908 final: DFB 3-1, contemporary papers and Kicker 3-0. 1911 final: Gasse (match reports) v Kugler (DFB) for the 52nd-minute goal. 1913 final: scorer list includes a Büscher own goal. 1914 final: Fürth page says a golden goal after 154 minutes, the season page has Franz at 153; Fürth's Weicz is "Frigyes" (Hungarian) with no further source.
- 1909 final season page names Altona 93's quarter-final opponent "Tasmania Berlin" v Tasmania Rixdorf; Altona's club page says it reached the 1909 national semi-finals, the season page the quarter-finals; 1914 quarter-finals agree.
- Wikidata duplicates for Karl Uhle (6 or 16 July 1887; 6 July used) and Hermann Bürkle (22 or 26 June 1884; year only); Hans Schmidt (the Fürth man b. 1893, not the Berlin man b. 1887); Karl Burger (Stuttgart-born 1883, matched by name to the Fürth right-back, not cross-checked); Louis C. de Villiers (born Wellington, nationality unknown); Adolf Riebe (born Vienna). Dates ending -01-01 in Wikidata were stored as year only (Faas, W. Hiller, Sydler, Kralle, Gelbhaar).
- The XIs come from the English season pages (positions and names as listed); names there are full only when the page shows a first name. Michaelis, Hunder etc. are matched to Wikidata footballers by exact name, not by club; wrong namesakes are possible for the common names (Paul Fischer, Johannes Schneider, Adolf Werner...). 62 men (incl. Jestram, Weicz) have no Wikidata match and sit at 1865.
- "Union 92 Berlin" is the page's Berliner TuFC Union 92 (founding date not on the page, so no `founded`); Duisburger SV likewise (no founding date; MSV Duisburg's own history is Meidericher SV, a different club). Karlsruher FV's and Leipzig's pre-1914 grounds are not on the pages read; no club ground ids on the squads except Fürth and Freiburg.
- The brief's "Karlsruher FV 1888" etc. was not used; KFV founded 17 Nov 1891. German "Hamburger SV predecessors": SC Germania 1887, Hamburger SC 1888 (FC Falke 1906 not staged).

## Gaps (source ceiling)
- XIs of the 1903, 1905 final (page has scorers only) and the 1904 non-final; 1914 internationals after 5 Apr (the results page is cut at that match; the note says it was the last pre-war match); all German national XIs; Hueppe's death, Hinze/Nohe births; Berlin/VBB, Central, March, Baltic, South-Eastern association histories; 1900 and 1910 census figures except Hamburg and Dresden (Wikidata), none for the other 15 places; ground coordinates, capacities and opening years except Fürth (1910), Freiburg (1898), Altona (1909), Hertha (1904); Hertha's, Hamburg's and Berlin clubs' pre-1914 grounds beyond the finals; Eintracht Braunschweig, Victoria Hamburg, Britannia Berlin, DFC Prag, Dresdner SC, Tasmania Rixdorf, Schlesien Breslau, Preussen Berlin clubs not staged (only named in event notes).

## Next
1. German club squads and births 1903-14: second-tier finalists (Britannia Berlin, DFC Prag, Victoria Hamburg, Eintracht Braunschweig) and the German 1908-14 international XIs via kicker/DFB or de.wikipedia match pages (English sources list scorers only).
2. German regional championships: Berlin (VBB) and Central German (Verband Mitteldeutscher Ballspiel-Vereine) champions 1898-1914, the DFB 1900 founding meeting (Leipzig, 86 clubs, delegates, founder clubs' ground), 1914 war-time halts; DFB statutes and referee rules.
3. Germany 1914-1925 (1914 war suspension, 1920 Nürnberg, DFB membership by year).

## Fold (R-95, 2026-12-02)
- `incoming/R-95/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 60 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 140 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1905-06/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906-07/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1907-08/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908-09/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909-10/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910-11/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911-12/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912-13/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913-14/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
