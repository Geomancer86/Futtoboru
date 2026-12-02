# R-105 research: Scotland 1920-25 and Wales 1892-1921 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-105`: 0 errors. Model: Sonnet. Sources: en.wikipedia.org season, club, ground and list pages through the fetch tool (read via its summarising model, so numbers are as printed by that summary), the Wikidata SPARQL endpoint for births. No bot check or refusal met; no curl. Nothing copied from another season.

## Counts
- era/events.json 54: Scotland (19): Division One champions 1920-21 to 1924-25 (5), Division Two champions 1921-22 to 1924-25 (4), Division Two restored 1921, Third Division formed 1923, Third Division champions 1924 and 1925, Division Three abandoned 1926, Scottish Cup finals 1921-25 (5; both XIs, managers, scorers, referees and semi-finals where printed, in the notes). Wales (35): Welsh Cup finals 1893-1915, 1920, 1921 (25: winner, score, venue, replays), Welsh League founded 1904 (champions 1905-21 in the note), Riverside AFC 1899, Cardiff City name 1908, Ninian Park opening 1910, Swansea Town first match 1912, Newport County 1912, Southern League Division Two 1912-13 (the Welsh clubs elected), Cardiff City elected to the Football League 1920, Southern League Welsh Section 1920-21, Aberdare Athletic elected 1921.
- clubs 42 (20 Scottish table-only records, 18 Welsh or border table-only, plus cardiff-city, swansea-town, newport-county, aberdare-athletic with long notes), grounds 6 (Ninian Park, Vetch Field, Somerton Park, Penydarren Park, Sophia Gardens, Athletic Ground Aberdare), places 5 (Cardiff, Swansea, Newport, Merthyr Tydfil, Aberdare; Cardiff has no coordinates), people 5, en + es histories 5 (Cardiff City, Swansea Town, Newport County, Merthyr Town, Aberdare Athletic).
- proposed/staging_corrections.json 3: merthyr-town and aberdare country england -> wales (R-76 staged them as england), merthyr-town notes extended.
- No squads and no cup-final people: the XIs are plain names in the event notes (as R-77), because squad entries need one man = one id and most of these men need the dedupe lane first. `wrexham` already exists in core, so no staged club for it.

## Division One tables (P W D L GF GA Pts)
- 1920-21 (22 clubs, 42 games): Rangers 35-6-1 91-24 76; Celtic 30-6-6 89-31 66; Hearts 50; Dundee 49; Motherwell 48; Partick 46; Clyde 45; Third Lanark 44; Morton 44; Airdrie 43; Kilmarnock 42; Aberdeen 42; Hibernian 41; Hamilton 40; Ayr 40; Raith 37; Falkirk 34; Albion Rovers 34; Queen's Park 33; Clydebank 28; Dumbarton 24; St Mirren 18. Page table marked 'citation needed'.
- 1921-22 (22, 42): Celtic 27-13-2 83-20 67; Rangers 28-10-4 83-26 66; Raith 51; Dundee 49; Falkirk 49; Partick 48; Hibernian 46; St Mirren 46; Third Lanark 46; Clyde 44; Albion 44; Morton 42; Motherwell 39; Ayr 38; Aberdeen 35; Airdrie 35; Kilmarnock 35; Hamilton 34; Hearts 32; Dumbarton 30 (R); Queen's Park 28 (R); Clydebank 20 (R).
- 1922-23 (20, 38): Rangers 23-9-6 67-29 55; Airdrie 50; Celtic 46; Falkirk 45; Aberdeen 42; St Mirren 42; Dundee 41; Hibernian 41; Raith 39; Ayr 38; Partick 37; Hearts 37; Motherwell 36; Morton 35; Kilmarnock 35; Clyde 33; Third Lanark 30; Hamilton 29; Albion Rovers 26 (R); Alloa 23 (R).
- 1923-24 (20, 38): Rangers 25-9-4 72-22 59; Airdrie 50; Celtic 46; Raith 43; Dundee 43; St Mirren 42; Hibernian 41; Partick 39; Hearts 38; Motherwell 37; Morton 37; Hamilton 36; Aberdeen 36; Ayr 34; Falkirk 32; Kilmarnock 32; Queen's Park 31; Third Lanark 30; Clyde 29 (R); Clydebank 25 (R).
- 1924-25 (20, 38): Rangers 25-10-3 76-26 60; Airdrie 57; Hibernian 52; Celtic 44; Cowdenbeath 42; St Mirren 41; Partick 38; Dundee 36; Raith 36; Hearts 35; St Johnstone 35; Kilmarnock 33; Hamilton 33; Morton 33; Aberdeen 32; Falkirk 32; Queen's Park 31; Motherwell 30; Ayr 30 (R); Third Lanark 30 (R).

