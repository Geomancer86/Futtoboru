# R-01 placeholder sweep

## Result
- Staged placeholders at the start: 99 men (confidence `placeholder` in `docs/data/staging/people.json`). 42 upgraded
  (id kept, true date or year in `born`, confidence `unverified`, note "id year is a placeholder"): `incoming/R-01/people.json`.
  Of these 42, 15 have a full date, 1 a year+month, 26 a year only (Wikipedia gives only the year for many).
- Every upgrade is also listed in `proposed/staging_corrections.json` (54 rows: 42 `born`, 12 `country`), because the fold
  keeps the top-level record on conflict. The 12 `country` rows: 11 Scottish men staged as england, and Dick Wilcock / Jack
  Hallam (Welsh) staged as england. The incoming record already carries the corrected country.
- Core: the 82 `placeholder` men in `gamedata/core/people.json` are all "Placeholder filler: generated period name, not a
  historical person" (producer short-squad rule, 2026-11-27). They have no real birth date to find, so
  `proposed/core_corrections.json` is `[]`. Nothing to correct.
- Validator (`validate_staging.py --incoming R-01`): 0 errors.

## Sources
Wikipedia player pages only (fetched with its API and page text; the page itself is cited per record). englandstats.com,
englandfootballonline and club history sites were not needed for the men found; web search returned no usable hit for the rest.

## Probable, not certain identities (flagged in each note)
`billy-walton-1865` (Small Heath from 1888 per infobox), `jack-hallam-1865` (Wikipedia: Small Heath from 1890, staged from the
1889-90 page), `james-weir-1865` (= John Weir, Everton 1887-90, the pair named in RESEARCH_1889-90), `thomas-wyllie-1865`
(Rangers 4 apps vs staged 5), `john-mcpherson-1865`, `robert-marshall-1865`, `bob-blyth-1865` (matched on name and club only).

## Unsure pairs
- RESOLVED: `percy-hislop-1865` (Villa 1891-92) and `david-hislop-1865` (Rangers 1890-91) are ONE man, Percy Hislop aka
  David Hislop, b. 1870-09-12 Glasgow. Both ids upgraded; a later lane may merge the squad entries onto one id.
- RESOLVED (probable): `james-weir-1865` = John Weir b. 1865-01-10 Crossmyloof (RESEARCH_1889-90 unsure pair).
- OPEN: `arthur-locker-1865` (Notts County) vs `william-locker-1865` (Stoke). Wikipedia's William Locker (b. 1866-02-16 Long
  Eaton) played for Stoke 1889, Derby, and Notts County 1888-89 and 1890-92, so "Arthur" may be a mis-name of the same man.
- OPEN: `walter-place-1865`. Wikipedia has Walter Place b. 1869 (wing half, Burnley 1890-1900) and Walter Place b. 1872 (winger,
  "older cousin also Walter Place"). The staged note says senior/father; not upgraded.
- OPEN: `tom-mcknight-1865` (staged Scottish, Villa 1889-90 friendly) vs Wikipedia Tom McKnight, English, b. Apr 1868
  Lichfield, Villa 1890-91. Different season and nationality; not upgraded.
- OPEN (not resolvable with a source here): `jim-smith-1863` vs core `j-smith-1864`; `billy-forrester-1865` (now b. 1869 Stoke)
  vs core `tom-forrester-1865`; `alex-lang-1865` vs core `sandy-lang-1865`; `john-hannah-1865` vs staged Hannahs.
  `bob-davies-1863` / `alfred-davies-1863` and `jack-devey-1866` / `john-devey-1866` were not looked at.

## Left as placeholder (57), no sourced date found
Wikipedia has a page with no birth year or none matching: `ernie-watts-1865` (Small Heath, b. Birmingham, fl. 1889),
`wilton-lines-1865` (b. Birmingham, fl. 1889-90), `james-matthew-1865` (b. Dundee, no year), `james-mcconnell-1865`, `hugh-mair-1865`,
`james-galbraith-1865`, `alf-smith-1865`, `alex-miller-1865`, `billy-bowes-1865`.
No page or no safe match found: sammy-holmes, james-pedley, andrew-mitchell, charlie-harrison, edgar-wilson, arthur-hickton,
george-davis, bill-dickie, sammy-gray, jim-paton, jimmy-jamieson, daniel-kirkwood, willie-orr, james-pittaway,
charles-donnachie, george-evans, john-ashworth, alexander-mclardie, thomas-white, jack-eccles, billy-dunn, thomas-davenport,
billy-pratt, will-gibson, john-scott, alan-maxwell, william-graham, william-jeffrey, george-bateman, billy-fraser,
david-reid, william-hodge, james-mcintyre, james-henderson, john-muir, archibald-mckenzie, john-white, william-wilson,
peter-turnbull, john-hannah, alex-mcdonald, daniel-watson, alex-lang, alex-hutcheson, john-barr (all 1865 ids).

## Next batch ideas
1. R-01b: the 57 left above via paid-free sources not tried here: englandstats.com / englandfootballonline pages, club
   history sites (Burnley, Stoke, Small Heath "Blues" histories), Scottish Football Museum and Rangers/Dumbarton archives.
2. Squad dedupe: merge `david-hislop-1865` onto `percy-hislop-1865` in squads, and decide the Locker pair.
3. Birthplace data: notes now hold birthplaces for 40 men; a `birthplace` field would need a DATA_MODEL change.

## Fold (R-01, 2026-12-01)
- `incoming/R-01/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 0 new, 0 identical, 42 differing, 0 squads unioned
- `proposed/core_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 54 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `sammy-nicholls-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alfred-geddes-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roddy-mcleod-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tommy-arthern-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ike-brookes-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jesse-stanley-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-draycott-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-proctor-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-tunnicliffe-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ted-evans-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-forrester-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bobby-smith-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `francis-banks-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `archibald-barton-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `edward-clarke-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `billy-walton-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dick-wilcock-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-hallam-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-owen-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `len-mudie-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `daniel-spiers-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `alec-stewart-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `archibald-kaye-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `claude-lambie-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jimmy-hill-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-mccoll-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-walker-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-cameron-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-hammond-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bob-cain-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-weir-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-locker-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `thomas-wyllie-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `william-thomson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-mcpherson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `percy-hislop-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `david-hislop-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-marshall-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bob-blyth-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tom-dunbar-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-barker-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `frank-watt-1865` differs from the top-level record (top-level kept, sources/notes merged)
