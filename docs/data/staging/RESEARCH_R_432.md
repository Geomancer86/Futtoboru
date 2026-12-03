# R-432 research: home international line-ups 1888-89 to 1892-93 (lane, 2026-12-03)

`proposed/international_caps_1888-93.json`: 30 matches (every staged Home Championship event from 23 Feb 1889 to 8 Apr 1893: 29 `press-<year>-<home>-v-<away>` events plus `press-1890-wales-ireland-shrewsbury`), 889 rows:
639 player/substitute rows (caps), 54 captain, 160 scorer (one per goal, minute where printed), 30 referee, 6 umpire.
`matches[]` carries per match: core `hc-` id (null for the six 1893 matches, core stops at 1892), the fetched pages, name-check of each XI against the page, and printed conflicts.
`people.json`: 4 new men (placeholder 1865 births): J. William Thompson (Belfast Athletic, Ireland 1889), John Lemon (Ireland scorer 27 Apr 1889, XI unknown), Billy Galbraith (Ireland GK, Shrewsbury 1890), John Murray (Vale of Leven, Scotland 1890).
`proposed/staging_corrections.json`: 2 rows (date of England v Scotland, see below), `applied: false`.

## How the rows were made
- The two XIs (name as printed + club) come from the staged R-11/R-61 event notes, which were re-checked in this run against pages fetched now:
  London Hearts (15 Scotland matches, both XIs, captain, minutes), englandstats.com (15 England matches: England XI, captain, minutes, umpires), Wikipedia season pages (scorer minutes, referees),
  Welsh Soccer Archive (ids 31, 33, 34, 40) and the Northern Ireland Statistics blog (Irish captains, umpires, one Irish XI). Each XI was compared by surname with the fetched page: all match except
  `W Harper (Aston Villa)` in the event note of Ireland v England 5 Mar 1892, where London Hearts is silent and englandstats prints Charlie Athersmith (Aston Villa): the row uses Athersmith (with a note); the event note itself should be fixed in a later correction pass.
- Rows whose XI side had no page of its own (Wales in England matches: englandstats gives names, no clubs) keep the club of the event note.
- `personId`: a staged/core man only when surname + first name (nickname table) + country + birth-year window agree and the R-11/R-61 cap text in his notes names the match date; staging holds many duplicate ids of one man
  (placeholder-year pairs). Where a base id existed it was used. Picks that were judgment calls (listed below).
- Referee rows have no personId (officials are in `proposed/officials_real_1888-93.json`, R-423); umpires are printed only for 3 matches.

## Caps per match (players incl. sub) and gaps
All 30 matches have both XIs except two Irish sides: **Ireland v Wales 27 Apr 1889** and **Ireland v Wales 7 Feb 1891** (NI Statistics blog, Wikipedia, Welsh Soccer Archive, London Hearts print no Irish XI; eu-football.info is a bot gate, not used).
Irish XIs that exist only as names (no clubs): England v Ireland 25 Feb 1893 (englandstats) and Wales v Ireland 8 Feb 1890 (NI blog); their rows have `clubId: null`, `clubAsPrinted: null`.
Captain not printed (both sides unless named): Wales on 23 Feb 1889, 27 Apr 1889, 15 Mar 1890 and 27 Feb 1892; both sides on 8 Feb 1890 at Shrewsbury (NI blog: Ireland captain "Unknown").
22 caps per match (23 in Wales v Scotland 15 Apr 1889, the first international substitution: Gillam for Pugh); 11 for the two Irish gaps.
Goals with no printed minute: 25 (23 Feb 1889, 2 Mar 1889, 27 Apr 1889, 8 Feb 1890, 15 Mar 1890 Wales v England, 7 Mar 1891 v Ireland, parts of others).

