# POS-R: when modern shapes became common (staging, partial)

Web yield was thin: Wikipedia pages and a Wilson Channel 4 piece; WebSearch-summary rows are marked low. Dead pages (404, not retried): Wikipedia "4-2-4 (association football)", "History of association football tactics". Rows: `proposed/positions_era_POS-R.json`.

## Per country
- **Brazil**: 4-2-4 first adopter = 1958 World Cup (rows 1-4); "perfected ... in the late 1950s"; Santos first at club level (undated). Disputed origins (Villa Nova 1951, Fleitas Solich at Flamengo) are search-summary only, low. No "common in Brazilian clubs" date found.
- **Argentina**: only the 1958 World Cup national side dropping a half into a three-man defence (Wilson via museumofjerseys, low) and "4-3-3 commonplace ... 1960s and 1970s". No sourced date for Argentine clubs adopting a back four. Placeholder 1959-01-01 is not contradicted, not confirmed.
- **England**: WM common late 1930s; Ramsey's 1966 side 4-4-2 (Wilson) vs 4-3-3 then 4-3-1-2 (Wikipedia): both kept. Wilson: "soon became the template for the vast majority of English teams" (undated, after 1966). Ipswich 1961-62 formation disputed, unresolved.
- **Scotland**: nothing sourced for a back four becoming common; only Celtic 1966-67 European Cup "using this formation" (4-2-4). Needs another lane with Scottish sources.
- **Italy**: catenaccio roots 1941-1948 (Triestina, Genoa 1946), Foni's Inter early 1950s, Rocco's Padova late 1950s, Herrera's Inter from 1960, libero popularised in the 1960s, catenaccio used "throughout the 1960s". Sources disagree on Rocco (1947 vs late 1950s); both kept.

## Recommended per positions.json row
- **modern-italy 1960-07-01 (libero)**: supported at decade level only (Herrera's Inter from 1960, Rocco's Milan from 1961, "1960s"). Keep 1960-07-01, confidence low-medium; not sourced to a day.
- **modern-argentina 1959-01-01**: no sourced support beyond the 1958 national side; keep as placeholder.
- **modern default 1965-07-01**: England 1966 (template "soon" after) and Celtic 1966-67 are within about a year; nothing contradicts it, nothing confirms a day. Keep placeholder.

## Fold (POS-R, 2026-12-08)
- `incoming/POS-R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_era_POS-R.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
