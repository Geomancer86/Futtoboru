# R-243: South America league tables 1999-2002 and clubs

Validated: `python tools/data/staging.py validate --incoming R-243` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
es Wikipedia: Primera División de Chile 1999, 2000, 2001; Campeonato colombiano 1999, 2000, 2001; Campeonato Ecuatoriano de Fútbol 1999-2002; Campeonato Paraguayo de Fútbol 1999-2002; Campeonato Descentralizado 1999-2002 (Peru); Primera División de Bolivia 1999-2002; Primera División de Venezuela 1998-99, 1999-00, 2000-01, 2001-02 (the 2002-03 page was read and not staged: it ends in 2003). en Wikipedia: Uruguayan Primera División 1999-2002; 2002 Categoría Primera A season; 1999 Campeonato Carioca. pt Wikipedia: Campeonato Paulista de Futebol de 1999-2002; Campeonato Carioca de Futebol de 2000, 2001, 2002; Ituano Futebol Clube. es club pages: Cienciano, Deportivo Petare/Italia, Estudiantes de Mérida, Asociación Deportivo Pasto, Foot Ball Club Melgar, Club Cerro Corá. The fetch tool returns a model summary of each page, not raw text; the notes carry what the summaries printed, and where a summary said a table or detail was missing, it is missing here.
Dead (404): pt Campeonato Carioca de Futebol de 1999 (two title forms); es Primera División de Chile 2002, Campeonato colombiano 2002 (the en 2002 page was read), en 2002 Chilean Primera División and 2002 Primera División de Chile, es Campeonato Nacional de Primera División 2002 (Chile); es Primera División de Venezuela 1999-2000 (the 1999-00 form worked); es club pages Club Deportivo Olmedo, Club Social y Deportivo Olmedo, Club Deportivo Nacional Táchira, Club 12 de Octubre Football Club, Club Doce de Octubre.

## Counts (incoming/R-243)
- (1) 40 champion events in `era/events.json`, each with its tables checked in code (W+D+L=P, points = 3W+D, sum GF = sum GA; flags written as printed). None of these champion lines existed (grep by date and country), so no `staging_corrections` note rows were needed. Paulista 1999, 2000, 2001, 2002; Carioca 1999, 2000, 2001, 2002; Chile 1999, 2000, 2001; Colombia 1999, 2000, 2001, 2002 Apertura, 2002 Finalización; Uruguay 1999-2002; Ecuador 1999-2002; Paraguay 1999-2002; Peru 1999-2002; Bolivia 1999-2002; Venezuela 1998-99, 1999-00, 2000-01, 2001-02. About 180 tables.
- (2) 7 clubs (`ituano-futebol-clube`, `club-cienciano-cusco`, `deportivo-italia-caracas` (Italchacao era, early-name id), `estudiantes-de-merida`, `deportivo-pasto`, `foot-ball-club-melgar`, `cerro-cora`), 6 grounds, en + es histories for each and a pt history for Ituano.
- (3) not reached.

## Flags (as printed, not corrected)
- Rows that fail points = 3W+D are kept and flagged in each note: bonus or half points (Paraguay 1999 and 2000 second phases, Chile 1999 liguillas where goals and points run on from the regular season, Ecuador PB/PP adjustments), deductions (Peru 1999 Cienciano, 2002 Alianza Lima and Alianza Atlético; Bolivia 2002 Blooming; Uruguay 2001 Juventud and 2002 Peñarol with "3 points deducted?"), the Paulista 2001 penalty-shoot-out rule.
- Peru 2001 Apertura: Juan Aurich and Alianza Atlético appear with identical rows in the summary read (likely a fetch artefact), kept as printed.
- Carioca 2000: the page lists the first-leg scorers with Vasco and does not say which side each scorer belongs to; the lead contradicts the match box for the second leg. Colombia 1999: the second leg is dated 19 December in one place and 20 December in another (19 used). Paraguay 1999 Finalísima and Bolivia 1999 first leg: scorers without sides.
- Relegation/promotion lists inside several pages contradict each other (Chile 2000 and 2001, Colombia 1999-2001, Ecuador 2000, Paraguay 1999-2001, Peru 1999-2002, Bolivia 2002, Venezuela 1998-99); the notes name each candidate and resolve none.
- Date placeholders (`dateCertainty: year`, 31 December): Uruguay 1999-2002 (no date printed), Bolivia 2002, Venezuela 1999-00 and 2000-01. Season-end dates used where no deciding match is dated: Chile 1999-2001, Ecuador 2000-02, Peru 2000 and 2002 (Clausura end), Paulista 2002, Carioca 1999.

