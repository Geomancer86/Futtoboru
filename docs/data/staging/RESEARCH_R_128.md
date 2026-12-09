# R-128 research: England XIs sweep from RSSSF (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-128`: 0 errors, 0 new warnings. Model: Sonnet. Sources through the fetch tool only: rsssf.org England international results `tablese/eng-intres1872.html` (1872-1899), `eng-intres1900.html` (1900-1919), `eng-intres20.html` (1920-29), `eng-intres30.html` (1930-39), and the Wikidata SPARQL endpoint (query.wikidata.org: members of the England national football team, `wdt:P54 wd:Q47762`, by birth-year band). The fetch tool summarises pages (it will not print the page verbatim), so every XI is as the summary reported it; confidence stays `unverified`. The index page `eng-intres.html` lists the decade pages; none of them was blocked.

## Counts
- `proposed/staging_corrections.json`: 42 note rows (England XI, captain, referee appended to the staged event's notes, `old` = current notes) + 2 date rows.
  - Staged England events that had no England XI: 7 continental-tour matches 1908-09 (Austria x3, Hungary x3, Bohemia), the void Ibrox match 5 Apr 1902 (RSSSF lists it as UNOFFICIAL, with an XI), 1920 and 1921 Wales, 1925 France, 1926-27-29 Scotland, 1929 Spain, 1930 Scotland and Germany, 1930-37 Northern Ireland/Scotland/Wales/France/Germany/Hungary/Czechoslovakia matches, the Battle of Highbury (14 Nov 1934), the 1937 Hampden record. The two double events (9 Apr 1932 and 14 Apr 1934 each exist twice under two ids) got a row each.
  - Date rows: `press-1891-england-v-scotland` is staged on 1891-04-04; RSSSF has 06/04/1891 (Ewood Park) (announced and effective moved together).
  - Skipped on purpose: `press-1932-1207-england-austria` (another lane), every event from May 1938 on (R-126 gave them XIs), the amateur and Olympic England events (not on the RSSSF full-international list), and every 1889-1914 Home Championship event (they already carry an England XI from englandfootballonline / welshsoccerarchive).
- `era/events.json`: 64 new news-only events for England matches RSSSF lists that were not staged at all: 3 of 1888, 25 Oct 1919, then 1920-1937 (Home Championship fixtures of 1920-29 that R-110/R-114 skipped, the 1921-1937 continental tours and friendlies 1923-1937). Each has venue, score as printed, attendance (not for 1888 or 1919: see gaps), goals as the summary printed them, full England XI with clubs and the captain, referee. Scope countries: Northern Ireland is `ireland` (the staged convention), Czechoslovakia `czech-republic`.
- `people.json`: 101 England internationals not yet staged, each with the Wikidata birth (QID in the sources and notes), birthplace and the club RSSSF prints; ids by the Wikidata label (e.g. `sammy-crooks-1908`). All 101 births are full dates from Wikidata (a Wikidata date is not checked for day precision).

## Name notes (RSSSF differs from the usual name)
- Alfred Bowyer (Corinthians 1923-24) and Alfred Bower (Corinthians 1925-27) are almost certainly one man (Alf Bower, Wikidata Q4722355); staged as `alfred-bower-1895`, RSSSF's "Bowyer" is flagged in the note. `John Silcock` and `Jack Silcock` (Manchester United) are one man.
- "Errington Keen" = Eric Keen (Q1781828); "James O'Dowd" = Peter O'Dowd (Q3376789, called Jimmy); "Kenneth Hegan" = Jackie Hegan; "Edward Harper" = Ted Harper; "Samuel Crooks" = Sammy Crooks; "Cecil Holden-White" matched to Wikidata "Cecil White" (Q5056359) by name and age only. "Harry Holdcroft" (RSSSF) is the staged `george-holdcroft-1909`.
- Reused, not re-added (staged under another spelling or placeholder id): Ted Taylor, Frank Jefferis, Syd Puddefoot, Billy Garraty, Arthur Henfrey, Bob Kelly, Bob Benson, Bert Bliss, Alf Baker, Tim Williamson, Billy Kirton, Bill Rawlings, George Molyneux (`george-molyneux-1865`, birth 1875-07-31 there against 1875-07-24 on Wikidata) and Hugh Moffat (`hugh-moffat-1865`, 1885-01-24 against 1885-01-12): the two birth-date disagreements are for the PM to settle.

## Unsure pairs for dedupe
- `bert-read-1865` (placeholder) v the new `albert-read-1893` (Tufnell Park 1921, Q4711086).
- `e-lilley-1868` v Harry Lilley (Q5670629, b. 1868 Staveley, Sheffield United 1892): not added; probably the same man, birth dates differ.
- Wikidata has two entries for some men with two dates (Howard Baker 1892-02-13 / 02-15 used the first; Ronnie Dix, not touched).

## Gaps (not read or not possible)
- The 1888 matches and the 25 Oct 1919 match have no attendance (the 1888 and 1919 entries print none or were not read); 1919 scorers were not read. The summary printed only some scorers (the 1899 13-2 and the 1896 Scotland match were not used for goals).
- Referees for the 1930-31 and 1932 Wembley matches (1930-04-05 to 1932-04-09) were not read; the 1923-05-24 Sweden match has no referee on the page.
- Unofficial and wartime England matches (Canada 19 Dec 1891, the 1934 trial, the 1935 Jubilee Fund matches, the 1919 Victory internationals) were not staged.
- Opponent XIs: RSSSF prints England's only for most pages; the other side's line-ups are not staged.
- Event dates: where the summary's date disagreed with the staged one (12/03/1910 for Ireland v England, which is 12 Feb 1910 staged and carries an XI) I trusted the staged date; only 1891-04-06 is proposed as a change.
- Every XI was reported by the page summariser, not copied from the page: names look right but a slip in one man's club is possible (for example the summary once printed "Ellis Blenkinsop" for Ernest Blenkinsop; corrected to the usual first name).

## Next batch ideas
1. Opponent XIs and attendances for the England matches of 1888-1914 from englandfootballonline-free sources (Wales: welshsoccerarchive; Scotland: londonhearts), then the first caps of each new man (squads of their clubs).
2. England internationals 1939-1949 (RSSSF `eng-intres40.html`: wartime matches, 1946-49) with XIs and capped men.
3. Wikidata births for the 100 or so RSSSF names that matched staged men by surname but have only placeholder 1865 records (R-01b method), starting with the 1888-92 caps.

## Fold (R-128, 2026-12-02)
- `incoming/R-128/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 64 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 101 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 44 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
