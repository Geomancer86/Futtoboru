# R-799b research: symmetric / widened short-name rule (D61 PM)

Branch `ws/R-R-799b`, 2026-12-05. Output: `proposed/evidence_R-799b.json` (3 rows), `proposed/positions_R-799b.json` (2 rows).

## Method
- Rule widened by the D61 PM: a printed long form may match a staged diminutive; added Wally=Wallace, Frank=Francis; never Frank=Frederick or Joe=John.
- Figures are the ones relayed from the raw wikitext of the pages R-799 read (no new page fetched; blanks stay null). Each man is the only staged man of that surname at the club and season.

## Rows
- 1919-20 liverpool: Thomas Bennett = staged Tom Bennett (1 league app, 0 goals, 0 cup apps). Position MF not written.
- 1925-26 burslem-port-vale: Alfred Strange = staged Alf Strange (41 apps, 17 goals, 1 cup app); position HB = half-back.
- 1925-26 small-heath: Wally Harris = staged Wallace Harris (39 apps, 4 goals, 2 cup apps); position Forward.

## Not qualifying
- Clement Rigg (Nelson, staged Clem): not on the list (PM).
- Frank Bowden (Birmingham 1925-26): staged Frederick, Frank=Frederick never. No staged Francis exists at any club whose page was read (Francis men are at Plymouth, Newport County, Rotherham United only; pages not read).
- Tommy Reid (staged Tom), Tom Cooper (staged Tommy): both diminutives of Thomas, no listed pair; left out.
- Everything else of the R-799 unmatched list is unchanged.

## Fold (R-799b, 2026-12-05)
- `incoming/R-799b/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-799b.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-799b.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
