# R-445 (1888-93 FACTS, identity audit)

Pages read through the fetch tool (Wikipedia articles, Wikidata, londonhearts.com, lfchistory.net). Files: `proposed/dedupe.json` (13 rows), `proposed/staging_corrections.json` (5 rows). Nothing in `people.json` or squads is edited here: the rows fold on `staging.py dedupe`. Rows with a core keep id carry `core: true`.

## People decided (certain)
| Pair (keep <- drop) | Decision and page |
|---|---|
| seth-powell-1862 <- seth-powell-1861 | Same man. Wikipedia Seth Powell: b. 1862 Cerney, Oswestry Town, WBA 1890-92, Burton 1892-93, 7 Wales caps; the 1861 record is the Burton Swifts 1892-93 Welshman. The day 30 Nov 1861 (national-football-teams.com) is not on Wikipedia; birth stays 1862. |
| robert-roberts-1866 <- robert-roberts-crewe-alexandra-1865 | Same man. Wikipedia Robert Roberts (b. 1865): WBA 1891-92, Crewe 1892-94, Wales 1891 and 1893. Birth conflict (1865 page, 1866-08-06 secondary) and WBA season (1891-92 page, 1890-91 staged) stay open. |
| bob-roberts-1864 <- robert-roberts-1865-2 | Same man. The Wikipedia 1892-93 Lincoln season page links its only Robert Roberts (half back, 16 league + 1 cup) to the b. 1864 article, which prints Lincoln 1892-93, 16 league apps. |
| robert-smillie-1866 <- robert-smellie-walsall-1865 | Same man. Wikipedia Smillie: "also spelled Smellie", Walsall Town Swifts 1893-94; lfchistory Walsall line-up 11 Nov 1893 prints Robert Smellie. Bob Smellie (Queen's Park) stays apart. |
| john-mcpherson-1863 <- john-mcpherson-1867-2 | Same man. Wikidata Q10514084 (the 1867-02-28 record) carries the enwiki sitelink "John McPherson (footballer, born 1863)", death 2 Apr 1957 and the Hearts 1888-91 / Forest 1891-1902 spans: the 1867 date is a Wikidata error. |
| teddy-brayshaw-1864 <- teddy-brayshaw-1863 | Same man. Wikipedia Teddy Brayshaw b. 6 Oct 1863 Sheffield, The Wednesday and Grimsby 1893; both records print 1863-10-06. |
| james-gillespie-1865 <- james-gillespie-1865-2 | Same man. Wikipedia James Gillespie (b. 22 Mar 1868 Glasgow): Sunderland 1892-97, Third Lanark 1897-1902, one cap 19 Mar 1898. james-gillespie-1865-3 (Motherwell 1909-10) is not on the page, left alone. |
| david-black-1865-2 <- david-black-1870 | Same man. Wikipedia David Black (b. 29 Mar 1868 Irvine): Hurlford, Grimsby 1889-91, Wolves 1893-96, Burnley, Tottenham, Scotland 9 Mar 1889. Both staged births are wrong; correction row 1868-03-29 (22 March was James Gillespie's date). |
| david-russell-1862 <- davie-russell-1865 | Same man. Wikipedia David Russell (b. 6 Jul 1863 Beith): Forest 1890-92, Ardwick 1892-94, Notts County 1895-96. Correction rows: born 1863-07-06, country scotland. The Hearts/Preston/Celtic man (b. 9 Jan 1871) is davie-russell-1871, another man. |
| john-weir-1865 <- james-weir-1865 | Same man. Wikipedia John Weir (b. 10 Jan 1865 Crossmyloof, Everton 1887-90) cites sources that print him "James Weir"; same birth date on both records. |

## People left probable
- david-russell-1862 <- davie-russell-1865-2 (Forest 1890-91, Hearts friendly 15 Sep 1890): Forest 1890-92 fits; no page names the match. Would decide: a Forest 1890-91 squad page or the Hearts site's player profile.
- davie-russell-1871 <- davie-russell-1865-3 (Celtic 1896-1902, Preston 1893-95, birth 1868-04-06 untraceable): same Celtic years as the b. 1871 man and both ids sit in the same Celtic squads, but the Preston 1893-94 and 1894-95 entries clash with the page (Hearts 1893-96). Would decide: a Preston 1893-95 season page and the origin of the 1868 date.
- david-willocks-1865 <- david-willocks-1865-2 (Arbroath May 1901): the page ends at Arbroath 1900; no second Willocks is named. Would decide: an Arbroath 1900-02 history or the infobox years.

## Not decided
- David Black of Hearts (david-black-1865, friendlies 23 Feb and 2 Mar 1895 for Hearts) v david-black-1865-2: Wikipedia has Black at Wolves 1893-96 (74 apps) but Wolves league fixtures on those dates were not read (the Wolves 1894-95 season page was a 404). Kept apart. Would decide: Wolves results for 23 Feb and 2 Mar 1895, or a Hearts page saying where Black came from.

## Clubs
- greenhalghs / mansfield-greenhalghs: same club (Wikipedia Greenhalgh's F.C., Mansfield, 1870s-1894, Midland League 1893-94, amalgamated with Mansfield Town 7 May 1894; Nottinghamshire Senior Cup page: winners Greenhalgh's 1891-92 and 1892-93, dissolved 1894). The FA Cup ties are linked by name and region only (no page prints them): probable for those. Club notes rows on both ids; the club merge itself (keep `greenhalghs`) is for promotion, the dedupe tool handles people only. Table conflict: Wikipedia 5th of 11, RSSSF 9th of 11 in 1893-94.
- witton (Blackburn) v Witton Albion (Northwich): different clubs. Witton Albion (Northwich) first entered the FA Cup in 1907-08 (Wikipedia), so the 1888-89 "Witton" tie and the RSSSF "Witton Albion" Lancashire League 1891-92 row (11th of 12, left) are the Blackburn club `witton`: Wikipedia Witton F.C. prints the Lancashire League 1891-92, bottom but one, suspended April 1892 over a 30 shilling debt. Decided; the RSSSF 1890-91 note ("newly admitted") is the only doubt and does not touch the Witton row. No Northwich club is staged.

## Gaps and next
- englandstats.com and the Welsh Soccer Archive were not tried (Wikipedia/Wikidata decided every certain pair); the Wolves 1894-95 season page was a 404. No birth was changed on a secondary site alone.
- Next: Wolves 1894-95 results (Black); Preston 1893-95 squad page (Russell 1865-3); an Arbroath 1900-02 page (Willocks).

## Fold (R-445, 2026-12-03)
- `incoming/R-445/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 8 new, 0 identical, 5 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/dedupe.json: `('dedupe', 'seth-powell-1862', 'seth-powell-1861', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'robert-roberts-1866', 'robert-roberts-crewe-alexandra-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'bob-roberts-1864', 'robert-roberts-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'robert-smillie-1866', 'robert-smellie-walsall-1865', None)` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/dedupe.json: `('dedupe', 'david-willocks-1865', 'david-willocks-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
