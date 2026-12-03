# R-397: leg-order audit (lane, 2026-12-03)

Sonnet lane, fetch tool only (English and Portuguese Wikipedia; no bot check met). Every page was read through the fetch tool's summariser, so figures stay `unverified`. Output: `proposed/staging_corrections.json` (3 `event` rows, field `notes`; each `old` equals the staged text, asserted in code at build time). Scratch scripts in `.scratch/` (untracked).

## 1. Method
- Script over `era/events.json` (25,166 events): every `leg 1`/`leg 2` (`first leg`/`second leg`) pair with a score in each, 1,738 leg pairs in 1,949 events that mention a second leg. Per pair: the team order of leg 2 against leg 1 (`rev` = home-first label, `same` = first-named-first label), whether the leg-2 clause carries a venue, attendance, scorers or referee (if none: summary-only), and whether leg 2 is unequal (equal scores cannot be reversed). A second scan reads 261 `aggregate (a-b, c-d)` leg pairs.
- Candidates (summary-only leg 2, unequal): **256 legs/ties** in 33 lanes (R-227 66, R-236 54, R-176 25, R-225 21, R-288 16, R-219 9, R-382 9, R-258 7, R-291 6, R-350 6, R-389 6, others 1-3 each). By label order: same 157, rev 92, other 7.
- Ties inside R-309 events have no `leg` words (prose `X a-b Y and Y c-d X`); read by hand: 11 two-legged qualifying ties.
- Printed-aggregate test: for each candidate the legs were summed and compared with an aggregate printed in the same note (single-tie notes: anywhere in the note; multi-tie notes: the 500 characters after the tie). A matching independent aggregate fixes the order when leg 2 is unequal. Note: the phrase "Aggregate checked in code ... (equals the printed aggregate)" of R-382/R-389 is NOT independent (R-395 showed it can be wrong), so those lanes were checked on second pages only.

## 2. The list and counts
| Status | Ties |
|---|---|
| agg-consistent (printed aggregate in the note; no second page) | 224 |
| triaged by hand: see section 4 | 14 |
| checked (second page, R-397) | 9 |
| checked (R-395 second page + R-397 club page) | 4 |
| CORRECTED (R-397) | 3 |
| corrected earlier by R-395 | 2 |
| total candidate legs | 256 |

Plus R-309: 11 ties (2018-19 CL QR1 TNS-Shkendija, Alashkert-Celtic, Ludogorets-Crusaders, Cork City-Legia; 2019-20 TNS-Feronikeli, Linfield-Rosenborg, Dundalk-Riga (equal), Celtic-Sarajevo (fixed in R-382); Progres-Cardiff Met; 2021-22 Slovan-Shamrock, Connah's Quay-Alashkert, Linfield-Zalgiris). Plus 261 `aggregate (a-b, c-d)` pairs (family B, league play-offs and finals): 257 sum to the printed aggregate; the other 4 are 3-leg ties or mixed-order reads, all consistent when read by hand (Boca-Santos 2003 leg 2 Santos 1-3 Boca home-first; Corinthians-Sao Paulo Recopa 2013).

## 3. Second-page checks (this lane)
Second pages were the clubs' own European record tables (Home/Away columns), opponents' pages and competition match boxes.
- **R-382, 9 summary-only ties (tie order, leg 2 unequal)**: 8 checked, **1 wrong**. TNS v Lincoln Red Imps / Midtjylland (TNS page, H/A tags), Cork City v Rosenborg (Cork page), Dundalk v Levadia / AEK Larnaca (Dundalk in European football page), Connah's Quay v Shakhtyor (club page), Derry v Dinamo Minsk (club page), Cliftonville v Nordsjaelland (club page), Bala v Tre Fiori (club page) all agree. **Coleraine v Spartak Subotica was wrong**: the summary table lists Spartak first (agg 3-1, legs 1-1 and 2-0); Coleraine page prints Home 0-2, Away 1-1, agg 1-3. Leg 2 was Coleraine 0-2 Spartak, Spartak advanced (R-382 had Coleraine advancing and had flagged it but "kept as read"). Correction written.
- **R-389, 6 summary-only ties**: Sligo-Motherwell, Newtown-Spartak Trnava, Linfield-Pogon, Shamrock-Flora were corrected by R-395; Shamrock v Apollon (home 2-1, away 1-3 a.e.t.) and v PAOK 2024-25 (home 0-2, away 0-4) agree with the Shamrock page; Linfield v HB scores per R-395 (HB page); Cliftonville v Auda (R-395, both club pages) agrees.
- **R-309, 11 ties**: all agree with the clubs' pages (TNS 0-5 A / 4-0 H, 2-2 H / 1-0 A; Crusaders 0-2 H / 0-7 A; Cork 0-1 H / 0-3 A; Linfield 0-2 / 0-4, and Zalgiris 1-2 H / 1-3 A with the Zalgiris page 3-1, 2-1; Cardiff Met 2-1 H / 0-1 A; Connah's Quay 2-2 H / 0-1 a.e.t. A; Shamrock v Slovan 2-1 H / 0-2 A; Alashkert 0-3 / 0-3). Celtic-Sarajevo was fixed by R-382 itself.
- **Other lanes found by the script**: Campeonato Carioca 2006 final (R-258) agrees (pt.wikipedia: Madureira 1-3 Botafogo, agg 5-1). **Two more wrong readings**: Ecuador 2017 final second leg (R-298) staged `Emelec 0-2 Delfin`; real: Delfin 0-2 Emelec at Manta, Emelec won 6-2 (Serie A 2017 page). OFC/CONCACAF qualifying 1994 (R-230): New Zealand v Australia leg 2 staged `Australia 0-3 New Zealand`, real Australia 3-0 (OFC second round page; goals Veart, Vidmar, Zelic); Canada v Australia leg 2 staged `Australia 1-2 Canada`, real Australia 2-1 Canada a.e.t. (two pages). Corrections written for all three events.

## 4. Triaged by hand (no change)
Parser noise or full match detail, not summary-only: R-194 CSKA-Panathinaikos (annulled/replayed second leg, matches detail), R-218 Paulista 1988 final, R-241 three Libertadores 1999 ties (aggregates printed with legs; the check window reached other ties), R-258 Colombia 2004/2005 and Venezuela 2003 finals (dates, cities, scorers; aggregates consistent), R-269 Paulista 2010 final, Uruguay 2009 play-off ("won 6-0 on points" fixes the order), R-288 Libertadores 2012 (legs sum to the printed aggregate), R-291 Chile and Colombia 2011 finals (aggregate agrees), R-319 AFC final 2024 (full match boxes).

## 5. Not second-page checked (aggregate-consistent only)
224 candidate legs (R-227 66, R-236 54, R-176 25, R-225 21, R-219 9, R-350, R-192 and others) whose notes state the first-named-first order or print an aggregate that the staged legs sum to. With an unequal leg 2, that aggregate would break under a reversed read, so they are treated as sound; no second page was fetched for them (budget). Source ceiling: the competition pages' match-box sections are cut off in the fetch tool (372,000-character pages), so club record tables were the practical second page.

## Next
1. If the PM wants second pages for the 224 aggregate-consistent legs, take R-227 and R-236 (UEFA Cup / Coppa Italia) through the clubs' European record tables.
2. Ties with equal leg 2 are not covered (cannot be reversed), nor leg 1 labels where the staged header lists the club first while the table lists the opponent first (Coleraine case): a pass over R-382/R-389 events with unequal leg 1 against the clubs' Home/Away tables would settle that.

## Fold (R-397, 2026-12-03)
- `incoming/R-397/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
