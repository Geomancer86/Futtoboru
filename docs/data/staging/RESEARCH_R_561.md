# R-561: births for the Scottish 1865-placeholder men of 1905-06..1914-15 (PACK C)

Branch `ws/R-R-561`, 2026-12-04. Sonnet lane, ~80 min. Method of R-536/R-553/R-557, Wikipedia player articles.

## Scope (by script)
843 staged men with born 1865 in a squad of a Scottish club in 1905-06..1914-15. Per club (men): Hearts 86, Queen's Park 53, St Mirren 50, Kilmarnock 47, Partick 46, Morton 46, Hamilton 46, St Bernard's 44, Airdrie 44, Hibernian 40, Port Glasgow 39, Raith 39, Clyde 37, Motherwell 34, Dundee 33, Falkirk 30, Third Lanark 29, Rangers 27, Aberdeen 19, Ayr 12, Dumbarton 12, Celtic 11, Dunfermline 9, Leith 8, St Johnstone 2.

## Method
- Per club: the Wikipedia `Category:<club> players` list (API, fetch tool) matched to the staged names, then the article wikitext: bold full name, birth_date, career box.
- A man is written only when the bold full name equals the staged name (or the staged name plus a post-nominal such as MC), the career box holds the staged club with years covering every staged season of that id, and age is 15-45 at both ends of every season the id appears in any squad (script). Year-only births are written as the year; "c. 1880" and month-only births are not written as dates (month-only -> year).
- Each man gets a `born` row (`old` 1865 by script) and a `confidence` placeholder -> unverified row, source = the article URL.

## Result
`proposed/staging_corrections.json`: 54 men = 108 rows. Men per club (a man in two clubs counted once per club of the staged squads): Clyde 8, Queen's Park 7, Hamilton 7, Airdrie 7, Morton 6, Partick 6, Raith 4, St Mirren 3, Hearts 2, Kilmarnock 2, Hibernian 2. Clubs not reached (no category pass): St Bernard's, Port Glasgow, Motherwell, Dundee, Falkirk, Third Lanark, Rangers, Aberdeen, Ayr, Dumbarton, Celtic, Dunfermline, Leith, St Johnstone. 789 men remain placeholders.
Year-only: Hartness not written; Gildea 1883, Davidson 1876, Wilkie 1876, Rae 1888, Hall 1884, Booth 1882 (month only), Chalmers 1891 (infobox 21 July / lead 22 July conflict), Bradford 1887, Young 1888, Stark 1880 (lead), Cunningham not written, Holbem 1884, McNamee 1891, Waugh 1889.

