# R-739 research: positions from own Wikipedia articles, men without a staged article (D61 G2)

Branch `ws/R-R-739`, 2026-12-04. Output: `proposed/positions_R-739.json` (R-735 row shape, 14 rows).

## Method
- Missing list by script (pack_gate members, staged 1892-93 and 1893-94 squads, core + staging people, certain dedupe drops removed, no `position` in any `proposed/positions_*.json` or on the person): 283 men-seasons (164 with no staged own article).
- En.wikipedia search API (name + footballer + club) through the fetch tool, then the article's raw wikitext (`action=raw`) so the infobox years print exactly. Wikidata not used. No site was dead.
- Row only where the infobox prints one position, the article holds the staged club with a year RANGE covering the season, the name ties, and the birth agrees (or staged is the 1865 placeholder, noted). Mapping as R-735. Confidence low.
- Time box allowed about 40 men searched/read; most of the ~190 left are 1865-placeholder names with no article of their own found or tried.

## Rows (14): Burnley 2 (Yates 1892-93, Johnston 1893-94), Derby County 2 (Robinson both seasons), Darwen 2 (Entwistle both), West Bromwich Albion 2 (Crone both), Accrington 1 (Kirkham), Wolverhampton Wanderers 1 (Kinsey), Burton Swifts 1 (Munro), Rotherham Town 1 (Hobson, placeholder birth), Royal Arsenal 1 (Howat, article says Arsenal), Small Heath 1 (Farnall).

## Skipped (read, not written)
- Club year printed as one year: Joe Cooper (Arsenal 1893), Stanley Briggs (Arsenal 1893).
- Club years do not cover the season: John Lindsay (Accrington 1889-92). William Jeffrey (Arsenal 1893-94) prints "defender" only, not written.
- Years blank in the infobox: Andrew Whitelaw (Notts County), Joseph Marsden (Darwen), Edwin Williams (Crewe; also no position).
- Birth disagrees: Tom Perry (WBA; article 12 Aug 1871, staged 2 Nov 1871), Tommy Fitzsimmons (1872 v 1870), James Orr (24 Jul 1871 v 1871-12), Fred Nidd (1870 v 1869).
- Two positions printed: Will Gibson (full back, left half), Davie Russell (forward, centre half), Don Lees (centre half, forward), Jack Reynolds (midfielder, forward).
- Defender/midfielder only or none: Harry Stafford, John McLellan, James Tattersall, S. Mack, Archie Bastock (none), William Chalmers (article is a different club career).
- Name shared by two staged men: John Sutcliffe / John Willie Sutcliffe at Bolton 1893-94 (article ties only to the long form; skipped for both seasons).
- No article found by search: Thomas Chambers, Neil McCallum (search returned unrelated pages); not searched further: the rest of the 1865-placeholder names.

## Fold (R-739, 2026-12-04)
- `incoming/R-739/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-739.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
