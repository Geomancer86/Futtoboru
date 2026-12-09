# R-444: Pack A short newcomers (Leicester Fosse, Burton Wanderers, Walsall, Luton Town, Gainsborough Trinity)

Branch `ws/R-R-444`, 2026-12-03. Sonnet lane.

## Result (sourced = person record not `placeholder`; before -> after)
| club (season) | before | after | how |
|---|---|---|---|
| Leicester Fosse 1894-95 | 5 | 8 | Wikipedia infoboxes: Bob Gordon (1894-95), Willie McArthur (1894-96), Archie Hughes (1894-95); ids reused |
| Burton Wanderers 1894-95 | 7 | 7 | category and search exhausted; no article places a new man there in 1894-95 |
| Walsall 1896-97 | 5 | 8 | Felix Mooney (1896-97), John Paddock (1896-97), Arthur Griffin (1896-1900); ids reused (2 other staged entries are core men) |
| Luton Town 1897-98 | 6 | 10 | James Docherty (new), Tommy Little, George Perrins (infobox Luton Town 1896-98), Sam Davies (lifted by correction); Bob Donaldson placeholder duplicates `bob-donaldson-1868` |
| Gainsborough Trinity 1896-97 | 8 | 10 | Thomas Jenkinson (new, 1896-97), John Webster (new, 1896-98); Harry Munro lifted by correction (3 placeholder/core-only entries remain) |

## Method
Wikipedia category pages come back truncated through the fetch tool (A to K), so candidates came from the API search (`insource:"<club>"` plus the year) and the category lists; each candidate's wikitext infobox was read for a span covering the season.

## Read and rejected
- Leicester: Harry Trainer (1895-97), Tom Lonie (1896), Jimmy Stevenson (1902), John Walker (b.1866, not at Leicester), Arthur Hadley, Andy Aitken, Rowley, Edwards (1893-94), Henderson, McLeod, Gillies, Keech, Lewis, Mercer, Shinton, Pepper, Blessington, Baird (1895-96), Davy (1895-96), Robertson (1901), Vance (opponent). James Atherton: infobox "1895" only (year, not a season; not staged).
- Burton: Archer, Arkesden, Devey, Haywood, Humpage, Lumsden, Marsh, Mullineux, Shelton, Smallman (R-441); Chatt, Perrins, Sandham, Nash, Hartley mention the club only as an opponent.
- Walsall: George Lewis (1894-96, ends before the season), Jenkyns (1897-1902), Harry Haddon, Haynes, Hingerty, Leatherbarrow, H. Wood, Moffatt, Harvey, Reid, O'Doherty, Crisp (no 1896-97 span).
- Luton: Galbraith (1892-97 and 1898-99; the "1897-98 ?" row names no club), Mark Nicholson (1894-95), Crump (1898-99), Hewitt, Parkinson (no years), McCartney (manager/trainer, no player span).
- Gainsborough: Bryant, Brady, Langham, Peake, Owen Jones, Vail (1899-1900), Calder (1892-93), Petrie, Spiksley, Madden, Gresham, Marsh (1898).

## Unsure
- `bob-donaldson-luton-town-1865` (placeholder) and `bob-donaldson-1868` are the same man (Luton Town 1897-98, 17 apps); both in the squad, not merged here. A dedupe correction would drop the placeholder.
- `sam-davies-1865` was the Bury 1894-95 placeholder; the Sam Davies article places the same man at Bury 1894-96 and Luton 1897-98.
- John Paddock: the article's infobox says Walsall 1896-97, its stats table "1992-93"; staged `john-paddock-1865` carries born 1877 (article: 1876).
- Luton `jimmy-durrant-1865` and `jimmy-durrant-1878`: possibly one man.
- Jack Lord (Leicester): article does not exist, left placeholder.

## Next
1. Walsall/Luton/Burton still need a club-history page (no free XI found); try the Staffordshire Senior Cup and Bass Charity Vase articles.

## Fold (R-444, 2026-12-03)
- `incoming/R-444/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1896-97/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1897-98/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1894-95/squads.json: `leicester-fosse` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `gainsborough-trinity` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `luton-town` differs from the top-level record (top-level kept, sources/notes merged)
