# Liverpool accounts 1964-66 (RB3-LFC-AGM): no new sourced figures; the 1965 and 1966 AGM reports are not on the site

Result: none of the wanted 1965 and 1966 figures (profit, bank, wages) was found. CSV: `lfc_accounts6466_RB3-LFC-AGM.csv`.

## Fetch log (one request at a time)
- `playupliverpool.com/tag/agm` (200): 25 posts; Liverpool AGMs listed: 1955-58, 1961, 1962, 1964, 1968, 1970-77, 1991. There is no 1965, 1966 or 1967 AGM post: the site never transcribed them, so the earlier 429s hid a gap, not pages.
- `/tag/balance-sheet` page 1 (200, after a 429 with Retry-After 60): balance sheets of other years only, none for 1963-67. Pages 2-5 not fetched.
- `/1968/07/26/liverpool-f-c-the-annual-meeting-of-1968/` (429, Retry-After 3600, over the 15 minute limit): fetching of the site stopped as instructed. It may print 1966-67 comparisons; best next read after an hour.
- `/1966/11/30/everton-own-40-of-liverpools-shares/`: read only via a search summary (Daily Mail, 30 Nov 1966): Everton holders own 40 pct of Liverpool's 12,000 pounds capital (4,760 vs 2,341 for Liverpool's directors). Context only.
- Second reads: bluecorrespondent July 1965 holds Everton's report only. Chester Report 1968 (archive.org op1269254) is a scanned PDF with no text layer (needs OCR) and its tables are league aggregates. lfchistory.net season pages carry matches, not finance.

## Mapping to the game (Liverpool 1965-66, `proposed/club_setup_START65-06.json`)
- Opening balance 75,400: generated, 0.25 x wage bill plus 2 pounds a seat (economy_build START65-06, Division 1 balance factor 1.0). No sourced cash figure exists for any year (the 1964 AGM printed none), so inside/above/below cannot be judged.
- Wage bill 94,700: 22 players x leading-band weekly wage x 52 x Division 1 factor 0.84. Sourced: Liverpool 1963-64 about 59,100 (derived, low); Everton 1964-65 76,687 (up 7 pct on 71,418). The game is about 60 pct above Liverpool's 1963-64 and 23 pct above Everton's 1964-65. Two more years of 7 to 15 pct rises would give roughly 70,000 to 80,000, so the game sits above that range by about 15 to 35 pct (inference, not a source).
- Members' money 97,000: 1.02 x wage bill (Everton's ratio). Sourced: Liverpool 63,000 (1963-64), Everton 78,572 (1964-65). Plausible Liverpool 1965-66 about 70,000 to 90,000: the game is at or above the top (inference).
- If a card wants a fix: lower the Division 1 wage factor 0.84 toward about 0.65, or read the 1968 AGM first.
