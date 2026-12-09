# RB3-ARG03B: Argentine lower levels 2003-04 to 2005-06

Primera B Nacional, Primera B Metropolitana, Primera C and Primera D (73 CSV files, 4,325 data rows), plus divisional movements from argall.
Names, keys and CSV shapes copied from RB3-ARG97B and RB3-ARG97B2 (`league_table_`, `results_`, `results_..._playoff`, `relegation_table_`, `movements_`).

## Sources
- RSSSF, plain GET, HTTP 200, read as Latin-1 (accents kept, files written UTF-8): https://www.rsssf.org/tablesa/ `arg2-04/05/06` (B Nacional), `arg3-04/05/06` (B Metropolitana), `arg4-04/05/06` (C), `arg5-04/05/06` (D), `argall`. Page file names carry the season end year (`arg2-04` = 2003-04).
- Page-footer author emails and copyright text were not staged. No other site was used; no bot check met.
- Confidence: tables/results medium-high (one RSSSF page each, every table re-summed from its printed results); promedios medium; movements medium (list rows, levels filled only where the club sits in a staged table).

## Files
| Level | 2003-04 | 2004-05 | 2005-06 |
|---|---|---|---|
| B Nacional | Apertura, Clausura, aggregate tables; 379 results (1 missing, see below); 14 playoff rows; 2 promedios tables (Metropolitana 9, Interior 11) | Apertura, Clausura, aggregate; 380 results; 20 playoff rows; 1 promedios table (20, the page marks Metropolitana clubs with (M)) | Apertura, Clausura, aggregate; 380 results (venues where printed `[at ...]`); 18 playoff rows; promedios after Apertura (20) + final Metropolitana (9) / Interior (11) |
| B Metropolitana | Apertura, Clausura, aggregate; 463 results; 10 playoff rows; promedios 22 | Apertura, Clausura, aggregate (tables only); 16 playoff rows; promedios 21 | Zone A, Zone B, final table, unlabelled top table; 375 results (first phase zones + interzone, second phase); 11 playoff rows; promedios 22 |
| C | Apertura, Clausura, aggregate; 342 results; 18 playoff rows; promedios 19 | Apertura, Clausura, aggregate (tables only); 18 playoff rows; promedios 20 | Apertura, Clausura Zona Impar / Zona Par, overall; 280 results; 16 playoff rows; promedios 20 |
| D | Northern and Southern group tables; 243 results; 16 playoff rows; promedios 18 | group tables only; 28 playoff rows; promedios 18 | Apertura, Clausura, aggregate; 307 results; 12 playoff rows; promedios 18 |
| movements | `movements_2003-04_2005-06_argentina-b.csv` 79 rows: 25 / 24 / 30, all five levels, same shape as RB3-ARG94B/97B2 (a row of year Y = moves played from Y+1) | | |

Results columns follow the precedent (`date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`). Scorers printed on the page are kept in `note` ("as printed: ..."). Venues: RSSSF prints no ground per match; `venue` is filled only where the page prints `[at X]` or a heading venue for a single match (B Nacional 2005-06 Chacarita at Almagro, D 2005-06 finals). Attendance is never printed.

