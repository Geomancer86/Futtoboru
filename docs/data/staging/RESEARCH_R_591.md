# R-591 research: FA Cup non-league club ids 1934-35 to 1938-39

Branch `ws/R-R-591`, 2026-12-04. Method of R-584/R-587. Range: `facup_1934-35.csv`..`facup_1938-39.csv`; 67 slugs that are in these CSVs and not in that season's League results files (listed by script). Per season, rounds 1 and 2 of the Wikipedia FA Cup page by `&action=raw&section=N` (tie wikilinks; 1934-35 and 1935-36 also round 3), then the linked club article. Fetch tool answers are model readings of pages. Corrections: `proposed/staging_corrections.json` (55 rows, `old` copied by script from `clubs.json`; checked by hand, not applied by validate). New record `ashford-town-kent`. Two CSV repoints (rows carry a `repoint:` source note).

## Per slug (non-League, link target = article of the id unless stated)
kept by link target equal to the staged source article: darwen, boston-united, corinthians (Corinthian F.C.), stalybridge-celtic, walthamstow-avenue, scunthorpe-united (Scunthorpe United F.C.), blyth-spartans, dartford, dulwich-hamlet, workington, guildford-city, bath-city, spennymoor-united, wigan-athletic, grantham-town, bishop-auckland, cheltenham-town, gainsborough-trinity, scarborough, tunbridge-wells-rangers (Tunbridge Wells F.C.), ipswich-town, ilford, morecambe-fc, peterborough-united (formed 1934), colchester-united, lowestoft-town, street, chorley, north-shields, chelmsford-city, horden-athletic (Horden Colliery Welfare, R-588), runcorn, hayes, yeovil-town (printed Yeovil & Petter's United, link Yeovil Town F.C.), kettering (Kettering Town), lancaster-town (Lancaster City), southall, margate, nunhead, worthing, ryde-sports, wimbledon-old-centrals (link Wimbledon F.C.), leyton (Leyton F.C.: disbanded several times; kept), enfield-1919 (post-1919, R-587), spennymoor-united, burton-town, barry (link Barry Town F.C., the article of `barry`), morecambe-fc.
kept with founded/notes (rows): dinnington-athletic (1928), harwich-and-parkeston (1875), golders-green (1908, name history; link Hendon F.C.; not the staged `hendon` 1876), bedford-town (1908), birmingham-corporation-tramways (1905; Birmingham City Transport 1937), ferryhill-athletic (1921), kells-united (no year), newport-iow (1888), south-liverpool (1935; 1890s club stays `south-liverpool-1890s`), frickley-colliery (1908; link Frickley Athletic F.C.), walker-celtic (1896), westbury-united (1920).
repointed: `romford` -> `romford-1932` (1935-36, 2 rows; the article: 1876 club folded 1910-11, Romford re-established 1929); `ashford-united` -> new `ashford-town-kent` (1934-35, 1 row; link Ashford Town F.C. (Kent): Ashford F.C. founded 1930, Ashford Town from 1950-51, dissolved 2010; `ashford-united` is the 1881/1891-1907 club).
merged: none (no two staged records are the same club by a page).
new: `ashford-town-kent`.
open: none left among the 67 for id purposes.

## R-586/R-588 name-only reuses settled
- `harwich-and-parkeston`: kept, one club; Harwich & Parkeston F.C. (established 1875; categories say 1877) prints the 1934-35 and 1936-37 first rounds and a 1900 match under "Harwich and Parkeston". Founded 1875 set.
- `bromley`: kept; Bromley F.C. (established 1892) was a Southern League Division Two founder member in 1894, left 1896; so the 1894-96 record and the 1937-39 side are one article. Founded 1892 set.
- `kings-lynn`: kept; the link is King's Lynn F.C. (formed 30 Aug 1881, wound up 2009), not the 2010 Lynn F.C. article of the staged source; article-backed by Norfolk Senior Cup 1936-37 and 1938-39. Founded 1881 set; the 1900-03 rows share the tie.
- `kidderminster-harriers`: kept; the article reads as one club 1886 on (Kidderminster F.C. 1890, wound up March 1891, Harriers again "the following season"); no continuity statement printed, noted.
- `wellington-town`: kept; the link Wellington Town redirects to Telford United F.C. (Parish Church Institute 1872, Wellington Town 1879-1969).
- `shildon`: kept; Shildon A.F.C. prints Shildon 1923 to 1933 and lists the second round 1936-37; no name for 1933-39 printed.
- `folkestone`: kept; Folkestone F.C. (1894 Kent League club, folded 1990) is the link in every season.
- `chester` for "Chester City": kept; the pages print Chester and link Chester City F.C.; the article: founded August 1885 as Chester F.C., Chester City from 1983, dissolved 10 March 2010. nameHistory Chester City from 1983 added.
- `apsley`: kept; link Hemel Hempstead Town F.C.: established 1885 as Apsley End, Apsley Football Club from 1893; first Cup first round 1938-39 (lost at Bromley). Founded 1885, nameHistory Apsley End / Apsley set; later names in notes (years not read reliably).

## Gaps
- Qualifying-round clubs of 1934-39 are not in the CSVs.
- Founding years rest on a model reading of each article (Birmingham Corporation Tramways 1905 and Ferryhill Athletic 1921 have conflicting infobox/category years; noted). Kells United prints no founding year.
- The `1934-35 R1 "Golders Green"` page text does not name the club in the Hendon article's 10-1 sentence; the tie rests on the link target and the 1933-46 name.
- Hendon article's "current name" is implied as Hendon, not printed in that sentence.

## Checks
See the commit message: `python tools/data/validate.py`, `staging.py validate --incoming R-591`, `pytest -q tools/data -k "facup or csv"`.

## Fold (R-591, 2026-12-04)
- `incoming/R-591/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 55 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
