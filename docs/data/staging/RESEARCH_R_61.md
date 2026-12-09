# R-61 research: Home Championship 1892-93 to 1899-1900 (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-61`: 0 errors (warnings only, all from the existing pack).

## Counts
- era/events: 48 new news-only events, one per match (6 matches x 8 seasons; id `press-<year>-<home>-v-<away>`, kind authority/press, scope = the two countries).
  Each has date, venue, score, attendance, referee, scorers and both XIs with clubs where a source named them. No international match of these years was staged before.
- people: 337 distinct capped men in the XIs; 212 reused (core + staging by surname, first name, birth plausibility and club squad), 125 new (England 26, Wales 48, Ireland 45, Scotland 6).
  34 of the new men have a Wikipedia birth (exact date for 29, year or month for 5); 91 keep the 1865 placeholder (Burnley precedent), ids `<name>-1865`.
- seasons squads: 1892-93 7 clubs (11 men), 1893-94 11 (16), 1894-95 6 (11), 1895-96 2 (2), 1896-97 3 (5), 1897-98 2 (2), 1898-99 3 (4), 1899-1900 3 (6):
  capped men added to the R-43/R-50 club squads of the cap season only where that club and season exist in staging (the pack has no Welsh, Irish or amateur club squads for these seasons).
- `proposed/staging_corrections.json` 172 rows and `proposed/core_corrections.json` 39 rows: person notes = old notes + `R-61: <team> caps in the Home Championship ... (n): date v opponent (ground) for club; ...`.

## Sources that worked (normal fetch tool only)
- **Wikipedia season pages** `YYYY-YY British Home Championship`: dates, venues, scores, scorers, attendances, referees (the small-model summary of the page; 1897-98 to 1899-1900 pages list no attendance or referee for most matches).
- **englandstats.com** `matches.php?mid=47..70`: England XI with clubs for all 24 England matches, the opponent XI as names (no clubs for Wales, Ireland; Scotland XIs from it were used only to cross-check), attendance and referee.
- **londonhearts.com/scotland/games/YYYYMMDD.html**: all 24 Scotland matches, both XIs with clubs and ages (clubs used; ages not staged this batch).
- **Welsh Soccer Archive** `international_details.php?id=43..66`: Wales XI with clubs, referee, attendance (used for the 16 Wales matches against England and Ireland).
- **Northern Ireland Statistics blog** (nifootball.blogspot.com `0NN-<day>-<month>-<year>` match posts, guessed from the numbering; some have XIs, most only header data): Ireland v Wales XIs for 8 Apr 1893 (clubs), 19 Feb 1898 (clubs), 4 Mar 1899 and 24 Feb 1900 (names only).
- **Wikipedia player pages** for births (34 men).

## Dead or refused (not retried, not circumvented)
- englandfootballonline.com: the fetch tool gets ECONNRESET on every page (season index and match pages). Per the brief that is a refusal, the site is dead for this lane.
- englishfootballleaguetables.co.uk: HTTP 403. 11v11.com: HTTP 403 (a search snippet named the Irish XI of 16 Mar 1895; not staged). playupliverpool.com: HTTP 429 (rate limit 3600 s). national-football-teams.com and eu-football.info: not used (dead by the brief).

## Gaps and conflicts
- Irish XIs missing entirely for Wales v Ireland 24 Feb 1894, Ireland v Wales 16 Mar 1895, Wales v Ireland 29 Feb 1896 and Ireland v Wales 6 Mar 1897 (the Welsh XI with clubs is staged; the Irish side is not in any reachable source). Irish men in the England matches and in the 1899/1900 Wales matches have names only (no clubs): englandstats and the blog give none. The 1899 and 1900 Ireland XIs for Wales matches are names from the blog.
- Referees and attendances differ between sources in places: see "Sources differ" in each event note (15 matches). The 1893-04-08 Ireland v Wales ground is Solitude (Wikipedia), Cliftonville Ground (Welsh archive) or Ulsterville (blog).
- Event dates: the Wikipedia pages and englandstats agree for all 48; London Hearts uses the same dates.
- Names in the sources are inconsistent (Jake/John Madden, Ned/Dan Doyle for the same Celtic back, Kitey/John McPherson, Jim Kelly/Miskelly for Ireland 1896); the staged id follows the existing person record.
- 91 new men have no sourced birth (placeholder 1865): mostly Welsh and Irish club players.
- Existing staged men whose births are still the 1865 placeholder were not researched (not in the brief).

## Unsure id pairs (reused ids chosen by squad membership or surname + first name only)
- Both Scotland men called John Campbell: the Celtic man is `john-campbell-1872`; the Rangers John Campbell of 1899 (age 21) is a new id; Dundee's William Thomson of 1896 (age 21) is kept apart from the Dumbarton William Thomson; the Welsh half-back `Jack Jones` has no id match of its own (a new id `jack-jones-1865`), likewise Harold Bowdler (new) v Jack Bowdler (`jack-bowdler-1869`).
- `smart-arridge-1865` v `smart-arridge-1872` (staged duplicates, the first used); `bobby-atherton-1865-2` v `bobby-atherton-1865`; `kenneth-l-anderson-1865-2` v `-1865`; several `-1865-N` Scottish pairs (Hogg, Glen, Murray, Gillespie, Fyfe, Christie, Meehan) where two staged ids look like one man.
- `Robert Torrans` (Ireland 25 Mar 1893, londonhearts) probably an error for Robert Stewart (englandstats' Irish left back in the England match); staged as a new man, flagged here.
- Winckworth reused as `w-winckworth-1870` and Stanbrough as `maurice-stanbrough-1870` (Wikipedia names) by hand.
- Wales' Tom Chapman: no earlier record; new id (several clubs: Newtown, Manchester City, Grimsby Town).

## Next batch ideas
1. Births for the 91 R-61 placeholders (Welsh/Irish men) from Wikipedia player pages, the Welsh archive player pages and the NI Statistics blog player profiles (each profile lists caps and birth).
2. Irish XIs and clubs for the four missing Ireland v Wales matches (1894-97) and clubs for the Irish men in the England matches, from the NI Statistics blog player profiles or newspaper archives that are reachable.
3. Home Championship 1900-01 to 1905-06 (R-11 method).

## Fold (R-61, 2026-12-01)
- `incoming/R-61/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 48 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 121 new, 0 identical, 4 differing, 0 squads unioned
- `proposed/core_corrections.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 172 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 7 differing, 7 squads unioned
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 11 differing, 11 squads unioned
- `seasons/1894-95/squads.json`: 0 new, 0 identical, 6 differing, 6 squads unioned
- `seasons/1895-96/squads.json`: 0 new, 0 identical, 2 differing, 1 squads unioned
- `seasons/1896-97/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1897-98/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1898-99/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1899-1900/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `robert-foyers-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-jones-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `john-taylor-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `charles-morris-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `accrington` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `st-bernards` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `st-bernards` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `queens-park` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1899-1900/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
