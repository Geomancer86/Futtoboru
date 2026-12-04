# R-719: same-page duplicates of the R-716 men (D61 Q-5, D31)

Branch `ws/R-R-719`, 2026-12-04. Method: the raw wikitext of each R-716 article was read again (infobox name/full_name, birth, years/clubs, bold lead) and every other staged id of that name was checked against the printed club years. A row is `certain` only when the page lists that club with years covering every staged season of the id and the staged name is a form the page prints. The kept id is the one R-716 gave a birth.

## Merged (certain)
- `arthur-gale-west-bromwich-albion-1865` (1932-33, 1935-36; page WBA 1931-36) and `arthur-gale-chester-1865` (1937-38; page Chester 1936-38) into `arthur-gale-bury-1865`.
- `cyril-matthews-stockport-county-1865` (1930-31) and `cyril-matthews-chester-1865` (1931-32) into `cyril-matthews-bury-1865`.
- `bobby-turnbull-1865` (BPA 1919-21; page BPA 1918-25) into `bobby-turnbull-leeds-united-1865`.
- `billy-mcleod-1865` (Lincoln 1906-07; page Lincoln 1906-07) into `billy-mcleod-notts-county-1865`.
- `tommy-gibson-1865` (Forest 1907-08, 1910-15; page Forest 1907-19) into `tommy-gibson-notts-county-1865`.
- `john-stephenson-durham-city-1865` into `jackie-stephenson-durham-city-1865`: the page prints both forms (title Jackie, full name John), Durham City 1924-28, and both ids hold the same three staged seasons.

## Probable (kept in dedupe.json, not applied without --probable)
- `robert-turnbull-1895` into the Turnbull Leeds id: same name form, same birth 1895-12-17 (Wikidata), England cap; no staged squads, RSSSF names Bradford City, page names Bradford Park Avenue.
- `thomas-adamson-bury-1865` into `tom-adamson-1901`: page Tom Adamson (Thomas Kay Adamson) Bury 1920-28, Brentford 1929-34; staged Bury runs to 1928-29, one season past the printed years. The page itself conflicts on birth (infobox 1897-02-12, categories 1901); `tom-adamson-1901` has 1901-02-12, so the birth needs a source pass.
- `billy-mcleod-leeds-city-1865`: page Leeds City 1907-19, staged also has 1906-07 Leeds City where the page has Lincoln.
- `thomas-gibson-1865` (Hearts 1916-17): page prints "Thomas Gibson" and a Hearts loan "1916" only.

## Left (no row)
- `cyril-matthews-notts-county-1865` (1929-30): page Notts 1928-29, Lincoln 1929-30 (0 apps).
- `bobby-turnbull-royal-arsenal-1865`, `bob-turnbull-chelsea-1865` and other Turnbulls: not on the Turnbull page's club list.
- `thomas-gibson-leicester-fosse-1865` (1928-29): page ends 1924.
- `john-stephenson-ashington-1865` (1928-29): Ashington not on the Stephenson page.
- Page oddities noted: Gale death date 13 July (lead) v 13 May (infobox); Stephenson death 1969/1979/1996.

## Fold (R-719, 2026-12-04)
- `incoming/R-719/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
