# R-84: Spain 2 (Copa del Rey XIs 1903-1914, regional championships, grounds, births)

Validated: `python tools/data/staging.py validate --incoming R-84` -> 0 errors.
Counts: people 187 new (incl. Zamora; ~20 sourced births, rest 1865 placeholders, ~45 men printed by surname only), clubs 1 (club-vizcaya-bilbao), grounds 3 new (Solar de Estrada, Campo del Retiro, Estadio de Atocha) + 2 ground-note corrections, events 19 new (12 Centro, 1 Norte, 5 Andalusia, Catalonia 1913-14), 13 event-notes corrections carrying both XIs, squads in `seasons/1903` ... `1914` (11 folders; 1910 and 1913 have 4 clubs each for the UECF/FECF splits), 5 person-birth corrections (Prast, Neyra, Comamala, Forns, de la Sota).

Sources (normal fetch only, no site refused): Spanish Wikipedia "Copa del Rey de Fútbol 1903, 1905-1914" pages (the XI tables; the page does not label blocks by team, matched by scorers), es Wikipedia person pages (Alcántara, Zamora, Belauste, Zuazo, Alfredo Massana, Prast, Parages, Giralt, Neyra, Comamala, Forns, Iceta, Ibarreche, Eguía, Solaun, Ramón Belauste, Cazeaux, Montejo, Patricio Arabolaza, Arrate), es pages Campeonato Regional Centro / Norte / Sur, Campo de O'Donnell, Estadio de Atocha, Real Sociedad de Fútbol, Historia del Real Madrid, ca Wikipedia Campionat de Catalunya 1913-14. RSSSF and athletic-club.eus not tried (the es pages were enough); no bot check met.

## Copa XIs
Both XIs of every final are in the `notes` of the staged final events (corrections) and in calendar-year squads per club. 1904 had no final. Seasons are calendar years as for Argentina. Printed names are as on es Wikipedia (positions there; not staged since squads carry no positions). Notes:
- 1903 Madrid: Mario Giralt, Armando Giralt and "Patache" Giralt are three names on the page (Patache is a nickname, no first name; kept as a surname-style id).
- 1908: Madrid's goalkeeper Lindsey and Vigo's Were and Nagel have English flags on the page; "Quincho Yarza" appears at both Madrid (1905-07) and Vigo (1908), likely the same id, kept as one (unsure).
- 1910 UECF decider is Athletic 1-0 Vasconia (the page treats it as a final); the FECF decider Barcelona 3-2 Español (page says Campo del Retiro, en event says Tiro de Pichón: conflict).
- 1911 Español is Barcelona's (Massana brothers, Gibert, Sempere); 1909/1910 Español is Madrid's. Giralt and Neyra are in both (moved), same ids.
- 1912: Barcelona's Irízar and Smith Ybarra were Athletic men (same ids as 1905-11).
- 1913 FECF: the replay XI differs from the final's by Echart (for Rodríguez) and Gómez-Acedo (for Belauste II); the two-legged RUECF finals of 16-17 March have no line-ups; the substitution of Paulino Alcántara for Oller is printed under Real Sociedad but belongs to Barcelona.
- 1914: Athletic captain Luis Iceta; the page lists Apón (Alfonso González) and Germán Echebarría.
- Not staged by id (no first name read): ~45 men printed by surname only (Heredia, Morales, Rodríguez, Álvarez, Davies, Cameron, Burns, Grapham, Pérez, Goitisolo, Irureta, García, Gregorio, Pola, Roca, Montoto, Espinosa, Guzmán, Castejón, Bori, Oller, Berdié, Estévez, Ayestarán, Arocena, Boada, Izaguirre, San Bartolomé, Iñarra, Retegui, Echart, Cortadi, Pinillos, Puig, Prat, Mariné, Salvo I/II, Casellas, Coletas, Baró, Bellavista, Passani, Villena, Eranueva, Lindsey, Nagel, Arruti, Eguía (Real Sociedad)): they are placeholder ids suffixed with the club, so no two clubs share one. Same-named pairs across clubs that are probably one man but are kept apart: José Rodríguez (Ciclista 1909 / Barcelona 1910), José Rodríguez Morales (Barcelona 1912) and J. Rodríguez (Vigo 1908); Apolinario Rodríguez (Gimnástica 1912 / Barcelona 1913); José Carruana (Español 1909 / Gimnástica 1912).
- Goalscorers of the finals (Cazeaux, Montejo, de la Sota, Neyra, Prast, Parages, Veitch, Belaunde, Garnica, Zuazo, Iza, Massana, Comamala, Forns, Wallace, Retegui, Patricio Arabolaza, Villena...) have records; births found only where listed in people.json. Failed pages (404): es Amado Arana, Andrew Veitch, Remigio Iza, Retegui, Apolinario Rodríguez, Luis Hurtado, Charles Wallace, Alejandro de la Sota (footballer page); Percy Wallace is on es Wikipedia but his birth year (1885 or 1890) and death date conflict, so he is a placeholder with no birth.
- Alfredo Massana's brother Santiago (Espanyol captain 1911) has an id with no birth.

