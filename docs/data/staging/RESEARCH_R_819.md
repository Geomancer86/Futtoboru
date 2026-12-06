# R-819: Uruguayan Primera Division 1901-1910 (results + printed tables)

Sources read: RSSSF tablesu/uruhist.html (tables 1900-1911), es Wikipedia season pages 1901-1910 (fixture list only on 1901, 1905, 1908; table only on 1902, 1903, 1906, 1907, 1909, 1910), en Wikipedia 1902 and 1903 (table, playoff). es 1904 page: 404.

- 1904: no championship. RSSSF says so and the es 1903 page says the 1904 revolution postponed the playoff and no championship was held. Two sources agree.
- Rows staged: 1901 (19 scored, 1 walkover without score), 1905 (13 scored, 7 walkovers), 1908 (69 scored, 20 walkovers, 1 unplayed). Other years print the table only: no results CSV.
- 1903 playoff Nacional 3-2 CURCC: date disagrees (es 28 Aug 1904, en 29 Aug 1904), left blank.
- Table check: tables of all nine seasons are RSSSF as printed (internally consistent, GF = GA). Exceptions (conflict) for 1901, 1905, 1908 only; 1902, 1903, 1906, 1907, 1909, 1910 equal es Wikipedia on every figure.
- Ids: Deutscher = deutscher-fussball-klub-montevideo 1901-03; Teutonia/Montevideo (1905-09) = teutonia-montevideo (same club per R-530, id kept). Nacional 'B' (1906) is a new record in clubs.json.
- season.json: only 1902 and 1906 had a staged file in the research branch (kept all existing content, Uruguay added); 1901, 1903, 1905, 1907, 1908, 1909, 1910 are new files holding the Uruguay edition only, so a fold with another batch's file for those years needs a merge of editions. Calendars have dates only for 1901, 1905, 1908.
- Not done: es 1904 page; match rows for 1902, 1903, 1906, 1907, 1909, 1910 (need a source that prints them, e.g. Historia y Futbol / Uruguay national archives).

Next: R-820 results 1911-1915 Uruguay; a row source for 1902-1907, 1909-1910.

## Fold (R-819, 2026-12-05)
- `incoming/R-819/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1907/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
