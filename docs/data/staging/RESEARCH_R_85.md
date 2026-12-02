# R-85 research: identity fixes and R-79 births (lane, 2026-12-02)

Validated with `python tools/data/staging.py validate --incoming R-85`: 0 errors, 0 warnings added. Built on origin/develop 71348e51.

## Counts
- `people.json`: 1 new man, `james-campbell-1875`.
- `proposed/staging_corrections.json`: 175 rows = 1 notes row (`james-campbell-1869`) + 58 births x 3 rows (born, confidence -> unverified, notes) for R-79 placeholders.
- `proposed/dedupe.json`: 43 rows, all with `"mode": "merge"`; see "How to fold the dedupe rows" below.

## 1. James Campbell split
- `james-campbell-1869` stays the Kilmarnock man (James Paterson Campbell, b. 29 Mar 1869, 2 Scotland caps). A notes row replaces his notes (full corrected text in `new`) without the 12 Irish cap lines.
- New `james-campbell-1875`: James Caughley Campbell, b. 5 Sep 1875 Belfast, d. 20 Apr 1946, outside right, Cliftonville; source: nifootball.blogspot.com September 2006 archive (profile: 14 full caps, 1 goal, 1897-1904; Irish League 4 caps 1897-1902). The staged Home Championship rows give 12 caps (the other two are not in a staged championship page). His brother Jack Campbell (Cliftonville, 1 cap 1896) is a different man. Confidence unverified (one blog source; the Dictionary of Ulster Biography entry for "J. Campbell" gives a different profile and was not used).
- Squads: no `remove-squad-entries-only` row is needed. The only squad entries of `james-campbell-1869` are Kilmarnock 1890-91 and 1891-92, which are the Kilmarnock man's; the Irish man appears in no staged squad (no Cliftonville squad exists for 1896-97 to 1903-04).
- Squad additions to make for `james-campbell-1875` when the Cliftonville seasons are built (club `cliftonville`; caps place him at Cliftonville on these dates): 1896-97 (20 Feb 1897 v England, 27 Mar 1897 v Scotland), 1897-98 (19 Feb, 5 Mar, 26 Mar 1898), 1899-1900 (3 Mar 1900), 1900-01 (23 Feb 1901), 1901-02 (1 Mar 1902), 1903-04 (26 Mar 1904). Caps of 18 Feb 1899, 17 Mar 1900 and 14 Feb 1903 name no club, so 1898-99 and 1902-03 are not sourced; the blog says Cliftonville only, and the 1897 Irish Cup final (Cliftonville 3-1 Sherwood Foresters, he scored the first) is a further placement.
- Cap-note lines are copied into the new record's notes; `james-campbell-1869`'s old R-61/R-67/R-79 text goes with the notes row.

## 2. Windridge
`jimmy-windridge-1865` -> `jimmy-windridge-1882`, certain. Wikipedia (Jimmy Windridge): James Edwin Windridge, b. Birmingham 21 Oct 1882, Small Heath 1901-05 (26 league games), Chelsea 1905-11, Middlesbrough 1911-14, Birmingham 1914-16, 8 England caps. The 1902-03 Birmingham season page names a Windridge at Small Heath; his 1902-03, 1903-04 and 1904-05 entries are inside his Small Heath span; there is no other Windridge at the club.

