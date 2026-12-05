# R-766: 1894-95 and 1895-96 short clubs, England 1890s follow-on (D67)

Branch ws/R-R-766. Method as R-731: Wikipedia API CirrusSearch regex over the infobox (`years = 189x ... clubs = [[Club`), then `rvsection=0` of each hit. Count rule of `pack_ready.season_report`, on a folded scratch copy (fold + corrections).
Most infobox men of these clubs were already staged by earlier batches; the gains below are the ones whose staged squad row was missing.

Before -> after (11 needed):
- 1894-95: liverpool 5 -> 14, small-heath 8 -> 11, nottingham-forest 9 -> 11, royal-arsenal 8 -> 10, darwen 4 -> 7, rotherham-town 3 -> 4, bolton-wanderers 8 -> 9. Unchanged: walsall 4, burton-swifts 5, grimsby-town 6, burton-wanderers 7, crewe-alexandra 7, leicester-fosse 8 (all infobox men already staged), wolverhampton-wanderers 10 (no further man found).
- 1895-96: bury 7 -> 11, nottingham-forest 8 -> 11, notts-county 10 -> 12, bolton-wanderers 9 -> 12, darwen 6 -> 8, leicester-fosse 6 -> 8, rotherham-town 1 -> 4, crewe-alexandra 4 -> 5. Unchanged: burton-swifts 4, grimsby-town 5, burton-wanderers 7, loughborough 8, preston-north-end 9, west-bromwich-albion 9, lincoln-city 10.
- Clubs under 11: 1894-95 14 -> 11, 1895-96 15 -> 11.

Reused (only staged/core man of the exact name, or both forms printed on the page, and the page ties club and years): william-longden-1866 (Billy Longden page), michael-mcavoy-1865, james-orr-1871, andrew-hannah-1864, john-drummond-1865, neil-kerr-1871 (core), william-joyce-1865, peter-mccracken-1869, neil-mccallum-1868, alex-leake-1871, arthur-littleford-1868, bill-lewis-1865, james-boyle-1865 (core), harry-trainer-1865, william-mcarthur-1865, arthur-brookfield-1865, arthur-wharton-1865 (core), billy-barbour-1865 (core), harry-millar-1873, walter-bull-notts-county-1865, james-iremonger-1865.
Corrections (3 rows): walter-bull-notts-county-1865 born 1871-12-19; james-iremonger-1865 born 1876-03-05 + unverified.
New men (14, unverified, birth as printed): Alexander King, Fergus Hunt (Darwen); David Hannah, John Curran, Hugh Henderson (no birth, placeholder year), James Cameron, Duncan McLean, John McLean (Liverpool); Robert Neilson Brown, Alexander Patterson Gilligan (Bolton); Robert Stevenson (Woolwich Arsenal); Bernard James Lee, Frederick Marginson Collinson (Bury); John Webster (Rotherham Town, no birth).
Strict reuse rule left these as new men although a staged man of the same name and birth exists (possible later merges): alexander-king-1865, fergus-hunt-1876, david-hannah-1867, john-curran-1865, duncan-mclean-1868, john-mclean-1865 (also already at Liverpool 1895-96), bob-brown-1870, robert-stevenson-1865, barney-lee-bury-1865.

Checked, not added: Duncan McNicol, Tom Lonie (Darwen `1894`), Hope Robertson (Walsall `1894`), Gerard Dewhurst (Liverpool `1894`), Wally McReddie and Peter Turnbull (Bolton `1895`), Archie Bastock (Burton Swifts `1893-`), Walter Perry (Burton Swifts 1891-94), Bob Herrod (Rotherham `1891-?`), Will Lilley (Rotherham 1894-95: page prints birth 1885 with career from 1887, staged placeholder is "Will" not "William James": left), Robert Brown and Arthur Brookfield staged at Stoke 1895-96 (page: Stoke 1894-95; not changed). Neil McCallum page bold name is Cornelius "Neil" McCallum (both forms printed).
Stoke note: arthur-brookfield-1865 is staged at Stoke 1895-96 but the page prints Stoke 1894-95, Crewe 1895-1900.

Sites live: en.wikipedia.org API (CirrusSearch, section 0). Not tried (time) or not needed: club history sites. Dead list not used.

## Fold (R-766, 2026-12-04)
- `incoming/R-766/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 0 new, 0 identical, 7 differing, 7 squads unioned
- `seasons/1895-96/squads.json`: 0 new, 0 identical, 8 differing, 8 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1894-95/squads.json: `rotherham-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `rotherham-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `crewe-alexandra` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `leicester-fosse` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
