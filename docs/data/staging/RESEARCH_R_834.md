# R-834: Mexican amateur league 1903-04 .. 1919-20 (RSSSF Mexico pages)

Source: RSSSF `tablesm/mex<end year>.html` (1903-04 = mex1904 ... 1918-19 = mex1919, 1919-20 = mex20); 1916-17 has no season page (404) and is taken from the final table on `mexhist.html`. 1917 page does not exist. The es Wikipedia pages were not needed (every season has a free source). Mexico's calendar is northern, so the editions sit in the existing English season files (`seasons/<YYYY-YY>/season.json`: all editions and fields kept, `mexico` added to `countries`, no countryCalendars entry).

| Season | Clubs | Rows (scored) | Table check | Gaps |
|---|---|---|---|---|
| 1903-04 | 5 | 16 (16) | 5/5 equal | rounds postponed and never played have no row |
| 1904-05 | 5 | 20 (16) | 0/5 (exception) | 3 awards; San Pedro v Pachuca printed only "postponed" (table implies a 0-0, not staged) |
| 1905-06 | 5 | 20 (18) | 2/5 (exception: Country Club, Pachuca, Puebla) | 2 awards; printed Country Club and Pachuca rows disagree with the printed results |
| 1906-07 | 5 | 20 (18) | 2/5 (exception: British, Country Club, Pachuca) | 2 awards |
| 1907-08 | 4 | 12 (12) | 4/4 | none |
| 1908-09 | 3 | 6 (6) | 2/3 (Pachuca printed W-D-L 2-2-1 for 4 matches) | one score printed "uncertain", staged as printed |
| 1909-10 | 4 | 12 (11) | 2/4 (exception: British, Popo) | 1 award |
| 1910-11 | 4 | 11 (11) | 4/4 | round 12 never played |
| 1911-12 | 4 | 12 (3) + 1 playoff | 0/3 (exception) | 9 rows without goals (dns, cancelled, unknown); playoff Reforma 3-0 Pachuca in `_playoff` |
| 1912-13 | 5 | 20 (20) | 5/5 | none |
| 1913-14 | 6 | 30 (25) | 1/6 (exception: 5 clubs) | 4 awards and 1 abandoned/awarded match without goals |
| 1914-15 | 4 | 12 (12) | 4/4 | none |
| 1915-16 | 6 | 22 (22) | Espana 1/1 (W-D-L printed only for Espana) | 8 of 30 results missing ("Some missing results") |
| 1916-17 | 7 | table only | n/a (no results) | no match rows printed; Junior Club withdrew |
| 1917-18 | 7 | 42 (18) | 2/5 (exception: Deportivo Espanol, Junior, Pachuca) | annulled and cancelled rows without goals |
| 1918-19 | 8 | 47 (33) | 3/7 (exception: Deportivo Espanol, Germania, Pachuca, Tigres) | `unk` results; annulled rows |
| 1919-20 | 9 | 22 (15) | 6/6 | Tigres matches annulled |

Notes: `Mexico FC` of 1907-08 and 1914-15 are two different clubs (the first is a Country Club offshoot; the second is Club Mexico per the page's own club list). Centro Union (1918-19) is Club America by the RSSSF 1919-20 note ("reverted to its original name") and is staged under `club-america-mexico-city` with a note. 12 new club records with sources and no identity by position (San Pedro GC vs Mexico Country Club, Espanola B vs Espana de Veracruz left separate). The Tower Cup, the annual England v Scotland match and friendlies are not staged (cups). The 1911-12 title playoff is staged apart.

## Fold (R-834, 2026-12-05)
- `incoming/R-834/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
