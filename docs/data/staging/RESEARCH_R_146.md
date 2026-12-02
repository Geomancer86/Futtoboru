# R-146: Western Europe 1935-36 to 1949-50 (France, Netherlands, Belgium)

Validated: `python tools/data/staging.py validate --incoming R-146` -> 0 errors.

## Counts
- events 161 (all `press`, news-only): 9 French Division 1 seasons with full tables, 6 wartime championship lines (1939-45), 16 Coupe de France finals 1936-50 (the 1943 replay as its own event) with XIs and coaches, 13 Dutch championship-round seasons with tables (plus the unplayed 1944-45), 10 KNVB Cup finals (plus the unplayed spans), 12 Belgian champions (plus the unplayed seasons and the Belgian Cup note), 4 club events (Lille OSC formed, Bordeaux professional, CO Roubaix-Tourcoing formed, Stade Chaban-Delmas opened), 87 internationals of France, Belgium and the Netherlands.
- clubs 14 (Lille OSC, Reims, CO Roubaix-Tourcoing, Bordeaux, Lens, Metz, FCO Charleville; Anderlecht, KV Mechelen; ADO Den Haag, De Volewijckers, BVV Den Bosch, Limburgia, SVV), en + es histories for 13; grounds 4 (Henri-Jooris, Amedee-Prouvost, Chaban-Delmas, Felix-Bollaert); people 196 (55 placeholders: no Wikidata match or ambiguous); squads 14 seasons (final XIs only, 29 of 224 men reused from staging).
- Division 1 tables were checked in code: W+D+L = played, 2W+D = points, goals for = goals against (all 9 pass). The Dutch 1948-49 round table as printed on the page has goals for 120 and against 117 (noted in the event).

## Sources read (fetch tool, no bot check or refusal)
en Wikipedia: season pages 1935-36 to 1938-39 and 1945-46 to 1949-50 French Division 1, List of Coupe de France finals, Coupe de France, Ligue 1, List of Dutch football champions, KNVB Cup, Belgian First Division A, Belgian Cup, 14 Netherlands Football League Championship season pages 1935-36 to 1949-50, 12 Belgian First Division season pages, France national football team results (1940-1959), club pages (Lille OSC, Stade de Reims, CO Roubaix-Tourcoing, FC Girondins de Bordeaux, RC Lens, FC Metz, R.S.C. Anderlecht, K.V. Mechelen, ADO Den Haag, De Volewijckers, FC Den Bosch, SV Limburgia, SVV Schiedam), grounds (Stade Henri-Jooris, Stade Amedee-Prouvost, Stade Chaban-Delmas, Matmut Atlantique). fr Wikipedia: the 15 Coupe de France season pages 1935-36 to 1949-50 (XIs, scorers, coaches, referees), championship pages 1939-40 to 1944-45, "Equipe de France de football en" 1936-39, "Equipe de Belgique de football en" 1935-40 and 1945-50. nl Wikipedia: Lijst van voetbalinterlands Belgie - Nederland (mannen). Wikidata SPARQL (exact en label + footballer occupation, 4 batches under 2,000 characters; each man's age at his first final had to fit 15-42 years).
Dead (404): en Belgium and Netherlands national team results pages, nl Lijst van voetbalinterlands Nederland (mannen), fr Equipe des Pays-Bas de football en 1936, fr "Championnat de France de football pendant la Seconde Guerre mondiale", fr Palmares.

## Conflicts and unsure
- Attendances: 1936 final 39,275 (fr text) v 39,725; 1937 39,520 v 39,538; 1938 33,084 v 33,044; 1942 44,654 v 40,000 (en list); 1943 first match 32,005 v 32,500. Both printed in the events.
- Dates: staged `press-1939-0520-france-v-wales` (fr page: 21 May 1939) and `press-1949-0523-belgium-v-wales` (fr Belgium page: 22 May 1949) differ from the pages read; the staged events were not changed. NL v BEL 1948: fr page 18 April, nl list 8 April 1948 (18 April staged).
- 1950 final: the fr page does not label the lineups or coaches; the XI with both scorers is taken as Reims.
- Name pairs: `Jose Perez` (Racing 1939) reused staged `jose-perez-1897` (uruguay) on the same name only; `Henri Conchy` (1938) and `Max Conchy` (1940) are separate ids and may be one man; `Paco Mateo` (Strasbourg 1947) = `Francisco Mateo` (Girondins 1943), same Wikidata item Q3360256; `Frederick Kennedy` = Wikidata `Fred Kennedy` (1902) taken on name alone; `Jean Mathieu` (Sete 1942) and `Jean Mathieu` (Nancy 1944) share one id from a single Wikidata row, which may be only one of the two men; Lucien Rue (Wikidata 1953) rejected.
- Wikidata holds two birth dates for Camille Malvy, Nicolas Hibst, Emile Zermani, Andre Jacowski, Charles Heine; same-year pairs are year-only (Hibst), different years are placeholders.
- Country on new people is the country of their club career, not nationality (the pages do not print it).
- Bordeaux: the page names Benito Diaz (1937-42) as first manager although the coach table starts earlier; it also says the 1949-50 title came in the club's first first-division season, which contradicts the 1945-47 tables staged here, so that remark was not used.

## Gaps
- No Belgian or Dutch XIs (the year pages print scorers only); no France XIs 1936-50 for internationals (year pages print scorers, not lineups). Dutch internationals against other nations 1935-50 and the 1938 World Cup squad pages were not re-read; only Netherlands v France/Belgium are staged.
- No Division 1 squads, no coaches as people, no Belgian/Dutch top scorers, no Coupe de France rounds before the final, no 1943 replay XI beyond the one change.
- Belgian first division pages print no top scorer; only the Anderlecht page names Mermans.
- 1939-40 Sud final (Bordeaux 3-0 Nice at Sete) and the claim that Nice later won on paper rest on a page with a citation-needed tag.

## Next
1. Dutch national team 1935-50 (nl "Nederlands voetbalelftal" year pages or the KNVB archive) with XIs, plus the Dutch and Belgian clubs' histories for Ajax/Feyenoord post-war and Beerschot/Daring/Lierse 1935-45.
2. French Division 1 squads 1945-50 from club pages and the French wartime federal teams' rosters; Division 2 champions and promotions.
3. Coupe de France earlier rounds and the Dutch/Belgian cup finals with XIs where fr/nl Wikipedia season pages print them.

## Fold (R-146, 2026-12-02)
- `incoming/R-146/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 157 new, 0 identical, 4 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 196 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1935-36/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936-37/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1937-38/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938-39/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1939-40/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1940-41/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1941-42/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1942-43/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1944-45/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1945-46/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1946-47/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1947-48/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948-49/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1949-50/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - era/events.json: `press-1937-0321-germany-v-france` differs from the top-level record (top-level kept, sources/notes merged)
  - era/events.json: `press-1937-0425-germany-v-belgium` differs from the top-level record (top-level kept, sources/notes merged)
  - era/events.json: `press-1937-0523-france-v-ireland` differs from the top-level record (top-level kept, sources/notes merged)
  - era/events.json: `press-1939-0129-belgium-v-germany` differs from the top-level record (top-level kept, sources/notes merged)