## Division Two champions and Division Three
- 1921-22 Alloa 26-8-4 81-32 60 (20 clubs); 1922-23 Queen's Park 24-9-5 73-31 57 (Clydebank 2nd, both promoted); 1923-24 St Johnstone 22-12-4 79-31 56 (Cowdenbeath 55 promoted); 1924-25 Dundee United 20-10-8 58-44 50 (Clydebank 48 promoted).
- Division Three 1923-24 (16 clubs, 30 games): Arthurlie 21-5-4 59-24 47; East Stirlingshire 42 (both promoted); Queen of the South 38; Montrose 36; Dykehead 33; Nithsdale 33; Beith 32; Mid-Annandale 31; Royal Albert 28; Dumbarton Harp 28; Solway Star 27; Clackmannan 27; Galston 25; Peebles Rovers 22; Helensburgh 17; Brechin 14. 1924-25: Nithsdale 18-7-5 81-40 43, Queen of the South 40 (promoted), Solway Star 40, Vale of Leven 38, Lochgelly 34, Leith Athletic 31, Helensburgh 31, Peebles 31 ... Montrose 20; Dumbarton Harp resigned. 1925-26: stopped table Helensburgh 38 (30 games), Leith 37 (29), Forfar 35 (28, promoted) ... Galston 12 (15 games); title withheld.

## Welsh and border notes
- Welsh League Division One champions: see the press-1904-welsh-league-founded event. Welsh Cup 1892-93 to 1920-21 finals are the 25 events; no final 1915-19.
- Southern League: Cardiff City Division Two champions 1912-13; Merthyr Town champions 1911-12; Mid Rhondda 1919-20; Welsh Section champions Barry 1920-21, Ebbw Vale 1921-22 and 1922-23.

## Gaps, conflicts and unsure items
- Scottish Division One tables are complete; the Division Two and Three page text was read through a summary. Top scorers are not on the pages.
- 1920-21 table 'citation needed'. The Division Two restoration decision date and the League vote creating the Third Division are not on any page read (dated to the season start).
- Welsh Cup list page: dates, attendances, scorers and line-ups not printed; read through a summary (the replay rows of 1897-98, 1898-99 and 1913-14 show the winner only in the replay row). The Cardiff City page says the Division Two title came in the second Southern League season; the 1912-13 table makes it the third (table used).
- Merthyr Town: Division Two champions 1911-12 or third and promoted: the club page says both. Newport County and Swansea Town founding days are not on the pages; Somerton Park's first match is not stated.
- Cardiff City founding (1899) has a month placeholder. Cardiff place has no coordinates or census (not found in the first 200,000 characters of the page).
- Unsure id pairs: aberdare / aberdare-athletic (same club name, R-76 'aberdare' is table-only); llanelli (Llanelly in the Southern League pages); Wikidata Fred Stewart Q5496345 (b. 1872) not matched to the Cardiff manager (his article was not found), so a placeholder.
- Not reached: Cardiff City squads (no source naming a season's men was read), Welsh internationals, the Southern League 1894-1909 Welsh clubs, Swansea's Welsh Cup 1913 XI, FAW officers, Scottish Division Three clubs' histories and grounds, Scottish Cup earlier rounds. Births via Wikidata for the Scottish XIs were not done (no person records staged for them).

## Next batch ideas
1. Wales 1900-1921 squads and men: Cardiff City, Swansea Town, Wrexham, Merthyr, Newport 1912-21 from season pages (Cardiff City 1920-21 season page) and Welsh internationals 1900-20, with Wikidata births.
2. Scotland 1920-25 squads: club season pages for Rangers, Celtic, Airdrie and the Cup-final XIs as people with sourced births (Gallacher, McGrory, Meiklejohn, Morton), then dedupe.
3. Football League 1920-21 Third Division tables (Cardiff, Swansea, Merthyr, Newport) and the Southern League 1894-1909 Welsh clubs (Cardiff, Barry, Ton Pentre, Aberdare, Llanelly).

## Fold (R-105, 2026-12-02)
- `incoming/R-105/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 39 new, 0 identical, 3 differing, 0 squads unioned
- `era/events.json`: 54 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 3 differing, 0 squads unioned
- `people.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 3 new, 0 identical, 2 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 3 new, 0 identical, 2 differing, 0 squads unioned
- `text/es/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `ton-pentre` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `swansea-town` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `newport-county` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `vetch-field` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `somerton-park` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `athletic-ground-aberdare` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `swansea` differs from the top-level record (top-level kept, sources/notes merged)
  - places.json: `aberdare` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `swansea-town` differs (the longer text kept, sources unioned)
  - text/en/history.json: club `newport-county` differs (the longer text kept, sources unioned)
