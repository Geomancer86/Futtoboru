# R-137: Hungary 2 (Hungary internationals 1914-38, births for R-127/R-132 placeholders, Gauliga Ostmark 1938-45)

Validated: `python tools/data/staging.py validate --incoming R-137` -> 0 errors.
Counts: events 89 new (82 Hungary internationals 1914-38 not yet staged, 6 Gauliga champions 1938-39 to 1943-44, the abandoned 1944-45 season), corrections 45 (21 note rows on staged Hungary matches, 8 men x 3 rows: born, confidence, notes).

## Sources
- hu.wikipedia `A_magyar_labdarugo-valogatott_merkozesei_YYYY-ben/-ban` for 1914-1938 (all 25 year pages read through the fetch tool): date, venue, bracketed score (read as half-time, page order), crowd, referee, scorers with minutes, coach by year. Scores are in page order (home side first), not Hungary first. Austria matches are not re-entered (all already staged from austriasoccer.at with XIs).
- **No Hungary XIs on hu.wikipedia for these matches.** The year pages print none; the per-match "Reszletek" pages (`..._1914._majus_3-i_merkozese`, 1934 May 10 / May 27, 1936 Dec 2, 1936 Aug 5, 1938 June 5 / 12 / 16 ...) redirect to the year page and the fetch tool returns the year list. Only the final of 1938 has its own page (`1938-as labdarugo-vilagbajnoksag (dontő)`), which prints the XI already staged by R-130 (attendance 45,000 there vs 65,000 on the year list; noted as a correction). The hu pages for football at the 1924 and 1936 Olympics print no line-ups for the Hungary matches; the hu 1934/1938 World Cup pages are cut at 100,000 characters and link FIFA reports only. So the "Hungary XIs for staged matches" part of the brief has no source on hu.wikipedia: the 1934 and 1938 World Cup XIs (R-120, R-130) and the Austria matches (R-132) remain as staged. No capped men could be added (scorer surnames only).
- Wikidata SPARQL (query.wikidata.org, fetch tool; URL under 2000 characters, so 40-90 names per query with `+` spaces and a space before `{`): 169 R-127/R-132 placeholder men queried by exact en label, then by hu (surname first) and de label. Accepted only with exactly one birth date and a club of the item equal to the staged squad club: Popovich 1891-07-18, Koerner 1893-07-02, Morocutti 1900-05-09 (the item also has an unknown-value date), Gold 1900-11-22, Franzl 1905-03-06, Gschweidl 1901-12-13, Pesser 1911-11-07 (all de-label matches), Kocsis Ferenc 1904-07-21 (Q1114661, MTK; the second Kocsis item Q1114665 b.1891 lists Magyar Atletikai Club, unsure pair, flagged in the note).
  Rejected: items with disagreeing years (Rupec, Putzendopler, A. Kraupar, Feldmann, Nyul, Revesz, Potz-Nagy, Ginzery, S. Nemes, Erno Schwarz), items whose club list does not hold the staged club (Giebisch, Gerhold, Marat, Vogl, Szoldatics, Koch, Schott, Runge, Regnard), absurd eras (Takacs Bela b.1940, Varga Istvan b.1949/1963, Varga Gyorgy b.2003, Buchberger b.1950, Weiss b.1997), items with no club listed (Grossmann, Kiss G., Ratkai, Szaniszlo, Biegler, Teufel...), items with no birth date (Szekely B., Gerber, Kovacs D., Poerscht, Gruenfeld). 161 placeholders stay at 1865.
- de.wikipedia `Gauliga_Ostmark` and the seven season pages `Fussball-Gauliga_Ostmark_1938/39`, `Fussball-Sportbereichsklasse_Ostmark_1939/40`, `..._1940/41`, `..._Donau-Alpenland_1941/42` to `1944/45`: champions, tables, top scorers, German championship results, relegation, the abandoned 1944-45 season. Wording kept to what the pages print (the pages call the Austria of the time "annektiert").

## Notes and conflicts
- The fetch output garbles number columns (`062:200` for 62:20, `28:80` for 28:8): goals were read as scored zero-padded and conceded tens-shifted, checked against each page's total goals and printed quotients; points were recomputed from W-D-L (two-points rule). FC Wien 1944-45 goals conceded are unreadable (`?`). 1938-39: Admira 18 matches, 62:20, 28:8.
- Scorer-to-team assignment on the year pages is often inferred by the fetch model from the score (1923-10-28 Detter, 1927 matches 125/126/128); these are marked in the notes. Some matches are official only since a 2002 MLSZ decision (Portugal 1926-12-26 and 1933-01-29, Czechoslovakia 1927-10-09), noted on the events.
- Opponents: Czechoslovakia `czech-republic`, Yugoslavia `serbia`, Dutch East Indies `indonesia`, Ireland (FAI) `ireland`, Scotland/England as is. Unofficial matches (1914-10-26 Berlin, 1920 tour, 1921 German selections, 1927-09-25 Yugoslavia, 1928-03-25 Yugoslavia, 1922-08-27 Central Germany) are not staged.
- 1944-45 had no champion; the 1938-39 to 1943-44 events are dated 1 January of the end year with `year` certainty (the R-122 convention).

## Gaps
- Hungary XIs (no source on hu.wikipedia); Austria matches' hu crowd/referee not compared; Hungary scorer first names; Gauliga club squads and the German championship final scores (Admira 1939, Vienna 1942 given only as the page prints them).

## Next
1. Hungary XIs from another allowed source: englandstats/RSSSF-style pages already used for Hungary matches against England, Scotland and Ireland (R-128), and `magyarfutball.hu`-type club pages if the fetch tool accepts them.
2. Gauliga Ostmark club squads (Admira 1938-39, Rapid 1939-41, Vienna 1941-44) from de.wikipedia club season pages.
3. Remaining 161 Hungarian/Austrian placeholders via hu.wikipedia player articles (a link from the squad pages) rather than label queries.

## Fold (R-137, 2026-12-02)
- `incoming/R-137/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 89 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 45 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
