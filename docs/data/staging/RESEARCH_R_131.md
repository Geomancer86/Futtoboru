# R-131 research: Wales 1921-22 to 1938-39 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-131`: 0 errors. Model: Sonnet. Sources through the fetch tool only (page summaries, so spellings and figures are as the summary printed them): welshsoccerarchive.co.uk `international_details.php?id=115..170`, en.wikipedia.org (List of Welsh Cup finals, List of Cardiff City F.C. seasons, History of Cardiff City F.C. (1899-1962), Cardiff City season pages, History of Swansea City A.F.C., Newport County A.F.C., 1925-26 FA Cup, 1927-28 and 1928-29 British Home Championship, Harry Lilley), and the Wikidata SPARQL endpoint (members of Q180857 Wales national team and of Q18662 Cardiff City by birth band, plus an exact-label query for the capped men not in those lists). No bot check or refusal met; no curl; no squad copied from another season.

## Counts
- `era/events.json` 38: 14 Wales matches not staged before (Wales v Scotland 4 Feb 1922, Ireland v Wales 1 Apr 1922, Scotland v Wales 17 Mar 1923, Wales v Ireland 14 Apr 1923, 16 Feb 1924 v Scotland, 15 Mar 1924 Ireland v Wales, 14 Feb 1925 Scotland v Wales, 18 Apr 1925 v Ireland, 13 Feb 1926 Ireland v Wales, 9 Apr 1927 v Ireland, 4 Feb 1928 Ireland v Wales, 2 Feb 1929 v Ireland, and the first two matches against France: 25 May 1933 and 20 May 1939), each with venue, score, half-time, attendance, referee, scorers as printed and the Wales XI with clubs; 18 Welsh Cup finals 1921-22 to 1938-39 (score, replay, venue, attendance); Cardiff City relegated from the First Division (1929), to the Third Division South (1931), bottom and re-elected (1934), the Ninian Park grandstand fire (Jan 1937); Swansea Town's FA Cup semi-final (27 Mar 1926) and its 1932 Welsh Cup.
- `people.json` 165 new: 99 Wales capped men or Cardiff men with Wikidata births (8 year only), 66 with the 1865 placeholder (no Wikidata hit by exact name + club). Nationality from the season page (1932-39 pages print it), the Wales caps, or the Wikidata birthplace; otherwise the England default.
- `proposed/staging_corrections.json` 84: 42 event note rows adding the Wales XI (names, clubs, attendance, referee, scorers) to staged Wales matches of 1922-39 that had none (`old` = current notes), 36 cap-note rows for already staged men, 5 country corrections to wales for men staged as England/Scotland, and 1 firstName row for `e-lilley-1868` (Henry Edward Lilley).
- `seasons/*/squads.json`: Cardiff City 1921-22 (31), 1922-23 (27), 1925-26 (28), 1932-33 (22), 1933-34 (27), 1936-37 (26), 1937-38 (19), 1938-39 (28), all from the Wikipedia season pages (1921-26 pages print appearances and goals, which are not staged; 1932-39 pages list names only). Ground `ninian-park`.

## Conflicts kept (both sources named in the notes)
- England v Wales at Turf Moor: archive 14 Nov 1927; RSSSF and the Wikipedia 1927-28 page 28 Nov 1927 (staged date kept).
- Scotland v Wales at Ibrox: archive 27 Oct 1928, 50,421; Wikipedia 1928-29 page 24 Oct 1928, 55,000 (staged date 24 Oct kept; a third source would settle it).
- Wales v Ireland 2 Feb 1929: the archive read through the summary as 2-1 (half-time 0-1 the wrong way round), Wikipedia 2-2 (Wales Mays, Warren; Ireland Mahood, McCluggage). The new event carries both.
- Many archive pages print the Wales XI under the heading "Scorers"; read as the line-up. Several scorer lists name only a surname and not the side. Half-time cells are sometimes reversed (1929 Wales v Ireland).
- Welsh Cup list: 1936-37 replay and attendances "unknown". The 1923-24 and 1933-34 drawn first games are in the notes.

