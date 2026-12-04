# R-584 research: FA Cup non-league club ids 1926-27 to 1931-32

Branch `ws/R-R-584`, 2026-12-04. Range: `facup_1926-27.csv`..`facup_1931-32.csv` (R-583 owns 1932-34). Listed by script the 91 slugs that are in these CSVs and not in that season's League results files. Method of R-578: the season's Wikipedia FA Cup page by `&action=raw&section=N` (tie rows with `[[Target|Label]]`; 1929-30 and 1931-32 re-read for unpiped or unrendered links), then the linked club article (lead, infobox, history). An id is kept when the linked article covers the club under that name and era. Core is read-only (none of these slugs but `chatham-town` is core; unchanged).

## Verdicts
**Merged (one id kept, every CSV row repointed with a source note, the other record deleted from `clubs.json`):**
- `tunbridge-wells-rangers` <- `tunbridge-wells-rangers-1929`, `tunbridge-wells-rangers-fc`: 1929-30, 1930-31, 1931-32 link Tunbridge Wells F.C., whose article prints the professional Rangers (founded 1903, Southern League Division Two 1906-08, Kent League to 1931, folded 1967). Founded 1903 set; infobox 1886 noted.
- `woking` <- `woking-1928`: both pages link Woking F.C. (founded 1887).
- `boston-town` <- `boston-fc`: page prints Boston, links Boston Town F.C. (1920s).
- `hayes` <- `botwell-mission`: page prints Botwell Mission, links Hayes F.C. (1909, Hayes from 30 Jan 1929).
- `rhyl` <- `rhyl-athletic-1928` and the 1930-31 rows of `rhyl-athletic`: printed Rhyl Athletic, link Rhyl F.C. (Rhyl Athletic 1928-36). `rhyl-athletic` itself stays (Welsh Cup 1902-03 rows, outside this lane).
- `barry` <- `barry-1929`: Barry links Barry Town F.C. (Barry Town United article, Barry AFC 1912); the article prints "Dagenham Town" as that cup opponent.
- `northfleet` <- `northfleet-united` (pages link Northfleet United F.C., the article R-578 tied to `northfleet`).
- `yeovil-town` <- `yeovil-and-petters-united` (article prints the Yeovil and Petters United name).

**Repointed to a new record:** `spennymoor` -> new `spennymoor-united` (1927-28, 1928-29 print Spennymoor United, linked to Spennymoor United F.C., formed 1904 from Spennymoor Town 1890 and Weardale Ironopolis 1901; folded 2005). `spennymoor` (Town, 1890) kept for the 1890s. Record in `incoming/R-584/clubs.json`.

**Kept with founded/nameHistory/notes (correction rows, `old` copied by script):** annfield-plain (1890/1925 conflict, none set), bedlington-united, barking-town, caernarfon-athletic, burton-town, denaby-united, desborough-town, dartford, darwen, gresley-rovers, guildford-city, horwich-rmi, kingstonian, lancaster-town, manchester-central (dissolved 1932/1935 conflict in notes), margate (printed name differs from the article's Margate Town), metropolitan-police, mexborough-athletic, nunhead, oswestry-town, peterborough-and-fletton-united, shildon, shirebrook, taunton-town (the 1889 club, not the 1947 one), wellingborough-town-1928, wimbledon-old-centrals, wombwell, walthamstow-avenue, yorkshire-amateur, scarborough, chelmsford (the last two and darwen/gresley/enfield were name-only ids; now tied by link and article).

**Kept unchanged (existing record's source article is the link target of every season page):** aberdare-athletic, ashington, bath-city, bishop-auckland, blyth-spartans, carlisle-united, chatham-town (core), chilton-colliery-recreation, clapton, corinthians, crook-town, dulwich-hamlet, folkestone, gainsborough-trinity, grantham-town, ilford, kettering, leyton, london-caledonians, lowestoft-town, mansfield-town, merthyr-town, northern-nomads, poole, rhyl, scunthorpe-united (Scunthorpe & Lindsey United), sittingbourne, southall, st-albans-city, stockton, thames-afc, torquay-united, west-stanley, weymouth, wigan-borough, wellington-town, worcester-city, workington, worksop-town, york-city, aldershot, barnet-fc, nunhead, peterborough, enfield (see open).

## Open
- `dagenham-town`: the page links Dagenham F.C. (established 1949, prints no Dagenham Town): link does not tie; the Barry article prints the name for the 1929 match. No founding set.
- `jarrow` (1895-97) and `jarrow-fc` (1930-31): same article, but it says the 1894 club disbanded 1902 and a new one lasted to 1909; no page says the 1920s-30s side continues either; both kept, no founding set for `jarrow-fc`.
- `newark-town` vs `newark-fc` (Newark F.C. 1868): the Newark Town article gives the 1930-31 second round to the original Newark F.C. but no page ties the printed name; kept apart.
- `enfield`: the article says the original 1893 club disbanded in 1919 and Grange Park men took the name; the 1931-32 side may need its own id.
- `horwich` / `horwich-rmi`, `wellingborough-town` (1888-89) / `wellingborough-town-1928`, `mexborough-town` / `mexborough-athletic`, `barry-town` (Welsh Cup 1920-23): same-name pairs without a page tie.
- `annfield-plain`, `burton-town`, `bedlington-united`: no founding year printed or printed twice; none set.
- Barnet (1888 club ceased 1901-02, the 1919 side "third instance") and Leyton remain open from R-578.
- Welsh Cup CSVs (`rhyl-athletic` 1902-03) are outside this lane's CSV scope.

## Gaps
Fetch tool answers are model readings of the pages; link targets were quoted from the wikitext. Most club articles print no text on the specific season; the tie rests on the link target plus name and era. Exact `to` years of Kingstonian's Saxons name and Shildon Town's 1890-1903 are not printed (omitted).

## Checks
`python tools/data/validate.py` 0 errors (PLACEHOLDERS.md side effect reverted); `staging.py validate --incoming R-584` 0 errors, 0 batch warnings; `pytest tools/data -k "facup or csv"` 18 passed. Proposed corrections (82 rows) checked by hand only (not applied by validate).

## Fold (R-584, 2026-12-04)
- `incoming/R-584/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
