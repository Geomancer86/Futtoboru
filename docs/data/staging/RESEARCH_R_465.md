# R-465: identity pairs and Celtic/Rangers 1896-97 squad entries (PACK A, lane, 2026-12-03)

Method: both records of each pair printed by script (people, squads, moves), then the Wikipedia article (fetch tool; the Davie Russell infobox via `action=raw`) and londonhearts.com pages. `proposed/dedupe.json` has 11 rows (4 certain, 1 probable, 6 rejected squad removals).

## Pairs
| Pair (keep <- drop) | Decision | Page |
|---|---|---|
| alec-stewart-1865 <- alec-stewart-1868 | certain | Wikipedia Alec Stewart (footballer, born 1868): Alexander Stewart, b. 1868 Greenock (year only); Morton 1889-92, Burnley, Everton, Forest 1893-97, Notts County 1897-98. The 1868 id is only the Notts County 1897-98 entry. Keep the 1865 id (country scotland; the 1868 id's england and 1868-01-01 are Wikidata/club defaults). No page prints a full date. |
| tom-brandon-1867 <- tom-brandon-1869 | certain | Wikipedia Tom Brandon (born 1867): b. 3 Oct 1867 Kilbirnie (Mitchell 2021); Blackburn 1889-91 and 1893-1900. The 1869-02-26 is not on the page (Wikidata only). Second source for the birth not found (the page is the source; both ids cite it). |
| robert-robinson-kelso-1865 <- bob-kelso-1863 (core) | certain, `core: true` | Wikipedia Bob Kelso: Robert Robison Kelso b. 2 Oct 1865 Cardross; Renton, Everton 1888-89, Preston 1889-91, Everton 1891-96, Dundee 1896-98. The core id's squads (Everton 1888-89, Preston 1889-91, Everton 1891-96) are exactly the page's spells. Core drop stays a proposal. |
| george-allan-1865 <- george-allan-1865-3 | certain | Wikipedia George Allan (born 1875): b. 23 Aug 1875 Linlithgow; Leith 1894-95, Liverpool 1895-97 and 1898-99, Celtic 1897-98. The 1865-3 placeholder is Liverpool 1895-96, 1896-97, 1898-99 and the Leith move. |
| hugh-goldie-1865-2 <- hugh-goldie-1865-3 | already done | R-187 row (applied) merged them on the Hugh Goldie (born 1874) article (b. 10 Feb 1874 Dalry; Everton 1895-97, Celtic 1897-99); the id is gone from staging, so R-463's list was stale. No new row. |
| davie-russell-1871 <- davie-russell-1865-3 | probable | See below. |

Davie Russell: Wikipedia infobox (raw): Hearts 1890-92, Preston 1892-93, Hearts 1893-96, Celtic 1896-98, Preston 1898-99, Celtic 1899-1902; b. 9 Jan 1871 Shotts. The Celtic years and the Celtic XIs on londonhearts (5 Sep 1896, 24 Oct 1896, 15 May 1897) give one Celtic Davie Russell, so the Celtic entries of both ids are one man. Not certain because (a) the 1865-3 id's Preston 1893-94 and 1894-95 entries contradict the page (Hearts 1893-96), (b) its birth 1868-04-06 is Wikidata only, and (c) the Hearts site's own player profile p00003511 (David Kennedy Russell, b. 6 Jul 1863, Forest 1890-91 and Celtic 1896-1902; 5 Sep 1896 line-up age 33y 01m) joins the Celtic man to the Forest man (`david-russell-1862`) against Wikipedia. Two sources disagree on who the Celtic Russell is; a ruling needs a Celtic-side page (e.g. a Celtic history player entry with birth). Next batch.

## Celtic / Rangers 1896-97 entries (no removal row applies)
- Orr, Henderson, Campbell, Goldie: London Hearts 15 May 1897 (Hearts 3 Celtic 2, friendly, Tynecastle) prints all four in the Celtic XI (with Allan, who scored with Henderson). A May 1897 arrival is inside 1896-97; the articles' "1897" is year resolution. Entries stay; rejected rows record it. Campbell also stays on Aston Villa 1896-97 (page does not contradict).
- Welford: not in Celtic 1896-97 in staging (only 1897-98); R-463's line is already fixed.
- Glen: Wikipedia 1896-97 Rangers season page prints Robert Glen in the appearances table (1 app); the Rangers XI of the 20 Mar 1897 Cup final has no Glen. Entry stays (late-season appearance); infobox "1897-98" is year-only.
- Divers: londonhearts prints John Divers in Celtic XIs of 5 Sep and 24 Oct 1896; the infobox says Hibernian 1893-97, Celtic 1897-98 (no months). Unresolved, entry stays; note the infobox also contradicts staged Celtic 1893-95.
- Not asked, seen: the Celtic 1896-97 squad holds both `davie-russell-1865-3` and `davie-russell-1871` (the probable pair above).

## Next
1. Davie Russell: a Celtic-side page with birth (thecelticwiki) to decide against the Hearts profile (b. 1863).
2. John Divers: Celtic 1896-97 v Hibernian 1893-97; a Hibernian or Celtic history page with months.

## Fold (R-465, 2026-12-03)
- `incoming/R-465/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
