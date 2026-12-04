# R-708: 1925-26 short clubs, sourced-men deficit (D61 Q-5 G1)

Branch ws/R-R-708. Count used: `pack_ready.season_report` (= `staging.py validate --pack-ready 1925-26` and `pack_gate.py`): a man counts when staged `confidence` is not `placeholder` and he has a source. Before: 34 of 88 clubs with 11+ (54 short). After (script, new men only): 55 of 88.

Source: Wikipedia, per club a CirrusSearch regex over infoboxes (`years = a-b` with a <= 1925 and b >= 1926, `clubs = [[Club`), then the lead sentence and infobox of each article read through the fetch tool (bold full name as printed, birth, career row). A span is used only as printed. 180 new men (people.json, confidence unverified, birth as printed; year-only births stored as the year), 201 squad places (21 reuse a staged man with the same id).

Not added (listed): Joseph Harris (Newcastle, staged john-harris), Joseph Bradford (Birmingham, staged john-bradford), George Westwater Smith (Chelsea), John William Smith (South Shields), Thomas Heaton (Oldham): another first name or short form of the same surname staged at that club. Left out: Jimmy Dunne (two births in R-580), men with birth only inconsistent between lead and infobox (John Cull, Robert Gillespie, William Caddick), no birth printed (Ernie Gillatt, Ernest Higginbotham, John Wilkinson, William Edward Adams), Joe Craven and George Smith (Notts, years with ?), Stuart McMillan and Bob Dixon (staged same name), William McAllister (circa birth), nickname-only names. Staged placeholder men whose article gives a real birth (Fred Heap, Thomas Adamson, Billy Harrison, Billy Richardson, Jack Ball, Cyril Matthews, Arthur Gale at Bury; Ernie Hart, Bobby Turnbull, Billy Jackson at Leeds ...) are a corrections job, not written here.

Third Division clubs: only the first search batch (Barrow ... Accrington) was read; Wrexham, Wigan, Coventry, Crewe, Bradford PA, Rochdale, Northampton, Watford, Luton, Palace, Swindon, QPR, Norwich, Newport, Merthyr, Plymouth, Aberdare not searched.

## Fold (R-708, 2026-12-04)
- `incoming/R-708/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 179 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 0 new, 0 identical, 0 differing, 36 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `harry-woods-1890` differs from the top-level record (top-level kept, sources/notes merged)
