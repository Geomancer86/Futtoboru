# R-436 research: international players' duplicate ids (lane, 2026-12-03)

`proposed/dedupe.json` (15 rows): 8 certain merges, 3 probable, 4 rejected (different men). Every row cites the player's Wikipedia article, which ties both records' clubs and years (and the same birth date where both carry one) to one man.
- Certain: di-jones-1865 -> di-jones-1867; bob-crone-1870 -> robert-crone-1870; james-hannah-1865 -> jimmy-hannah-1868; fred-geary-1865 -> fred-geary-1868; alf-milward-1865-2 -> alf-milward-1865; edgar-chadwick-1865 -> edgar-chadwick-1869; tommy-clare-1865-2 -> tommy-clare-1865; billy-lewis-1865 -> billy-lewis-1864 (R-432 called it a later man; Wikipedia puts the Welsh Billy Lewis at Manchester City 1896-97).
- Probable: seth-powell-1861 -> seth-powell-1862 (NFT 30 Nov 1861 v Wikipedia 1862); robert-roberts-crewe-alexandra-1865 -> robert-roberts-1866 (NFT 1866-08-06 v Wikipedia 1865); robert-roberts-1865-2 (Lincoln 1892-93) -> bob-roberts-1864.
- Rejected (two men, ids stay): John McPherson 1863 (Hearts/Forest) v 1865 (Cowlairs/Rangers, b. 1868-06-19); William Paul 1866 (Willie Paul, Partick) v 1867 (b. 5 Aug 1868 Paisley, Dykebar; staged birth 1867-05 is wrong); Robert Smellie 1867 v 1865 (Wikipedia warns of a Smillie mix-up: the Sunderland 1892-93 squad entry of robert-smellie-1867 and robert-smellie-walsall-1865 look like Smillie, a squad fix for a later lane).
- Joe Davies 1864 / 1870: already decided as two men (rows in dedupe.json, R-02/R-11). Core-only pairs not touched.
- Undecided (no page ties them): john-mcpherson-1867-2 (Forest 1893-98, Wikidata 1867-02-28) v john-mcpherson-1863 (Forest 1891-1901, b. 1863-03-01): same club, birth differs, Wikipedia gives 1 Mar 1863 for the Forest man; bob-roberts-1859-2 (Wrexham, 1863) not compared; robert-roberts-1865 / -3 and billy-lewis-1865-2 (Scottish men) are other men.

`proposed/staging_corrections.json`: event note of press-1892-ireland-v-england, W Harper -> Charlie Athersmith (Aston Villa); `old` copied by script from era/events.json; englandstats mid 45 refetched.

Irish XIs: Ireland v Wales 27 Apr 1889 and 7 Feb 1891 NOT found (NI blog 022/026 print captains O.M. Stanfield / A. Crawford, referee Park (1889), Harrison, umpires Taylor and William Morrow (1891), scorers for 1891 Dalton 19, Stanfield 22/34/42/80, Gaffikin 60, Torrans 63; no XI; web search finds none; Belfast newspapers are not free). Irish clubs for 25 Feb 1893 and 8 Feb 1890: `proposed/international_caps_irish_clubs_R-436.json` (22 rows) from the national-football-teams.com Ireland year pages (rosters per year, not match line-ups: secondary, matched by name; e.g. Robert Stewart St. Columb's Court in 1890 v Cliftonville in 1893).

Next: Irish club sites / Linfield and Distillery histories for the two missing XIs; Smillie squad fix.

## Fold (R-436, 2026-12-03)
- `incoming/R-436/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/international_caps_irish_clubs_R-436.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
