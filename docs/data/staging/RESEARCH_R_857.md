# R-857: Chile, Paraguay, Peru 1936-1940

Sources: RSSSF `tablesc/chile36..chile40.html`, `tablesc/chilevalparaiso.html`, `tablesp/parahist.html`, `tablesp/peruhist.html`; es Wikipedia "Campeonato Peruano de Futbol de 1937..1940". Pages were read through the fetch tool's page summary (no raw text); names staged without accents. Season files 1936-1940 keep every existing edition and calendar; `chile`, `paraguay` and (1937-40) `peru` added to `countries` and `countryCalendars` (placeholder calendars where no dates are printed). Chile uses `chilean-primera-division` (Valparaiso `football-association-of-chile-championship`), Paraguay `paraguayan-primera-division`, Peru `peruvian-primera-division` (points 3/2/1, staged as printed). 7 new clubs.

| Country, season | Clubs | Table | Rows (scored) | Table check | Gaps |
|---|---|---|---|---|---|
| Chile 1936 | 6 | full | 30 (30) | 6/6 | none |
| Chile 1937 | 7 (incl. Santiago Wanderers) | full | 42 (36) | 2/7 (exception: Magallanes, Union Espanola, Audax, Badminton, Wanderers) | 6 awards staged without goals (printed score in the note); with the printed scores added back 7/7; Apertura and Serie B not staged |
| Chile 1938 | 7 | full | 42 (42) | 7/7 | Apertura and Serie B not staged |
| Chile 1939 | 10 | full (aggregate of 3 stages) | 109 (109) | 10/10 | 1 annulled match (Union Espanola as "Central" v Colo Colo, home/away not printed) not staged |
| Chile 1940 | 10 | full | 90 (90) | 10/10 | Apertura and Serie B not staged |
| Valparaiso 1936-1939 | 1-2 each | champion (runner-up 1936, 1937) | none | none | no tables or results printed; 1940 champion not printed |
| Paraguay 1936 | 11 | points (plus P for 3 clubs, full line for Olimpia) | 1 (1) | none | abandoned Nov 1936, no fixture list; ranks of ties not printed |
| Paraguay 1937 | 11 | points | 5 (3 scored) | none | 1 void (abandoned) + its continuation; no champion label |
| Paraguay 1938 | 11 | points | 5 (3 scored) | none | 2 void (abandoned; award revoked, no score printed) + 1 continuation; no champion label |
| Paraguay 1939 | 10 | top five points only | none | none | clubs 6-10 listed without number |
| Paraguay 1940 | 11 | points | none | none | Olimpia/Atlantida points footnote |
| Peru 1936 | none | none | none | none | no tournament (Olympic Games, RSSSF) |
| Peru 1937 | 10 | full | 45 (45) | 10/10 | 2 matchdays without per-match dates |
| Peru 1938 | 9 | full | 36 (36) + 1 playoff | 9/9 | matchday 6 without per-match dates |
| Peru 1939 | 8 | full | 56 (56) | 8/8 | 2 matchdays without per-match dates |
| Peru 1940 | 8 | full (es Wikipedia) | 56 (56) | 7/8 (exception: Sport Boys GA 23 printed v 26 rows; RSSSF prints different lines for Chalaco and Sport Boys) | 6 matchdays without per-match dates; promotion liguilla not staged |

New clubs (not merged on names): `telmo-carbajo-lima`, `sportivo-melgar` (not foot-ball-club-melgar), `progresista-apurimac-lima`, `atletico-cordoba-lima`, `metropolitano-santiago`, `santiago-national-juventus` (merger club, not santiago-national), `gimnastico-administracion-del-puerto-valparaiso`. Existing ids used as printed: `santiago-morning` (1936 on, RSSSF: merged Santiago + Morning Star; 1935's `santiago-fc-santiago` not merged), `ferroviarios-valparaiso` ("Valparaiso Ferroviarios"), `vina-del-mar-valparaiso`, `sucre-fbc-lima`.

Note for the fold: `seasons/1931..1935/season.json` on `research` carry no Peru edition or calendar although R-852 staged Peru 1931-35 (and Peru/Bolivia/Venezuela entries); the R-852 fold did not bring them in.

## Fold (R-857, 2026-12-05)
- `incoming/R-857/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
