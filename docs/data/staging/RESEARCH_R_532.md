# R-532 (PACK B): club records for R-529's clubs with none, judgement ids, untied clubs

Branch `ws/R-R-532`. Sources: English Wikipedia club and season pages, fchd.info club pages (Football Club History Database, free, asks for acknowledgement), read through the fetch tool (summarised). Dead or not used: web search summaries (used only to find page names). Output: `clubs.json` (20 new), `proposed/staging_corrections.json` (26 rows: 21 event rows with `old` copied by script, 5 club rows).

## The 15 clubs with none
- **Barton Hill**: placeholder-level record (Western League Div 2 1898-99; Wikipedia WL page prints it as the 1895-96 Div 2 champion; no page). Open: town, founding.
- **Bedminster St Francis**: placeholder; not tied to `bedminster` (fchd Bedminster page does not mention it). Open.
- **Bristol Amateurs**: fchd page (1898-99 only, left 1899). Open: town, founding.
- **Cotham** (+ Cotham Amateurs): fchd page, 1897-98 to 1900-01, "Amateurs" added in 1901 (nameHistory from 1901). One record for both row names.
- **Fishponds**: fchd page (1895-96 to 1900-01, left 1901). Open: town, founding.
- **Hanham**: fchd page (1897-99). fchd says any connection to Hanham Athletic (founded 1896, Wikipedia) is unknown: no link.
- **Midsomer Norton**: placeholder (town from the name; left the Western League "to concentrate on the Somerset Senior League"). Not Welton Rovers.
- **Mount Hill**: NOT created. fchd prints Mount Hill changed its name to Bristol East in 1899; row given `bristol-east` (staged placeholder), plus a notes row on `bristol-east`. Wikipedia's 1899-1900 page does not print the rename (found there: Bristol East "debutants").
- **Newton-le-Willows**: Wikipedia page + fchd; founded 1885, dissolved 1911. Combination entry is 1901 (Wikipedia) or 1900-01 (fchd): kept in the note.
- **Paulton Rovers**: Wikipedia, founded 1881, WL 1900-04.
- **Radstock Town**: Wikipedia, founded 1895 (FA), originally Radstock; no rename year printed, so no nameHistory.
- **Warrington**: Wikipedia Warrington A.F.C. (re-founded 1899, dissolved 1902; Combination from 1900). Id `warrington-afc-1899`. Not Warrington Town (1949).
- **Welton Rovers**: Wikipedia, founded 1887, WL 1903-04.
- **Weston (Bath)**: placeholder; not tied to "Weston All Saints" (named on one Bath City history page for 1902 only).
- **Weston-super-Mare**: Wikipedia, founded 1887, WL Div 2 1900-02.

## R-529 judgement ids
- Thames Ironworks = `west-ham-united`: confirmed (staged note: founded 1895 as Thames Ironworks, disbanded June 1900 and relaunched as West Ham United; rows are 1898-1900, i.e. the Thames Ironworks years).
- Millwall = `millwall-athletic`: confirmed (staged record: Millwall Rovers 1885, Athletic 1889; one club, only the printed name differs).
- Bangor FC = `bangor`: kept. Wikipedia Bangor City F.C. covers the 1876 club as Bangor Football Club but does not describe a Combination spell (North Wales Coast League 1893-98 and later). Medium confidence; no other Bangor club of the era has a page.
- Aberystwyth FC = `aberystwyth-town`: kept. Wikipedia: "competed briefly in the Combination before joining the Montgomeryshire and District League in 1904" (undated; consistent with the 1899-1900 row).
- Newtown AFC = `newtown`: kept. Wikipedia Newtown A.F.C.: fears for the club in July 1900, "defunct" in March 1901 (consistent with a single 1899-1900 Combination row); no Combination mention.
- **Rochdale: split.** `rochdale-afc-1896` is right for 1898-99 and 1899-1900 only (Wikipedia: three League seasons 1897-98 to 1899-1900, folded 1 January 1901). The 1901-02 and 1902-03 Lancashire League rows (7th in 1901-02) are Rochdale Town (Wikipedia Rochdale Town A.F.C.: formed 1 January 1901, Lancashire League 1901-02 and 1902-03, 7th both times, a separate club): corrected to `rochdale-town` (staged placeholder), with `founded` 1901.

