# R-379: South American second divisions 2026 (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org; es.wikipedia.org for Paraguay, Ecuador and Bolivia). No bot check or refusal met; text on fetched pages treated as data. Pages came through the fetch tool's small summariser (windows of 100,000 characters via `offset`), so every figure is `unverified`. Titles found through the wiki search API (prefixsearch; where it returned nothing, `list=search` on es.wikipedia.org). Events only (`incoming/R-379/era/events.json`, 11 `press` news events, effects empty); no people, clubs or squads. Tables typed into scratch files (`.scratch/`, untracked) and checked in code: P = W+D+L, 3W+D less printed deductions (or plus printed bonus) = points, points in order; GF sum = GA sum and wins = losses on full leagues and self-contained groups. Zone tables (Argentina), carry-over tables (Ecuador promotion and relegation groups) and the Colombian aggregate: first three checks only. All typed tables (27 league, group and carry-over tables plus 33 Bolivian group tables) agreed. 2026 second-tier South American events were not staged before (grep of era/events.json).

## Staged (one event each)
Brazil Série B 2026 (champions Novorizontino; the two play-off ties) and Série C final (Maringá v Ferroviária); Argentina Primera Nacional (Godoy Cruz champions, both zones, final, Reducido so far; UNFINISHED); Uruguay Segunda División (Plaza Colonia; play-off final second leg 5 Dec pending; UNFINISHED); Colombia Primera B (Envigado Torneo I, Deportes Quindío Torneo II and promoted; second place play-off 4 and 8 Dec pending; UNFINISHED); Chile (Cobreloa champions and promoted; liguilla semi-finals pending; UNFINISHED); Paraguay División Intermedia (Deportivo Santaní; finished); Peru Liga 2 (final second leg 6 Dec pending; UNFINISHED); Ecuador Serie B (Atlético Rojiblanco; finished); Bolivia Copa Simón Bolívar (all group and quadrangular tables; knockout not printed; UNFINISHED); Venezuela Liga FUTVE 2 (final second leg 6 Dec pending; UNFINISHED).

## Defects and gaps (left as printed)
- Brazil Série B: top scorer and last-matchday date not printed; event dated by the last play-off match. Série C: league table and semi-finals not printed in the text read.
- Argentina: the 'bsr' marks are not explained; Madryn v Atlanta first-leg details not printed; page current to 2 Dec.
- Uruguay: the top-scorer list is garbled on the page.
- Colombia: semi-final group match grids and top-scorer rows beyond the first few not staged.
- Chile: page title 2026 Primera B de Chile shows the article '2026 Liga de Ascenso'; Soccerway scorer list out of order.
- Paraguay: relegated clubs inconsistent on the page (lead names 3 de Noviembre, Tacuary, Fernando de la Mora; the 'abandonan' section names other clubs); averages table not found (read to character 300,000 of 326,418).
- Peru: no aggregates printed; table footers dated differently.
- Ecuador: the first summary placed Liga de Portoviejo ambiguously; a second read of the descent group places it 3rd with 43 points (not relegated).
- Bolivia: the Fase Final is not printed (placeholder champion); the rule moving quadrangular clubs into the Fase Grupal not read.
- Venezuela: penalty and aggregate figures of two quarter-finals are inconsistent on the page (left as printed).

## Clubs with no staged id (exact fold match absent; `remaining_clubs.py`, 60 names)
10 de Noviembre W.C.; 26 de Febrero; 3 de Noviembre; AFIZ; Acassuso; Amanecer; Astros de Pando; Barquisimeto; Benjamín Aceval; Bilbao Rioja; C.D. Filadelfia; C.D. Kivón (Kivón); C.D. Pucarani; Chaco F.C. Pando; Ciudad N.S.C. Academia F.C.; Cuenca Juniors; Deportivo A y B; Deportivo Escara; Deportivo FATIC; Deportivo Miranda; Deportivo Shalon; El Sena; Empresa Minera Huanuni; Esperanza; Estudiantes (BA); Estudiantil CNI; F.C. 22 de Octubre Caracollo; F.C. Tomina Lions; Fancesa; Ferrocarril Midland; García Agreda; Germán Busch; Gimnasia y Esgrima (J); Highland Players; I.N. San Juan F.C.; Impacto Deportivo (CID); Ingenieros; Ingenio Fútbol; Inter Palmira; Israel University; Liga de Portoviejo; Los Ángeles F.C. (Cotoca); Mi Llajta F.C.; Municipal (Tarija); Paraguarí; Primero de Mayo F.C.; Río San Juan Humi; San Martín (T); San Martín (Yacuiba); Santo Domingo; Tiquipaya F.C.; Torrez El Alto; Universitario S.F.X.CH.; Universitario de Tarija; Universitario del Beni; Vinotinto Ecuador; Virgen de Chijipata; Virginia U.S.C.

Names with only a hint (a staged id contains the name as whole words, to check by eye, not matches): Aragua (aragua-futbol-club), Ayacucho (ayacucho-fc), Monagas B (monagas-sport-club), Zamora B (zamora-futbol-club), Academia Puerto Cabello B (academia-puerto-cabello-cf), Mineros Potosí (mineros-de-guayana: a different club), Libertad (Pando, Quillacollo), Nacional (Sucre, La Pampa, Senac), Independiente (several), Atlético (Barinas, Sucre, Rojiblanco, others) and Olympic have no proper match. 'B' sides (Monagas B, Zamora B, Sport Huancayo II, Academia Puerto Cabello B) are reserve teams: a separate id if ever staged.

## Next
1. Re-read the unfinished competitions after 9 Dec (Argentina Reducido and promotion, Uruguay, Colombia, Chile, Peru, Venezuela, Bolivia knockout) and stage the results as a follow-up event each.
2. Brazil Série C and D 2026 league tables; Colombia and Peru top-scorer lists.
3. Clubs of these seasons that have no id (list above) when club research for South America resumes.

## Fold (R-379, 2026-12-03)
- `incoming/R-379/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
