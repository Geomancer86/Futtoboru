# NAMES-F-VERIFY: female first-name pool rows vs published lists

Pool read from origin/ws/SUCC-12 (not on develop): tools/data/name_pools_female/{england,scotland,argentina}.json, rows by decade 1850-1960.

## England and Wales: 7 decades verified (1900-1960), 1850-1890 stay placeholder
List: ONS "Top 100 baby names in England and Wales: 1904 to 2024" (released 31 Jul 2025), `historicalnames2024.xlsx`, sheet Table_1 (girls), read cell by cell from the saved workbook (not a summary). The ONS lists are SINGLE YEARS at 10-year steps (1904, 1914 ... 1964), not decade totals. Each pool decade is compared to its 4th year (1900s vs 1904 ...); that is a sample, not a decade list. Ranks are exact-spelling.
- All pool names of 1900-1960 are in the year's top 100. Pool names outside the top 20 of that year: 1910 Irene 21; 1920 Violet 29; 1930 Betty 21; 1940 Sheila 21, Brenda 22; 1950 Jennifer 23, Maureen 30. The pool's 1960 row has only 11 names (all present).
- Top-20 lists per year (verbatim) are in the JSON (`list_top20`); the data step can replace or augment from them. Pool order is only roughly the ONS order (e.g. 1900: pool has Dorothy 5th/Doris 3rd; ONS 1904 Doris 3, Edith 4).
- 1850-1890: ONS starts 1904; no GRO list was found or read. Placeholder.

## Scotland: 0 decades verified
NRS pages (`.../names/babies-first-names-1935-1973`, `.../names/babies-first-names`, `files/statistics/babies-names/historic/baby-names-1935-2022-key-findings.pdf`) all returned 404 to the fetch tool; per search snippets NRS holds top-100 per year from 1935 (and full data from 1974), nothing before 1935. The History Scotland "Top 100 ... 1900 and 1950" article redirects to a magazine subscription page (not read). No list read, so all Scotland rows stay placeholder. Next step: the NRS 1935-2022 spreadsheet from another route (producer download).

## Argentina: 0 decades verified
Searches found only recent lists (RENAPER 2012-2024 by province, press 2025) and a Billiken article citing an unnamed 1922-2015 government births database with no per-decade ranks (only "Maria" most repeated 1940-1990, compounds listed unranked). The datos.gob.ar RENAPER dataset page returned 404. No decade list read; all Argentina rows stay placeholder. Next step: the datos.gob.ar births-by-name dataset (1922-2015) fetched by the producer or a route that serves it.

## Dead ends (not retried)
nrscotland.gov.uk x3 (404), historyscotland.com (redirect to subscription), datos.gob.ar/dataset/renaper-nombres-propios-argentina (404).

## Fold (NAMES-F-VERIFY, 2026-12-08)
- `incoming/NAMES-F-VERIFY/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/female_names_verify.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
  - proposed/female_names_verify.json: an incoming record has no id (appended unchanged)
