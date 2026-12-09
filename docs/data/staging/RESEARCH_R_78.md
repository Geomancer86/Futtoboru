# R-78: Spain 1889-1914 (new country, calendar-year / cup basis)

Validated: `python tools/data/staging.py validate --incoming R-78` -> 0 errors.
Counts: clubs 25, grounds 12, places 8, people 27 (5 with sourced births, 22 placeholders at 1865), events 46 (all authority/press, scope countries `spain`, newsOnly), en + es histories for 10 clubs and 3 people. No squads.

Sources (English Wikipedia only, normal fetch): Copa del Rey, List of Copa del Rey finals, the 1903-1914 Copa del Rey season pages, Campionat de Catalunya, Royal Spanish Football Federation, Recreativo de Huelva, Sevilla FC, Athletic Bilbao, FC Barcelona, RCD Espanyol, Real Madrid CF, Real Sociedad, Real Unión, Arenas Club de Getxo, Camp de la Indústria, San Mamés Stadium, Joan Gamper, Pichichi (footballer), Walter Wild, Carlos and Juan Padrós, town pages. Spanish Wikipedia season pages (Copa del Rey 1903/1909/1912, Campeonato de España 1903, Final de la Copa 1903) returned 404 and the San Mamés (1913), Padrós brothers, History of Spanish football and Real Sociedad history pages 404 too; no site refused the fetch tool.

## Formats (for a later competitions.json entry)
- **Copa del Rey** (Copa del Ayuntamiento de Madrid 1903-04; Copa de Su Majestad el Rey Alfonso XIII from 1905): short tournament in Madrid each spring, one club per region invited. 1903: three-team round robin (Athletic, Madrid FC, Español), decider = final. 1904: Madrid association, final scratched, Athletic awarded. 1905: Madrid, Athletic, San Sebastián Recreation (two games each, third unplayed). 1906: triangular with Recreativo de Huelva. 1907: round robin, Madrid and Vizcaya level on 6, play-off. 1908: two entrants, one match. 1909: five clubs, knockout 4-8 April. 1911: 13 entered, preliminary round, quarter-finals, semi-finals, final (Getxo). 1912: four clubs at Barcelona. 1914: regional champions, two-legged semi-finals, one-match final. The 1902 Copa de la Coronación (Bizcaya 2-1 Barcelona) is not recognised.
- **1910 and 1913 splits**: two parallel competitions, UECF (San Sebastián 1910, Barcelona 1913) and FECF (Madrid), both recognised by the RFEF. 1910: UECF Athletic (round robin, Ondarreta, 19-21 March), FECF Barcelona (Tiro de Pichón, 24-26 May). 1913: UECF Barcelona (2-2, 0-0, play-off 2-1 v Real Sociedad), FECF Racing de Irún (2-2 a.e.t., replay 1-0 v Athletic).
- **Campionat de Catalunya** 1901-02 to 1912-13: league table, ties by play-off; Copa Macaya (offered December 1900) in 1901-02/1902-03; run by the Football Associació de Catalunya after 1903. Champions are in `era/events.json` (12 events).

## Conflicts and unsure
- The en Copa page lists 1910 as Athletic winner with two finals, the finals list as UECF Athletic and FECF Barcelona; 1904 winner awarded, no match played; 1913 both winners.
- Federation dates: 4 Jan 1909 (Madrid FC page) against 14 Oct 1909 (RFEF page); RFEF historic date 29 Sept 1913 (1 Sept constitutive assembly); presidents Francisco García (1913-16) vs Francisco García Molinas.
- Sevilla v Huelva, 8 March 1890: both pages give Sevilla 2-0; the pages differ on host. Athletic founding 1898 (club's own) vs 1901 (formal); Bilbao FC absorbed 1903 but Pichichi listed at Bilbao FC in 1910-11. Camp de la Indústria capacity 1,500 seats vs 8,000. Pichichi died 1 or 2 March 1922. Racing Irún 1908 vs 1907.
- "Español" (Barcelona) vs "Español de Madrid" vs "España FC / FC Espanya": the Copa pages mix them. The 1911 final Español is taken as Barcelona's Espanyol (RCD Espanyol page: lost 1911 final), the 1914 and 1912 España/Espanya as FC Espanya (unsure).
- Dates in Catalan championship events are placeholders (31 Dec of the end year).

## Gaps (source ceiling)
- **No line-ups**: none of the 1903-1914 Copa pages read lists XIs (only scorers, referees); no `seasons/` files written. Nothing was copied from another season.
- 1913-14 Catalan champion (the table stops at 1912-13); Atocha, the Campo de Ferraz and the Madrid FC grounds before O'Donnell; Hipódromo and Tablada opening dates; Sevilla's early grounds; 1900 census for Barcelona, Madrid, Seville and Getxo; coordinates for Seville and Getxo; birth dates of the Huelva, Sevilla and Athletic founders; Copa de la Coronación date; Club Español de Madrid, Madrid-Moderno, Vigo, Deportivo and other small clubs have no founding year.
- Not staged: Paulino Alcántara, Zamora, Belauste, Zuazo, Alfredo Massana, Wallace brothers (no births read).

## Next
1. Spanish-language sources for the Copa XIs (athletic-club.eus, rsssf Spain Cup 1903-1914 pages, Madrid FC history sites), if reachable without a bot check.
2. Spain 1914-1929 (Copa 1915-1928, Olympic 1920, the 1920 Antwerp squad, the 1929 first La Liga).
3. Catalan championship tables and Madrid/Basque regional championships; Sevilla, Recreativo and the Andalusian clubs.

## Fold (R-78, 2026-12-01)
- `incoming/R-78/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 25 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 27 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
