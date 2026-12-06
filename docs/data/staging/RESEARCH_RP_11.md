# RP-11: Argentina Primera C + Primera D (Primera Aficionados) 1965 + 1966

Sources: es Wikipedia "Campeonato de Primera División C 1965 / 1966 (Argentina)" and "Campeonato de División Superior de
Fútbol Aficionado 1965 / 1966" (titles found via "Primera D (Argentina)"; the 1965/66 Primera D links there are red links but
the pages exist). Read through a page-summarising fetch tool, not verbatim. RSSSF not read. Results not staged (not needed).
Competitions: new `argentine-primera-c` (level 3) and `argentine-primera-d` (level 4; the page says fourth tier until 1986).
**pack_ready.py LATAM_LEAGUES lines the PM must add**: `"argentine-primera-c": "_argentina-c"` and
`"argentine-primera-d": "_argentina-d"` (tools not edited).

Fold note: `seasons/1965/season.json` and `seasons/1966/season.json` are the full existing files plus two new editions each
(`argentine-primera-c-<Y>`, `argentine-primera-d-<Y>`); apply the editions by hand if the fold keeps the top-level file.

## Primera C
- 1965 (18 clubs, 34 fechas): table 18 rows, all balanced (W+D+L, 2W+D). Almirante Brown champions (promoted), Estudiantes (BA)
  second. Page also mentions a "reducido" winner and a second promotion, with a broken note marker and no club: not inferred.
- 1966 (18 clubs): General Mitre up from Primera D 1965 (Arsenal de Sarandi and Almirante Brown are not in the list); Estudiantes (BA)
  champions (promoted). Table 18 rows, balanced.
- Ids reused: club-almirante-brown, barracas-central, club-atletico-colegiales-argentina, deportivo-riestra,
  estudiantes-buenos-aires (Caseros). 13 new `-1965` ids: Arsenal de Llavallol, Brown de Adrogue, Comunicaciones, Defensores de
  Cambaceres, Fenix, Flandria, J.J. Urquiza, Leandro N. Alem, Liniers, Lujan, Porteño AC, Sacachispas, General Mitre (Sarandi).
  Sportivo Palermo (Villa Lynch) is a NEW id `sportivo-palermo-villa-lynch-1965`: the staged `sportivo-palermo-buenos-aires`
  (founded 1908 in Palermo, left the AFA 1984) may be the same club but the page does not say, so not merged (dedupe candidate).
  The staged `general-mitre-buenos-aires` (1921, disbanded) is not the Sarandi club.

## Primera D / Primera Aficionados
- 1965 (21 clubs): only the final-stage Torneo Octogonal (8 clubs) is printed as a table; staged as the table CSV with a note.
  Title playoff General Mitre 3-0 Centro Espanol, Pirana 4-2 Centro Espanol, General Mitre 3-2 Pirana (11/18/23 Dec); General
  Mitre champions (promoted to Primera C). No first-stage table on the page.
- 1966 (22 clubs, Zona Sur + Zona Norte of 11): Luz y Fuerza champions in the Octogonal (promoted). New: Defensores Unidos, Pilar.
  Zone tables (Pts PJ PG PE PP GF GC), as printed, not staged as CSV:
  Sur: Tristan Suarez 30 20 13 4 3 59 26; Luz y Fuerza 29 20 13 3 4 36 14; Pirana 28 20 12 4 4 44 24; La Paternal 26 20 10 6 4 39 23;
  Defensores de Almagro 26 20 12 2 6 38 25; General Lamadrid 20 20 9 2 9 23 25; Macabi 16 20 7 2 11 32 39; Victoriano Arenas 13 20 3 7
  10 23 44; Deportivo Paraguayo 13 20 4 5 11 37 48; General San Martin 10 20 4 2 14 25 62; Juventud de Bernal 9 20 3 3 14 29 55.
  Norte: Ferrocarril Midland 30 20 12 6 2 58 30; Defensores Unidos 28 20 13 2 5 48 27; Centro Espanol 27 20 11 5 4 46 28; Central
  Argentino 27 19 11 5 3 50 34; Juventud Unida 22 20 10 2 8 47 32; Acassuso 17 20 6 5 9 40 43; Pilar 16 20 4 8 8 31 41; Atlas 15 20
  6 3 11 24 41; Defensores de Corrientes 14 20 6 2 12 25 45; 9 de Julio 11 20 5 1 14 25 52; Ituzaingo 11 19 5 1 13 27 48.
  (Central Argentino and Ituzaingo show 19 played; two results print as "PP - GP" / "GP - PP", not numbers.)
- Ids reused: club-atletico-acassuso, club-atletico-ferrocarril-midland, club-atletico-defensores-unidos, club-tristan-suarez.
  New: 9 de Julio (Merlo), Atlas, Central Argentino, Centro Espanol, Defensores de Almagro, Defensores de Corrientes, Deportivo
  Paraguayo, General Lamadrid, General San Martin (Avellaneda), Ituzaingo, Juventud de Bernal, Juventud Unida, La Paternal, Luz y
  Fuerza, Macabi, Pilar, Pirana, Victoriano Arenas (18; General Mitre shared with Primera C). Total new clubs: 32.

Exceptions: none (`table_exceptions_RP-11.json` is `[]`); every printed row balances and goals for = goals against per table.

## Fold (RP-11, 2026-12-06)
- `incoming/RP-11/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
