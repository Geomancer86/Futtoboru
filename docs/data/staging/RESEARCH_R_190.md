# R-190 research: Hampton split, probable dedupe pairs, country slugs

Sources: en.wikipedia pages named in each dedupe row (fetched 2026-12-02), de.wikipedia Friedrich Franzl, the 1945 and 1941 South American Championship and 1962 World Cup / 1963 South American squads pages. No new research batch.

## 1. Harry Hampton (two men, not the split the brief expected)
- Wikipedia disambiguation: Harry Hampton (footballer, born 1885) is Joseph Harry Hampton, Aston Villa 1904-20, 4 England caps 1913-14; Harry Hampton (footballer, born 1888) is Henry Verner Hampton, Irish half back (born Dublin 1888, died Derby 3 Aug 1946), Dundee 1908-10, Bradford City 1910-14, Distillery 1914-15, 9 Ireland caps 1911-14.
- Staging already holds the Villa man twice: `harry-hampton-1865` (all 11 Aston Villa squads 1904-05 to 1914-15, but the Irish caps in its notes/sources) and `harry-hampton-1865-2` (same birth 1885-04-21, the England caps). Row added: `certain` dedupe keep `harry-hampton-1865`, drop `-2`.
- New record `harry-hampton-1888` (Henry Verner Hampton, born "1888": the page prints year only) in `people.json`.
- Corrections (`proposed/staging_corrections.json`): `harry-hampton-1865` notes (Ireland caps removed, England caps and the split explained) and sources (Irish cap pages removed).
- **Squad entries to move to `harry-hampton-1888`: none.** All 11 staged squad entries (aston-villa, 1904-05 to 1914-15) are the Villa man and stay on `harry-hampton-1865`. No Bradford City, Dundee or Distillery squad names him. Optional later, only from a source that names him: Bradford City 1910-11 to 1913-14, Distillery 1914-15.
- Ireland event notes: the staged caps (8) are the Irishman's; the Wikipedia page counts 9 (one not staged). Any era event or match note that names "Harry Hampton" for Ireland (1911-14 Home Championship rows) points at `harry-hampton-1888`; this lane found none that use the id (only people and squads use it).

## 2. The 29 probable pairs from R-187 (31 rows carry an R-187 note; 29 upgraded)
Upgraded to `certain` in `proposed/dedupe.json` (page career covers both records; keep/drop as R-187 proposed): finlay-speedie, lot-jones, andrew-mccreadie, john-madden (Wikipedia redirects Jake Madden to Johnny Madden), duncan-mclean, james-cleland, john-patrick, george-anderson, john-campbell-1872, adrian-capes, johnny-walker, tom-robertson, george-dougal, charles-leckie, george-livingstone, alf-wood, frank-lloyd, robert-hamilton, charles-webb, albert-lee/bert-lee, jimmy-murray, jack-hall, george-robertson, james-morton, archie-devine, willie-mcandrew, james-bowie, friedrich-franzl, achito-vivas.
- The "seasons overlap at different clubs" flag is mostly the same man's club moves listed a season off, or a few squad entries that belong to a namesake. Doubtful squad entries (the PM may want to remove them after the merge): andrew-mccreadie Rangers 1895-96 (page: Sunderland 1894-96); john-campbell-1872 Rangers 1898-1900 (Rangers winger is the man born 1877); charles-webb Brighton 1910-11 (Charlie Webb of Brighton is another man); jack-hall ardwick 1914-15 (page names no City spell); george-robertson-1865-2 Clyde 1906-11 and Small Heath 1910-14 and Motherwell before 1910 (page: Yoker Athletic to 1910, then Motherwell).
- Field fixes written to `staging_corrections.json`: tom-robertson-1865 and thomas-robertson-1865-3 born 1873-10-17 to 1876-10-17 (page prints 1876); country charles-webb-1865 scotland to england; jimmy-murray-1865-2 england to scotland; albert-lee-1865 scotland to england.
- Not merged:
  - `george-philip-1865-2` / `george-philip-1865`: the page (b. 29 Jul 1878, Edinburgh) has Hearts 1898-1906 and Dundee 1908-11 only. The `-1865` record's squads (Dundee 1897-98, 1912-13, 1913-14) fit no part of that career (he was at Hearts in 1897-98; Dundee after 1911 is not printed), so they belong to another George Philip that took the birth date by mistake. Stays unproven: the `-1865` birth 1878-07-29 should be reset to the 1865 placeholder when someone finds that man. Probable row left as is.
  - `luis-antonio-mendoza-1914` / `jose-luis-mendoza-1914`: two men. The 1945 South American Championship squads page lists both for Ecuador (Emelec): José Luis Mendoza, forward, 1 cap, no birth date; Luis Antonio Mendoza, midfielder, 10 caps, born 25 Aug 1914. The 1941 page has only Luis Antonio. The José Luis record's birth date was copied from his teammate; it should be reset to the 1914 placeholder. No dedupe row.

## 3. For docs/design/STAGING_SCHEMA_PROPOSALS.md section 8 (note only)
- Core `countries.json` spells Libya as `lybia` (name "Lybia"); no staged record uses `libya`, so the staging pack needs no change, but promotion and any future importer must map Libya to `lybia` (or core should be renamed through `aliases.json`, the spelling is a typo).
- Core has no `bermuda` country. No staged person or club uses Bermuda as a country (only era events mention the word); a Bermuda side or man would need a new core country first, like the Hong Kong gap already listed.

## Next
- Verify the squad entries flagged as doubtful above after folding.
- Mendoza and Philip: reset the copied births to placeholders if the PM agrees.

## Fold (R-190, 2026-12-02)
- `incoming/R-190/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 1 new, 0 identical, 29 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/dedupe.json: `('dedupe', 'finlay-speedie-1865', 'finlay-speedie-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'lot-jones-1882', 'lot-jones-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'andrew-mccreadie-1863', 'andy-mccreadie-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'john-madden-1865', 'jake-madden-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'duncan-mclean-1868', 'duncan-mclean-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'james-cleland-1865-2', 'james-cleland-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'john-patrick-1865', 'john-patrick-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'george-anderson-1865', 'geordie-anderson-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'john-campbell-1872', 'john-campbell-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'adrian-capes-1865-2', 'adrian-capes-1865-3', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'johnny-walker-1865', 'john-walker-1865-4', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'tom-robertson-1865', 'thomas-robertson-1865-3', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'george-dougal-1865', 'george-dougal-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'charles-leckie-1865', 'charles-thompson-leckie-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'george-livingstone-1865', 'george-livingstone-1865-3', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'alf-wood-1865-2', 'alf-wood-1865-3', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'frank-lloyd-1865-2', 'frank-lloyd-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'robert-hamilton-1865-2', 'robert-hamilton-1865-5', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'charles-webb-1865', 'charles-webb-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'albert-lee-1865', 'bert-lee-1879', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'jimmy-murray-1865-2', 'jimmy-murray-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'jack-hall-1865-2', 'jack-hall-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'george-robertson-1865-2', 'george-robertson-1865-3', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'james-morton-1865-2', 'james-morton-1865-4', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'archie-devine-1865', 'andrew-devine-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'willie-mcandrew-1865', 'willie-mcandrew-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'james-bowie-1865-2', 'james-bowie-1865-3', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'friedrich-franzl-1865', 'friederich-franzl-1905', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'achito-vivas-1934', 'adelmo-vivas-1934', None)` differs from the top-level record (top-level kept, sources/notes merged)
