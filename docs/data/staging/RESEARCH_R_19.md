# R-19 research: Alliance clubs without squads + Newton Heath placeholders (lane, 2026-12-01)

Validator: `validate_staging.py --incoming R-19` = 0 errors.

## Counts
- people.json: 5 new (Hadley, Castle, Stansbie, H. Davies placeholders; George Perrins 1873-02-24 unverified).
- squads: 1889-90 3 clubs (St George's 2, Long Eaton 1, Grimsby 1), 1890-91 2 clubs (St George's 7, Long Eaton 1), 1891-92 4 clubs (St George's 3, Long Eaton 1, Darwen 1, Wednesday 1).
- proposed/staging_corrections.json: 6 born/confidence rows (G. Evans 1864-06-27, J. Clements 1867-11-03, W. Harrison 1867) + 9 notes (Newton Heath men: birthplaces, careers).
- proposed/core_corrections.json: 2 (Hopewell 1864 -> 1867, Hutchinson 1865 -> 1870-07).

## Sources that worked
Wikipedia: Birmingham St George's and Mitchells Brewery club pages (named players and who left when), player pages (Siddons, McVicker, Kinsey, Perrins, Harrison, Hopewell, Hutchinson, Thraves, Smith), category pages, List of Sheffield Wednesday/Forest/Lincoln/Grimsby/Crewe players (100+ apps only; nothing for 1889-92 beyond already staged men), 1889-90/1891-92 Football Alliance pages. mufcinfo.com player archive pages (`a-z_player_archive_pages/<surname>_<first>.html`): birthplace and career, rarely a birth date.

## Dead ends (not retried)
- 11v11.com: HTTP 403. national-football-teams.com not used (bot check).
- No Wikipedia season pages (404) for Forest 1889-92, Wednesday 1891-92, Lincoln, Darwen, Burton Swifts; Darwen player category holds modern men only; Long Eaton / Burton Swifts club pages name no 1889-92 players.
- Club-history sites for Lincoln (weareimps.com history), Darwen (darwenfc.co.uk) turned up in search but give no line-ups; the Football Alliance match-by-match book (SoccerData) is the only line-up source and is not online.

## Gaps
- Still no squad: Burton Swifts (no staged ground either; Hadley is only in his person note), Crewe/Grimsby/Forest/Lincoln beyond the staged men, Wednesday 1890-92, Darwen 1889-91, Long Eaton beyond Hutchinson/Thraves.
- Newton Heath placeholders with no birth date online (mufcinfo "Unknown"): Craig, Sneddon, Sharpe, Slater, Felton, Wilson, Denman, Henrys, Mathieson, Mitchell, Donaldson (404), Pedley (404), Charlie Harrison (404).

## Unsure pairs / flags
- john-clements-1865 (b. 1867-11-03, Marnham) is almost certainly core john-clements-1864 (Notts County Oct 1888, to Newton Heath Oct 1890): dedupe candidate for R-01b.
- andrew-mitchell-1865 joined Newton Heath only in Sept 1892 (age 22): R-03 squad entries 1889-90 and 1890-91 are wrong; remove.
- Kinsey: club page says Wolves Jan 1891, his own infobox says St George's 1891-93; staged 1890-91.
- billy-hutchinson-1865 (core, Stoke 1888-89) taken as William Hutchinson b. 1870; hopewell core pair taken as the same man.
- Harry Davies and Harry Stansbie: season at St George's not stated; placed unverified.

## Next ideas
1. Burton Swifts ground + squad (Wikipedia player pages naming Burton Swifts 1891-92 from the category list: Tom Hay, Andrew Mitchell, Haydn Morley etc. have 1890s-later years).
2. Hunt Alliance men through Wikipedia player pages of later League men (search "Football Alliance" + club in infoboxes).
3. Newton Heath Donaldson/Pedley/C. Harrison via other mufcinfo URLs or Wikipedia.

## Fold (R-19, 2026-12-01)
- `incoming/R-19/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1890-91/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - seasons/1889-90/squads.json: `birmingham-st-georges` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `long-eaton-rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
