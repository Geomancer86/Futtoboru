# R-187 duplicate review (dup_candidates_2026-12-02)

234 groups of staged people with the same surname and full birth date, each read in people.json and seasons/*/squads.json. No new records.

## Counts (groups)
- certain: 195 groups (210 certain rows; 3-man groups give 2 rows)
- probable: 29 groups (29 probable rows)
- none: 10 groups (no row)

## Method
- certain: first names variants/short forms/middle name added (or a `-2` id for one name), and the two records cite the same person's Wikipedia article or Wikidata QID, or sit at the same club, or one club is named in the other record; no season overlap at different clubs.
- Most placeholders got their birth date from the person's own Wikipedia article, which is why the date matches; that shared article is the main evidence.
- probable: shared article but seasons overlap at different clubs or nationality differs (placeholder nationality is often the club's country), or names not plain variants, or one record has no club to test.
- Keeper: Wikidata QID, then more sources/squad seasons, then id year equal to the birth year.

## Groups with no row (different men or not a merge)
- willie-maley-1868 / willie-maley-1865: the 1895-96 Ardwick "Willie Maley" is named on a season page with no first name; Willie Maley played for Celtic all of 1895-96 (the Ardwick man is probably another Maley, e.g. his brother Tom; unverified)
- thomas-mckeown-1869 / mick-mckeown-1865: Thomas McKeown (Blackburn 1891-92) and Mick McKeown (Celtic/Hibernian, Scotland caps 1889-90): first names not variants
- william-clugston-1869 / john-clugston-1865: William John Clugston and John Clugston are two Cliftonville/Ireland men: first names differ
- bob-brown-1870 / robert-n-brown-1865: Bob Brown (Sheffield Wednesday, England) vs Robert N Brown (Third Lanark, Scotland): common name, nationality differs, no shared source
- harry-hampton-1865 / harry-hampton-1865-2: harry-hampton-1865 carries Ireland caps (Bradford City 1911, Ireland 1911-13) that belong to another man; Wikipedia: the Aston Villa man (Joseph Harry Hampton, b. 1885) has 4 England caps and no Ireland caps. Record needs a split, not a merge
- georges-aeby-1910 / paul-aeby-1910: Georges Aeby (Servette) and Paul Aeby (Young Boys) are different men in the same 1938 Swiss squad
- gregorio-gomez-1924 / juan-gomez-1924: Gregorio Gomez (Guadalajara 1950) and Juan Gomez (Atlas 1954): first names differ
- juan-bautista-villalba-1924 / salvador-villalba-1924: Juan Bautista Villalba and Salvador Villalba: first names differ
- armando-agurto-1927 / diego-agurto-1927: Armando Agurto and Diego Agurto: first names differ
- eliseo-insfran-1935 / eligio-insfran-1935: Eliseo and Eligio Insfran wear different shirts (19 and 22) in the 1958 World Cup squad: two men

## Unsure / next
- harry-hampton-1865 needs a record split (Ireland caps belong to another man, Aston Villa squads to the England man): a staging correction, not a merge.
- john-madden-1865 / jake-madden-1865 (probable): Wikipedia names him Johnny Madden; nothing there calls him Jake.
- probable rows with overlapping seasons (e.g. andrew-mccreadie, john-campbell, george-robertson) may be squad entries wrongly assigned by name; review before `--probable`.

## Fold (R-187, 2026-12-02)
- `incoming/R-187/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 236 new, 0 identical, 3 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/dedupe.json: `('dedupe', 'george-philip-1865-2', 'george-philip-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'finlay-speedie-1865', 'finlay-speedie-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'lot-jones-1882', 'lot-jones-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
