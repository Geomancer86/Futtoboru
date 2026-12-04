# R-448 research: dates for the R-442 county cup finals (D57)

Branch `ws/R-R-448`, 2026-12-03. 66 `press-*-r442-*` events had `dateCertainty: year`; 19 get a day in
`proposed/staging_corrections.json` (76 rows: announced, effective, dateCertainty, notes; `old` copied by script).
Fetch tool only. Web search was used to find URLs, never as a source.

## Dated (per cup)
- Liverpool Senior Cup 1889: 23 Mar 1889, Walton Stiles, "close to 6,000" (bootlefc.com club history; one source).
- Lancashire Senior Cup 1891: 25 Apr 1891 DERIVED (Athletic News Mon 20 Apr "Next Saturday ... final", report 27 Apr); no printed day.
- Sheffield Challenge Cup: 1890 replay 22 Mar 1890 (The Holmes, 5,000; first game 15 Mar 0-0 Bramall Lane 5,500); 1891 21 Mar 1891 (3,500); 1892 12 Mar 1892 (5,000). 1889 and 1893 (reserves, no season page) not found.
- Wharncliffe Charity Cup: 1893 unwon final 24 Apr 1893, Olive Grove, 4,000. 1889 and 1890 not found.
- Glasgow Cup: 14 Dec 1889, 14 Feb 1891, 12 Dec 1891, 18 Feb 1893 (all from Celtic season pages, last Glasgow Cup match listed, none labelled "final"). 1889 (Queen's Park 8-0 Partick) not found.
- Glasgow Charity Cup: 26 Apr 1890, 2 May 1891 (replay), 1 Jun 1892, 27 May 1893. 1890/1891 dates are citation titles on the Wikipedia cup article, not match reports.
- East of Scotland Shield: 2 Mar 1889, 3 Mar 1890, 14 Mar 1891, 27 Feb 1892, 25 Feb 1893 (Hearts season pages; venues Hibernian Park, Old Logie Green, Tynecastle, Old Logie Green, Tynecastle).

## Not found (still `year`)
Birmingham (5), Staffordshire (5), Notts (5), Derbyshire (5), Cheshire (5), Durham (5, no runner-up or score anywhere), Northumberland (5, same),
County Antrim (4), Lancashire 1889/1892/1893, Sheffield 1889/1893, Wharncliffe 1889/1890, Glasgow Cup 1889, Liverpool 1890/1891/1893 already dated by R-442.
Wikipedia cup articles for all of these print no date; Villa/Wolves/WBA/Stoke/Derby/Burton/Notts Rangers/Long Eaton/Heanor/Newcastle/Darlington
pages and the Cheshire/Staffordshire/Derbyshire/Durham cup pages have no final rows. Season pages for Bolton 1890-93, Blackburn 1891-92, Darwen,
Nottingham Forest 1890-91, Wolves 1888-93 and Shankhouse do not exist (404). The Bury 1891-92 final: Everton Chronicles April 1892 only has the
semi-final (Bury beat Everton at Deepdale, 9 Apr 1892; Liverpool Mercury 10 Apr); the final lies outside the pages read.

## Dead or unusable
- wolvescompletehistory.co.uk (Birmingham/Staffordshire Cup ties with dates) refused every connection (ECONNREFUSED, not a bot check). It is the best lead for the 5 Birmingham finals (search listings show a Birmingham Cup final page for 4 May 1889 and 30 April 1892 and 22 April 1893, NOT fetched, so not staged).
- avdb.co.uk (Villa database): per-match pages show the date only as an image/field the fetch did not return, and Villa county cup matches are not listed. chester-city.co.uk: expired certificate.
- playupliverpool.com: dead per brief, not fetched.

## Conflicts (kept, not resolved)
- Glasgow Cup 1892 venue: Cathkin Park (cup article, staged) against Celtic Park (Celtic 1891-92 season page).
- Lancashire Cup 1891: Anfield (Courier) against "Everton's ground" (Athletic News; same ground); crowd about 6,000 (Athletic News) against 7,000 (Wikipedia).
- Wharncliffe 1889-90: staged 3-0 Staveley (cup article); the Rotherham Town (1878) article says the final was 1-1 and Staveley won the replay. Score and date unverified.
- Sheffield 1890: the staged score is the replay; the first game was 0-0.
- Wikipedia SU 1889-90 semi-final printed "17 March 1990" (typo for 1890).
- Unfetched search-result text hinted that the Birmingham Cup 1893 final (staged Wolves 3-1 Villa) may be 3-0 and that 1892 (staged 5-2) lists WBA with 2 goals; not a fetched source, check when wolvescompletehistory.co.uk answers.

## Next
1. Wolves Complete History pages (retry when the host answers) for Birmingham finals 1889, 1892, 1893 and Staffordshire Cup ties.
2. Northumberland/Durham FA records or Newcastle Weekly Chronicle transcriptions for the 10 northern finals; Lancashire FA minutes for the 1889/1892/1893 Lancashire finals (Everton Chronicles April 1892 offset 100000-200000 mid-page, April 1889).
3. Derbyshire/Notts/Cheshire: club histories (Long Eaton Rangers, Derby Midland, Beeston, Crewe Alexandra 'Alex' histories) and Football Club History Database.

## Fold (R-448, 2026-12-03)
- `incoming/R-448/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 76 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
