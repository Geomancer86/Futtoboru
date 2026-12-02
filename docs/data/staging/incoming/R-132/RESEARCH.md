# R-132: Austria 1931-38 internationals, Austrian champions 1915-38, Anschluss line, Magyar Kupa

Validated: `python tools/data/staging.py validate --incoming R-132` -> 0 errors.
Counts: events 46 new (28 Austria internationals 1934-37 not yet staged, the Anschluss line, 17 Magyar Kupa finals), 28 corrections (XI notes on staged events), 187 men (58 with a Wikidata birth, 129 placeholders at 1865), 23 champion squads (seasons 1915-16 to 1937-38).

## Sources
- austriasoccer.at match pages (fetch tool, all open): one page per Austria international 1931 to 1937 (56 read; 16 May 1931 and 7 Dec 1932 already verified in R-127). XIs of both sides (Austria with clubs, opponents by surname), scorers with minutes, crowd, referee, coach. `lsp/l1930_37.html` ends on 24 Oct 1937: no Austria match is listed for 1938 and `lsp/l1938_45.html` redirects to an error page.
- de.wikipedia `Oesterreichische_Fussballmeisterschaft_YYYY/YY` for 1915/16 to 1937/38 (Meistermannschaft with full first names, coach, top scorer, top 3); austriasoccer.at season pages have only the table (no squads). No 1914-15 title exists; 1913/14 (Wiener AF) is before the range.
- de.wikipedia OeFB (dissolution dates) and Gauliga Ostmark; hu.wikipedia Magyar labdarugokupa (finals list, no days or XIs).
- Wikidata SPARQL (query.wikidata.org, fetch tool, exact en label + footballer + a club of the man): 58 births. Items printing two different days keep the year (Hansl, Jiszda, Zankl...); items with disagreeing years or a club list that does not hold the squad club stay at the 1865 placeholder (Putzendopler, Rupec, Nemes S., Regnard, Koch, Schott, Szoldatics...).

## Notes
- XIs were added as `proposed/staging_corrections.json` note rows (28 staged events incl. the four 1934 World Cup matches and 1936-05-06); matches not staged got new events (28). Clubs are as printed (Vienna = First Vienna, Austria Wien = Wiener Amateur-SV / FK Austria).
- Pages with oddities noted on the events: 10 or 12 names printed (Portugal 1936 prints 12 per side), scorer lists that conflict with the score (Hungary 23 May 1937), the abandoned Austria-Italy 21 Mar 1937 (declared invalid by the Svehla-Cup committee, still counted by Austria), unexplained "A" markers.
- Hugo Meisl is the coach until his death (Feb 1937, not read from a page); the 1937 pages print "Verband" then Heinrich Retschury.
- Champion squads list only men the Wikipedia page names with a first name; surname-only men are named in the squad note, not staged. Games/goals per man are not stored.
- Several staged men share names with these ones from other countries (Werner, Schlosser, Binder...): the birth years disagree, so they were kept apart.

## Gaps
- Hungary internationals 1914-38 with Hungary XIs: hu.wikipedia per-year pages (`A_magyar_labdarugo-valogatott_merkozesei_1934-ben`) print scorers, crowd and referee but no XIs (the "Reszletek" pages were not read); Hungary XIs are in the notes only for matches against Austria (surnames from austriasoccer.at). Magyar Kupa: the page lists no finals 1915-21, 1924, 1929, 1936-38 and no days.
- Wikidata births for R-127's 40 Hungarian placeholders: not reached (time).
- Austrian champions: coach and squads before 1915-16 and the unofficial 1914-15 / 1915 titles; first names for surname-only men; games/goals not stored.

## Next
1. Hungary per-match pages (hu.wikipedia `Reszletek`) for the 1914-38 Hungary XIs, plus the R-127 placeholder births.
2. The 56 opponents' XIs of the Austria matches (surname-only in the notes) as men and squads (Italy, Czechoslovakia, Hungary, Switzerland, Germany, Scotland).
3. Austrian cup finals 1930s and the Gauliga Ostmark 1938-45 champions (Admira 1938-39) if wanted.