## Unsure id pairs and the R-128 pairs
- `bert-read-1865` (Manchester City 1895-96, placeholder) v `albert-read-1893` (b. 30 Mar 1893, Tufnell Park 1921): not the same man (he was two years old in 1895-96). No dedupe row.
- `e-lilley-1868` v Harry Lilley (Q5670629): the Wikipedia page Harry_Lilley (Henry Edward Lilley, b. 1868 Staveley, Sheffield United 1890-94, one England cap v Wales on 5 March 1892) settles that this is the same man; there is no second staged record, so no dedupe row; a firstName correction is proposed. The 12 July 1868 birth day stays (englandfootballonline); Wikipedia gives only the year.
- `eddie-jenkins-1865` (Cardiff City 1921-23, Lovell's Athletic in the 1925 cap) is used for both and may be one man; `eddie-jenkins-1909` (Q55610492, Cardiff 1932-34) is a different man, 15 years old in 1925. `bert-turner-1909` (Wales, Charlton, Q4895348) is not the Cardiff `albert-turner-1907` (Q15999388), who is the Third Division Bert Turner of 1937-39 (match by the page's England tag and age).
- `tom-bamford-1865` (1914 FA Cup final) is a different man from Tommy Bamford of Wrexham (`tommy-bamford-1905`, Q4101408); likewise `george-green-1901` (Cardiff 1925) v `george-green-1912` (Charlton, Wales), `tom-jones-1865` (Hull 1904-05) v `tom-jones-1899` (Manchester United).
- Name-only Wikidata matches (identified by exact name, Wales birthplace and age against the club): Rees Williams (year), Edgar Thomas (year), Tom Jones, Bill Whatley, Hugh Foulkes, Jack Warner, Billy Thomas, Harry Thomas.
- `Les Jones` of Cardiff 1932-34 is staged as the Wales cap Leslie Jones (Q6530940, Cardiff City in the 1933 cap); the Wikipedia 1932-33 page tags him SCO.

## Gaps (not read or not possible)
- Opposing XIs of every match; attendance cross-checks against Wikipedia for the 1921-39 Home Championship seasons (only 1927-28 and 1928-29 read).
- Men with 1865 placeholders: 66 (Wales caps and Cardiff men without a Wikidata hit (Albert Lumberg, Albert Mays, Wilf Lawrence, Dai Lewis, Emrys Ellis, Ben Williams and others, plus Cardiff men of the 1920s-30s).
- Cardiff squads 1923-24 to 1930-31 were staged before; 1931-32, 1934-35 and 1935-36 not read (the 1931-32 page has no squad table); 1926-27 onward Wikipedia season pages for other Welsh clubs: Swansea Town 1924-25 page is a 404, Newport County 1938-39 has no squad table, so no Swansea, Newport, Wrexham, Merthyr or Aberdare squads.
- Welsh Cup final days, scorers and line-ups (not on the list page); the Cardiff re-election vote of 1934; Newport County and Swansea seasons beyond the events already staged (Swansea 1925 title, Newport non-re-election 1931 and 1932 return and 1939 title are staged from earlier batches).

## Next batch ideas
1. Wikidata births for the Wales placeholders above by a name + birthplace SPARQL (the Welsh Soccer Archive player pages may print birth dates; check its terms), and the Wales XIs of 1946-1950 matches.
2. Swansea Town, Newport County, Wrexham and Merthyr Town squads from club history pages or newspaper archives (check Welsh Newspapers Online terms), and the 1931-32, 1934-35, 1935-36 Cardiff squads.
3. Opposing XIs for the 1921-39 Wales matches (londonhearts.com for Scotland, englandstats and RSSSF for England, nifootball for Ireland) and the Scotland/England/Ireland caps they carry.

## Fold (R-131, 2026-12-02)
- `incoming/R-131/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 38 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 165 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 84 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921-22/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1922-23/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932-33/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933-34/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936-37/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1937-38/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938-39/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
