# R-578 research: FA Cup non-league ids 1919-20 to 1925-26

Branch `ws/R-R-578`, 2026-12-04. Listed by script the slugs of `facup_1919-20..1925-26.csv` that are not in that season's League editions (58 slugs). Method: the season's Wikipedia FA Cup page (name as printed + the link target of each club in the tie tables), then the linked club article (founding, town, names, dissolution). An id is kept when the article it is linked to describes a club that fits the staged record; `founded`/`dissolved`/`nameHistory`/`notes` come from the article as correction rows (`old` copied by script, 81 rows in `proposed/staging_corrections.json`). Core is read-only, so `chatham-town` is only noted here.

## Result per slug
Kept = record is the club that played (page link + article); 19 slugs are League clubs in later years and kept without correction (links in 1919-20 / 1922-23 pages go to the clubs' own articles).

| Slug | Verdict | Page |
|---|---|---|
| clapton | kept (founded 1877 as Downs FC, Clapton from 1878; R1-R3 1925-26) | Clapton_F.C. |
| ilford | kept (original club 1881-1979; founded/dissolved added) | Ilford_F.C. |
| kettering | kept (Kettering FC 1872, Kettering Town 1924) | Kettering_Town |
| northfleet | kept as Northfleet United (printed name, est. 1903; infobox 1890 for the lineage) | Northfleet_United_F.C. |
| st-albans | **repointed** to new `st-albans-city` (1925-26 printed St Albans City; staged `st-albans` is the 1897-99 Southern League side that folded 1899) | St_Albans_City_F.C. |
| st-albans-city | **new** (formed April 1908, St Albans) | St_Albans_City_F.C. |
| mold-town | **repointed** to `mold` for 1925-26 (printed Mold Town, linked to Mold_F.C. 1886-1930); `mold-town` stays the Welsh Cup 1898-99 placeholder | Mold_F.C. |
| mold | kept; founded 1886, dissolved 1930 added | Mold_F.C. |
| chatham-town (core) | kept: the page prints "Chatham", link Chatham_F.C. redirects to Chatham Town; the article prints Chatham United from 1882 and Chatham Town only from 1947. Core record not edited (a core correction would name the 1925 name as Chatham United/Chatham; not printed) | Chatham_Town_F.C. |
| barnet-fc | kept, **open**: article says the 1888 club ceased 1901-02 and the 1919 side is the "third instance of Barnet FC" and "continues today" (continuity is the article's) | Barnet_F.C. |
| leyton | kept, **open**: article gives disbandments 1911 and 1914 with no re-formation year | Leyton_F.C. |
| folkestone | kept: Folkestone F.C. founded 1894, Southern League again 1923, folded 1990 (two-club doubt about Folkestone Town is the article's); founded 1894 added | Folkestone_F.C. |
| llanelli | kept (founded 1896; 1923-24 link Llanelli_A.F.C.) | Llanelli_A.F.C. |
| boston-town | kept: Boston Town F.C. (1920s) 1894-1933, not Boston United | Boston_Town_F.C._(1920s) |
| windsor-and-eton | kept (1892-2011) | Windsor_&_Eton_F.C._(1892) |
| worksop-town | kept (1861 only a claim; 1919 merger as Worksop and Manton Athletic, name Worksop Town stayed in use) | Worksop_Town_F.C. |
| wellington-town | kept (Parish Church Institute 1872, Wellington Town 1879, Telford United 1969, dissolved 2004; nameHistory added) | Wellington_Town |
| mansfield-town | kept (Wesleyans 1897, Wesley 1906, Town 1910) | Mansfield_Town_F.C. |
| torquay-united | kept (1921 merger, name per article) | Torquay_United_F.C. |
| dulwich-hamlet, sittingbourne, southall, carlisle-united, worcester-city, weymouth, south-bank, stockton, hednesford-town, bath-city | kept; notes (and founded/dissolved where the page prints them) added | Wikipedia clubs |
| blyth-spartans, corinthians (printed "Corinthian"), west-stanley, wath-athletic, castleford-town, eccles-united, thornycrofts-woolston | kept; founded/dissolved/nameHistory added | Wikipedia clubs |
| lytham, horden-athletic, chilton-colliery-recreation, farnham-united-breweries, london-caledonians | kept (these four R-574 records had no founding): founded, dissolved, town as printed; Farnham's town is not printed (from the name and ground) | Wikipedia clubs |
| brentford, bristol-rovers, cardiff-city, crystal-palace, darlington, lincoln-city, luton-town, millwall-athletic (printed Millwall), new-brighton, new-brompton (printed Gillingham), newport-county, plymouth-argyle, portsmouth, queens-park-rangers, reading, rochdale, southampton, southend-united, swindon-town | kept: League clubs of later editions, 1919-20 / 1920-21 / 1922-23 pages link their own articles | n/a |

No `open` slug beyond Barnet and Leyton. CSV edits (source note appended): `facup_1925-26.csv` 2 rows (St Albans City, Mold). Other seasons unchanged.

## Gaps
- Most club articles print no FA Cup text for the season; the tie rests on the season page's printed name + link target.
- The Bath City article does not say when Bath AFC became Bath City; Chatham's 1925 name is not printed in the article.
- Core `chatham-town` has no `nameHistory` (Chatham United 1882, Chatham Town 1947): proposed only as a core correction for after 15 Dec.

## Next
1. 1926-27 to 1938-39 FA Cup non-league ids by the same page-link method (R-577 range excluded).
2. Qualifying-round clubs of 1919-26 as dated records.

## Fold (R-578, 2026-12-04)
- `incoming/R-578/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 81 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