## Untied clubs
- **Nantwich** -> `nantwich-town` (linked): Wikipedia Nantwich Town F.C.: founded 1884, moved into The Combination in 1892-93, runners-up 1902-03.
- **Wellington Town** -> `wellington-town` (linked): Wikipedia Telford United F.C.: Wellington, Shropshire, renamed Wellington Town 1879, Combination 1901-02, Welsh Cup winners 1901-02 (the staged record's tie). `founded` 1872 added.
- **Whitchurch** -> `whitchurch` (linked): Wikipedia Whitchurch F.C.: Whitchurch, Shropshire, formed October 1871, dissolved 1985, Combination champions 1906, Welsh Cup runners-up 1906 and 1907 (the staged tie). 1904-05 membership is not printed but the same single club is the 1906 champion. `founded` 1871 added. `whitchurch-1892` (1892-93 Welsh Cup) not touched.
- **Workington** -> new `workington-afc-original`: Wikipedia Workington A.F.C. prints the original club joining the Lancashire League in 1901 (closed two seasons later); staged `workington` is the 1921 club. Founding year unset.
- **Witton Albion** -> new `witton-albion-northwich` (Northwich, first records 1887): the Combination page separates it from Witton (Blackburn), and the Newton-le-Willows page prints Witton Albion in 1897-98. Combination years not printed.
- **Middlewich** -> new `middlewich` (fchd: Combination 1902-03 to December 1905); not `middlewich-rangers`.
- **Coalville Town FC** -> new `coalville-town-1878` (Wikipedia: Midland League after 1899-1900, left 1902-03). Staged `coalville-town` (FA Cup 1893-97) probably is the same club but no page states it: left, **PM may merge**.
- **Chesham 1898-99** -> `chesham-town` (linked): Wikipedia 1898-99 Southern League page links "Chesham" to Chesham F.C. with the note "Changed name to Chesham Town at the end of the season"; Chesham F.C. page: founded 1879, renamed Chesham Town 1899. `founded` 1879 added (nameHistory not staged: the staged record is the Chesham Town name).
- **Bristol Eastville Rovers** -> `bristol-rovers` (linked): Wikipedia 1898-99 WL page links the name to Bristol Rovers F.C. and says it was the only season under that name; the 1899-1900 page says "Bristol Eastville Rovers changed their name to Bristol Rovers". The Bristol Rovers page itself does not print the name.
- **Shildon Athletic** -> new `shildon-athletic`: Wikipedia Shildon A.F.C. says it "re-formed" in 1903 to replace Stockton St John's; whether it equals Shildon Town (1890) is not stated: separate record, no link.
- **South Liverpool** -> new `south-liverpool-1890s` (Wikipedia: African Royal renamed South Liverpool in the late 1890s; The Combination and Lancashire League; New Brighton "a legal continuation" 1921). Not `liverpool-south-end`.
- **Hudson's Liverpool**: left. No page found for a Hudson's works side; staged `hudsons` (FA Cup 1900-02) not tied. Open.
- **Stockton Vulcan** (R-529 list, not in this brief): not touched.

## Checks and caveats
- Correction rows insert `[id]` after the printed club name only in rows with no id; `old` copied by script. Nothing else in the event notes changes.
- fchd pages were read through a summarising fetch tool; lanes should treat their season lines as low confidence. Source "a search summary": Weston All Saints and Bristol East/Mount Hill were found by search but each is ruled by the page quoted.
- Not found: any page for Barton Hill, Bedminster St Francis, Midsomer Norton, Weston (Bath), Hudson's Liverpool.

## Next
1. Birmingham & District League 1898-1905 tables (still no free page).
2. Merge `coalville-town` and `coalville-town-1878` if a page ties them; Hudson's Liverpool and Stockton Vulcan.

## Fold (R-532, 2026-12-04)
- `incoming/R-532/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