## Conflicts and unsure
- `Unión Atlético Táchira` (Venezuela 1998-99) is probably the staged `deportivo-tachira`, but no Táchira club page was read, so no link or alias was made.
- `Estudiantes FC` and `Estudiantes de Mérida` (Venezuela 2000-03) are printed in different forms on the pages read; no page says they are one name.
- `Deportivo Italchacao` is staged under its founding name `deportivo-italia-caracas`; the 1998-2006 name is in its nameHistory and notes.
- Ground coordinates, rents and first-president names were not read on any page that does not print them.

## Gaps (not reached)
- Chile 2002 (every page title tried 404), Carioca 1999 beyond the en page (its preliminary-phase tables are partial), Paulista 1999 first phase and second-phase groups 1-2 (not on the page).
- Clubs still without a staged id that the tables name (about 85): Bolivia: Atlético Pompeya, Destroyers, Iberoamericana, Independiente Petrolero, Mariscal Braun, Real Potosí, Real Santa Cruz, Unión Central. Brazil: Araçatuba, Cabofriense, Entrerriense, Friburguense, Inter de Limeira, Itaperuna, Matonense, Mogi Mirim, Rio Branco, Santo André, Serrano, União Barbarense, Volta Redonda. Chile: Cobresal, Deportes Iquique, Deportes Puerto Montt, O'Higgins, Provincial Osorno, Rangers (Chile). Colombia: Atlético Huila, Cortuluá, Deportes Tolima, Envigado, Real Cartagena. Ecuador: Audaz Octubrino, Delfín, LDU de Portoviejo, Olmedo, Técnico Universitario. Paraguay: 12 de Octubre, Deportivo Recoleta, Resistencia, San Lorenzo (Paraguay), Sport Colombia, Universal (Paraguay). Peru: Alianza Atlético, Coronel Bolognesi, Deportivo Pesquero/Wanka, UPAO/Sport Coopsol, Estudiantes de Medicina, IMI, Juan Aurich, Unión Minas. Uruguay: Frontera Rivera, Fénix, Huracán Buceo, Juventud Las Piedras, Paysandú Bella Vista, Plaza Colonia, Rentistas, Rocha, Tacuarembó, Villa Española, Central Español, Deportivo Maldonado (staged `maldonado-athletic-club` is an Argentine club of another time). Venezuela: Atlético El Vigía, Atlético Monagas/Monagas SC, Atlético Zamora, Carabobo, Deportivo Galicia, Internacional de Lara, Llaneros de Guanare, Nacional Táchira, Nueva Cádiz, Portuguesa (Venezuela), UD Lara, Zulianos. (The name check was a token match in the same country against staged and core names and aliases; it needs a human eye on the Peruvian and Venezuelan spellings.) Olmedo, Nacional Táchira and 12 de Octubre pages were 404.
- Brasileiro 2000 final-phase legs and the Argentine promedios 1999-2002: not reached.

## Next (ideas)
1. The remaining champions' and finalists' clubs above, from club pages (Olmedo, Nacional Táchira and 12 de Octubre with another page title or the en page).
2. Chile 2002 and Venezuela 2002-03 (ends 2003), Carioca 1999 from a pt page, Libertadores qualifiers' play-offs.
3. Brasileiro 2000 Copa João Havelange final phase and the Argentine promedios 1999-2002 (R-241's open item).

## Fold (R-243, 2026-12-02)
- `incoming/R-243/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
