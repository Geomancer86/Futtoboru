# R-110 research: Welsh Cup finals check, Welsh internationals 1919-21, Cardiff City squads 1914-21 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-110`: 0 errors. Model: Sonnet. Sources: en.wikipedia.org pages and the Wikidata SPARQL endpoint through the fetch tool (summarising model, so figures are as that summary printed them), welshsoccerarchive.co.uk `international_details.php?id=109..114`. No bot check or refusal met; no curl; no squad copied from another season.

## Counts
- `era/events.json` 6: Wales matches of the 1919-20 and 1920-21 Home Championships (14 Feb, 26 Feb, 15 Mar 1920; 12 Feb, 14 Mar, 9 Apr 1921), score, venue, attendance, referee, scorers, Wales XI with clubs in the note (the opposing XI is not printed on the Wikipedia pages and was not read elsewhere). Staged before: 1913-14 and earlier only.
- `people.json` 28: 7 Welsh internationals (Millership, Stan Davies, Ivor Jones, Rees Williams, Collier, Hoddinott, Hole) and 21 Cardiff City men (11 with Wikidata births, 10 with the 1865 placeholder).
- `seasons/1914-15`, `1919-20`, `1920-21` `squads.json`: cardiff-city, 18, 20 and 29 men from the Wikipedia season pages (first-team tables).
- `proposed/staging_corrections.json` 46: 25 Welsh Cup final notes, 14 cap-note rows for already staged men, Keenor country england -> wales, Joe Jones born 1887-01-09, Billy Matthews country wales, Pagnam born 1891-09-04 (+ confidence), Lot Jones born, llanelli and aberdare club notes.
- `proposed/dedupe.json` 4: Vizard pair, Jack Evans pair, Jennings pair (certain), Lot Jones pair (probable).

## 1. Welsh Cup finals 1893-1921: checked, no differences
Re-read https://en.wikipedia.org/wiki/List_of_Welsh_Cup_finals (rows 1877-78 to 1920-21; the page text was read through the fetch tool's summary, first 100,000 of 159,702 characters, which covers the table). Every staged final (25 events, 1893-1915, 1920, 1921) agrees on winner, runner-up, score, replay score and every venue. No score, replay or venue correction is needed. The earlier notes said the page had no attendance; it does, so the 25 note rows add attendances (from 5,000 in 1893 to 15,000 for the 1914 draw). There are no separate pages for these finals (the Welsh Cup page's final links 1893-1900 are red links except 1896; `1920-21_Welsh_Cup` is a 404), so days, scorers and XIs stay unknown; the staged 30 April day is the season placeholder.
- Conflict kept: the Llanelli A.F.C. article says the 1913-14 draw was at Pontypridd; the list page prints the Vetch Field, Swansea (list kept, noted on the event).
- The 1920-21 first game is printed with Pontypridd listed first in the table but the staged note (Wrexham won the replay 3-1 at Gay Meadow) is right.

## 2. Welsh club squads 1900-21
Only Cardiff City has season pages with squad tables: 1914-15 (18), 1919-20 (20, no appearances), 1920-21 (29 with apps). 1912-13, 1913-14 Cardiff pages and Swansea Town, Merthyr Town, Wrexham 1920-21 pages do not exist (404). The Newport County 1920-21 page has no squad table (goalscorer surnames only: Devlin, Walker, Wolstenholme, Dobson, Wright, Cox, Blott, Thompson, Groves, Kelson, Gaughan; not staged, no first names). No source read names men for Wrexham, Swansea, Newport, Merthyr or Aberdare in a season, so none staged. Sixteen men of the Cardiff squads reuse existing ids (Barnett, Blair, Kneeshaw, Hardy, Gill, Grimshaw, Keenor, Len Davies, Herbie Evans, Page, Pagnam, Nash, Goddard, Smith, Hewitt, Jack Evans); Hewitt, Nash, Hardy and Smith are matched by name and club era only (unsure).
- Unsure id pairs: `billy-cox-1865` (new, Scottish, Cardiff) vs `bill-cox-1865` (Hearts, b. 1880); `henry-harvey-1865-2` (Cardiff) vs `henry-harvey-1865` (St Mirren); `john-stephenson-1865-2` vs `john-stephenson-1865` (Tottenham 1900-01); `lot-jones-1882` vs `lot-jones-1865` (probable merge in dedupe.json).

