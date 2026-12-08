# RP-CAPS90: caps and honours for the 1894-95..1899-1900 men (card a)

Branch `ws/R-RP-CAPS90`, 2026-12-08. File: `proposed/evidence_R-CAPS90.json` (evidence rows, only person/season/club + `caps`/`capsCountry`/`honours`/`notes`/`source`; keyed like `evidence_R-RAT90.json`).

## Method
Only men already in `evidence_R-RAT90.json` (mapped there through a link to an article their staged record cites). Their staged `sources` pointed me to the player article, which I fetched once each (one request at a time, prompt asking for the printed table rows). Caps are the printed counts: a calendar-year appearances table or infobox total, carried to the end of a season only where the page's last printed year/range makes the cut safe (home internationals were played Feb-Apr). No match dates are printed on most pages, so no count was split inside a year or range. `caps: 0` means the page prints the man's first/only cap in a later year. Honours: article honours lines and the 1897 and 1900 FA Cup final line-ups (finalists only for clubs of the mapped men; the winners' squads were not read). Year = year the season ended. No Wikidata, no curl, no dead URL requested, no refusals.

## Men covered, by season
- 1894-95: Billy Meredith 2 (Wales), Robert Jones 1 (Wales).
- 1895-96: Meredith 4, Hugh Morris 2, Charlie Parry 9 (+ Everton champion 1891), Arridge 8 (infobox total), Lodge 5 (infobox total), Hyslop 1, Sawers 1, Latta 2, Hallam 1, and 0 caps with a printed later first cap: Allan (+ Liverpool Second Division 1896), Wheldon (+ Small Heath Second Division 1893), Maxwell, Hillman, Storrier.
- 1896-97: Meredith 7, Arridge 8, Patrick 2, Maxwell 0, Storrier 0; FA Cup 1897 finalists (Everton): Storrier, Menham, Hartley.
- 1897-98: Becton 2, Tom Robertson 1 (+ Hearts champion 1897), Maxwell 1, Raisbeck 0, Cunliffe 0; Hartley (finalist 1897); Johnny Walker honours (Hearts League 1895, 1897, Scottish Cup 1896).
- 1899-1900: Raisbeck 1, Morgan 2; Southampton FA Cup 1900 finalists: Durber, Meston, A. Chadwick, Petrie, Yates, Farrell, Turner; Walker honours.

## Kept disagreements and gaps
- Arridge: page total 8 (1893-96), staged R-61 note 6. Latta: page 2 caps, staged note 1. Turner: page "England 1900-01, 2 apps", staged note 1 cap on 17 Mar 1900, so his caps are left out. Nothing decided.
- No season split printed: Becton 1895-96, Hugh Morgan 1897-98, Johnny Walker (5 caps 1895-1904). Left null.
- The 1897 final page lists two line-ups without club labels; the fetch assigned Everton by scorers and manager (lower confidence, said in each row's notes). The 1900 page's first block is labelled Southampton but lists Bury men; the other block was taken.
- Not read: winners' squads (Villa/Sunderland/Sheffield United titles, Cup winners 1895-98, Bury 1900) since no mapped man belongs to them; Home Championship edition pages (1894-95 had no line-ups per RP-RAT90, the others not fetched); other staged internationals without a mapped row (Hyslop's 1897 Rangers cap is after his rows).
- Men with caps notes and no value because no row exists: Alex Leake (first cap 1904), Walter Abbott, George Molyneux (1902-03), Billy Dunlop (1906), John Hunter (1909), Bernard Battles (1901): their first cap is after the season range; no fetch made, no row written.

## Searched (all read once, none retried)
Wikipedia: Billy_Meredith, Hugh_Morris_(footballer,_born_1872), Smart_Arridge, Charlie_Parry, Frank_Becton, George_Allan_(footballer,_born_1875), Fred_Wheldon, Tommy_Hyslop, William_Maxwell_(footballer), Alex_Raisbeck, Hugh_Morgan_(footballer,_born_1869), John_Walker_(footballer,_born_1873), John_Patrick_(footballer,_born_1870), Tommy_Robertson, Archie_Turner_(footballer), Dan_Cunliffe, Lewis_Vaughan_Lodge, Robert_Jones_(footballer,_born_1868), Bill_Sawers, Jack_Hillman, David_Storrier, Alex_Latta, Jack_Hallam_(footballer), 1897_FA_Cup_final, 1900_FA_Cup_final.
Dead: `Willie_Maxwell_(footballer,_born_1876)` returned 404 (a guessed title, not the staged record's cited article; not retried, variant not tried).

## Validate warnings (9, all kept)
All nine are "`caps` is null in one evidence row and 0 in another": the same man-season has `caps: null` in `evidence_R-RAT90.json` (caps not read) and `caps: 0` here (page prints his first or only cap later): Allan 1895-96, Wheldon 1895-96, Hillman 1895-96, Storrier 1895-96 and 1896-97, Maxwell 1895-96 and 1896-97, Raisbeck 1897-98, Cunliffe 1897-98. Not a format issue: the RAT90 null means "not read", this 0 is a read value.

## Fold (RP-CAPS90, 2026-12-08)
- `incoming/RP-CAPS90/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-CAPS90.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
