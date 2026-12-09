# SUCC-R: succession research (D83), partial

Files: `proposed/demography_SUCC-R.json` (kinds `demography`, `school-leaving-law`), `proposed/successions_SUCC-R.json` (kind `succession-model`). Shapes are free rows with id, confidence, sources, quote; they do not match family.json (no `group/key/from`), the PM or SUCC-12 maps them.

## Counts
- Demography: England & Wales 13 marriage-age rows (men/women, 5-year periods 1901-05, 1911-15, 1921-25, 1931-35, 1951-55, 1956-60; women 1946-50); Argentina 6 (City of Buenos Aires only: 1909 table, early 1900s and 1960 text); Scotland 0.
- School-leaving law: E&W 6 (1880, 1893, 1899, 1918, 1947, 1972), Scotland 2 (1872, 1947 in practice), Argentina 1 (Ley 1420, 1884, ages 6-14).
- Successions: England 4, Scotland 2, Argentina 0.

## Source and method
E&W marriage: Registrar General's Statistical Review 1961 Part 2, Table L (archive.org OCR). Read twice; the second read printed raw OCR lines that agree with the first for the staged cells. Men 1946-50 and 1959 cells are OCR-garbled: not staged. These are means for "all bachelors"/"all spinsters" (first marriages) by five-year period; no pre-1901 or 1921 single-year values. Values 1881-1900 not found (the LSE PDF of Table 3.5 1846-1983 redirected to a homepage: dead).
Argentina: Mazzeo and Perelman 2016 (redalyc PDF, text extracted locally with pdftotext). Buenos Aires city, not national. Inside the article the text "alrededor de 25 (women, early 1900s)" conflicts with Tabla 5 (22.9, 1909): both staged, the text row is `unverified`.

## Dead / not reached (not retried)
Cambridge Group blog (graph only, no numbers), LSE PDF (redirect), Vision of Britain (connection refused), parliament.uk Olympic Britain (403), Paperspast (403, Scotland 1909 mean age 29.3 men/26.6 women exists only as a search snippet and covers all marrying, not first: NOT staged), es.wikipedia Ley 1420 (404), Wikipedia "Raising of school leaving age in the UK" (404), Education (Scotland) Act 1945 (404), Joe Shaw (404), CEPAL NP56 PDF (image-only).
Not found: mother's age at first birth (any country), Scotland marriage ages by decade, 1880s-90s and 1960s E&W points, Argentina national marriage ages (a six-jurisdiction 1881-1947 table, "Tabla 4.10", exists but was not read), Argentina and Scotland secretary or director dynasties, Chapman to Shaw/Allison at Arsenal, Moores at Everton (not father to son), committee-picked secretaries.

## Notes for the PM
Everything in successions is a Wikipedia page read, `unverified`. Paisley 1974 and Cobbold 1976 are after 1965 (models only). The 1 April 1947 day is from a search summary, not a page read.

## Fold (SUCC-R, 2026-12-08)
- `incoming/SUCC-R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/demography_SUCC-R.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/successions_SUCC-R.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
