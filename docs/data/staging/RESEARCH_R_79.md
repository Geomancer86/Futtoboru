# R-79 research: Home Championship 1906-07 to 1913-14 and the R-67 pairs (lane, 2026-12-02)

Validated with `python tools/data/staging.py validate --incoming R-79`: 0 errors (warnings from the existing pack). Built on origin/develop 6f5b59c5.

## Counts
- `era/events.json`: 48 news-only events (`press-<year>-<home>-v-<away>`, kind authority/press, scope = the two countries), one per match of the eight championships (6 per season). Each has date, venue, score, attendance, referee, scorers with minutes where printed, both XIs with clubs where a source printed them, and a "Sources differ" sentence where attendance or referee disagree (score and dates agree everywhere; scorer/minute differences are in the match notes, e.g. Wales v England 17 Mar 1913, Wales v Ireland 19 Jan 1914).
- `people.json`: 164 new capped men (75 with a Wikipedia birth, `unverified`; 89 placeholders `1865`). Id = printed short name + birth year (`billy-wedlock-1880`). 1,000 cap rows in all; 93 men already staged were reused (core holds none of them: all debuted after 1888-92), so there is no `core_corrections.json`.
- `proposed/staging_corrections.json`: 105 rows. 93 note rows (old note + ` | R-79: <team> caps ... (n): date v opponent (ground) for club; ...`), 4 births (`alex-bennett-1865` 1881-09-20, `james-hay-1865` 1881-02-09, `jimmy-mcmenemy-1865` 1880-10-11 with confidence rows) and 2 country fixes (`andy-aitken-1865`, `sandy-macfarlane-1865`: england -> scotland, capped for Scotland), plus the R-67 pair work below (3 note rows, `james-campbell-1869` born 1869-03 -> 1869-03-29).
- `proposed/dedupe.json`: 12 decisions (9 certain, 3 probable), see below.
- Squads: none. Staging has no 1906-07..1913-14 season folder for any British or Irish club (the folders `seasons/1906`..`1914` are calendar-year South American clubs), so the "capped men into club squads where club and season exist" rule yields no entries. When R-77/R-82 style batches create those seasons, the cap notes list the club per match.

## Sources that worked (normal fetch tool only)
- Wikipedia `1906-07 ... 1913-14 British Home Championship` pages: date, venue, score, attendance, referee, scorers and minutes (all 48).
- englandstats.com `matches.php?mid=89..119` (the 24 England matches; mids 95-98 and 102-104 are tour friendlies): England XI with clubs, Irish/Welsh/Scottish names without clubs.
- londonhearts.com `scotland/games/<yyyymmdd>.html` for all 24 Scotland matches: both XIs with clubs (this gives the Irish clubs for 8 matches and the Welsh/English clubs for 16).
- welshsoccerarchive.co.uk `international_details.php?id=85..108`: all 24 Wales matches, Wales XI with clubs, referee, attendance.
- nifootball.blogspot.com full-international index (`2010/11/northern-ireland-full-international`) and match posts 075-097: 8 Irish XIs with clubs only for 15 Feb 1908, 11 Feb 1911, 18 Jan 1913, 15 Feb 1913, 19 Jan 1914, 14 Feb 1914; the others print only the captain.
- Wikipedia MediaWiki API (`prop=extracts&exintro&exsentences=1`, 20 titles per call) for births; only pages that are clearly the right man by era, nationality and club were used.

## Dead or refused (not retried, not circumvented)
- englandfootballonline.com, 11v11.com, eu-football.info, englishfootballleaguetables.co.uk and national-football-teams.com were not used (dead per the brief).
- `www.nifootball.blogspot.com` (with www) fails certificate checks; the bare host works.