## 3. Probable pairs of dedupe.json (44 unapplied; 43 decided here, 3 left)
Upgraded to certain (26): Windridge, Ross, McInnes (2 ids), Cassidy, Groves, Reynolds, Alf Smith, Ritchie, McKeown, McGhee, Fyfe, Gibson, Cleghorn, Paton, Russell, Cleland, Donnelly, John Darroch, Kelso, Thickitt, William Blair, Boardman, Eccles (2), Gillespie, Stott, Johnny Darroch, Harry Johnson, Woodward. Each row has its page and what it says.
Rejected with a note (not merged, ids stay apart) (13): Arthur Locker, Chevallier-Boutell (F. H. against Frank John), Hogg, Waterston, Lamb, Bell, Crossan, Kelly, Amos, McGinn, Mirk, George Philip (page has Dundee only from 1908), Hood.
Left probable (nothing new read; the Argentine CIHF study of R-24 is the source and was not reopened): `h-monroe-1865` -> `hector-munro-1865`, `jacobs-lomas-1865` -> `frederick-henry-jacobs-1865`. Both drops have no squad entries, so merging them changes nothing in play.
Warnings from the pages for the PM (squad entries that contradict a page, left as they are): Tom McInnes (the Notts County and Forest entries on `tom-mcinnes-1869` belong more likely to Tom McInnes b. 1873; the page never names Forest), Jerry Reynolds (page: Hibernian 1889-95, Celtic 1895-99, staged Celtic 1889-95), Groves (Hibernian 1889-90), McKeown (Hibernian 1890-91), McGhee (staged years differ from Hibernian 1883-88 / Celtic 1888-90), Woodward (`vivian-woodward-1865` has St Bernard's 1902-03, not on his page), Blair (Morton 1900-01 against Third Lanark 1897-1902).

### How to fold the dedupe rows
The old rows have the key (keep, drop, mode None) and are `probable`, so a fold of rows with the same key would keep the old confidence. These rows use `"mode": "merge"` (a new key, the tool treats any mode but `remove-squad-entries-only` as a merge). `staging.py dedupe` then applies the certain ones; `rejected` rows are skipped like `probable` ones. The old probable rows of the same pairs can be dropped or marked `applied` by hand after the merge (the tool reports them as "proposal only"). The pair `tom-mcinnes-1869` / `thomas-mcinnes-1865-2` and `thomas-mcinness-1865` are two rows.

## 4. Births for the 89 R-79 placeholders: 58 found, 31 not
Sources: Wikipedia player pages (searched by name + club + country with the MediaWiki search API; only pages whose club, country and era fit the cap note were used), Wrexham AFC archive (George Wynn id=3347, Arthur Hughes id=3285), Dictionary of Irish Biography (Rollo), Northern Ireland football blog (Campbell, Mercer, McCann, Warren). Welsh Soccer Archive player pages could not be reached: the fetch tool returns no links from the match pages, so no player page URL was found.
Found with a day: 53; year only: 5 (Bert Hall, Gordon P Jones, Tommy D Jones, John Houston, Peter Warren). The row list is the 58 `born` rows of `proposed/staging_corrections.json`.
Conflicts kept in the row notes: D. W. Davies (Wikipedia 4 Oct 1886, Wikidata and Treharris page 1 Oct 1888), Arthur Hughes (Wrexham archive 14 Jul 1883, Wikipedia July 1884; archive used), McKnight (blog 2 May or 2 Feb 1892), McCandless (Wikipedia 29 Feb 1892; other databases 1891 and 1888), Houston (14 May / 17 Sep 1889, year kept), Rollo (DIB 26 Aug 1890, Wikidata 1891).
Identity caveats (all unverified): Jock Cameron (page lists St Mirren and Blackburn; Chelsea not read), Alexander Thomson (club not shown), Andrew Devine (the page is Archie Devine, Falkirk; forename differs), Harry Hampton Aston Villa (page "Joseph Harry"; staged "Joseph Harold"), Frank Buckley (Derby County cap matched on name and era), Mordue/Wall/Boyle by name, club and era.
Not found (31): john-blair-1865-3, william-key-1865, john-fraser-1865-4, george-mcclure-1865 (a database gives 26 Jul 1885, unchecked), edward-maguire-1865, sam-burnison-1865 (only a worldfootball.net listing, 30 Nov 1890, not used), william-charles-davies-1865 (Wikipedia 1881, Wikidata 1883), bill-greer-1865, charles-graham-webb-1865 (Wikipedia's Charlie Webb of Brighton is an England man, so the Irish Webb is unidentified), william-renneville-1865, james-murray-1865-2, billy-bradshaw-1865, james-marshall-murray-1865, paddy-thunder-1865, harry-hampton-1865 (Ireland, Bradford City), jim-mcauley-1865 (a database gives 24 Nov 1889, no named source), james-mcauley-1865, john-mcdonnell-1865, tommy-tait-1865, joseph-t-jones-1865, john-william-williams-1865 (Wikipedia page is James Williams; the date came only from a dead site), james-hanna-1865, joseph-moran-1865, james-gordon-1865-2, leo-f-newton-1865 (b. 1888, month unknown), larry-donnelly-1865, billy-mcconnell-1865 (Wikipedia has no date), harry-seymour-1865 (the Bohemians Seymour is Ted Seymour: name or id may be wrong), henry-martin-1865, john-browning-1865, robert-nixon-1865 (blog: Robert J. "Rab" Nixon, no date).
Sources not used: national-football-teams.com, eu-football.info, englishfootballleaguetables.co.uk, 11v11 (dead per the brief; web-search snippets from them were ignored where they were the only source).

## Gaps and next ideas
1. Remaining 31 births: Welsh Newspapers Online, Irish newspaper archives (not tried), the NI blog player pages by exact URL (search by name finds them only for some).
2. The R-85 warnings above (McInnes, Reynolds, Groves, McKeown, McGhee, Woodward, Blair squad contradictions): a squad-fix lane using `remove-squad-entries-only` rows.
3. Cliftonville squads 1896-1904 from Irish Cup finals and the Ireland line-ups (needs Irish XIs, see R-79 gaps).

## Fold (R-85, 2026-12-02)
- `incoming/R-85/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 43 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 175 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
