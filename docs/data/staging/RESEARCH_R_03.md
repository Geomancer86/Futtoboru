# R-03 research: Football Alliance squads 1889-92

## Counts
- people.json: 50 new men (Hood, Hands, Ollis, Cain with a sourced birth date; Withington quarter-year 1868 and Hollis year 1869 only; the rest placeholder 1865 from a named squad list).
- seasons/1889-90 squads: 3 rows (newton-heath +2 men, sunderland-albion 1, bootle 1).
- seasons/1890-91 squads: 6 rows (newton-heath 16, small-heath 22, ardwick 8 (FA Cup tie only), sunderland-albion 2, bootle 1, walsall 1).
- seasons/1891-92 squads: 4 rows (newton-heath 16, small-heath 24, ardwick 14, walsall 1).
- Validator: 0 errors.

## Sources used
Wikipedia season pages: 1890-91 and 1891-92 Small Heath, 1891-92 Ardwick, 1890-91 Ardwick (FA Cup squad), 1890-91 and 1891-92 Newton Heath (scorers only);
List of Manchester United players (1-24 apps); mufcinfo.com Newton Heath squad pages 1889/90, 1890/91, 1891/92 (names only, no births);
player pages: Edge, Milarvie, McFarlane, Ramsay, Hood, Hands, Ollis, Cain, Hannah, Withington, Joe Davies.

## Gaps (source ceiling)
- Season pages do not exist (404) for The Wednesday 1890-91/91-92, Darwen 1891-92, Lincoln City 1891-92, Burton Swifts 1891-92.
- No squad source found for: Birmingham St George's, Long Eaton Rangers, Darwen, Lincoln City, Burton Swifts, Sheffield Wednesday 1890-92, Crewe, Grimsby, Nottingham Forest (no new men). Bootle (Cain, McFarlane), Walsall (Withington) and Sunderland Albion (Hannah, McFarlane) are thin. Wikipedia club pages (Walsall Town Swifts, Sunderland Albion, Darwen, Bootle) name no further 1889-92 players.
- Darwen England caps (Brindle, Marsden, Marshall, Rostron): pages give no years at Darwen in 1889-92, not added.
- Willie Dunning: Bootle 1891-92 per Wikipedia, but Bootle is not confirmed in a 1891-92 competition, so no Bootle 1891-92 row.
- national-football-teams.com was not used (bot check). Not reached: club-history sites (swfc, bluemoon, Lincoln, Grimsby), englandfootballonline.

## Unsure id pairs
- bob-ramsay-1863 (core, Stoke) taken as Daniel Robertson Ramsay at Newton Heath 1890-91.
- john-clements-1865 (new) vs john-clements-1864 (core, Notts County).
- Ardwick placeholders vs existing Bolton/Derby men (john-milne-1866, david-weir-1863, archibald-ferguson-1863, john-mcvicker-1868, w-hopkins-1865): kept separate.
- mufcinfo lists Joseph Davies at Newton Heath 1891-92; Wikipedia has him at Wolves from 1890: left out.
- Chris Charsley is in staged West Brom 1891-92 and in Small Heath 1891-92 (Wikipedia season page); needs a check.
- Felton: mufcinfo prints George, Wikipedia list Charles.

## Next batch ideas
1. Sheffield Wednesday 1889-92 (club history sites; Wikipedia has no season pages for 1890-92).
2. Walsall/Lincoln/Burton/Grimsby/Crewe via club-history sites and Wikipedia player categories.
3. Newton Heath 1889-92 births for the placeholder men (englandstats / MUFC player databases).

## Fold (R-03, 2026-12-01)
- `incoming/R-03/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 50 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1890-91/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1889-90/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `sunderland-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