## 3. Wales internationals 1914-21
Staged before: 1914 (three matches). No matches in 1914-15 (war), none 1915-19. 1919-20 and 1920-21 Wales matches (6) added with full Wales XIs from the Welsh Soccer Archive (ids 109-114), which names clubs; cap notes added to each man (corrections for staged men, record notes for new men). Wikipedia pages print no XIs. Attendance conflicts kept: 15 Mar 1920 21,800 against 21,180; 9 Apr 1921 20,000 against 12,000. Referee spelling Howcraft (Wikipedia) against Howcroft (archive). The archive page for 14 Mar 1921 lists the Welsh XI under "Scorers" on a 0-0 (page error).
- 6 matches, 18 distinct Welsh men; births via Wikidata SPARQL (exact name, footballer); Millership and Rees Williams are year only; Hoddinott carries two days in Wikidata (month kept). Joe Jones (Stoke) matched by name and era alone (only footballer hit).
- Fred Keenor was staged as England (R-106 default); he was capped by Wales: country correction proposed.
- Not read: Ireland, Scotland and England XIs of these matches (englandstats, londonhearts, nifootball blog not fetched this batch).

## 4. aberdare vs aberdare-athletic, and llanelli
- Decision: **same club, merge `aberdare` into `aberdare-athletic`** (clubs are not deduped by the tool, so the action is proposed here: move the R-76 1909-10 Southern League Division Two A record, 7 played, 2 points, "left the league at the season's end", into the aberdare-athletic notes/sources, then remove the `aberdare` club record; its ground `athletic-ground-aberdare` and place `aberdare` stay). Evidence: the 1909-10 Southern League page links the Aberdare row to Aberdare_Athletic_F.C.; the Welsh Football League list page prints "Aberdare" for the champions of 1904-05, 1908-09, 1911-12 and 1920-21 and links each to Aberdare_Athletic_F.C.; the club article is founded 1893 and names only Aberdare Athletic and later Aberdare & Aberaman Athletic. The club page itself does not mention the 1909-10 season, so the link evidence is the Wikipedia pages' own, not a club history. Any staged reference to `aberdare` as a club should be re-pointed to `aberdare-athletic`.
- llanelli: id and name stay `llanelli`. The club article Llanelli_Town_A.F.C. and the Welsh League and Welsh Cup lists print "Llanelli"; "Llanelly" appears only on Southern League season pages (period spelling, same club). Note correction written. The club article says it finished 3rd in Southern League Division Two in 1919-20.

## Gaps
Opposing XIs 1919-21; Welsh Cup final days, scorers, XIs; squads of Wrexham, Swansea, Newport, Merthyr, Aberdare (no named-men source); Welsh internationals 1900-14 births still placeholders from R-79 (not revisited); 11 Cardiff men have the 1865 placeholder.

## Next batch ideas
1. Opposing XIs and caps for the 1919-21 Wales matches (englandstats mids for England; londonhearts.com Scotland game pages 19200226, 19210212; nifootball.blogspot for Ireland), plus Home Championship 1921-22 to 1924-25 for Wales.
2. Newport County, Swansea Town, Merthyr Town and Wrexham players from club histories (Swansea Town "Swans" history, Wrexham AFC history) and Welsh Newspapers Online (check its terms first) for 1912-21.
3. Placeholder births for the Welsh 1900-14 capped men staged by R-79 and R-85 (Wikidata pass by name + club).

## Fold (R-110, 2026-12-02)
- `incoming/R-110/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914-15/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920-21/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
