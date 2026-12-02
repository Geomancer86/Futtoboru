# R-45 research: Hearts 1896-97 and 1897-98 via londonhearts (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-45`: 0 errors (warnings only; the validator accepts the season ids 1896-97 and 1897-98). Model: Sonnet. Normal fetch tool only (londonhearts.com, en.wikipedia.org); no blocks met. Method as R-40: full names only; a man is reused only when the same club already has him in a staged squad (nickname forms Jimmy/James, Bob/Robert, Davie/David, Pat/Patrick, Dan/Daniel... and single-letter initials ignored); any other same name gets a new `-1865` / `-2` id.

## Counts
- Pages read: both season indexes (`/scores/sea/1896-97.html`, `/scores/sea/1897-98.html`) and every match page with a game link: 47 of 50 fixtures in 1896-97, 45 of 46 in 1897-98. No page: 26 Dec 1896 Clyde, 23 and 30 Jan 1897 Third Lanark (all frozen off), 19 Feb 1898 East Stirlingshire (postponed).
- people.json: 251 new men (236 at the 1865 placeholder, 15 with a Wikipedia birth date set on the record). Reused existing ids for every man the same club already had.
- seasons/1896-97/squads.json: 13 clubs (Hearts 32 men, Dundee 15, Leith Athletic 14, Abercorn 17, St Mirren 14, Celtic 20, Rangers 14, Hibernian 14, St Bernards 24, Clyde 19, Third Lanark 18, Liverpool 13, Newcastle United 3). seasons/1897-98/squads.json: 15 clubs (Hearts 26, Hibernian 22, Leith 20, Partick Thistle 16, St Bernards 23, Celtic 14, Rangers 13, St Mirren 13, Dundee 18, Clyde 15, Third Lanark 13, Liverpool 16, Greenock Morton 11, Kilmarnock 10, Sheffield United 11). Not full squads; no entry copied from another season. Hearts 1896-97 includes the "Heart of Midlothian B" XI of 12 Aug 1896.
- clubs.json: 2 minimal records (newcastle-united, lochee-united).
- era/events.json: 9 news-only events (1896 Scottish Cup final Hearts 3-1 Hibernian; Hearts League title 1896-97; Scottish Cup finals 1897 and 1898 (Rangers); FA Cup finals 1897 (Villa 3-2 Everton) and 1898 (Forest 3-1 Derby); League champions Aston Villa 1896-97, Celtic 1897-98 (Scottish), Sheffield United 1897-98). None was staged before.
- proposed/staging_corrections.json (plain list): 6 rows for 3 staged men: bernard-battles-1865 (1875-01-13), thomas-mcfarlane-1865 (1872), joseph-murphy-1865 (1873), each born + confidence.
- New men with a sourced birth (set directly): Alex Raisbeck 1878-12-26, Harry Rennie 1873-06-01, Albert Buick 1875-01-17, Fred Geary 1868-01-23, Frank Becton 1873-05-11, Archie Goldie 1874-01-05, Bobby Neill 1875-09-24, Bobby Colvin 1876-12-05, Bernard Battles (Dundee and Liverpool ids) 1875-01-13, Tommy Morren 1871-03-27, Walter Bennett 1874-04-29, Jack Almond 1876-11-06, Andy Aitken 1877-04-27, Alexander King (Celtic) 1871-07-27.

