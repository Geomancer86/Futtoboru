# R-107: Italy 1914-15 to 1925-26

Validated: `python tools/data/staging.py validate --incoming R-107` -> 0 errors.
Counts: clubs 10 new, people 128 (about 38 placeholders at 1865), events 62 (all authority/press, scope `italy`, newsOnly), squads 25 club-seasons in 1914-15, 1915-16, 1919-20, 1920-21, 1921-22, 1923-24, en + es histories for the 10 clubs and 4 people (Baloncieri, Rosetta, Schiavio, Pozzo). Reused staged ids: genoa-cfc, ac-milan, internazionale-milano, juventus, pro-vercelli, torino-fc, bologna-fc-1909, casale-fbc, sampierdarenese, aldo/luigi-cevenini, renzo-de-vecchi-1894, guido-ara-1888, giuseppe-parodi-1865, attilio-trere-1887.

## Sources (all normal fetches, no bot checks)
English Wikipedia: the season pages 1914-15 to 1925-26 (Prima Categoria / Prima Divisione, plus 1921-22 CCI Prima Divisione and 1926-27 Divisione Nazionale), Italy results 1910-1929, Italian Football Federation (presidents, the 1926 Viareggio Charter section), Leandro Arpinati, Football at the 1920 and 1924 Olympics, the two Olympic squad pages, Italy at the 1920/1924 Games, Milan 1914-15 and 1915-16 season pages, the club pages (Novese, Livorno, Padova, Alessandria, Pisa, Modena, Spezia, Legnano, Novara, Fortitudo-Pro Roma). Italian Wikipedia: Genoa 1914-15, Genoa 1923-24, Inter 1919-20 and Novese 1921-22 season pages (rosters). Births: Wikidata SPARQL (query.wikidata.org, exact English label + occupation footballer, teams checked by eye), cited by each man's Wikipedia article where one exists.
Not found (404): English "Viareggio Charter", "Coppa Federale", "1915-16 Coppa Federale", Savoia FBC, Alba Audace Roma pages; it.wikipedia Juventus 1925-26, Bologna 1924-25, Pro Vercelli 1920-21 season pages; en Juventus 1925-26, Inter 1919-20, Bologna 1924-25, Genoa 1914-15 season pages.

## Formats and results (in the events' notes)
- 1914-15: 36 clubs, regional phase / four semi-final groups / four-club northern final; suspended 24 May 1915; Genoa declared champions after the war.
- 1919-20: 48 clubs, Inter beat Livorno 3-2 (20 June 1920, Bologna). 1920-21: 64 clubs, Pro Vercelli 2-1 Pisa (24 July 1921, Turin).
- 1921-22: FIGC Prima Categoria (Novese) and CCI Prima Divisione (Pro Vercelli 8-2 Fortitudo Roma on aggregate); Colombo Compromise late June 1922; 1922-23 Genoa 6-1 Lazio, 1923-24 Genoa v Savoia 4-2, 1924-25 Bologna 6-0 Alba Roma, 1925-26 Juventus 12-1 Alba Roma.
- 1926 Viareggio Charter and the Divisione Nazionale 1926-27, with Arpinati as FIGC president (1926-33).

## Conflicts and unsure
- Date of the 1914-15 award to Genoa: the brief says 1919, the Italian Genoa page says 1921, the English page gives no year and notes an appeal in 1920 (rejected 1922). Staged at year 1921, flagged.
- 1922 FIGC final replay: Novese's Italian page 28 May 1922, the English season page 21 May (28 May used).
- Foreigner rule of the Charter: the source says foreign players were cut to one per match (not a total ban); worded so in the event.
- Modena's page says it won the 1916 Coppa Federale, the Milan page says Milan won ahead of Juventus, Modena and Genoa: Milan followed. No source found for the Coppa Federale's own page, format or final (the Milan page lists only Milan's matches); the 1916-17 Rome edition (Pro Roma) seen only in a search snippet, not staged.
- Italy at the 1920 Games: 4th on the Olympics page, 5th on the Italy at the Games page; Badini's Norway goal at 96' vs 123'. 1924 results page labels two matches "away" at Genoa/Milan venues.
- Births: Wikidata holds two values for Baloncieri (27 April / 27 July 1897), Rosetta, Magnozzi, Della Valle, Aebi, Pastore, Pozzo: the Olympic squad page value was used where it matched one; Aebi at year only. Cesare Lovati: Wikidata 1891, Olympic squad page 25 Dec 1894 (Wikidata used). Wikidata `-01-01` dates are staged as year only. Several men have no Wikipedia article (cited to query.wikidata.org and the roster page).
- Possible same-man pair: giuseppe-parodi-1865 (staged, R-91 Casale 1914 caption) and the Pro Vercelli/Casale midfielder Giuseppe Parodi born 17 Dec 1892 of the 1920 squad: used the staged id in the 1920-21 Pro Vercelli squad; the staged birth is still 1865.
- Mario Cevenini (Inter 1919-20, Novese "II") staged as one man; Cesare Cevenini, Carlo Cevenini (V) separate; "Cevenini I" = Aldo, "III" = Luigi by the Novese page.
- The Novese roster page names ~28 more men without a role and includes Cevenini brothers and Santamaria, which looks like a squad across seasons: only men with a role are staged.
- Player rows in the Olympic squads are staged against the club printed on the squad page (1920 squads under 1920-21 for Aug 1920, 1924 under 1923-24).

## Gaps (source ceiling)
- No final line-up of any championship final 1914-26 on any page read; no Pro Vercelli 1921, Bologna 1925, Juventus 1926 or Novese XIs; squads for Bologna 1925 and Juventus 1926 not found (no season pages reachable). Top scorers only.
- Colombo's first name and the date of the Charter's signing are not on the pages read; the Charter was staged at year 1926, the Colombo compromise at late June 1922.
- Italy XIs: no match line-ups (only scorers) on the results page; Olympic squads only. Levratto (Vado), De Nardo (Spes), Roggero (Savona) and Bruna (club cut off) are not squad-linked.
- Savoia (Torre Annunziata), Alba Audace Roma, Vado, Savona, Sestrese, Rivarolese, Derthona, Pastore Torino, Petrarca Padova, Hellas Verona history not staged as clubs (no page read). Grounds and places of the new clubs not staged.
- Coppa Federale format and minor wartime cups (Coppa Mauro, Torneo Benefico) not found.

## Next
1. Italian-language line-ups and squads for the finals 1920-26 (Pro Vercelli 1921, Bologna 1925, Juventus 1926) and Italy XIs 1920-26 (RSSSF, if reachable).
2. Italy 1926-1935: Divisione Nazionale clubs, foreign players (Hirzer, Schiavio era), Serie A 1929-30 creation, Italy's 1934 World Cup squad.
3. Wartime football 1915-19 (Coppa Federale, Coppa Mauro, Torneo Benefico) and clubs' war dead (Gnecco, Casanova).

## Fold (R-107, 2026-12-02)
- `incoming/R-107/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 62 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 128 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914-15/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1915-16/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920-21/squads.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921-22/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923-24/squads.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
