# R-442: county and local cup finals 1888-89..1892-93

75 press events in `era/events.json` (id `press-<year>-r442-<cup>-final`, `newsOnly`, confidence `unverified`). Source for every
list: the cup's Wikipedia article (finals table); extra pages named in each event. A web search summary was not used.

## Finals staged per cup (seasons 1888-89, 89-90, 90-91, 91-92, 92-93)
- Lancashire Senior Cup: all 5 (scores, venues, crowds; 1888-89 had a 1-1 draw and replay).
- Birmingham Senior Cup: all 5 (score and runner-up only).
- Staffordshire Senior Cup: all 5 (score and runner-up only; 1889-90 doubled as a Football Alliance match).
- Sheffield Challenge Cup (Wikipedia "Sheffield and Hallamshire Senior Cup"): all 5.
- Wharncliffe Charity Cup: 1888-89, 1889-90 and the 1892-93 "unwon" 0-0 (3 events); 1890-91 and 1891-92 "not completed".
- Liverpool Senior Cup: 1888-89, 1889-90, 1890-91, 1892-93 staged here; 1891-92 is ALREADY staged as
  `press-1892-gate-everton-southport-central-liverpool-cup-final-0426` (not duplicated).
- Manchester Senior Cup: all 5, with printed dates and crowds.
- Durham Challenge Cup: 5 winners only (runner-up, score not printed). Northumberland Senior Cup: 5 winners only, listed by single year
  1888-1892 (not by season).
- Nottinghamshire Senior Cup, Derbyshire Senior Cup, Cheshire Senior Cup: all 5 each.
- Glasgow Cup: all 5. Glasgow Charity Cup: 1889-90 to 1892-93 (1888-89 is already `press-1889-glasgow-charity-cup-renton`).
- East of Scotland Shield (Edinburgh): all 5 (Hearts won all). County Antrim Shield: 4 (1889-90 "Shield not awarded").
- Skipped, already staged: Welsh Cup 1889-93 (`press-188x-welsh-cup-*`), Irish Cup 1889-93, Scottish Cup 1889-93, Durand Cup.

## Dates
Wikipedia prints no final dates except Manchester Senior Cup (all 5). Further dates: Lancashire 1890 (26 April 1890, Wikipedia
Burnley 1889-90 season page), Liverpool 1890 (reports dated 10 April), 1891 (reports dated 28 April), 1893 (Saturday 22 April).
Every other event has `dateCertainty: year` and 1 January of the season's second year as a marker; the real day is not printed.
A final played in a later season than its list row would sit in the wrong year; unknown.

## Gaps
- Dates, venues and crowds for Birmingham, Staffordshire, Durham, Northumberland, Notts, Derbyshire, Cheshire cups, the East of Scotland
  Shield and most Sheffield finals; scores, runners-up for Durham/Northumberland.
- Wikipedia season pages for Bolton 1890-91 and Preston 1892-93 do not exist (404); Villa seasons 1888-93 do not print the cup final dates.
- Renfrewshire Cup page had no finals (only the SFHA link); Edinburgh Shield and North of Ireland Cup pages 404. Not attempted:
  Lanarkshire, Fife, Stirlingshire cups; Leinster/Munster cups; Welsh regional cups; Lancashire Cup dates for 1889, 1891-93 (need Lancashire FA or newspaper archives; Blue Correspondent covers Everton games only).
- Sheffield 1892 and 1893: crowds from the cup page only (5,000; 4,500); the Wikipedia Sheffield United 1891-92 season page prints the
  opponent as "Wednesday Wanderers", the cup page "The Wednesday reserves" (kept both in the event). The season page's date and crowd lay beyond the part read.
- Antrim Shield 1889-90 not awarded: no event.

## Conflicts
- Liverpool Cup 1893 crowd: about 8,000 (Cricket and Football Field), about 10,000 (Liverpool Mercury and Daily Post), "quite 9,000" (Athletic News).
- Liverpool Cup 1890 crowd: "approaching 10,000" (Mercury) against "about 8,000" (Courier); venue Hawthorn Road (Mercury) against "at Bootle" (Courier).
- Manchester 1892 date printed "Saturdaty 23 April 1892" (typo on Wikipedia).

## Clubs with no staged record (printed name kept, not created)
Earlestown (Liverpool Cup 1889), Hooley Hill (Manchester 1889), Ruddington (Notts 1889, 1891), Wilkinson's (Beeston) (Notts 1892),
Crewe Hornets (Cheshire 1891). Unchecked id pairings flagged in the events: `greenhalghs` vs `mansfield-greenhalghs`,
`beeston-fc-nottinghamshire`, `newark-fc`, `macclesfield-town`/`nantwich-town` (1890), `belfast-celtic` (Antrim Shield 1893),
Walsall Town Swifts = `walsall`, Newton Heath LYR = `newton-heath`.

## Next
1. Lancashire FA and Birmingham/Staffordshire cup dates from newspaper transcriptions or club histories (Burton Swifts, Wolves, Walsall, Stoke).
2. Welsh regional cups (North Wales Challenge Cup, Shropshire), Lanarkshire/Renfrewshire/Fife cups, Irish Leinster/Munster.
3. Crowd and date columns for Sheffield Challenge Cup via the Sheffield FA history.

## Fold (R-442, 2026-12-03)
- `incoming/R-442/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 75 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
