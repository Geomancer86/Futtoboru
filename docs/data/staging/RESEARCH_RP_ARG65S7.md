# RP-ARG65S7: births for AFA 1965 line-up men from club-encyclopedia searches (research record only)

Output: `proposed/identities_1965_RP-ARG65S7.json` (S6 shape). 32 new men, 31 with a full birth date, 1 year only (Brookes, birth_date null). No Wikidata, no curl.

## Per-club encyclopedia search (club by club)
Generic web searches (3 for Chacarita, 2 for Huracán, 1 for Banfield) found NO per-club encyclopedia with per-man pages for Chacarita, Huracán or Banfield. Results were Wikipedia, ESPN/FotMob squads, El Grafico articles, RSSSF tour pages, historical-lineups.com PDFs. Not searched for a club encyclopedia (budget went to the source below): Newell's, Argentinos, Atlanta, Platense, Lanús, Vélez, Gimnasia LP, Estudiantes, Rosario Central, San Lorenzo, Racing, Independiente, River, Boca. This is not "none exists" for those.

## What worked instead: national-football-teams.com (one source, all 17 clubs)
A Banfield search result surfaced club-season squad pages with a full birth date per man: `https://national-football-teams.com/club/<id>/1965_2/<slug>.html`. The league page `/leagues/9/1965_2/Argentina.html` lists the 18 Primera clubs (fetched once), then each club's 1965 page was fetched once. The pages list only part of each squad (3 to 21 men), so coverage is partial by site design.
Acceptance: the man's row on the club's 1965 page (his club tie for 1965, with position and birth date as printed) AND first name + surname equal the printed line-up name (accents ignored; extra middle names on the page noted). Per-man pages (`/player/<id>/...`) were NOT fetched: the squad-page row is the club/1965 evidence. This is a squad-page row, not a per-man page tie; the PM may want to treat it as one grade lower than laferropedia.
Not accepted (named, not confirmed): Abel Vieitez (printed) vs page "Vieytez, Abel" and Luis Ciacia vs "Ciaccia, Luis" and Ricardo Cielinski vs page "Cielinsky, Antonio" (spelling or first name differs); Osvaldo Pérez, Mario Ditro (page has other first names); José Marín (page has Miguel Marín).

## Counts (men confirmed / unconfirmed line-up men searched on that club's page)
| club | confirmed | page rows | unconfirmed before |
|---|---|---|---|
| argentinos-juniors | 3 (Diez, Etchegaray, Mariotti) | 4 | 17 |
| san-lorenzo-de-almagro | 1 (Diogo) | 9 | 9 |
| boca-juniors | 1 (Raúl A. Pérez) | 20 | 5 |
| velez-sarsfield | 2 (Dalmao, Lejona) | 11 | 13 |
| estudiantes-la-plata | 0 | 9 | 10 |
| rosario-central | 2 (Sasía, Cortés) | 11 | 5 |
| river-plate-buenos-aires | 1 (Bonczuk) | 15 | 2 |
| club-atletico-huracan | 2 (Brookes year only, Tedesco) | 7 | 17 |
| club-atletico-atlanta | 4 (Luna, J. Fernández, Zarich, Cabrera) | 8 | 15 |
| club-atletico-lanus | 1 (Irusta) | 5 | 13 |
| gimnasia-y-esgrima-la-plata | 1 (Pardo) | 9 | 15 |
| banfield-athletic-club | 4 (Righi, Vázquez, San Lorenzo, Masalis) | 9 | 15 |
| platense | 1 (Schneider) | 5 | 16 |
| club-atletico-independiente | 0 | 14 | 10 |
| racing-club-avellaneda | 4 (J.J. Rodríguez, Ferreira, J. Vázquez, Mesías) | 16 | 13 |
| chacarita-juniors | 3 (Laginestra, Blanco, Bertolotti) | 4 | 18 |
| newells-old-boys | 2 (Aguirre, Cabrera) | 3 | 23 |
| ferro-carril-oeste | not searched (1 left: Saccani, not on any page fetched) | n/a | 1 |
Total 32.

## Dead ends (never retried)
No new dead URLs this run. Earlier S6 dead ends (bdfa, livefutbol, zerozero) were not touched.

## Fold (RP-ARG65S7, 2026-12-08)
- `incoming/RP-ARG65S7/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/identities_1965_RP-ARG65S7.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
