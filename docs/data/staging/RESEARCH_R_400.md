# R-400: leg-1 label audit of summary-only ties (lane, 2026-12-03)

Sonnet lane, fetch tool only (English Wikipedia: competition summary tables, with the clubs' European record tables as the second page; opponents' record tables for Olimpija). No bot check met. Pages were read through the fetch tool's summariser, so figures stay `unverified`. Output: `proposed/staging_corrections.json` (3 `event` rows, field `notes`; each `old` is the staged notes text, asserted equal in the build script).

## Method
Script over the staged events of R-382, R-389, R-309 (and R-395's rewrites): every two-legged tie whose text says venue/scorers/date "not printed" or "summary table, tie order" (36 ties, plus the 11 prose ties in R-309). Host test: the competition summary row `Team 1 | Agg | Team 2 | 1st leg | 2nd leg` (Team 1 hosts leg 1; leg 2 is printed Team-1-first, R-395) against the club's Home/Away columns. A tie is correct when the staged leg-1 host, leg scores and advancer equal what the two pages print.

## Corrected (3 rows, 1 real swap)
- **Celtic v Sarajevo 2019-20 CL QR1 (R-309 event)**: staged "Celtic v Sarajevo legs printed 1-3 and 1-2 (Celtic first, not certain), aggregate 2-5, Celtic advanced" (self-contradictory). Page: `Sarajevo | 2-5 | Celtic | 1-3 | 1-2`, legs reversed after the draw; leg 1 Sarajevo 1-3 Celtic, leg 2 Celtic 2-1 Sarajevo. R-382's own event already had this right with venues; the R-309 text is replaced.
- **Linfield v Zalgiris 2021-22 (R-309 event)**: scores were right but the text read as Linfield hosting leg 1. Page: `Zalgiris | 5-2 | Linfield | 3-1 | 2-1`; Linfield's table home 1-2, away 1-3. Hosts stated.
- **Haverfordwest v B36 2023-24 (R-389)**: hosts as staged (`B36 | 3-2 | Haverfordwest | 2-1 | 1-1 a.e.t.`); only the printed a.e.t. is added.

## Checked and correct (hosts, scores, advancer)
R-382 2018-19 (summary table + club table): TNS v Lincoln Red Imps, TNS v Midtjylland, Olimpija v Crusaders (Crusaders' own page prints Home 1-5, Away 1-1, which contradicts the competition page and Olimpija's page, both `Home 5-1, Away 1-1`: Olimpija hosted leg 1; staged follows the two agreeing pages), Cork v Rosenborg, Levadia v Dundalk, Dundalk v AEK Larnaca, Shamrock v AIK, Connah's Quay v Shakhtyor, Derry v Dinamo Minsk, Cliftonville v Nordsjaelland, Tre Fiori v Bala, Aberdeen v Burnley. Coleraine v Spartak Subotica was fixed by R-397.
R-389 / R-395: Linfield v HB (HB hosted leg 1, Linfield 1-0 in leg 2), Shamrock v Apollon (2-1, then 1-3 a.e.t. at Apollon), Larne v AGF (2-1, then AGF 1-1 Larne), Derry v KuPS (2-1, then KuPS 3-3 Derry), Cliftonville v Auda (legs reversed after the draw; Cliftonville hosted leg 1, 1-2; Auda 2-0), Linfield v Pogon (Linfield hosted leg 1, 2-5; Pogon 3-2), Shamrock v Flora, Newtown v Trnava, Sligo v Motherwell (R-395 fixes confirmed).
R-309: TNS v Shkendija (match boxes: 10 and 17 July 2018), Alashkert v Celtic, Ludogorets v Crusaders (7-0 at Ludogorets, 2-0 at Crusaders), Cork v Legia, TNS v Feronikeli, Linfield v Rosenborg, Dundalk v Riga, Progres v Cardiff Met (1-0, then Cardiff Met 2-1; Progres on away goals), Slovan v Shamrock (match boxes: 7 and 13 July 2021), Connah's Quay v Alashkert (2-2, then 0-1 a.e.t. at Alashkert).

## Ties with no second page
- Single-leg 2020-21 ties (Dundalk-Celje, Connah's Quay-Sarajevo): one match, no leg order to swap; Connah's Quay's table prints Home 0-2.
- Crusaders v Ludogorets leg order rests on the competition summary row (`Ludogorets | 9-0 | Crusaders | 7-0 | 2-0`) and the club's Home 0-2 / Away 0-7; match boxes were cut off in the fetch tool.
- Match boxes (dates, venues) for the 2018-19 qualifying ties, the 2019-20 UEL second round, the 2021-22 and 2023-24 UECL and 2024-25 UECL second rounds: competition page text is cut before them (371,000+ characters); the club record tables carry no venues. Not read.

## Next
1. The summary-only ties still lack dates and venues; a source with match boxes (not cut) would settle them; none found on the fetch tool.

## Fold (R-400, 2026-12-03)
- `incoming/R-400/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