## Conflicts printed (full text in `matches[].conflicts`)
- **Date: England v Scotland, Ewood Park 1891: 4 Apr (London Hearts, englandstats, Wikipedia) v 6 Apr (RSSSF, followed by R-128).** Correction row proposed with old = 1891-04-06; PM decides. Attendance 12,000 v 31,000.
- Scorer timings differ across London Hearts / englandstats / Wikipedia in 6 matches (13 Apr 1889 Weir v Bassett, 29 Mar 1890, 21 Mar 1891, 2 Apr 1892, 18 Mar 1893, 25 Mar 1893, 1 Apr 1893); scores agree everywhere, so no score correction. Rows follow London Hearts for Scotland matches, englandstats for the others, Wikipedia for 27 Feb 1892 and 8 Apr 1893.
- 8 Apr 1893: Welsh goals William Owen 8 + George Owen 34, 80 (Wikipedia) v G. Owen 3 (NI blog); NI blog post title says 5 April, body 8 April (staged 8 April, kept).
- 7 Feb 1891 Ireland v Wales: referee Robert F. Harrison; umpires Taylor (Wales) and William Morrow (Belfast) per NI blog; Irish captain A. Crawford.
- 22 Mar 1890 Scotland v Wales and others: referee and attendance as staged; no score or other date differs from the staged events (all 30 scores and dates checked against Wikipedia, London Hearts and englandstats).

## Unsure id pairs (decided by evidence in notes; revisit with the dedupe pass)
- Di Jones -> `di-jones-1867` (not `di-jones-1865`, a 1898-99 Ardwick man); Bob Roberts (Bolton/Preston) -> `bob-roberts-1864`, the Rhos/Crewe man (1891, 1893) -> `robert-roberts-crewe-alexandra-1865`, England GK -> `bob-roberts-1859`.
- Joe Davies: Newton Heath -> `joe-davies-1864`; Everton/Chirk/Ardwick/Wolves -> `joe-davies-1870` (R-11 rule). Billy Lewis (Bangor/Crewe) -> `billy-lewis-1864` (`billy-lewis-1865` is a later man).
- Duplicate ids of one man, base id used: tommy-clare-1865 (not -2), alf-milward-1865, edgar-chadwick-1869, fred-geary-1868, jimmy-hannah-1868 (= james-hannah-1865), robert-smellie-1867, seth-powell-1862 (= seth-powell-1861?), robert-crone-1870 (= bob-crone-1870), john-devey-1866 (= jack-devey-1866).
- John McPherson: Cowlairs/Rangers -> `john-mcpherson-1865`, Hearts -> `john-mcpherson-1863`; William Paul: Partick -> `william-paul-1866`, Dykebar -> `william-paul-1867`.
- Staged "Robert Gordon (Linfield)" of Ireland 1891-92 = `william-gordon-1871` (London Hearts prints William Gordon): the event notes' first name is wrong.

## Sources and dead ends
Worked: londonhearts.com/scotland/games, englandstats.com/matches.php?mid=35..49, Wikipedia British Home Championship season pages 1888-89..1892-93, welshsoccerarchive.co.uk international_details ids 31/33/34/40, nifootball.blogspot.com posts 022/023/026/027/034, rsssf.org England results (date check).
Not used (dead or gated): englandfootballonline, 11v11 (search snippet only), playupliverpool.
Not fetched (budget): Welsh Soccer Archive ids 35-39, 41-46 (Welsh XIs already staged from them by R-10/R-11), NI blog posts 020/021/024/025/028/030-033 (captains already given by London Hearts/englandstats).

## Next
1. Irish XIs of 27 Apr 1889 and 7 Feb 1891 (Belfast News-Letter via a free archive) and Irish clubs for the 1890 and 1893 XIs.
2. Apply the `W Harper` -> Charlie Athersmith note fix and the Wales/Ireland first-name fixes as staging corrections; merge the duplicate-id pairs above.
3. Welsh captains and Welsh clubs for 1893 (WSA ids 43-46) and England v Wales/Ireland umpires for 1889, 1891-93 (englandstats prints none).

## Fold (R-432, 2026-12-03)
- `incoming/R-432/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/international_caps_1888-93.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
