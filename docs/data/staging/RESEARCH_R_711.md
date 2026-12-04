# R-711: D61 Q-5 gate deficit, G1 start squads 1919-20 (seven Southern League clubs under 11)

Branch ws/R-R-711, 2026-12-04. Method of R-707. Fetch tool only.

## Result
Men per club-season before>after: swindon-town 10>16; newport-county 5>5, southend-united 7>7, portsmouth 8>8, millwall-athletic 10>10, reading 10>10, luton-town 10>10.
1 new man (Tommy Bolland, Swindon), 5 staged Swindon men reused (exactly one staged man of the exact name in the Swindon squads).

## Sources tried
- Wikidata P54 raw rows (full statements, start and end qualifiers printed, start<=1919 and end>=1920, one birth value) for the seven clubs: 33 rows, all already placed at their club except Robert Brown (Portsmouth, 1911-1920, born 1873: age 46, outside 15-45, left out).
- Wikipedia 'List of X players' pages: Swindon (12 rows cover 1919-20; 6 added), Luton (all 6 staged), Reading (only Joe Bailey, start year '????': left out), Southend and Newport (no row covers 1919-20); no Millwall list page exists.
- Wikipedia category searches 1919/1920 for the seven clubs, then infobox checks of every candidate (Newport 10 men, Portsmouth 17, Southend 20): no span covers 1919-20 (Harry Parkes Newport 1920 only; Albert Fairclough and Andie Newton Southend 1920-21; Lot Jones span blank; Joe Mitchell is South Shields in 1919-20).
- Wikipedia '1919-20 Newport County A.F.C. season': scorers by surname only (Dobson as 'H.Dobson'): no men added.

## Listed, not merged
- swindon-town: Len Skiller: 'len-skiller-1865' also staged but only 'len-skiller-swindon-town-1865' is in Swindon squads: reused.
- swindon-town: Tommy Bolland: 'tommy-bolland-1865' is staged but in no Swindon squad: new club-suffixed id.

## Still short
newport-county 5, southend-united 7, portsmouth 8, millwall-athletic 10, reading 10, luton-town 10. Needs a squad page (club archives, Amber in the Blood) that is not free-fetchable so far.

## Fold (R-711, 2026-12-04)
- `incoming/R-711/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1919-20/squads.json: `swindon-town` differs from the top-level record (top-level kept, sources/notes merged)
