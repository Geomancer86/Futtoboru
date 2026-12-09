# RB3-ARG09B: Argentine lower levels 2009-10 to 2011-12

Primera B Nacional, Primera B Metropolitana, Primera C and Primera D: league tables, every result, playoffs, promedios and divisional movements (41 CSV files, 4,382 data rows). Names, keys and CSV shapes copied from sister batch RB3-ARG06B (`league_table_`, `results_`, `results_..._playoff`, `relegation_table_`, `movements_`).

## Sources
- RSSSF, plain GET, HTTP 200, read as Latin-1 (accents kept, files written UTF-8). From 2010 the page names changed:
  - 2009-10: one page per level, four-digit year: `arg2-2010` (B Nacional), `arg3-2010` (B Metropolitana), `arg4-2010` (C), `arg5-2010` (D). `arg2-10`, `arg3-10` ... are 404.
  - 2010-11: one combined page `arg2011.html` ("Argentina 2010/11"), all levels; staged sections B Nacional, B Metropolitano, C Metropolitano, D Metropolitano.
  - 2011-12: one combined page `arg2012.html` ("Argentina 2011/12"). It holds only Primera, Copa Argentina, B Nacional, B Metropolitana and Torneo Argentino A. **Primera C and Primera D 2011-12 are not on it** and there is no `arg4-2012` / `arg5-2012` (404); tried `arg4-12`, `arg4-2011`, `arg4-2012` and the same for level 5. Those two seasons are the source ceiling (gap below).
- `argall.html` is titled "1931-2006" (last row 2005-06), so, as in 06B, movements come from the season pages. The directory index `tablesa/` answered 403; it was not worked around. No other site used; no bot check met on the pages above. Page-footer emails and copyright text were not staged.
- Confidence: tables/results medium-high (one RSSSF page each, every table re-summed from its printed results); promedios medium; movements medium-low.

## Files
| Level | 2009-10 | 2010-11 | 2011-12 |
|---|---|---|---|
| B Nacional | table 20; 381 results; 8 playoff rows; promedios 20 | 20; 380; 4; 20 | 20; 380; 8; 20 |
| B Metropolitana | 21; 421; 5; 21 | 22; 462; 10; 22 | 21; 421; 12; 21 |
| C | 20; 381; 13; 20 | 20; 380; 17; 20 | not on RSSSF |
| D | 18; 306; 10; 18 | 18; 307; 14; 18 | not on RSSSF |
| movements | `movements_2009-10_2011-12_argentina-b.csv`: 62 rows (2009-10 22, 2010-11 24 incl. first-level moves printed on the page, 2011-12 16) |