## Gaps and conflicts
- Irish XIs not printed anywhere reachable: Ireland v Wales 23 Feb 1907, Wales v Ireland 11 Apr 1908, Ireland v Wales 20 Mar 1909, Wales v Ireland 11 Apr 1910 and 13 Apr 1912 (the Welsh XIs are staged; the Irish scorers are named in the event, e.g. McCandless, Brennan, Thompson 1912). Irish XIs without clubs: v England 16 Feb 1907, 13 Feb 1909, 12 Feb 1910, 10 Feb 1912; v Wales 28 Jan 1911.
- Ireland v Scotland 18 Mar 1911: London Hearts prints ten names; the outside left is only "Jap (Bury)" and is not staged.
- Conflicts kept in the events: attendances (Wales v Scotland 1 Mar 1909 6,000 against 23,000; England v Scotland 3 Apr 1909 23,667 / 27,000 / 35,000; Ireland v England 12 Feb 1910 8,000 against 25,000; Wales v Scotland 3 Mar 1913 8,000 against 4,500), referees (Ireland v Wales 18 Jan 1913: Arthur Adams, Wikipedia, against J. H. Pearson, Welsh archive and NI blog; Ireland v England 15 Feb 1913: Alex Pearson against Alexander A. Jackson), the Irish clubs (Peter Warren Shelbourne in the NI blog, Millwall on London Hearts; William Andrews Grimsby / Oldham), Evan Jones (Chelsea on the Welsh archive page for Wales v Scotland 6 Mar 1911, Oldham Athletic on the one for Wales v England 13 Mar 1911), Wales v England 15 Mar 1909 (englandstats and the archive swap the two Davies).
- 89 of the 164 new men have no birth: the Wikipedia pages are missing, disambiguation pages or (for the Welsh and Irish amateurs) have no date. Names without a page: Sam Hardy's page title was not found, Tadger Stewart, Willie Reid, Jimmy Gordon, Joe Dodds, Jock Walker, Tom Jackson, Billy Scott (Ireland), Sam Burnison, Sam Young, Billy McConnell, Peter Warren and most Irish men of the 1910-14 sides.
- Wikipedia hits that were NOT used because they are another man: Billy Jennings (b. 1952), Bobby Evans (b. 1927), Jim McKnight (b. 1936), John McDonnell (b. 1965), Jack McCandless (American), Jimmy McAuley (b. 1901), Harry Hampton (the b. 1870 page; England's Hampton is Aston Villa).

## Unsure id pairs (check before promotion)
- Id reused by name + country + club note with no birth (placeholder both sides): Alex Young `alexander-simpson-young-1865` (London Hearts R-50 name), Thomas Jackson `thomas-alexander-jackson-1865`, Alexander Bennett `alex-bennett-1865` (a second `alex-bennett-1865-2` exists, R-59, same name; not merged), Jack Parkinson `jack-parkinson-1865-2` (another `jack-parkinson-1865`), George O Williams `george-williams-1865`, James Roberts `james-roberts-1865`, Billy Davies `billy-davies-1865` (R-67; Blackburn Rovers), Edwin Hughes `edwin-hughes-1885` (against `edward-hughes-1865` b1868 and `ted-hughes-1865`, left as in R-67).
- William Charles Davies (WBA / Crystal Palace, Wales) is a new man; the Blackburn man is `billy-davies-1865`.
- Bobby Evans (Sheffield United) played for Wales and England: one man, `robert-ernest-evans-1865`, capped on both sides.
- Neeley Murphy `neill-murphy-1879` = the "John Murphy" of Bradford City on the 1910 page (R-67 blog evidence).
- Peter McWilliam: new `peter-mcwilliam-1879`; the staged `peter-mcwilliam-1865` (country england, R-59 London Hearts line-up) is probably the same Scottish man: not merged.
- Billy Gillespie (Ireland, Sheffield United, b. 6 Aug 1891) is new `billy-gillespie-1891`; the staged `billy-gillespie-1865` (b1873, Scotland) is another man.
- Evelyn Lintott: core ids.json retires `evelyn-lintott-1883`, so the new record is `evelyn-lintott-1883-2`.
- Core ids were checked against `ids.json` retired list; new ids avoid them.

## Decisions on the R-67 pairs (item 2; `proposed/dedupe.json`)
- Battles: `barney-battles-1865` and `barney-battles-1865-2` -> `bernard-battles-1865` (certain). Barney Battles Sr. (1875-1905) is the only one of the time; Jr. was born in 1905. R-45 puts him at Dundee 1897-98, R-65 at Liverpool 1897-98: the squad entry stays a conflict to settle by hand.
- Niblo: `tom-niblo-1865` (Newcastle 1899-1900) and `tommy-niblo-1865-2` (Aston Villa) -> `tommy-niblo-1865` (certain): Thomas Bruce Niblo, b. 24 Sep 1878 Dunfermline, Newcastle 1898-1902, Villa 1902-04; the Villa 1901-02 entry is probably 1902-03 only.
- John Campbell: `johnny-campbell-1865` (Rangers, the 23 Feb 1901 cap) -> `john-campbell-1865-2` (b. 2 Oct 1877; Rangers 1898-1902, Hibernian 1903-05; 4 caps 1899-1901) (certain). The Celtic man `john-campbell-1872` has no Rangers spell on his page: the three Rangers caps of 1899 and the 1901 cap that R-61/R-67 put on him belong to the 1877 man; both notes get a correcting line. `john-campbell-1865` (england, R-62) and `john-campbell-1865-3` (b1869-02-19, R-65) stay separate.
- William / Harry Johnson: `harry-johnson-1865` -> `harry-johnson-1876` (certain, Sheffield United 1899 final); `william-johnson-1865` -> `harry-johnson-1876` (probable: Harry Johnson is William Harrison Johnson, Sheffield United from 1895).
- Extra pairs found while reusing: Bridgett, Ben Warren, Joe Bache, Vivian Woodward (-2, probable), Jimmy Windridge (probable; new id `jimmy-windridge-1882` exists only after the fold).
- James Campbell split (proposal, nothing staged): `james-campbell-1869` conflates two men. (1) James Paterson Campbell, Kilmarnock, born 29 Mar 1869 (Wikipedia), 2 Scotland caps (28 Mar 1891 v Ireland, 26 Mar 1892 v Wales); the birth is corrected to 1869-03-29. (2) James Campbell of Cliftonville (Ireland, 12 caps 1897-1904: 20 Feb, 27 Mar 1897; 19 Feb, 5 Mar, 26 Mar 1898; 18 Feb 1899; 3 Mar 1900, 17 Mar 1900; 23 Feb 1901, 1 Mar 1902, 14 Feb 1903, 26 Mar 1904), birth unknown, no Wikipedia page. Proposed: new `james-campbell-1865-2` (ireland, placeholder, Cliftonville) carrying the Irish lines of the note, and the Irish lines struck from `james-campbell-1869` (the PM's tool appends only, so this needs a hand edit when the fold is made; `james-campbell-1869` also sits in the 1888-92 Kilmarnock squads, which stay).

## Next batch ideas
1. Births for the 89 placeholder men and the staged Scottish/English placeholders reused here (Welsh Newspapers Online, Welsh Soccer Archive player pages, Wikipedia search per name for Sam Hardy, Tadger Stewart, Willie Reid, Jimmy Gordon, Joe Dodds).
2. British Home Championship 1919-20 to 1938-39 or, first, 1914-15 wartime Victory internationals 1919; and Irish XIs for the five matches above from Irish newspapers.
3. English/Scottish/Welsh club seasons 1906-14 (squads for the clubs whose men were capped here, as the cap notes name the club per match).

## Fold (R-79, 2026-12-02)
- `incoming/R-79/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 48 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 164 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 105 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
