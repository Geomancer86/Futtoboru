# R-41 research: Blue Correspondent pass (partial, lane stopped early; 2026-12-01)

No records staged. `python tools/data/validate_staging.py --incoming R-41` has nothing to check beyond this note.

## Read (bluecorrespondent.co.uk, normal fetch tool, 100k-character chunks)
- 1888-89: Sep (all but the last 8k), Oct (to 200k), Nov (0-100k), Dec (0-100k), Jan (0-100k). Everton's League opponents' XIs: Accrington, Notts County, Aston Villa, Bolton, Burnley (friendly), Derby, Blackburn, WBA, Stoke.
- 1892-93 Oct, Nov, Jan (0-100k each), searched for Bootle, Darwen, Crewe, Northwich, Walsall.
- Not read: 1888-89 Feb-Jun and the later chunks above; 1889-90 to 1891-92; 1893-94; 1894-95.

## Findings
- 1888-89: core already holds Everton (35 men) and the League opponents' squads (Notts County 35, Blackburn 23, Stoke 32, WBA 20, Derby 27, Bolton 24, Accrington 22, Villa 19, Burnley 19). Every XI man read maps to an existing core id by surname and club (Warburton and Wardle are already `ben-warburton-1864`, `edwin-wardle-1864` in the core Notts County squad). So `core_squad_additions_1888-89.json` gets nothing from these pages so far.
- Surname-only men with no existing squad id (not staged, no Wikipedia full-name match checked): Blackburn "Cronshaw" (5 Jan 1889); Notts County "Hall" (13 Oct 1888), "Allen" (13 Oct 1888), "J McLeod" (15 Sep 1888; core has `tom-mclean-1863`, probably the same man misprinted).
- Spelling variants: Derby "Catterton" = Chatterton (core `william-chatterton`); Bolton "Gillan"/"Gilliam" = Sam Gillam; Bolton "Scrowcroft" = Scowcroft; Everton "Sugg" = `frank-sugg-1862`, "Davies (j)" = `joe-davies-1870` (both already in core Everton).
- 1892-93 Cup (Bootle, Darwen, Crewe, Northwich, Walsall): the chunks read print no XI. Everton v Bootle 26 Dec 1892 (1-1, no XIs); Liverpool Caledonians beat Bootle in the Cup late Oct 1892 (no XI); Northwich beat the Everton Combination 2-1 (no XI). Darwen, Crewe, Walsall absent from the chunks read.
- No births found; `staging_corrections.json` not written.

## Gaps and next
1. The site prints opposing XIs as surnames; new men can only come from clubs not already filled in core/staging (Alliance, non-League, 1893-95 League clubs). A better pass: 1893-94 and 1894-95 pages against the staged squads for those seasons, resolving names via Wikipedia list pages.
2. Remaining chunks of 1892-93 (Oct 100k+, Nov 100k+, Jan 100k+, Feb-Apr) for the five Cup clubs.

## Fold (R-41, 2026-12-01)
- `incoming/R-41/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- No conflicts.
