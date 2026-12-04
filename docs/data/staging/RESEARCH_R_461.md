# R-461 research: northern finals and Cheshire/Derbyshire/Notts finals 1888-93 (D57)

Branch `ws/R-R-461`, 2026-12-03. `proposed/staging_corrections.json`: 48 rows on r442 events (announced, effective, dateCertainty, notes, sources; `old` copied by script; all `applied: false`).
Start state (by script): of 75 r442 events 48 were `dateCertainty: year`; 10 had no runner-up (Durham 5, Northumberland 5); the 25 year-only events of the five cups below are all still year-only except the ones set here.
Fetch tool only; web search used to find URLs, never as a source.

## Northumberland Senior Cup (source: Newcastle United site `nufc.com/html/2013-14html/senior-cup-history.html`, a list of match lines by calendar year)
The page prints day.month, club names and scores, with `(?)` marks and one `void`; no venues, no crowds. Day, runner-up and score set from it:
- 1888 (season 1887-88): West End 6-3 Shankhouse Black Watch, 24 Mar 1888.
- 1889: East End 3-2 Elswick Rangers, 13 Apr 1889 (earlier lines 23 Mar 0-0 and 6 Apr 1-2 "void").
- 1890: West End 5-0 Rendel, 19 Apr 1890 (first game 3-3, 29 Mar).
- 1891: Shankhouse BW 5-0 Rendel, 14 Feb 1891 (0-0 and 2-2 earlier, undated).
- 1892: West End 2-1 Rendel, March 1892: month only (`dateCertainty: month`, day not printed).
- 1893 (not staged, ids stop at 1892): Shankhouse v Rendel 1-1 on 31 Mar 1893 (page key: staged at St James' Park), then Shankhouse by walkover after Rendel refused to play the replay at Blyth. Wikipedia lists "1893 Shankhouse" and its Shankhouse honours "1892-93". Candidate for a new event next batch.
Northumberland FA site (northumberlandfa.com): results page failed to load, no history page. Wikipedia club pages (Newcastle East End/West End, Shankhouse, Elswick Rangers) print no final details. toon1892.com and nufc-history.co.uk: nothing on these finals.
Conflicts/warnings: the nufc page's three East End v Elswick lines are not labelled; the 13 Apr line is taken as the result (winner row). Elswick Rangers article: East End 10-2 Elswick in 1890-91 (Morpeth Herald 31 Jan 1891) is an earlier round, not the final. Wikipedia's table lists single years; the nufc page shows they are the seasons ending in that year.

## Durham Challenge Cup
- durhamfa.com: only the current-season cup page; no history. Wikipedia: winners list only; its reference to the synners.co.uk winners list is a web.archive.org link (dead, not fetched).
- 1888-89: Sunderland Albion 3-0 Birtley at Bishop Auckland (Wikipedia, Sunderland Albion; first attempt abandoned at 2-1; cites Newcastle Journal 15 Apr 1889, a report date). No match date set.
- 1889-90: Sunderland 2-0 Darlington, at Stockton; 1890-91 Darlington 8-1 Bishop Auckland 14 Mar 1891; 1891-92 Bishop Auckland 2-1 Darlington 12 Mar 1892; 1892-93 Darlington 2-1 Bishop Auckland 15 Apr 1893: all from ONE forum thread (nonleaguematters.co.uk, "Durham Challenge Cup - missing results 1883-1914", posts by Karb and G.F.H.), no sources cited. Staged as `day` with the forum caveat in the notes: treat as unverified until a newspaper or the Durham FA confirms. Venues of 1891-93 not printed.
- Not found anywhere free: a Durham FA history page, Sunderland/Darlington/Bishop Auckland heritage pages with the finals (Wikipedia club articles print only honours years).

## Cheshire, Derbyshire, Nottinghamshire
- Cheshire FA (`cheshirefa.com/countycups/senior-cup` is a 404; `/cups` not read), Derbyshire FA (page 404) and Nottinghamshire FA (county cups page did not answer in 30 s): no history or past-winner pages.
- Cheshire: no date or venue for any of the 5 finals in Wikipedia club pages (Crewe, Macclesfield, Northwich, Nantwich, Chester).
- Derbyshire: 1890 venue Matlock Bridge Cricket Ground, Derby (Wikipedia, Derby Midland; cites Evening Telegraph 31 Mar 1890, report date): note added, no date. Side finding: Derby Junction won the 1887-88 final by a 2-0 replay over Staveley (Wikipedia, Derby Junction), outside 1888-93. Long Eaton Rangers, Heanor Town, Ilkeston, Derby County 1891-92 pages print nothing on the finals.
- Nottinghamshire: 1893 final on a neutral ground at Hucknall (Wikipedia, Notts Olympic; cites Mansfield Reporter 31 Mar 1893, report date): note added. Notts Rangers, Newark Town pages: nothing; Beeston page 404.
- Dates for 1889-93 remain year-only for Cheshire (5), Derbyshire (5), Notts (5).

## Unsure / conflicts kept
- Durham dates rest on one uncited forum list (see above); the forum's 1889-90 venue (Stockton) appears in one post only.
- Wikipedia's Durham list had no runner-up; the forum list and the Sunderland Albion article now give them.

## Next
1. Durham FA or Sunderland/Darlington club histories (e.g. Darlington FC history books, Bishop Auckland "The Bishops" archive) to confirm the forum list and give venues.
2. Northumberland 1893 final as a new event (Shankhouse walkover) and venues from newspaper transcriptions.
3. Cheshire/Derbyshire/Notts: club-history pages for Long Eaton Rangers, Crewe "Alex" history, Northwich Victoria and the Football Club History Database for dates.

## Fold (R-461, 2026-12-03)
- `incoming/R-461/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
