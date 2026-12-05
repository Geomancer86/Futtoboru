# R-709: D61 Q-5 fix batch (anomalies of R-703)

Sources read through the fetch tool (a small model summarised each page): unverified, English Wikipedia only.

## Fixed
- (1) Lincoln 1893-94: `john-o-gaunts` (Sincil Bank page: John O'Gaunt's 1884-1895, Sincil Bank opened 1895). `squads.json` row in this folder, BUT the top-level row already holds `sincil-bank` and the fold keeps the top value: PM sets `ground` by hand on the top 1893-94 Lincoln row. 1894-95 Lincoln also says `sincil-bank`; the pages print only "1895", so 1894-95 is left open.
- (2) Seven null grounds, rows in `seasons/1893-94/squads.json` (merge): Grimsby `abbey-park` (core; at Abbey Park 1889-1899), Burton Swifts `peel-croft` (Swifts 1890-1901), Walsall `west-bromwich-road-walsall` (1893-1896), Crewe `alexandra-recreation-ground` ("until 1896"), Ardwick `hyde-road` (season page), Northwich `drill-field-northwich` (season page names the Drill Field for 28 Mar 1894), Rotherham `clifton-grove-rotherham` (moved there 1891, no later move printed; weakest of the seven, the page names no 1893-94 match). No new ground record needed; no duplicates.
- (3) `hyde-road` capacity 40,000 (1904 figure): correction rows `capacity` -> null and a dated note (`old` copied by script). Note: a null capacity must be handled by whatever reads it; the promotion lane should check.

## Left open
- (5) Trent Bridge tenancy: infobox says Notts County 1873-1877 and 1894-1910, text says played there from the 1860s, permanent move 1883 (Forest left), left 1910. The page does not reconcile them; the core record (opened 1883) agrees with the text. Not changed.
- (6, 4) record-gate discrepancies (Newton Heath 15,000 vs 13,000; Port Vale 2,000 vs 3,000) were not part of this row; untouched.

## Not an anomaly
- (7) Liverpool: the 1893-94 season page prints 2 Sep 1893 as the first League match, AWAY at Ironopolis' Paradise Ground (1,500, 2-0), and 9 Sep 1893 as the first home match v Lincoln at Anfield (5,000, 4-0). The staged Paradise note ("first League match 2 Sep played here") is correct; R-703's reading of a conflict was a misreading. Source https://en.wikipedia.org/wiki/1893%E2%80%9394_Liverpool_F.C._season.

## Fold (R-709, 2026-12-04)
- `incoming/R-709/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 8 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `lincoln-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `burton-swifts` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `crewe-alexandra` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `rotherham-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `northwich-victoria` differs from the top-level record (top-level kept, sources/notes merged)