## Notes
- Skipped as not full names: surname or initial-only entries (Mckean, Anthony, Barclay, Turner, Barton, Jenkinson, Lee, McGill, Strachan, Davis, Edgar, McCulloch, Hastings, Boyd, Robertson of St Bernards 10 Apr 1897, "Newman-1897-03-20-G"), nicknames with no first name ("Bummer Campbell", "General Stevenson"). "Fatty Foulke" and "Nudger Needham" were matched to william-foulke-1874 and ernest-needham-1873, who Sheffield United already has in staged squads. The site's disambiguation numbers ("James [28] Smith", "John [11] Walker") and "(No.1)" are dropped from names.
- Newcastle United 17 Apr 1897: the page prints only three names (Charlie Watts, Andy Aitken, Thomas Blyth); Celtic 15 May 1897 and Hibernian 1 Jan 1898 pages are partial. Leith Athletic 8 May 1897 names only two.
- English clubs' men (Liverpool, Newcastle, Sheffield United) carry the club's country (unsourced; most Liverpool and Newcastle men of the time were Scots).
- The 1896-97 Hearts match list has Hearts League champions (13-2-3, 28 points) with their last league fixture on 20 Feb 1897; the Wikipedia page gives no date for the clincher, so the event is month-certain.
- The 1896 Scottish Cup final XIs (Wikipedia): Hearts Fairbairn, McCartney, Mirk, Begbie, Russell, Hogg, McLaren, Baird, Michael, King, Walker; Hibernian McColl, Robertson, McFarlane, Breslin, Neil, Murphy, Murray, Kennedy, Groves, Smith, O'Neill. Births already staged for Fairbairn, Begbie, Hogg, McLaren, Baird, Michael, King, Walker, Russell (davie-russell-1871), Breslin, Murray, Kennedy, Groves (1868-08-20, Patrick William Groves). Added here: McFarlane, Murphy. No Wikipedia page: James Mirk, Patrick McColl, William Smith, John O'Neill; Bob McCartney's page has no date. Robert Neil is Bobby Neill (born 1875-09-24; Hibernian 1895, Liverpool 1896-97, Rangers 1897-1904) but no Hibernian squad here carries him, so he is staged as a Liverpool man only.

## Gaps
- No opponent XI printed ("Team Not Available"): Heart of Midlothian B (4 Aug 1896), North of Scotland XI, East Stirlingshire (2 Jan 1897), Greenock Morton (16 Jan 1897, 11 Apr 1898), Blackburn Rovers, Rest of Edinburgh, Lochee United, Armadale, Mossend Swifts, Bolton Wanderers.
- "Armadale" (EoSS R1, 15 Jan 1898) got no club record: Wikipedia's Armadale F.C. (1880) was dissolved in 1894 and the 1910 club did not yet exist, so the club met is unidentified. No men either way.
- Births not found: Tom Robertson (Hearts), Henry Allan, George Livingstone, Charlie Thomson, Harry Storer, Tom Cleghorn (Wikipedia gives 13 Feb 1870 but the category and headline say 1871, so left out) and most Scottish opponents (pages not searched by title).
- Hibernian's "John Robertson" of the 1896 final is linked by Wikipedia to a page titled Thomas Robertson (born 1877-06-06, Lesmahagow; Hibernian 1895-97) but that page does not say he played in the final; not applied to `john-robertson-1865-2`.

## Unsure id pairs
- Same man under two ids, not merged: `bernard-battles-1865` (Celtic) and the new Dundee and Liverpool Battles ids (Hearts 1894-95 also); `alex-king-1865` (Hearts) and the new Celtic Alexander King (both born 1871-07-27, Wikipedia); `willie-groves-1865` and `willie-groves-1865-2`; `joseph-murphy-1865` (Hibernian to 1897, James Joseph Murphy) may equal the new Hibernian `james-murphy-1865` (1 Sep 1897, then Stoke) but the pages print "Joseph Murphy" in 1896-97 and "James Murphy" once, so kept apart.
- 75 of the 251 new men share a name with a man staged at another club; each such record's notes list the other ids (not merged). Obvious movers: Davie Russell (Hearts to Celtic), Bobby Atherton (Hearts to Hibernian), James Mirk (Hearts to Clyde, 6 Nov 1897), Bobby Neill, Hugh Goldie.

## Next batch ideas
1. Hearts 1898-99 to 1900-01 and the unread 1893-95 gaps by the same method (`/scores/sea/1898-99.html`).
2. Births for the 236 placeholders via Wikipedia category pages (Scottish players of Hibernian, Celtic, Rangers, Third Lanark, Dundee, Leith) and the English Liverpool/Sheffield United men in `List of Liverpool F.C. players`.
3. Rangers 1896-98 own squads from the 1897 and 1898 Scottish Cup final XIs (Wikipedia) and Dumbarton/Kilmarnock opponents.

## Fold (R-45, 2026-12-01)
- `incoming/R-45/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 251 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/1896-97/squads.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897-98/squads.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'bernard-battles-1865', 'born', '"1875-01-13"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'bernard-battles-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
