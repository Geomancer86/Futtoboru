# R-177: South America 1963-66 (champions with tables, Copa América 1963, Copa Libertadores 1963-66, Taça Brasil, six club records)

## Sources read (fetch tool, no block)
es Wikipedia: Copa Libertadores 1963-66, Campeonato de Primera División 1963-66 (Argentina), Campeonato Uruguayo de Primera División 1963-66, Primera División de Chile 1963-66, Campeonato colombiano 1963-66, Campeonato Ecuatoriano de Fútbol 1963, 1964, 1965, 1966, Campeonato Sudamericano 1963, Jorge Wilstermann. pt Wikipedia: Campeonato Paulista 1963-66, Campeonato Carioca 1963-66, Taça Brasil 1963-66, Torneio Rio-São Paulo 1966, Bahia, Sport Recife, Náutico, Santa Cruz, Cruzeiro. en Wikipedia: Copa Libertadores 1963-66 and the four Finals pages (line-ups), 1963 South American Championship and its squads page (Peru's list was cut after 11 men), Peruvian Primera División 1963-65, 1966 Taça Brasil, lists of champions of Paraguay, Bolivia and Peru. Wikidata SPARQL (fetch tool, one batch under 2,000 characters, exact label + footballer, club list checked): 8 births used.
Dead (404, not retried): es Campeonato Paraguayo de Fútbol 1963-66 and five other Paraguay title spellings, en Paraguayan Primera División 1963-66, es Campeonato Profesional de Bolivia 1963/1966, es Liga de Fútbol Profesional Boliviano 1963, en/es Peru 1966 season pages, es Campeonato de Primera División de Chile (old titles), es Sud América (Montevideo) and Club Sud América. Skipped as briefed: the Intercontinental Cup 1963-66 and every 1966 World Cup match and qualifier. Not read: the last 243,000, 139,000, 169,000 and 192,000 characters of the pt Bahia, Sport, Náutico and Cruzeiro pages and similar tails of the en list pages; RSSSF; club pages of the clubs in the list below.

## Counts (incoming/R-177)
- events 245: Copa Libertadores 1963-66 = 156 group, preliminary, semi-final and play-off matches (scores and venues for every tie; scorers, referees and attendance only where the page prints them: semi-finals and play-offs), 10 final matches with both XIs and coaches (1963 x2, 1964 x2, 1965 x3, 1966 x3) and 4 champion events with the recomputed group tables, 21 Copa América 1963 matches (every match, scorers, referee, attendance; no XIs printed on any page read) + 1 tournament event with the table recomputed from the results (equal to the printed table), league champion events: Argentina 1963-66, Uruguay 1963-66, Paulista 1963-66, Carioca 1963-66, Torneio Rio-São Paulo 1966, Chile 1963-66, Peru 1963-66, Colombia 1963-66, Ecuador 1963-66, Paraguay 1963-66 and Bolivia 1963-66 (champion lists only), 45 league and Taça Brasil champion events in all, plus 8 Taça Brasil final matches (XIs where printed: 1963 second leg, 1965 both legs).
- people 170: 96 with births printed on the squads page (Copa América 1963) or from Wikidata (8), the rest placeholders (1865) for men printed only in XIs or with no birth on the squads page. 
- clubs 6 with en + es + pt histories: Bahia, Sport Recife, Náutico, Santa Cruz, Cruzeiro, Jorge Wilstermann. No grounds (no page with coordinates was read).
- squads: 1963 (43 clubs: Copa América men by club + XI men), 1964 (2), 1965 (4), 1966 (2).

## Checks in code
League tables (W+D+L = P, points by 2-1-0, goals for = against, wins = losses): clean for Argentina 1963-66, Uruguay 1963-66, Paulista 1964-66, Carioca 1965-66, Rio-São Paulo 1966, Chile 1963-66, Colombia 1963-66, Ecuador 1963, 1965, 1966, Peru 1964-65 (partial tables). Flags (printed figures kept in the event notes): Carioca 1963 Portuguesa prints V 14 with P 24 and 15 points (fits V 4, D 13, same row); Carioca 1964 goals for 418 v against 428; Peru 1963 goals for 262 v against 264; the Ecuador 1964 Deportivo Quito row prints GF 0 GA 2 for two wins (kept). Copa América 1963 table and all 14 Libertadores group tables 1963-66 recomputed from the printed results: all equal to the printed tables (awarded matches handled: Botafogo v Millonarios 1963, Millonarios v Independiente 1964, Galicia v Peñarol 1965).

## Conflicts and unsure
- Libertadores 1963 first leg: 4 September (es, infobox) v 3 September (en finals page); attendance 63,376 v 100,000; Coutinho 19' (es) v 2' (en). Second leg attendance 69,482 (es) v 50,000 (en). Boca's Orlando is a substitute in the first leg and a starter in the second on the en finals page (a Brazilian defender's name; unsure) and Marzolini is absent in the second: kept as printed. Staged `orlando-1865` (Argentina, the team) and `orlando-1865-2` (Brazil, Santos 1965) are separate placeholders.
- Libertadores 1964 final: Mario Rodríguez's goal at 35' (es) v 31' (en); the en page prints the line-ups under swapped club headings (assigned by nationality and coach) and "Emilio Alvarez" and "Eliseo Álvarez" both in Nacional's XI. 1964 preliminary round: the page's table is garbled (aggregate 2-1 for Deportivo Italia; second-leg home side not printed).
- Libertadores 1965 play-off: attendance 47,589 (es) v 40,000 (en), own goal and Mura minutes differ by one. 1966 final: dates 14 May (es) v 12 May (en); attendances 46,041 / 99,739 / 40,240 (es) v 49,000 / 60,000 / 39,000 (en); the River Plate line-ups of the en page are under mismatched headings and the second leg lists "Jorge Solari" twice (only ten distinct names staged); Spencer 65'/101' v 67'/103'.
- Copa América 1963: scorer minutes differ between es and en for five matches (noted in the events); the es page's last 8,000 characters and the en squads page's Peru list after 11 men (Peru's 22-man squad incomplete) were not read. Peru's Gallardo goal minutes differ.
- Paulista 1963: no table on the page (champion Palmeiras, title game 3-0 Noroeste on 11 December, 17 December match also listed). Pelé's 1965 goal totals (34 v 49) and Toninho Guerreiro's 1966 (24 v 27) contradict inside their pages. Taça Brasil quarter-finals and semi-finals 1963-65 not read reliably (garbled brackets): not staged; 1966 semi-finals as printed without legs; no dates printed. 1966 Taça final first leg staged at 30 November (en), no minutes for the Cruzeiro goals.
- Relegations: several pages name different clubs in the infobox and the relegation table (Uruguay 1963-65, Chile 1963-65): both written into the notes.
- Unsure id pairs (one man = one id): `geraldino-1940` (Copa América squad, Cruzeiro, born 11 January 1940) is also used for the Santos defender Geraldino of the 1963 Libertadores final because a staged man of that name already existed: probably one man but the pages do not say; the 1963 final XI reuses the existing staged `geraldino-1940` (same name, Brazil). Mononyms of Santos, Bahia and Vasco (Mauro, Dalmo, Lima, Calvet, Nadinho, Hélio, Mário, Gainete, Célio, Caxias...) are placeholders; Roberto/Joel/Orlando (Brazil) had several staged namesakes and got new placeholders. Juan Joya, Alberto Spencer, Roberto Matosas, Luis Cubilla and Alcides Silveira reuse existing ids of other countries (nationality v team).
- Wikidata: Jorge Solari has two entities (born 1941-11-11 and 1943-11-11, both with River Plate): left as a placeholder. Not found under the printed label: Pedro Rocha, Julio Abbadie, Raúl Savoy, José Sasía and others, so their births stay placeholders; the Brazilian mononyms were not queried.

## Gaps
Paraguay 1963-66, Bolivia 1963-66 and Peru 1966 tables (pages dead); Paulista 1963 table; Taça Brasil 1963-65 knockout rounds; Libertadores 1963-66 group scorers/referees; Copa América 1963 line-ups and the rest of Peru's squad; Sud América (Montevideo) and Santa Cruz-era grounds; Chile/Paraguay club records; Copa Libertadores 1964 Venezuelan clubs (Deportivo Italia, Lara, Galicia) and Ecuador's Everest and 9 de Octubre have no staged club record.

## Next (ideas)
1. Paraguay and Bolivia 1963-66 from RSSSF-based pages (try the en "1964 Paraguayan Primera División"-style titles in another form, or pt/es list pages) and Peru 1966; Paulista 1963 table.
2. Club records and es/pt histories for Everest, 9 de Octubre, Deportivo Italia, Lara, Deportivo Galicia, Sud América, Deportivo Municipal (La Paz), Aurora's neighbours, 31 de Octubre, Chaco Petrolero; births for the Brazilian mononyms through pt Wikipedia.
3. Copa América 1963 squads of the missing Peru men, the Libertadores 1963-66 group scorers (RSSSF), the 1966-67 Argentina-Uruguay-Brazil internationals.

## Fold (R-177, 2026-12-02)
- `incoming/R-177/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 245 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 165 new, 0 identical, 5 differing, 0 squads unioned
- `seasons/1963/squads.json`: 43 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1964/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1966/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `miguel-angel-santoro-1942` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `osvaldo-mura-1942` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `raul-bernao-1941` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-ferreiro-1935` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `mario-rodriguez-1937` differs from the top-level record (top-level kept, sources/notes merged)
