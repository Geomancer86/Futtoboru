# R-440: Football Alliance squads 1889-90..1891-92 (D57)

Result: 9 sourced entries added (squads union at fold; no new people, no corrections). The earlier lanes (R-282, R-405, RS-SQ*) had already mined the same Wikipedia/Wikidata P54 spans, so this batch is near the source ceiling.

## Men per club-season (staged + core, non-placeholder), before -> after
Only changed rows: Burton Swifts 1891-92 0 -> 3; Lincoln City 1891-92 4 -> 7; Sheffield Wednesday 1891-92 3 -> 4 (list 4 -> 5); Sheffield Wednesday 1890-91 3 -> 4; Nottingham Forest 1890-91 10 -> 11 (list 15 -> 16). All other rows unchanged (e.g. Long Eaton 1889-90 1, Walsall 1890-91 1 / 1891-92 1, Grimsby 1890-91 2, Sunderland Albion 1889-90 3, Bootle 1890-91/1891-92 2-3, Crewe 1891-92 4, Darwen 1889-90 3, BSG 1889-90 3).

## Sources used
- Wikipedia player articles (Johnny_Horne: Burton Swifts 1891-92; Teddy_May: Forest 1890-91, Burton Swifts 1891-93; Harry_Withington and Alf_Jones already staged), Wikidata P54 full statements for Lincoln spans, national-football-teams.com 1889/90-1891/92 pages (Wednesday: Betts, Brayshaw, Spiksley, Bob Brown; Grimsby: no new men).
- Birmingham St George's club article names Ted Hadley (to Burton Swifts before 1891-92), Kinsey, Devey, Davies, Siddons (already staged).

## Dead / empty
- No Wikipedia season pages for Sheffield Wednesday 1891-92, Sunderland Albion 1889-90; Burton Swifts, Long Eaton Rangers, Sunderland Albion club articles name almost no full-name men; national-football-teams Burton Swifts 1891/92 lists no players; Ted Hadley has no article.
- Not added (ambiguous): single-year spans (Jem Bayliss Walsall 1891, Haydn Morley Burton 1890, Macbeth Burton 1892); duplicate-id pairs (David Black 1865-2 vs 1870, James Gillespie 1865 vs 1865-2, Brayshaw 1863 vs 1864, Russell ids) left to dedupe.

## Next
1. Sheffield Wednesday 1890-92, Walsall, Crewe, Long Eaton, Bootle need a printed-XI source (FA Cup ties vs League clubs: Everton/Blue Correspondent, Burnley, lfchistory-style match pages) - none found free yet.
2. owlstalk / Sheffield Wednesday history site and a Walsall history site for Alliance XIs.

## Fold (R-440, 2026-12-03)
- `incoming/R-440/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1891-92/squads.json`: 1 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1890-91/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `lincoln-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