## Verification and printed faults
- Every league table was re-summed from its printed results (W/D/L, GF/GA, points = 3W+D); where the page disagrees with itself the printed row is kept and `note` says "re-sum from printed results differs (P W D L GF GA Pts): ...; printed table differs from the printed results; kept as printed". W+D+L != P and points != 3W+D faults are also named in `note`. 64 diagnostics (row differences and GF/GA totals; B Nacional 2003-04 13, B Metro 2003-04 15, C 2003-04 20 incl. several awarded/deducted matches, D 2003-04 11, B Metro 2005-06 4 (all explained below), C 2005-06 1); 2004-05 B Nacional and 2005-06 B Nacional/D tables match their results exactly or are fully explained.
- B Nacional 2003-04 Apertura: the page prints 189 of 190 matches; Gimnasia (Jujuy) v Tiro Federal is absent from the results although both printed tables count it (not staged, not inferred).
- B Metro 2005-06: San Telmo v Talleres (RE) was not played and is "awarded 0-1 against both" (a 0-1 defeat for each in the printed tables); stored with blank goals, the re-sum differences of the two clubs are exactly that match (explained in their notes). Interzone round 12 is printed `[Feb 7]` between rounds played in early November; kept as printed with a note.
- B Metro 2003-04 Apertura: Deportivo Morón v Talleres (RE) abandoned (no score printed, `abd`, note keeps the abandoned 1-0 at 18') and replayed for the remaining 72' (printed 5-0); both rows stored, only the replay counted. Atlanta v Sarmiento (Junín) leg 2 abandoned 0-1 at 58', score allowed to stand.
- D 2003-04: one printed fault, `Defensores Unidos 2-0 Defensores Unidos` (round 5); `away_id` left blank with a note (the opponent is not printed).
- C 2005-06 and D 2005-06 awards: `awd` rows keep the printed awarded score (`awarded 0-1, originally 1-0` Villa San Carlos / Urquiza; `awarded 2-0; abandoned at 2-1 in 45'` Liniers / Berazategui) with the page note; Lugano 0-2 Muñiz is printed `awarded 0-2?; originally reported 3-2`.
- Promedios: each row checked total = sum of season columns and average = total / MP (the page's decimals). Faults listed in `note`: B Nacional/Metro none except Laferrere 2003-04 (printed total 98, columns sum 100); C 2003-04 Dálmine, Acassuso, Lamadrid, Villa San Carlos; C 2005-06 Barracas Central (printed 154, columns 140), San Miguel, Villa San Carlos, and 2-decimal averages; D 2003-04 Lugano, Central Ballester; D 2005-06 Liniers (printed 2,01, total/MP 1.9524). Averages written with a dot (page prints a comma). `-`/`--` season columns left blank; in B Nacional `0` is printed for "not in this division" and kept as 0.
- B Nacional 2004-05 "Descenso" prints no total column and no header: the three columns are read as 2002-03/2003-04/2004-05 and the total is their sum (noted per row); the sum matches the printed average for all rows.
- Layout repairs on the raw text (data unchanged): arg3-06 two wrapped `result stood]` note fragments rejoined; arg5-06 two wrapped note fragments rejoined; arg2-06 one score printed with a control character instead of a hyphen (`1[x96]1`) read as `1-1` (en dash in cp1252); arg2-04 one `29` in a footer was noise, dropped.
- Dates: RSSSF prints day and month only; the year is taken from the season (August to December = first year, January to July = second year). Postponed matches carry their own printed date, so a round can span months (listed by a date check: B Nacional 2003-04 rounds 1-3, B Metro 2003-04, B Metro 2005-06 rounds 7/14/15/18).
- Two-leg playoff lines printed as `A - B 2-2 1-5` (C and D 2004-05, dates only as a range): stored as two rows, leg 1 on the first date of the range, leg 2 on the last (an inference, flagged in each row's `note`); penalties printed as a third score are in the leg-2 note. Second legs printed in capitals mark the qualifier (noted in the row).
- Unlabelled table: arg3-06 prints a 22-club table (32 matches each) at the head of the page with no heading; staged as `league_table_2005-06_argentina-bmetro-unlabelled-top.csv`.

## Gaps
- No league results printed on the source for B Metro 2004-05, C 2004-05, D 2004-05 (tables and playoffs only), and no Apertura/Clausura detail for the C and D 2003-04 beyond what RSSSF prints; no per-match venues, attendances or line-ups anywhere.
- Primera B Nacional 2003-04 Apertura: one match absent (above).
- Interior leagues (Torneo Argentino A/B, Regional) not part of this batch; argall rows for them stay in the third-level list with `-ar-unresolved` ids.
- argall movements: 2005-06 destinations (2006-07) blank, no 2006-07 tables staged; third-level list mixes Metropolitana and interior clubs, so many `from_level`/`to_level` stay blank.

## Club ids
Reused: staged and existing ids and the `-ar-unresolved` ids of RB3-ARG94B/97B/97B2/00R/03R.
**New `-ar-unresolved` ids:** `barracas-bolivar-ar-unresolved` (Primera C/D club; argall prints `Sportivo Barracas`, RSSSF D 2003-04 says "Sportivo Barracas was renamed as Barracas Bolívar"; staged `sportivo-barracas` is not used here), `social-espanol-ar-unresolved` (B Metro 2004-06; argall note says it replaced Deportivo Español in 2002-03), and for the movements file only `candelaria`, `rosario-puerto-belgrano`, `gimnasia-y-esgrima-mdz`, `huracan-crd`, `racing-ovr`, `la-plata`, `9-de-julio`, `sportivo-patria`, `alumni-vma`, `real-arroyo-seco`, `rivadavia`, `santamarina` (each `-ar-unresolved`).
Unsure pairs for the PM:
- `barracas-bolivar-ar-unresolved` vs staged `sportivo-barracas` (same club by the RSSSF note, but the staged id belongs to another era).
- `huracan-tres-arroyos-ar-unresolved` for argall `Huracán (OYO)` (RB3-ARG94B/97B2 left it unidentified; the 2003-04 promotion and 2004-05 relegation match Huracán de Tres Arroyos in the staged B Nacional and Primera tables).
- `atlas-ar-unresolved` vs `atlas-buenos-aires-1965`; `racing-cordoba-1965` for `Racing Club de Córdoba` / `Atlético Racing (COR)`; `gimnasia-y-esgrima-concepcion-del-uruguay` for `Gimnasia (Entre Ríos)` / `(CdU)` (a second `-ar-unresolved` id exists for the same club).
- `Huracán (CRD)` and `Racing (OVR)` in argall are other clubs (Comodoro Rivadavia, Olavarría), not Huracán or Racing of the staged levels; unresolved on purpose.
- `Fénix` kept as `fenix-buenos-aires-1965` (precedent id) for the Primera D/C Fénix of Pilar.

## Next ideas
1. es Wikipedia season articles for 2004-05 Primera B Metropolitana, C and D (like RB3-ARG97B2) for the missing round-by-round results.
2. Torneo Argentino A/B 2003-06 (interior clubs of the argall third-level list) and their ids.
3. Resolve the unresolved ids above with club pages (es Wikipedia), starting with Barracas Bolívar, Social Español, Huracán (OYO).

## Fold (RB3-ARG03B, 2026-12-09)
- `incoming/RB3-ARG03B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