Column shapes as in 06B: `results_` `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; stage `season` for the regular season, playoff stages are slugs of the printed headings (`reducido`, `torneo-reducido`, `championship-playoff`, `playoff-against-19th-place`, `promotion-relegation-playoff(s)-<levels>`, `promotion-playoff`, `relegation-playoff`); `round` = round number, or `quarterfinals`, `semifinals[-leg1|-leg2]`, `final[-leg1|-leg2]`, `leg1`, `leg2` (blank where the page prints none). Attendance is never printed. Bracket text `[at X]` is in `venue`; other bracket text (abandoned, remaining N', closed doors, points awards) in `note`. `relegation_table_` columns `pts_<y-2>,pts_<y-1>,pts_<y>` as in the page header; `-`/`--` become blank, printed `0` stays 0; `(M)`/`(I)` markers go to `note`.
Result counts include one extra row per abandoned match that was replayed (blank-goal `abd` row plus the "remaining N'" replay): 2009-10 B Nacional 1, B Metro 1, C 1; 2010-11 B Metro 0, D 1; plus 2011-12 B Metro one suspended row (below). Every table has the full round-robin count (380 for 20, 420 for 21, 462 for 22, 306 for 18).

## Verification and printed faults
- Every league table re-summed from the printed results (3W+D). Faults kept as printed, each with a `note` carrying the re-sum:
  - B Nacional 2009-10 Platense (GF/GA 39-40 printed, results give 40-41).
  - D 2010-11: Atlas (GA 22 v 23), San Martin (Burzaco) (GF 53 v 54), Deportivo Riestra (GF 39 v 38), Centro Espanol (GA 38 v 37), Atletico Lugano (GA 40 v 41), Central Ballester (GF 32 v 33), Yupanqui (printed 6-9-21 on 34 played; results 6-9-19).
  - B Nacional 2011-12: Almirante Brown (L 10 v 11), Defensa y Justicia (GA 50 v 49), Huracan (GF 43 v 42), Guillermo Brown (L 17 v 18), Atlanta and Chacarita Juniors (the page's points award, below, is not reflected the same way in its table).
  - B Metro 2011-12 General Lamadrid (GF 27 v 28).
  - No printed deductions found (no "deduct/minus" text, no bracketed minus on any of the six pages).
- Points awards: 2011-12 B Metro General Lamadrid 1-1 Sarmiento "[Sarmiento won points 0-1]" and B Nacional Chacarita 1-1 Atlanta "[Later Atlanta won points 0-1]": goals kept as played, the re-sum gives the match to the named side. Awarded results (`awd`): B Nacional 2009-10 Indep. Rivadavia v Gimnasia (J) 0-3 and San Martin (SJ) v Indep. Rivadavia 0-3 (both abandoned at 1-3), D 2009-10 Lugano v San Martin (B) 0-1 and Lugano v Canuelas 0-1, C 2010-11 playoff Liniers v Laferrere 1-0 (originally 1-3): rows keep the awarded score, the played score is in the note.
- 2011-12 B Metro: Nueva Chicago v Acassuso is printed twice, "[Suspended in 45'; continued Mar 14]" on Mar 3 and again on Mar 14 (2-0 both); the Mar 3 row has blank goals (like an `abd` row) so the re-sum matches. San Telmo v Sportivo Italiano "[Suspended in 89'; not continued]" counts as 0-1.
- Promedios: the printed GP (matches) column disagrees with total/average in many rows (e.g. B Nacional 2009-10 Atletico de Rafaela total 178, GP 104, average 1,561 = 178/114); every row notes "printed average X != total/MP Y" where the difference exceeds 0.0006. Averages written with a dot, page decimals (3).
- Layout repairs on the raw text (data unchanged): wrapped `[...]` notes continued on the next line or on a date line (B Nacional 2009-10 awards, D 2010-11 "result stood]"), a date typed `[Oct 9` without the closing bracket (C 2009-10 round 9), tab-separated 2011-12 pages (tables with `G W D L Gf Ga P` columns, results separated by tabs), the table printed twice per season (first before the rounds, then after; the later copy is staged, they match).
- Dates: RSSSF prints day and month only. Seasons start late July/August: July in the regular season = first year, July in playoffs = second year; Aug-Dec first year, Jan-Jun second year. Postponed matches carry their printed date. Playoff leg dates are the printed leg/heading dates; none guessed.
- Inferred stage: B Metro 2009-10 prints the Reducido semifinals and final with no "Reducido" heading; stage `reducido` is by inference (flagged here, not in the rows). In B Nacional 2009-10 the 1st/2nd level tie Rafaela v Gimnasia (LP) is printed with no NB line; the movements rows say so.
- Ties printed on two level pages are staged once, in the upper level's file: 2009-10 Sarmiento v Deportivo Merlo (B Nacional file, also printed on the B Metro page), Talleres (RE) v Almagro (B Metro file, also on the C page), Argentino (Rosario) v Liniers (C file, also on the D page). 2009-10 also stages the 1st/2nd level ties (All Boys v Rosario Central, Rafaela v Gimnasia (LP)) printed on the B Nacional page: RB3-ARG09R holds the same ties in its Primera playoff file, so the PM should dedupe on fold. For 2010-11 the 1st/2nd ties (Belgrano v River, San Martin (SJ) v Gimnasia) and Huracan v Gimnasia (19th place) sit in the Primera section of the page and are not repeated here.
- `Argentino A Team` (B Nacional 2009-10, 2nd/3rd level Interior, second leg "C.A.I. 5-0 Argentino A Team"): not a club name (the first leg is Dvo Santamarina v C.A.I.); away_id left blank with a note, not guessed.

## Movements
`movements_2009-10_2011-12_argentina-b.csv`, same method as 06B (not argall): table status ("Promoted", "Relegated", "Champions"), `NB:`/`Note:` lines and playoff outcome lines, each row quoting its line in `note`; row of year Y = moves played from Y+1. Movements: `promoted`, `relegated`, `stayed_after_playoff`. `from_level`/`to_level` use A, BN, BM, C, D; blank for the interior third level, Torneo Argentino A, the first-level list or unaffiliated. Relegations out of B Nacional use the `(M)` marker only where the page prints it (2009-10 Platense, Sportivo Italiano to BM); 2010-11 Tiro Federal, C.A.I. and San Martin (T) are not marked (M) so to_level is blank; 2011-12 Atlanta and Sportivo Desamparados: the page prints no destination, blank. First-level rows (A to BN) are the ones the same page prints. 2011-12 C and D moves are not staged (pages missing).

## Gaps
- **Primera C and Primera D 2011-12: no RSSSF page** (source ceiling). Also their 2011-12 promotions/relegations into B Metro: only the two printed on the B Metro page (Central Cordoba up, Sportivo Italiano, General Lamadrid down) are staged.
- No per-match attendances or line-ups; scorers are printed only for a few cup rows (not staged here). Venues only where the page prints `[at X]`.
- Torneo Argentino A / B and interior leagues are not part of the batch.

## Club ids
Reused: staged and existing ids and the `-ar-unresolved` ids of RB3-ARG06B and earlier batches (printed names mapped by matching each printed row of arg2-07..arg5-09 and the Primera tables of 2009-10 to 2011-12 against the staged 06B / 09R tables by exact (P W D L GF GA Pts) rows); result abbreviations (Atl., Dvo., Svo., Indep., Argentino-M/-R ...) mapped by the clubs of that division and season; the few that fail go through a small alias list.
**New id:** `uai-urquiza-ar-unresolved` (CD UAI-Urquiza, Primera D 2009-10, Primera C 2010-11; the page prints no town; not the same as `jj-urquiza-1965` or `ferrocarril-urquiza-ar-unresolved`).
Choices the PM should check: `boca-unidos-corrientes-ar-unresolved` used (52 uses in staged CSVs) although a staged `boca-unidos-corrientes` exists (0 uses); `santamarina-ar-unresolved` used for "Dvo Santamarina" (argall's third-level list "Santamarina" 2005-06; staged `ramon-santamarina-tandil` may be the same club, not merged); `amd-personal-de-crucero-del-norte` (RB3-ARG12R) used for Crucero del Norte (Misiones); `gimnasia-y-esgrima-de-jujuy` v `gimnasia-y-esgrima-la-plata` (page abbreviations "(J)" and "(LP)").

## Next ideas
1. Primera C and D 2011-12 (and later) from another source than RSSSF (es Wikipedia season articles), including their promotion and relegation ties.
2. Torneo Argentino A 2009-12 (interior clubs promoted into B Nacional: Desamparados, Crucero del Norte, Guillermo Brown) and its relegation ties.
3. Resolve `uai-urquiza-ar-unresolved`, `santamarina-ar-unresolved` and `boca-unidos-corrientes-*` with club pages.

## Fold (RB3-ARG09B, 2026-12-09)
- `incoming/RB3-ARG09B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
