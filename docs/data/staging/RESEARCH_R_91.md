# R-91: Italy 1893-1914 (new country, calendar-year basis)

Validated: `python tools/data/staging.py validate --incoming R-91` -> 0 errors.
Counts: clubs 21, grounds 13, places 8, people 32 (15 with sourced births, 17 placeholders at 1865), events 32 (all authority/press, scope `italy`, newsOnly), en + es histories for 12 clubs and 7 people. No squads (see gaps). Country id `italy` (core countries.json); reused staged `genoa-cfc`, `james-spensley-1865` (born 1867-05-17), place `genoa`, FIF events (`press-1898-italian-fa-founded`, `press-1898-genoa-first-italian-champion`, `press-1893-genoa-founded`), presidents of the FIF (R-72).

Sources (English Wikipedia only, normal fetch, no bot checks, no refusals): the season pages 1898-1909 and 1909-10 to 1913-14, Italian Football Championship, Prima Categoria, Football in Italy, Italian Football Federation, Italy national football team and its results (1910-1929), the club pages (Juventus and its History, AC Milan and History, Inter Milan, Pro Vercelli and History, Torino, Lazio, Napoli, Bologna, Casale, Sampdoria, Genoa, FBC Torinese, Internazionale Torino), Velodromo Umberto I, Stadio Luigi Ferraris, and the pages of Kilpin, Fossati, Spensley, Calì, Lana, Cevenini (Aldo, Luigi), Debernardi, Trerè, Varisco, De Vecchi, Ara, Rampini, Milano, Bosio, Alfred Dick (entrepreneur), and the city pages. Not found (404): Italian Wikipedia national results page, Pro Vercelli Calcio, Giorgio Muggiani, Luigi Bigiarelli, Arena Civica (Milan), Federal Championship 1908 page, Giuseppe De Simoni, Pietro Boiocchi, Rizzi.

## Formats (for a later competitions.json entry)
- **1898-1900 (FIF, knockout, one or two weeks)**: 1898 a single day at the Velodromo Umberto I (4 clubs: Internazionale Torino, FBC Torinese, Ginnastica Torino, Genoa; semi-finals 9:00 and 11:00, final 15:00, referee Adolf Jourdan). 1899: four clubs after Sampierdarena withdrew, 2-16 April. 1900: six clubs, Piedmont round robin of three, Genoa v Sampierdarenese in Liguria, Milan joining at the semi-final, final 22 April in Turin.
- **1901-1904**: regional qualifiers (Piedmont round robin; Liguria and Lombardy ties), a semi-final and a final at the holder's ground (Genoa, 1901 final at Genoa; 1902 seven clubs; 1903 six; 1904 five).
- **1905-1907**: two clubs per region (Piedmont, Lombardy, Liguria), two-legged regional ties, then a three-club double round robin (4 games each): 1905 Juventus 6 points, 1906 Milan and Juventus level on 5 with a tie-break (29 April 0-0 a.e.t. in Turin, 6 May Milan 2-0 by forfeit), 1907 Milan 6.
- **1908-1909, the split**: a November 1907 decision of the FIF created an Italian Championship (Italian players only) and a Federal Championship (resident foreigners allowed); the big clubs (Genoa, Milan, Torino) boycotted. 1908: Pro Vercelli (Coppa Buni) won the Italian, Juventus the Federal (annulled). 1909: Juventus the Italian (disregarded), Pro Vercelli the Federal (Coppa Oberti, knockout: regional rounds, semi-finals, two-legged final 4 and 25 April) recognised as champions.
- **1909-10**: first league: nine clubs, 16 games each, 2 points a win; Inter and Pro Vercelli 25 each; play-off 24 April at Vercelli, Inter 10-3.
- **1910-11**: 13 clubs: nine in the northern round robin, a four-club Veneto-Emilia group, two-legged national final 11 and 18 June (Pro Vercelli 5-1 on aggregate v Vicenza). **1911-12**: 14 clubs, final 28 April and 5 May v Venezia 13-0 aggregate.
- **1912-14**: over 30 clubs (44 in 1913-14); three northern groups, top two into a final group (1912-13 six clubs, bonus points; 1913-14 six clubs, 10 games), plus Tuscany/Lazio/Campania sections and a Central-Southern knockout; national final 1 June 1913 (6-0, Genoa) and 5 and 12 July 1914 (7-1, 2-0).

## Conflicts and unsure
- 1898 final: season page Genoa 2-1 a.e.t.; Genoa and the existing staged event say 3-1 a.e.t. 1899 final venue: Ponte Carrega (Internazionale Torino page) while the season page names none. Founding date of Juventus (1 Nov 1897 convention), Milan (16 v 18 Dec 1899), Naples (1905 v 1904), Marassi capacity (20,000 v 25,000), Guido Ara's death (22 March v 2 July 1975), Felice Milano's death place, Pro Vercelli's protest team ("boys" vs "15-year-olds"), Italy v France 17 March 1912 (3-4 on the results page, "4-3 loss" on Milano's page).
- The 1908 and 1909 season pages appear to swap which Juventus title is which; resolved from the Football in Italy page. Torino's 1906 split: Juventus page says 1906 (not 1908).
- "Cevenini I" in the 1910 XI is taken as Aldo (1889) by assumption; De Simoni, Capello, Rizzi, Boiocchi have no staged person (no page, no first name). Pro Vercelli's Leone and Milano I are not identified beyond Felice Milano (assumed Milano I).
- The brief's "Campo di Corso Marsiglia" and Sampierdarenese's early ground are not on any page read; not staged. Andrea Doria and Sampierdarenese only as clubs (Sampdoria formed 1946).
- The championship events carry the final's date where the page gives it; 1905, 1907, 1908 are year-dated (placeholders).

## Gaps (source ceiling)
- **No squads**: no page names an XI of any championship final. The Casale page has a photo caption of eleven names for 1914 (Gallina, Maggiani, Scrivano, Rosa, Luigi Barbesino, Giuseppe Parodi, Caira, Angelo Mattea, Giovanni Gallina, Amedeo Varese, Bertinotti) which is not a match XI, so it is not staged as a squad. The Italy XI of 15 May 1910 (international, no club) is in the event note.
- Opening years/capacities of Ponte Carrega, Piazza d'Armi, Arena Civica, Acquabella, Porta Monforte, Stadio Natale Palli; Inter's grounds before 1914; Pro Vercelli's ground; Italian-language sources for line-ups; Muggiani, Paramithiotti, Edwards, Canfari, Bigiarelli, Poths and Bayon births; founders of Genoa other than Spensley; populations of Rome, Naples, Casale (not on the pages read); coordinates of Sampierdarena and the grounds.
- Not staged: Mediolanum/Ausonia detail, Libertas, Alessandria, Novara, Piemonte, Savona, Vigor Torino, Brescia, Udinese, Pisa, SPES Livorno, Virtus Juventusque (only named in event notes).

## Next
1. Italy 1914-1925 (1914-15 Genoa/Northern title, Pro Vercelli 1921-22, Colombo split, 1920 Olympic squad, the Italian Wikipedia pages if reachable).
2. Italian-language and RSSSF line-ups for the 1898-1914 finals and the 1910-14 internationals (Italy v Hungary, 1912 Stockholm Olympics squads); Casale's 1914 final XI.
3. Genoa, Milan and Inter players 1900-1914 with births (Pasteur, De Vecchi, Garbutt, Cevenini family, Ferraris) and Italian clubs outside the north (Naples, Palermo, Lipton Cup).

## Fold (R-91, 2026-12-02)
- `incoming/R-91/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