## Same man under two staged ids (not merged; squads untouched)
- `william-morrison-1865-3` (Clyde 1910-12) and `william-morrison-1865-4` (Raith 1912-14): one article (Billy Morrison, b. 25 Jun 1879, Clyde 1910-12, Raith 1912-16). Both written; merge candidate.
- `herbert-murray-1865-3` (Queen's Park 1910-11): the article also lists Clyde 1906-08, Aberdeen 1908-10, Aberdeen 1912-14; check the Clyde/Aberdeen Herbert Murray ids.
- `john-waugh-1865` (Hearts 1905-08) and `john-waugh-1865-2` (Hamilton, written, b. 1889): the article career has Hearts 1906-08 then Hamilton 1909-14: probably one man.
- `duncan-ritchie-1865` (Raith 1911-12, written) also at Hibernian 1907-11 in the article; no staged Hibernian id found.
- `martin-moran-1865-2`: Chelsea 1905-08 and Hamilton 1909-10 both match the article; written.

## Item 2: Pearson / Porter
- Frank Pearson (article `Frank Pearson (footballer)`, full name Frank Holt Pearson, b. 18 May 1882): Preston 1901-02, Manchester City 1903-05, Chelsea 1905-06, Hull 1906-07. That is ONE man across `frank-pearson-1865` (Ardwick 1903-05) and `frank-pearson-1865-2` (Chelsea 1905-06): no split, a duplicate pair (merge candidate). Not written: bold name has a middle name (Holt) that the staged name lacks; the R-557 Wikidata Q16198170 (b. 1894) is a different man. If the producer accepts name + club + years as enough: born 1882-05-18.
- Willie Porter (`willie-porter-1865`, Chelsea 1905-06): `Willie Porter (English footballer)` full name William Alfred Porter, b. 1884, Fulham 1902-04, London Caledonians 1904-05, Chelsea 1905-07, is the Chelsea man (not written: full name differs). The Scottish `Willie Porter` (William Porter, Raith 1913-19, Hearts 1920-26) is another man; `william-porter-1865` (Hibernian 1898-99) is not him either.

## Listed, not written (full name or years differ; candidates for a looser rule)
Birth printed, staged name shorter than the article name: Archie Boyd (Archibald, 1890, Hearts 1914-16), Lol Abram (Laurence Robert Abrams, 14 May 1889), Jimmy Low (James Low, 9 Mar 1894), Henry Hartness (Hearts 1911 only, b. 1888; staged 1910-11), Thomas Fairfoull (Tom Fairfoul, 16 Jan 1881, Kilmarnock 1904-06), Willie Bulloch (William Bulloch, 18 Feb 1883, Kilmarnock 1909-10), Alex Logan (Alexander, 1882), Andrew McCrae (Andrew Bowie McCrae, 30 Dec 1886), Daniel Drummond (Daniel Gilmour, 27 Apr 1891), Andrew Armour (Andrew D., 24 Jul 1883), William McKenna (William Crea J., 5 Oct 1889), George Ramsay (George Strachan, 18 Oct 1892), Colin Buchan (Colin Linwood, 1890), Robert Young (Robert Thomson, 7 Sep 1886), Robert Young (Robert Miller, 1886), Harry Clements (Harold W., 22 Jul 1883), Tom Paton (Thomas Henry, 8 Nov 1881), Archie McKenzie (Archibald McNeil, 15 Jul 1878), Bobby Houston (Robert Gardner, 28 Jul 1888), Frank Branscombe (Francis Archer, 6 May 1889), George Rae (done), Andrew Donaldson (Andrew Clark, 8 Nov 1886), Alex Thomson (Alexander, 18 Feb 1877), Adam Miller (Adam Galloway, 21 Oct 1887), John McLaughlin (John Herbert, 1890), Andrew Livingston (Andrew Bowie, 6 Feb 1893), John Fulton (John Connell, 1890), William Lindsay (William Whitehill, 1886), William Brownlie (William Hogg, 1882), Fred Gibson (Frederick Thomas Bertrand, 8 Dec 1888).
Years not covering the staged season: James Wilson (St Mirren, article 1898-1904, staged to 1908-09), David Wilson at Hull/Hamilton 1906-07 (article Hamilton 1903-04), William McAulay (Hibernian 1907-09, staged 1906-07), George Allan (staged 1897-98 = age 12: the id mixes the 1885-born man and a 1890s man; split 1897-99 vs 1906-08), James Cunningham (St Mirren 1904-11, staged 1903-04).
No birth printed: Thomas Brown, Robert Stewart, Neil Moreland, Charles Hallwood, Harry Wilson, Robert Wilson, David Melville, Robert Reid, William Smith, Sam Anderson, Willie Paterson, Frederick Martin, William McCartney, Gordon Kerr, Hector McKenzie (QP), James McBean, Jimmy Vallance, John Riley, Thomas Miller, William Templeman, Bobby Williams. Circa only: Robert Robertson (Morton/St Mirren), William Davidson (c. 1883). Not written, already unverified: Hugh Bolton.

## Next
1. Category passes for the clubs not reached (Motherwell, Dundee, Falkirk, Third Lanark, Rangers, Aberdeen, Ayr, Celtic, Dumbarton, St Bernard's, Port Glasgow): same method; Hearts/QP/St Mirren second sweep with the Wikipedia `born` disambiguation titles.
2. Producer rule decision: accept a nickname/short staged name when the article title equals it and the career box matches (about 30 men listed above).
3. Merge pairs: Morrison, Pearson, Waugh, Murray.

## Fold (R-561, 2026-12-04)
- `incoming/R-561/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 108 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
