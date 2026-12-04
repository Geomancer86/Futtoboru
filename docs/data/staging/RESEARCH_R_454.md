# R-454 research: Birmingham/Staffordshire Senior Cup finals, Alliance grounds, Wharncliffe 1889-90 (D57)

Files (`proposed/`): `staging_corrections.json` (13 rows: 11 notes on the r442 cup-final events, 2 notes on staged grounds), `core_corrections.json` (7 note rows on core grounds). All `applied: false`; `old` copied by script from the staged event/ground or core ground record. Notes only: no date, venue or score field changes, because no page prints a final's day.

## 1. Birmingham and Staffordshire Senior Cup finals 1888-93
- wolvescompletehistory.co.uk: ECONNREFUSED on two fetches (bare host and www). Recorded dead. avdb.co.uk (Villa) answers but its menu has no 1888-93 season or cup pages reachable; the old avfchistory.co.uk redirects to it.
- Wikipedia season pages read (Aston Villa 1888-89 to 1892-93, WBA 1888-89/89-90/91-92, Stoke 1890-91, Football Alliance 1889-90, Leek, Wednesbury Old Athletic, Burton Swifts, Walsall): none prints a final's date, venue or crowd. Wolves 1891-92 and 1892-93 season pages do not exist (404).
- Official lists (PDF text read with PyMuPDF): Birmingham County FA winners list prints all five Birmingham finals scores as staged (1893: 3-1, not 3-0; 1892: 5-2); Staffordshire FA winners list prints 1889-93 as staged (2-0, 5-3, 4-2, 2-1, 3-0). Score checks only: no dates.
- Found: the 1890 Staffordshire final (Birmingham St George's 5-3 Walsall Town Swifts) was played at the Wednesbury Oval before 4,000 (Wikipedia, Birmingham St George's); St George's trailed 2-3 at half-time. No day.
- Warning put on the Birmingham rows: the Wikipedia Birmingham Charity Cup page lists different matches (Villa v Wolves 6 Apr 1889 3-0, Warwickshire CCC, 5,000; 3 May 1890 2-1 Stoney Lane 6,000; 9 May 1891 3-0 Stoney Lane 6,500; 7 May 1892 Wolves 2-1 Small Heath; 29 Apr 1893 Villa 3-2 Small Heath, Aston Lower Grounds, 8,000). These are not the Senior Cup finals and are not staged as such.
- A web-search summary dated the 1893 Staffordshire final 17 Apr 1893 at the Oval, Wednesbury, 500: the page behind it was not fetched (playupliverpool.com, dead), so nothing is staged from it.

## 2. Alliance clubs' grounds
Sources read: stevesfootballstats.uk per-ground match lists (date, competition, crowd; "highest listed crowd" is NOT a capacity or record), oldvelodromes.co.uk, thecityground.com, Wikipedia (Long Eaton Rangers). Notes appended, no number changed.
- Olive Grove: highest crowd listed 20,000 on 29 Oct 1892 (Wednesday v Sunderland); the page prints 16,871 for the 14 Feb 1891 quarter-final (R-451 recorded 20,000 for that date from Wikipedia): conflict, not resolved.
- Alexandra Recreation Ground (Crewe): built 1877 by Charles Welsh, four acres, 100ft grandstand, cycle track 1885 (10,000), football to 1896; hosted the 1889 FA Cup semi-final and replay (16 and 23 Mar 1889, no crowds listed); highest football crowd listed 8,000 (25 Jan 1896). Rent: none printed.
- Muntz Street, Hawthorne Road, Abbey Park, North Road, Barley Bank, Chuckery: highest listed crowds only (5,000; 3,000; 5,000; 13,000; 10,000; 3,000).
- Long Eaton Recreation Ground: only one recorded visit (Alliance, 23 Nov 1889, 5-3, no crowd); Wikipedia "from its opening in 1885"; no capacity, stands, rent or record anywhere free.
- Not found: Clee Park (no capacity page), Cape Hill match list (stevesfootballstats URL guess 404), rents for any of these grounds, Peel Croft/John O'Gaunt's crowds (Peel Croft page has only 1888-93 cup ties with no crowds before 1892).

## 3. Wharncliffe 1889-90
Decided by the Wikipedia Wharncliffe Charity Cup page: 3-0 is the second replay; games one and two were 1-1 (Bramall Lane, then Olive Grove). The Rotherham Town (1878) article's "1-1 and a replay" agrees. Row added to the event notes. Dates of the three games and the third game's venue not printed. The 1888-89 final (Staveley 1-0, Olive Grove) is unchanged.

## Next
1. A newspaper-text source for the 10 final dates (British Newspaper Archive is paywalled; Welsh Newspapers Online or Papers Past may report Villa/Wolves finals).
2. Wolves Complete History again later (host may return); Villa avdb.co.uk season pages (login-free ones) for the 1888-93 cup finals.
3. Heritage pages for Cape Hill, Clee Park, Long Eaton capacities; Inglis-based sources.

## Fold (R-454, 2026-12-03)
- `incoming/R-454/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_corrections.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
