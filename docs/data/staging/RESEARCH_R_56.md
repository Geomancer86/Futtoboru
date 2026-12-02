# R-56 research: Ireland 1888-1900 (lane, 2026-12-01)

Validated: `python tools/data/validate_staging.py --incoming R-56` -> 0 errors.

## Counts
clubs 11 (belfast-celtic, shelbourne, bohemians, freebooters, derry-olympic, st-columbs-hall-celtic, 5 army sides), grounds 8, places 5 (with lat/lon), people 4 (IFA/League officers), officials 5, events 28 (8 league champions 1893-1900, 12 Irish Cup finals 1889-1900, 4 foundings, Dalymount 1901 note, ...), en histories 11, corrections 2 (Ballynafeigh lat/lon). No squads: no source prints a line-up.

## Sources used (all Wikipedia, normal fetch)
Irish Cup list + each season page 1888-89 to 1899-1900, Irish League season pages 1892-93 to 1899-1900, County Antrim Shield, Linfield, Glentoran, Cliftonville, Belfast Celtic, Shelbourne, Bohemian, Freebooters, Derry Olympic, St Columb's Hall Celtic, Dalymount Park, Windsor Park, Croke Park, Brandywell, Ulster Cricket Ground, John McAlery, IFA, suburb pages. No bot checks met.

## Irish Cup finals (winner, score, runner-up, venue, attendance)
1889 Distillery 5-4 YMCA (Ulster Cricket Ground, 3,500); 1890 Gordon Highlanders 2-2 Cliftonville (Ulster CG, 4,500), replay 12 Apr 1890 at Ulsterville 3-0 (season page) / 3-1 (Cup list); 1891 Linfield 4-2 Ulster (Solitude, 5,000); 1892 Linfield 7-0 Black Watch (Solitude, 5,500); 1893 Linfield 5-1 Cliftonville (Ulsterville); 1894 Distillery 2-2 Linfield (Solitude, 5,500), replay 18 Apr 3-2; 1895 Linfield 10-1 Bohemians (Solitude, 2,000); 1896 Distillery 3-1 Glentoran (Solitude, 6,000); 1897 Cliftonville 3-1 Sherwood Foresters (Grosvenor Park, 5,000); 1898 Linfield 2-0 St Columb's Hall Celtic (the Oval, 3,000); 1899 Linfield v Glentoran, 2-1 (list) or 1-0 (season page, Glentoran walked off; unsettled), Solitude, 7,000; 1900 Cliftonville 2-1 Bohemians (Grosvenor Park, 5,500). Scorers are in the event notes. Wikipedia prints NO line-ups or referees for any final in this period.

## Irish League tables and champions (Pts; P in brackets when unequal)
- 1890-91 Linfield, 1891-92 Linfield: already staged (HIST-04).
- 1892-93 Linfield 18, Cliftonville 15, Distillery 12, Glentoran 8, Ulster 6, Derry Olympic 1 (withdrew); 3 Sep 1892-3 Apr 1893.
- 1893-94 Glentoran 16, Linfield 14, Cliftonville 10, Distillery 9, Ulster 8 (withdrew), Ligoniel 3; 2 Sep 1893-4 May 1894.
- 1894-95 Linfield 10, Distillery 7, Glentoran 4, Cliftonville 3 (4 clubs, 6 games; page dates 1 Sep-6 Oct 1894).
- 1895-96 Distillery 8 (won play-off 2-1 v Cliftonville, Solitude, 11 Jan 1896), Cliftonville 8, Linfield 5, Glentoran 3.
- 1896-97 Glentoran 17, Cliftonville 11 (beat Linfield 3-2 in play-off for 2nd), Linfield 11, Distillery 9, N. Staffs Regt 8, Celtic 4; 5 Sep-26 Dec 1896.
- 1897-98 Linfield 17, Cliftonville 13 (beat Glentoran 2-0 in play-off for 2nd), Glentoran 13, Celtic 7, Distillery 5, N. Staffs 5; to 21 May 1898.
- 1898-99 Distillery 15 (play-off 2-0 v Linfield, Solitude, 21 Jan 1899), Linfield 15, Cliftonville 12, Glentoran 12, Celtic 6, N. Staffs 0 (withdrew).
- 1899-1900 Celtic 13 (9), Linfield 12 (9), Distillery 12 (10), Cliftonville 10 (10), Royal Scots 5 (7, withdrew), Glentoran 2 (9); 2 Sep 1899-20 Jan 1900. Points for the 2-point win; goal ratio is printed but is not used to decide titles (play-offs were).
Full goal columns (GF-GA) are on the season pages cited by each champion event. Format fact for competitions.json: 1892-93 to 1895-96 four to six clubs, all Belfast except Derry Olympic 1892-93; double round-robin; army regiments in the league 1896-1900; league shrank 10 -> 6 in 1892.

