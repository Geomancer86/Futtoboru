# RES-ARG-AFA-TRIB: AFA disciplinary body and sanction cases 1965-72 (D87 ARGD-11, D89)

Rows: `proposed/afa_tribunal_1965_72_RES-ARG-AFA-TRIB.json` (kinds body, sanction_case, officer, formula).
Sources: AFA "Cronicas y Estadisticas" 1a Division PDFs 1965-1972 (historical-lineups.com, each fetched once with WebFetch, binary read with PyMuPDF). Every row read in two passes of the SAME engine (line text with context, then page word stream); pages quoted. Quotes ASCII-folded. D89: no player names in rows (chronicle notes are not published decisions; names shown as [player]); no allegations; reasons stay "not printed".
No Wikidata, no curl. No dead URLs this run (8 PDFs, all answered).

## (1) The disciplinary body
- **Tribunal de Penas de la AFA** (capitalised, 1969 p.79): the only named body. Dated span: one mention, 1969.
- "el tribunal de disciplina" (lower case, 1969 p.66): generic phrase, not equated with the Tribunal de Penas (source does not say).
- 1968 p.3: colloquial "tribunales" for the decision stage (Lanus got two points "en tribunales").
- 1965-67, 1970-72: sanctions printed, deciding body not printed. No "Comision de Disciplina" or "Tribunal de Disciplina Deportiva" hit.

## (2) What it sanctioned (dated cases, 9 rows)
- 1968 match awarded for "inclusion antirreglamentaria" (Lanus v Newell's, 16a fecha, p.3/34/49; table keeps the 2-0 goals as played).
- 1969 match suspended (firework thrown) then awarded (Colon v Union, 5a fecha, pp.13/49).
- 1969 Union: 7-day suspension "aplicada por el Tribunal de Penas de la AFA", points of a won match not credited, "se le descontaron 2 puntos" (pp.79/90).
- 1969 player: 15 fechas by "el tribunal de disciplina" for an elbow the referee did not see (p.66).
- 1970 player: 22 partidos after a sending-off for a leg-breaking foul (p.41).
- 1970 San Martin (Tucuman) v Chacarita: suspended for incidents, "se le dio por perdido el partido" and "clausura de su cancha por 5 fechas" (p.75). The only ground closure found.
- 1971 Banfield v Gimnasia LP suspended at 88 min for "falta de garantias" (p.43; outcome not printed).
- 1971 Huracan (Ing. White) "se le descontaron 2 puntos", reason not printed (p.146).
- 1972 Banfield suspended 4 months = 36 points to deduct (18 matches x 2), capped at its 21 points won; appealed, not final before the Reclasificatorio (p.71).
Fines (multa): no hit in any year. 1966, 1967: no sanction text at all. 1965 p.12: a referee abandoned a Racing match (no tribunal outcome printed; not a row).

## (3) Officer posts
Not printed in any year PDF (no presidente/secretario/tesorero/interventor/Ongania/gobierno hits). No new fact beyond RES-ARG-GOV/GOV2; election/intervention rules remain unprinted.

## (4) Formulae (10 rows, all quoted from the cases above)
"inclusion antirreglamentaria de X"; "se le dio por perdido/ganado el partido a X"; "se dispuso la clausura de su cancha por N fechas"; "no se acredito los puntos por cuanto estaba cumpliendo una suspension de 7 dias aplicada por el Tribunal de Penas de la AFA"; "se le descontaron N puntos"; "el tribunal de disciplina le aplico N fechas de suspension"; "Se suspendio el partido por falta de garantias".

## Disagreements and gaps
- Dates of decisions are not printed (only match fecha dates). Page headers give a fecha date that may cover only the first match listed on the page (1969 p.79, 1970 p.75): kept as page header.
- Tournament names are not printed on several case pages; given as printed.
- Not tried: es Wikipedia season pages, RSSSF, Spanish press (no URL known to be live; earlier guessed season pages were dead).

## Fold (RES-ARG-AFA-TRIB, 2026-12-09)
- `incoming/RES-ARG-AFA-TRIB/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/afa_tribunal_1965_72_RES-ARG-AFA-TRIB.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
