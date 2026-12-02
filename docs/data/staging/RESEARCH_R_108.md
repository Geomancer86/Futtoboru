# R-108: Spain 1921-1929 (Copa del Rey finals 1921-28, regional champions, professionalism and the first La Liga, internationals, births)

Validated: `python tools/data/staging.py validate --incoming R-108` -> 0 errors.
Counts: people 114 new (40 with births from Wikidata, rest 1865 placeholders; 9 men printed by surname or nickname only), clubs 3 new (athletic-club-de-madrid, cd-europa, racing-santander), grounds 8 new, events 117 new (10 Copa finals incl. the two 1928 replays, 4 ground events, 6 professionalism/league events, 27 Spain internationals 1921-29, 70 regional-champion events), squads in `seasons/1921` ... `1929` (8 Copa years with both finals XIs, 1928 as the union of the three line-ups; 1929 lists only men the league page names).

## Sources (normal fetch only; no bot check or refusal met)
es.wikipedia: "Copa del Rey de Fútbol 1921" ... "1928" (final XIs, coaches, referees, rounds), "Primera División de España 1928-29" (table, grounds, firsts, top scorers, play-off), "Primera División de España" (history, the ten clubs), "Real Federación Española de Fútbol" (30 June 1926 professional regulation), "Camp de Les Corts", "Estadio de Chamartín", "Club Atlético de Madrid", Campeonato Regional Centro / Sur / de Galicia / de Vizcaya / de Guipúzcoa / de Aragón / de Valencia, "Campeonato de Cataluña de fútbol". en.wikipedia: "1929 La Liga", "Spain national football team results (1920-1939)" (all matches, scorers, 1929 attendances and referees), club pages of Atlético, Racing, Europa. Births: Wikidata SPARQL (query.wikidata.org through the fetch tool), exact Spanish label + footballer + club in his club list, cited with the Wikidata item and es article.
Dead (404): es "Anexo:Partidos de la selección ..." variants, en "England national football team results (1920-1939)", es Estadio Metropolitano (several titles), es "Profesionalismo en el fútbol español", es "Campeonato Regional de Valencia/Levante" (the Valencia page worked under another title), Atlético "historia" page.

## Copa XIs
1921 Athletic 4-1 Athletic de Madrid (San Mamés); 1922 Barcelona 5-1 Real Unión (Vigo); 1923 Athletic 1-0 Europa (Les Corts); 1924 Real Unión 1-0 Real Madrid (Atocha); 1925 Barcelona 2-0 Arenas (Seville); 1926 Barcelona 3-2 Athletic de Madrid aet (Valencia); 1927 Real Unión 1-0 Arenas aet (Zaragoza); 1928 Barcelona 1-1 Real Sociedad, replay 1-1 aet, second replay 3-1 (Santander, 20 May, 22 May, 29 June). Both XIs of every match are in the event notes; squads carry the finals XIs per calendar year (1928: union of the three line-ups, Platko/Llorens, Sagi-Barba/Parera, Castillo/Bosch, Kiriki/Ilundain varying). Notes:
- Copa 1921 semi-final for Athletic Club is not in the page extract read (only Real Unión v Athletic de Madrid); the page says the 1-2 May Athletic-Sevilla matches were friendlies.
- 1926 page quarter-final Español v Athletic de Madrid prints 6-1 and 0-2 yet a play-off (2-3): kept as printed.
- Same man under one id: "Emery II" = Antonio Emery (1924, 1927; the older Román Emery of 1922 is `roman-emery-1902`); P. Echeveste (scorer 1927) = José Echeveste; Monchín = Ramón Triana; Travieso = Manuel López; Yermo = José María Yermo Solaegui. "Crepúsculo Sesúmaga" (Arenas 1927) is kept as a nickname-only id apart from Fidel and Félix Sesúmaga. 1928 "Sagi-Barba" = Emilio Sagi Barba.
- Unsure id pairs not merged: Jesús Izaguirre (Real Sociedad 1928, born 1906) vs `silverio-izaguirre-1898` (Olympic 1920 squad); Antonio Arrillaga (born 1900) vs `domingo-arrillaga-1865`; surname-only Arnau, Just, Rivero (Athletic 1921), Beguiristaín, Villavaso, Loredo, Cladera, Prat.
- Births rejected on a club mismatch or ambiguity: Manuel López (wrong namesakes), Manuel Vidal, Pedro Serra, José Carlos Castillo (a 1992 Guatemalan), Cándido Martínez, José María Muñagorri, Juan Pablo Barrero (items with no club); Quesada (1 June vs 1 July 1902) and Ángel Arocha (23 vs 24 June 1907) are year-only.