## County Antrim Shield winners (Wikipedia list, not staged as events)
1888-89 Distillery 8-4 YMCA (the page may confuse it with the Cup; unsure); 1889-90 not awarded; 1890-91 Black Watch 4-2 Oldpark; 1891-92 Cliftonville 2-1 Lancashire Fusiliers; 1892-93 Distillery 2-1 Celtic; 1893-94 Cliftonville 2-1 Celtic; 1894-95 Celtic 3-1 Distillery; 1895-96 Distillery 5-0 Linfield; 1896-97 Distillery 2-2, 3-1 Linfield (replay); 1897-98 Cliftonville 2-0 Linfield; 1898-99 Linfield 1-1, 4-0 Linfield Swifts (replay); 1899-1900 Distillery 0-0, 2-0 Linfield (replay). Association founded 23 April 1888 by Ballyclare, Beechmount, Belfast Athletic, Clarence, Cliftonville, Distillery, Linfield, Mountcollyer, Oldpark, Whiteabbey, YMCA. Note: Cliftonville's own page lists its Shield wins as 1891-92, 1893-94, 1897-98 (agrees); Belfast Celtic's page says the 1894-95 Shield (agrees).

## Conflicts / unsure
- 1889-90 replay score (3-0 vs 3-1) and venue Ulsterville; 1898-99 final score (2-1 vs 1-0) and the page's own date typo; 1889 venue blank on the list but Ulster Cricket Ground on the season page.
- Celtic Park (Belfast): league pages show it as home from 1897-98; the club page says from 1901.
- Linfield grounds: Ulsterville 1889-94, opponents' grounds 1894-97, Balmoral/Myrtlefield after; the 1896-97 page already prints Balmoral. Core already has `ulsterville-avenue`; staged `ulsterville-avenue-linfield` is a note to fold, not a second ground.
- `lord-spencer-chichester-1865`: IFA page says president 1880-89; Wikipedia's Lord Spencer Chichester (1775-1819) is a different man. Placeholder birth.
- `charles-vane-tempest-stewart-1852` presidency 1889-1909 rests on the IFA page only; his own page has just the category.
- Bohemians' 1900 Irish Cup final: on the Irish Cup page, not on the Bohemians page.

## Gaps (source ceiling)
- Irish Cup final XIs, referees: none found on Wikipedia; nifootball.blogspot.com has no final posts for 1889-1900 (search returned only Glentoran player profiles; Jim Kelly lists 1895-96 runner-up, Jim Lewis 1898-99). The British Newspaper Archive reports the pages cite are paywalled and not used.
- IFA/League officers: only presidents (Chichester, Londonderry), McAlery as secretary to 1888 and McNeice as first League president. IFA secretaries/treasurers 1888-1900 not found (Wikipedia list pages 404; sir James Wilton pages 404).
- Irish internationals 1888-92 are already in the staged R-11 squads (Linfield, Cliftonville, Distillery, Ulster, Glentoran). No Irish XIs for 1892-1900 are staged, so no new squad entries; Irish Cup scorers' surnames only (Milne, McAllen, Stanfield, Torrans, Peden, Darling...).
- Ballynafeigh coordinates are the south-Belfast ward's, approximate.
- Grosvenor Park, Solitude, the Oval are already staged (R-23); only their finals/hosting history is repeated in the events.

## Next batch ideas
1. Irish internationals 1893-1900 (Home Championship XIs via englandfootballonline / welshsoccerarchive pages, like R-11) with their Linfield/Distillery/Glentoran/Cliftonville clubs for squads 1892-1900.
2. Belfast Charity Cup and Leinster Senior Cup winners, Irish Intermediate/Junior Cup, FAI-era Dublin grounds (Shelbourne Park, Whitehall Farm).
3. Wikipedia player pages of Linfield/Distillery/Cliftonville/Glentoran men (Bob Milne, Olphie Stanfield, Jack Peden) for births and clubs.

## Fold (R-56, 2026-12-01)
- `incoming/R-56/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 25 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/officials.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
