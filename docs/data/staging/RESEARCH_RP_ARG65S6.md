# RP-ARG65S6: identities for AFA 1965 line-up men from club-history sites (research record only)

Output: `proposed/identities_1965_RP-ARG65S6.json` (S2 shape). 18 new men. No Wikidata, no curl, no category pages. One request at a time.

## Ferro Carril Oeste (17 confirmed, source laferropedia.com)
laferropedia has one `/persona/<slug>/` page per man with a "Campañas" table (year, competition, matches, goals), debut/last match and birth date. Slugs came from the site's own "Con la Verde" index (https://laferropedia.com/con-la-verde/). Accepted only where the page's own table has a 1965 Primera row and the name matches the printed line-up name (middle names noted per row).
- Confirmed with full birth date (12): Etchevest, De Gioia, Berón, Mogaburu, Leonardi, Collado (page "Eduardo Collado Solari"), Marapodi, Luppo, Carlos M. Rodríguez, Pastorini, Angel Marcos, Rubén Fernández.
- Confirmed, birth date null (5): Rodolfo Piazza (page prints only a death date), Juan Orrego (page prints only "Nacimiento: 1944"), Lionel D'Aversa, Héctor Carrasco, José Díaz (page prints no birth).
- Héctor Carrasco: the index also lists `hector-gabriel-carrasco`; not fetched. The accepted page is `hector-roberto-carrasco` (Ferro 1961-1966).
- Searched, not accepted: Néstor Saccani (index only has "Héctor Angel Saccani", first name differs, not fetched).
- Ferro line-up men printed and now covered: 17 of the 18 remaining; Saccani is the only one left.

## Newell's Old Boys (1 confirmed, no birth)
- Alfredo Gironacci: fan-blog list (almaleprosaensanmiguel.blogspot.com, "Listado jugadores 1939-2015") row "GIRONACCI ALFREDO 167 1960 1966 ARQUERO". No birth date.
- Same table lists others as surname + initial only (Scoppa S. 1964-1968, Musante D., Nemiña R., Vizzo R., Ramírez H., Ferrero J.M., Aguirre R, Fiorio R., Oficialdegui L., Colarte A., Naveda A. ...). NOT accepted: that would be matching on surname + year.
- cunadeases.com (Newell's): the "Ases" index has 9 profiles, none from the 1960s. Dead end.
- Searched: Newell's other 23 men via web search only; no profile page with births found.

## Dead ends (never retried)
- bdfa.com.ar: 403. livefutbol.com: 403. zerozero.pt: 403.
- lapaginamillonaria.com: news site, no player profiles. historiadeboca.com.ar: has a player search (`/buscarjugadores.php`), no profile reached; `campeonato-1965/1965/` 404.
- Web search for Huracán, Chacarita, Atlanta, Argentinos, Boca, Banfield-era names returned no club-history profile pages.

## Not searched in this run (not "not found")
Argentinos, San Lorenzo, Vélez, Estudiantes, Rosario Central, River, Huracán, Atlanta, Lanús, Gimnasia, Banfield, Platense, Independiente, Racing, Chacarita, and 23 Newell's men: no per-player profile site was found for them in the time available (only generic web search was tried).

## Counts (new this batch)
ferro-carril-oeste 17, newells-old-boys 1, all others 0. Total 18.

## Fold (RP-ARG65S6, 2026-12-08)
- `incoming/RP-ARG65S6/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/identities_1965_RP-ARG65S6.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
