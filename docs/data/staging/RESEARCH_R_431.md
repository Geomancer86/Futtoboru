# R-431 (1888-93 FACTS, D57): club records for the FA Cup qualifying clubs with none

Branch `ws/R-R-431`. Sources: English Wikipedia club pages (fetch tool, each page summarised by a small model, so facts are unverified; items a page did not print are left out) and the Wikipedia 1888-89 to 1891-92 qualifying pages for the link targets that decide identity. stevesfootballstats.uk/fa_cup_1892-93.html for the 1892-93 pairs. No other site was used; no site refused the fetch tool.

## Result
- `clubs.json`: 111 new records (id = the CSV slug). 63 carry a Wikipedia article read this session; 48 are marked `confidence placeholder` (name as printed, town only where the name states it, no founding year, `confidence placeholder` in the notes, FA Cup page as source): 1st HLI, 1st Sherwood Foresters, 2nd West Kent Regiment, Ashton-under-Lyne, Barnard Castle Athletic, Barnton Rovers, Bishop Auckland Church Institute, Blyth, Carlisle, Crystal Palace School of Engineering, Darlington St Hilda's, Darlington West End, Erith, Finedon Revellers, Folkestone, Gedling Grove, Gravesend, Greenhalgh's, Hereford, Ironbridge, Langley Mill Rangers, Leadgate Park, Leys Recreation, Liverpool Caledonians, Loftus, Maidstone, Mickley, Old Hill Wanderers, Polytechnic, Rendel, Riddings, Rothwell, Rushden, Seaham Harbour, Surbiton Hill, Sutton Town, Wakefield, Wellingborough Town, West Hartlepool NER and Rovers, Scarborough Rangers, Chesham Generals, Flint, plus link-only identities (Bath City, Bristol St George, Newbury, Poole, Spennymoor, Somerset Rovers).
- Existing records linked (no new club): newark -> newark-fc, sheffield -> sheffield-fc, nantwich -> nantwich-town, chesham -> chesham-town, wolverton -> wolverton-lnwr, norwich-thorpe -> thorpe (new), grantham -> grantham-town (new), clifton -> clifton-association (new), fairfield -> fairfield-droylsden, denton -> denton-fc, chatham -> chatham-town, over-wanderers -> winsford-united, schorne-college -> schorne-college-fc, whitburn -> whitburn-fc-england, attercliffe -> attercliffe-fc, beeston -> beeston-fc-nottinghamshire, sheffield-heeley -> heeley.
- The five facup CSVs: 58 id cells changed (checked in code: only the `home_id`/`away_id` columns, same row count). Every id in the five 1888-93 CSVs now resolves to a staged or core club except `witton-albion` (see below).

## Unsure pairs, decided
- sheffield = Sheffield F.C. (all qualifying pages link it; the club's own table lists 1QR entries in 1888-89 and 1890-91 to 1892-93, 3QR in 1889-90).
- wolverton = Wolverton L&NWR: the Wolverton A.F.C. article lists Wolverton LNWR 1890-1902 and the 1895 Southern League entry as one club.
- thorpe = norwich-thorpe: one record `thorpe` (Thorpe Hamlet, Norwich; last FA Cup entry 1892-93). The page never prints 'Norwich Thorpe': an implication.
- chesham = chesham-town (Chesham F.C. redirects to Chesham Town F.C.). chesham-generals is separate (Chesham United was formed in 1917 by a merger of the two).
- grantham = grantham-town (one club, Grantham F.C. 1874, Grantham Town 1987); grantham-rovers stays separate.
- scarborough-rangers separate from scarborough: both appear as separate scratched walkovers in the same 1892-93 round.
- clifton = clifton-association ('Association' dropped 1893). fairfield = fairfield-droylsden (Fairfield F.C., Droylsden suburb, 1886).
- flint: left open. Flint Town United says 'founded in 1886 as Flint F.C.' but never mentions the FA Cup, and names Flint Town, Flint Athletic and Flint UAC as separate clubs around 1900. `flint` is a placeholder; no link to flint-town-united-fc.
- bishop-auckland-church-institute: not merged with bishop-auckland (both are printed as separate entrants in 1890-91 although Wikipedia links both to one article).
- hurst: the Hurst F.C. page is a redirect to Ashton United F.C. (Hurst 1878; Ashton United 1947). No Ashton United record exists, so `hurst` is the record.

## Open
- `witton-albion` (1888-89 R1, Aston Villa 3-2): the 1888-89 FA Cup table prints 'Witton' linked to Witton Albion F.C. (Northwich), but that article says its first FA Cup entry was 1907-08 and prints no 1888-89 tie. Core has `witton` (Blackburn). Not decided, slug left unchanged.
- Hereford, Folkestone, Bristol St George, Poole, Newbury, Spennymoor, Bath City: the cup page's link goes to an article that is a successor, phoenix or later club; the identity of the 1890s side is stated as an implication only (placeholder).
- Pages with no club article found: Blyth, Carlisle, Maidstone, Rothwell, Riddings, Gedling Grove, Rendel, Leys Recreation, Barnard Castle Athletic, Darlington St Hilda's and West End (redlinks on the cup pages), and the regiment, school and works sides.
- Not done: nameHistory corrections for existing records (wolverton-lnwr name years from Wolverton A.F.C.; chesham-town 'Chesham and Waterside 1879', 'Chesham by 1881'; bishop-auckland). A next batch can file them in `proposed/staging_corrections.json`.

## Next
1. Second sources (FCHD, local-history pages) for the 48 placeholders, starting with those with several ties (Loftus, Rothwell, Greenhalgh's, Rendel).
2. The nameHistory corrections above.

## Fold (R-431, 2026-12-03)
- `incoming/R-431/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 111 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
