# R-723 research: positions for men with no position row, 1892-93 and 1893-94 (D61 Q-5, G2)

Branch `ws/R-R-723`, 2026-12-04. Output: `proposed/positions_R-723.json` (R-701 row shape; extra field `note`).

## Method
- Men listed by script from the pilot clubs' staged squads (pack_gate member clubs) with no row carrying `position` in any `positions_*.json` and none on the person record: 331 (1892-93) and 451 (1893-94).
- Sources (en.wikipedia.org, HTTP 200, read through the fetch tool): the "List of <club> players" tables (name, position, club years; career-long, confidence low, only where the years cover the season), the men's own articles (infobox position, club years; low), and the 1894 FA Cup final line-ups (FB/HB/FW codes as printed; medium).
- Mapping: FB/RB/LB to full-back, HB/WH/CH to half-back, FW/IF/winger with no side to `forward` (the FW line only), outside right/left to right-wing/left-wing. DF/MF/"U" entries (positionClass only) are not written because the gate counts `position`.
- Left out: any name shared by two staged men of the club-season (Kelso, Parry, Williams, Brandon, Cox, McMillan, Hammond, Howell, Livingstone, McLintock, Campbell, Sutcliffe...), the Villa Lewis Campbell and Tom Porteous years (page rows conflict with the body), David Howat (Arsenal years not printed).

## Dead or empty
national-football-teams.com (Anubis bot check). Wikipedia: list pages for Man City, Stoke, Newcastle, Arsenal, Crewe, Wolves, Bolton and West Brom held few or no 1892-94 rows; no list read for Ardwick, Royal Arsenal, Burton, Northwich, Bootle, Darwen, Walsall, Rotherham, Middlesbrough Ironopolis.

## Next
Ardwick, Royal Arsenal, Lincoln, Burton Swifts, Darwen and Small Heath remain mostly uncovered; they need club history pages or match reports with positions.

## Fold (R-723, 2026-12-04)
- `incoming/R-723/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-723.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
