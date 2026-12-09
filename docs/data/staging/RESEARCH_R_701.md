# R-701 research: positions 1892-93 and 1893-94 (D61 Q-5, G2)

Branch `ws/R-R-701`, 2026-12-04. Output: `proposed/positions_1892-94.json` (the staging schema has no position field; squads.json positions are a squad-entry object, DATA_MODEL "Positions and dribbling").

## Shape
Row: `person` (staged id of that club-season squad or null), `nameAsPrinted`, `club`, `season`, `position` (game slot: goalkeeper, full-back, half-back, right-wing, inside-right, centre-forward, inside-left, left-wing, or `forward` = the FW line only; absent when the page prints only DF/MF), `positionsPrinted` (list when the page prints several), `positionClass` (`defender`/`midfielder` where the page prints DF/MF/Defenders/Midfielders, not split into back/half), `printedAs`, `source`, `confidence`, `idMatch` (`exact` = name equals the staged id; `variant` = first-name variant of a unique same-surname man in that squad, low; `none`).
Positions are only those printed for that man in that season by that page. Page text was read through the fetch tool's extraction, not raw HTML: spot-check before promotion.

## Sources read (HTTP 200, en.wikipedia.org)
Club season pages with a position per man: Sunderland 1892-93, Stoke 1892-93 and 1893-94, Sheffield United 1892-93, Port Vale 1892-93 and 1893-94, Liverpool 1892-93 (section headings) and 1893-94, Newcastle United 1893-94, Notts County 1893-94, Rangers 1893-94, Everton 1892-93 and 1893-94 (position text in the apps column), 1893 FA Cup final (Wolves XI).
Pages read with no position data (no squad table or no position): Aston Villa 1892-93 and 1893-94, Newton Heath 1892-93 and 1893-94, Celtic 1892-93 and 1893-94, Hearts 1893-94, Woolwich Arsenal 1893-94 (only two goalkeepers in italics; not used). 404: Wolves, Burnley, Bolton, Derby, WBA, Forest, Preston, Blackburn, Sheffield Wednesday, Man City/Ardwick, Birmingham/Small Heath, Lincoln, Darwen, Middlesbrough Ironopolis, Sunderland 1893-94, Royal Arsenal 1893-94, Sheffield United and Sheffield Wednesday 1893-94 and the other club seasons tried.

## Notes
- Ambiguous names (two staged ids of one name at a club, e.g. Richard Williams, Bob Kelso, Charlie Parry at Everton 1893-94) are left `person: null` rather than guessed.
- Robert Smellie (Sunderland 1892-93, page) is not matched: the staged squad carries robert-smillie-1866 and proposed/dedupe.json removes the Smellie id; the PM decides.
- Sheffield United 1892-93 page lists 35 men, 22 staged: the 14 unmatched printed names are not in the staged squad (candidates for a squad addition).
- 1893 FA Cup final page heading labels are swapped (its note); only the Wolves names, all already in the staged Wolves squad, are used.

## Fold (R-701, 2026-12-04)
- `incoming/R-701/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_1892-94.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