## Regional championships
- Centro (Madrid), es page, 1902-03 to 1913-14: The Modern 1903, Club Español de Madrid 1904, Madrid FC 1905, 1906, 1907 (annulled), 1908, Español 1909, Gimnástica Española 1910, 1911, 1912, Madrid FC 1913, Gimnástica 1914 (event years are end years; dates placeholders 31 Dec). 1900-01 and 1901-02 not on the page.
- Norte: 1913-14 Athletic (runner-up Real Sociedad), 1914-15 Athletic (runner-up Arenas). The Vizcaya and Guipúzcoa pages start in 1922 and 1918, so no separate earlier champions.
- Andalusia (unofficial, es Sur page): Recreativo de Huelva 1910-13, Español (Seville) 1914; the official championship starts 1915-16.
- Catalonia 1913-14: FC Espanya (infobox also "FC Gràcia"), runner-up FC Internacional; the ca table is inconsistent (Espanyol's points).
- Not found: Centro 1900-02, Vizcaya/Guipúzcoa/Norte 1901-12, Andalusia 1901-09 (1903 Copa de la Coronación excluded).

## Grounds
- Madrid FC: Solar de Estrada (Ortega y Gasset / Velázquez), Campo del Retiro (first recorded match 6 Oct 1901), Hipódromo (c. 1902-11), Pradera de la Fuente de la Teja (training meadow, today Parque de la Bombilla), O'Donnell from 1912 (Atlético's page says opened 9 Feb 1913: conflict, noted on the staged ground). "Calle O'Donnell" spelling in the brief = Campo de O'Donnell. No dates for Estrada.
- Real Sociedad: Ondarreta opened 1906 (Recreation Club), Atocha 4/5 Oct 1913.

## Conflicts and unsure
- Armando Giralt born 1885 (text) vs 1883 (categories); id uses 1885. Neyra 1884 only.
- Pichichi's death date, the 1904 date, the 1910 winner, the 1913 splits stay as in R-78. 1905 final venue: Campo del Retiro (es) vs Tiro de Pichón (en).
- The "Español" of 1911 vs the "Club Deportivo Español" of Giralt and Neyra's pages: taken as Barcelona's Español for 1911 only.

## Gaps and next
1. RSSSF Spain / athletic-club.eus for first names of the surname-only men and Basque births (Belaunde, Garnica, Iza, Veitch, Retegui, Hurtado, Echebarría, Apón, Gómez-Acedo).
2. Copa del Rey 1915-1928 and the 1920 Olympic squad (R-78 next 2), with the Zamora/Alcántara/Belauste caps.
3. Catalan championship line-ups and Wallace brothers; Madrid FC early grounds from club history sites.

## Fold (R-84, 2026-12-02)
- `incoming/R-84/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 186 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1903/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1905/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1907/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `charles-wallace-1865` differs from the top-level record (top-level kept, sources/notes merged)
