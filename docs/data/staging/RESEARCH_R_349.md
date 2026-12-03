# R-349: births for 2025/2026/2025-26 placeholder men (partial)

Model: Sonnet 5.5. Files: `proposed/staging_corrections.json` (born, country, confidence rows) and `proposed/dedupe.json`.

## Method
1. Club season page wikitext (`action=raw`, or the match page named in the placeholder's record for Lanus): a small model listed `Display => link target` of the squad-table rows; no title was guessed (a title the page did not print was dropped, e.g. Pedro Lima at Porto).
2. The link titles were looked up on query.wikidata.org by their English Wikipedia sitelink (exact `schema:name`), giving the man's own item: birth date (kept only at day precision), P1532 country for sport (senior side) or, when that is empty, a single P27 citizenship. Two values or "United Kingdom" mean no country row.
3. A row is written only when the placeholder's name equals the linked name. Rows whose title year differs from the Wikidata birth year were dropped (Luciano, Sao Paulo). Dedupe rows: a dated staged man with the same name and the same birth date.

## Clubs done
Flamengo, Palmeiras, Racing, Lanus, Porto, Bayern, PSV, Sao Paulo, Corinthians, Atletico Mineiro (2025 / 2025-26 pages).

## Gaps and notes
- Men with no link in the table, or with no sitelink/birth in Wikidata, stay placeholders (e.g. Aranha, Figueiredo, Pablo, Martin Barrios, Richard Sanchez).
- Birth precision below day (Micael, Alberto Costa, Guido Della Rovere) was not taken.
- Two Flamengo placeholders for Everton Soares carry the same birth; the PM's `placeholder_born_dupes.py` will pair them.
- Source of all rows is the man's English Wikipedia article plus its Wikidata item; confidence `unverified`.
- Not reached: Arsenal, PSG, Inter and the remaining Brazilian/Argentine and other clubs (Santos, Vasco, Cruzeiro, Boca, River ...). Next batch: the same method for those season pages.

## Fold (R-349, 2026-12-03)
- `incoming/R-349/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 426 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
