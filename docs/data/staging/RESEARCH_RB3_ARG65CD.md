# RB3-ARG65CD: Primera C and Primera D (third and fourth level), Argentina 1965 and 1966

## Sources
- https://www.rsssf.org/tablesa/arg65.html (1965 First Level page; also prints Primera C and D tables, last updated 23 Nov 2017) and
  https://www.rsssf.org/tablesa/arg66.html (1966): fetched with plain GET (HTTP 200). RSSSF prints **no results** for the lower levels:
  1965 gives Primera C as final positions + points only, Primera D as two zone tables (points) + final group + the 3-match playoff.
  arg66 prints **nothing** for Primera C or D. `arg2-65.html` / `arg2-66.html` are the Primera B pages (not this batch).
- es Wikipedia season articles (plain GET with an honest UA, HTTP 200), parsed from the raw HTML with scripts (`.scratch/`, untracked):
  - https://es.wikipedia.org/wiki/Campeonato_de_Primera_División_C_1965_(Argentina) and `..._1966_(Argentina)`
  - https://es.wikipedia.org/wiki/Campeonato_de_División_Superior_de_Fútbol_Aficionado_1965 and `..._1966` (the 4th level; the
    article body calls it "Campeonato de Primera Aficionados" / Primera D; develop already cites these URLs).
  Every score, date and venue below is what the page prints. Each article cites Yametti, *El libro de la C* (CIHF, 2021) and
  "Memoria y Balance 1965" (Biblioteca del Futbol Argentino). Confidence: medium-high (one printed source per result row; every
  table re-summed, see below).

## Files (all in this folder; shape = develop `results_1966_argentina-b.csv` plus venue, stage, round, note)
| File | Rows |
|---|---|
| results_1965_argentina-c.csv / results_1966_argentina-c.csv | 306 / 306 (34 rounds x 9, stage `league`) |
| results_1965_argentina-d.csv | 228 (Zona Sur 110, Zona Norte 90, Octogonal 28) |
| results_1966_argentina-d.csv | 248 (Zona Sur 110, Zona Norte 110, Octogonal 28) |
| results_1965_argentina-d_playoff.csv | 3 (title playoff, with scorers and referees in `note`) |
| league_table_1965_argentina-d-zona-sur.csv / -zona-norte.csv | 11 / 10 |
| league_table_1966_argentina-d-zona-sur.csv / -zona-norte.csv | 11 / 11 |
| league_table_1965_argentina-d_playoff.csv | 3 |
Venue is the column the page prints (often the home club's own name = its own ground, kept as printed). `attendance` empty (not printed).
Dates complete (day + month on the page, year from the season). No new C tables and no octogonal tables: develop's
`league_table_196[56]_argentina-c.csv` and `-d.csv` (Torneo Octogonal) were re-summed from my results and match exactly.

## Verification
- Primera C 1965: re-sum of 306 results = develop table = page table, 18/18 clubs, 0 mismatches. RSSSF 1965 C: same points
  for all 18 clubs; RSSSF orders Fenix 3rd and Colegiales 4th (both 47, no goals printed), develop/Wikipedia has Colegiales 3rd
  (goal difference 29 v 22). Not changed.
- Primera C 1966: page table = develop table. Re-sum differs for two clubs only because of one awarded match (below).
- Primera D Octogonal 1965 and 1966, and the 1965 playoff table: re-sum = develop = page, 0 mismatches.
- Primera D zone tables: written **as the page prints them**; the re-sum of printed scores differs only through awarded matches.

## Awarded matches (printed "GP - PP" = won / lost on points, no score), kept as rows with empty goals and a note
- C 1966 round 25, 24 Sep 1966: Sacachispas v Liniers, awarded to Liniers. The page table (and develop) gives Sacachispas +2 GF
  and Liniers +2 GA beyond the 305 printed scores, i.e. the table kept goals of a match whose score is not printed; not staged
  as a row score (never inferred).
- D 1965 Zona Sur r4 (30 May) Victoriano Arenas GP v Juventud de Bernal; Zona Norte r4 (5 Jun) Ferrocarril Midland GP v Ituzaingo;
  Zona Norte r5 (12 Jun) Ituzaingo PP v Defensores de Corrientes. The page tables also carry unprinted pitch goals for these.
- D 1966 Zona Sur r7 (11 Jun) Deportivo Paraguayo PP v General San Martin; Zona Norte r17 (10 Sep) Central Argentino GP v Ituzaingo.
  For the last one the page table does **not** count the match at all (Central Argentino 19 played, 27 pts; Ituzaingo 19, 11 pts)
  while the other zone clubs have 20; its zone table here is as printed. Central Argentino still ranks 4th on 27 with Centro
  Espanol, and the top four are the same either way.

## Results in one line
- Primera C 1965: Almirante Brown champion (54 pts), promoted to Primera B; no relegation. The page says a Torneo Reducido gave a second
  promotion to "reducido1" (a broken wikilink, club name not printed, no matches printed): gap.
- Primera C 1966: Estudiantes (BA) champion, the only promotion; the page infobox prints "Descenso(s): No hubo" (no relegation). General Mitre (promoted from D 1965) and Almirante Brown (to B) move as printed.
- Primera D 1965: Zonas of 11 and 10; top 4 each to an Octogonal (7 rounds); Centro Espanol, General Mitre and Piraña tied on 11, title
  playoff 11, 18, 23 Dec 1965: Mitre 3-0 Centro Espanol, Piraña 4-2 Centro Espanol, Mitre 3-2 Piraña. General Mitre champion, promoted to Primera C.
  Atlas and Luz y Fuerza newly affiliated; Muñiz and Pilar disaffiliated before the 1965 start (Pilar is back in 1966).
- Primera D 1966: two zones of 11; Octogonal 7 rounds, Luz y Fuerza champion (promoted), Ferrocarril Midland second.
- RSSSF Primera D 1965 zone points differ from the page for 5 clubs (RSSSF: Gral San Martin 14, Juventud de Bernal 14, Defensores de
  Almagro 13; Midland 25, Ituzaingo 18, Defensores de Corrientes 17, 9 de Julio 1, vs page 13/14/14, 27, 16, 15, 3). The awarded
  matches above are the likely cause but neither page says so; both are staged as printed, the page one in the tables.

## Ids
All reused: develop CSV ids and the `season-1965` pack ids. `club-atletico-acassuso` used for "Acassuso" (staging also has
`sportivo-acassuso`, an R-853 1933 name with no link; not identified). `club-atletico-defensores-unidos` for "Defensores Unidos"
(1966; also appears in develop's 1966 D table). No `-ar-unresolved` ids were needed.

## Gaps
- No line-ups, squads or men: neither RSSSF nor the Wikipedia articles print any (only the playoff scorers, stored in `note`).
- Torneo Reducido of Primera C 1965 (winner, matches) not printed.
- D 1966: no playoff. D relegation: none (no lower level).
- Attendances, referees (except the 1965 playoff) not printed.
- `validate_staging.py` not run: no JSON staged.

## Next ideas
1. Yametti, *El libro de la C* / CIHF (print) or Biblioteca del Futbol Argentino "Memoria y Balance 1965/1966" for the Reducido and awarded match scores.
2. Primera C/D 1967-1970 in the same shape (es Wikipedia season articles, same tables) to extend the lower-league series.
3. Scorers (Primera C 1965 top scorers: J.C. Pizarro 29 Colegiales, H. Onzari and J.J. Valiente 23, printed on the 1965 page) as people/squad notes.

## Fold (RB3-ARG65CD, 2026-12-09)
- `incoming/RB3-ARG65CD/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