## Regional championships 1920-21 to 1928-29 (events dated 31 Dec of the end year, dateCertainty year)
Catalonia: Barcelona 1921, 1922, Europa 1923, Barcelona 1924-28, Español 1929 (runners-up not on the es page). Centro: Athletic de Madrid 1921, 1925, 1928; Real Madrid 1922-24, 1926, 1927, 1929. Vizcaya (page starts 1922-23): Athletic 1923, 1924, 1926, 1928, 1929; Arenas 1925, 1927; 1921 and 1922 champions not on the page, so no events. Guipúzcoa: Real Unión (RUC Irún) 1921, 1922, 1924, 1926, 1928; Real Sociedad 1923, 1925, 1927, 1929. Sur: Sevilla every year but Betis 1928 (1922: Betis excluded for not appearing for the final, runner-up Español FC). Galicia: Fortuna 1921-22, Vigo 1923, Celta 1924-26, Deportivo 1927-28, Racing Ferrol 1929. Valencia: Gimnástico 1921 and 1924, España de Valencia 1922, Valencia 1923, 1925-27, Levante 1928, Castellón 1929. Aragón: Iberia 1921 (unofficial), Unión Deportiva 1922 (unofficial), Iberia 1923, 1926-29, Stadium 1924-25. Event ids reuse the 1920 pattern (`press-<year>-campeonato-regional-...`); the Catalonia ids keep `campionat-de-catalunya`.

## Professionalism and La Liga
- 30 June 1926: the clubs approved the first Reglamento del Fútbol Profesional Español (RFEF es page). No other 1926 source read; the Primera and 1929 pages do not mention it.
- 1927-28 attempts failed (Liga Española de Foot-ball, then Torneo de Campeones and Liga Máxima); José María Acha (Arenas) first proposed a national league in April 1928; assembly of 23 November 1928 in Madrid approved the 10-club First Division. Ten clubs: Athletic, Arenas, Real Madrid, Real Sociedad, Barcelona, Real Unión (six Copa winners), Athletic de Madrid, Español, Europa (finalists), Racing de Santander (qualifying tournament over Valencia, Betis, Sevilla).
- First season 10 February to 30 June 1929, Barcelona champions 25 points. Table and conflicts in the event note: en.wikipedia has Athletic 47-34 and Arenas 33-43 where es has 43-33 and 32-39, and credits the title to the last-round 4-1 over Real Unión, es to the win over Arenas. Pichichi: Bienzobas 17 by the match reports, 14 on Marca's list. Zamora (Español) the best goalkeeper, 24 goals in 15 matches. Only matchday 1, 2 and six later results were read; no full fixture list and no line-ups.
- Grounds: Les Corts opened 20 May 1922 (closed June 1925 after the anthem whistling), Metropolitano 13 May 1923, Chamartín 17 May 1924; 1929 homes Ibaiondo, San Mamés, Metropolitano, Les Corts, Sarrià, Guinardó, Sardinero, Chamartín, Atocha, Gal (five of these named only).

## Internationals 1920-29
All 32 matches of the en.wikipedia list are covered: the five 1920 Olympic matches were staged by R-87; this batch adds the 27 of 1921-29 (including the 1924 and 1928 Olympics and 4-3 v England, 15 May 1929, Metropolitano, 45,000). The page has no line-ups, so there are no international XIs (squads only for men on Copa XIs); the 1929 matches' scorers (Rubio, Lazcano, Goiburu, Padrón, Bienzobas) have people records only where they appear in staged squads (Rubio, Lazcano, Bienzobas). Opponent country slugs (england, belgium, portugal, france, italy, austria, switzerland, hungary, mexico) are accepted by the validator.

## Gaps and next
1. Copa del Rey 1921-28 quarter/semi-final XIs; full 1928-29 Liga fixture list and squads (en/es season pages per club, RSSSF); more first names for surname-only men (Rivero, Beguiristaín, Villavaso, Arnau, Just, Loredo, Cladera, Prat) and births for the ~70 placeholders (Basque and Catalan pages other than es Wikipedia: athletic-club.eus, FCBarcelona.cat were not tried).
2. Spain line-ups of the 1924 and 1928 Olympic matches and the 1920s friendlies (the es "selección" season pages 404; try es/en Olympic squads pages, eu-football.info, BDFutbol).
3. Segunda División 1929 (Sevilla champions) and the Copa del Rey 1929 (Español); regional champions 1920-21 / 1921-22 for Vizcaya.

## Fold (R-108, 2026-12-02)
- `incoming/R-108/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 116 new, 0 identical, 1 differing, 0 squads unioned
- `grounds.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 114 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1922/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - era/events.json: `press-1925-0614-spain-italy` differs from the top-level record (top-level kept, sources/notes merged)
