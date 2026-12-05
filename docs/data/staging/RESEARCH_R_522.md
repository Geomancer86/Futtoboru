# R-522: FA Cup qualifying rounds 1898-99 to 1904-05 (PACK B, D56)

Files: `docs/data/facup_1900-01.csv`, `facup_1901-02.csv`, `facup_1902-03.csv` (Q rows added at the top; existing rows unchanged, `git diff --numstat` shows 0 deletions).

## Rows added
| Season | Rows | Source |
|---|---|---|
| 1898-99 | 0 | no free page found (see Gaps) |
| 1899-1900 | 0 | no free page found |
| 1900-01 | 209 | Wikipedia "1900-01 FA Cup qualifying rounds" (raw wikitext) |
| 1901-02 | 225 | Wikipedia "1901-02 FA Cup qualifying rounds" |
| 1902-03 | 216 Q + 14 I1 | Wikipedia "1902-03 FA Cup qualifying rounds"; the 14 intermediate-round rows (I1/I1R/I1R2, 13 Dec 1902) come from the "1902-03 FA Cup" page (they were missing from the CSV) |
| 1903-04 | 0 | no free page (Wikipedia qualifying page 404; main page prints qualifying as prose only) |
| 1904-05 | 0 | no free page ("1904-05 FA Cup qualifying rounds" is a redirect to the main page, prose only) |

## Conventions
- Codes: Q0 preliminary, Q1..Q5 (five qualifying rounds from 1900-01), replays Q0r..Q5r, second replays Q1r2 etc. Walkovers have blank goals and the note "walkover (page prints W-W, side not named)" (the fetch summary loses bold, so the winner is not stated). Byes are not rows.
- Pages were read through the fetch tool's converted output (pipe lines asked from the raw wikitext); scores and home/away order are as printed there. Dates as printed; a replay printed with no date is blank.
- Page quirks kept and noted in the source column or here: 1900-01 Q1 Darlington v Darlington St Augustine's replay listed as a separate tie; 1901-02 Q1 Oswestry v Shrewsbury replay listed as tie 9 (both stored as replays); 1901-02 Q1 replay Chester 5-4 Birkenhead "disqualified"; 1902-03 Q2 Tow Law v Crook second replay 0-0 "disqualified"; 1902-03 preliminary Maidstone v Chatham replay and second replay both dated 29 Sep; 1902-03 Q3 page spelling "Irtlingborough". Several replay rows print the same side first as the first match (Swindon v Bristol East and Staple Hill 1900, Fulham v Willesden 1902, Darwen v Southport Central 1901 second replay, Brentford v Shepherd's Bush 1902 second replay): kept as printed.
- Manual id decisions: Manchester United -> `newton-heath` (rule), Woolwich Arsenal -> `royal-arsenal`, Glossop -> `glossop-north-end`, Crouch End Vampires -> `crouch-end`, Chesterfield -> `chesterfield-town` (as in the existing I1/R1 rows), Chatham -> `chatham-town`, Nantwich -> `nantwich-town`, Whitby -> `whitby-town`, Rhyl -> `rhyl-1900` (R-519), Rhyl United -> `rhyl-united`, Rochdale -> `rochdale-afc-1896`, Welshpool -> `welshpool`, Wellington Town -> `wellington-town`, Bacup -> `bacup-borough`, Aberaman -> `aberaman-athletic`, Aberystwyth -> `aberystwyth-town`, Stockton -> `stockton`, 1st Coldstream Guards -> `first-coldstream-guards`, Sutton Town -> `sutton-town-afc`, Moss Bay Exchange -> `mossbay-exchange`.

## R1 path check (Q5 winners = entrants of the intermediate round or R1)
- 1900-01: the 10 Q5 winners all appear in I1/R1 (bristol-rovers, chesterfield-town, crewe-alexandra, darwen, kettering, luton-town, middlesbrough, reading, walsall, west-ham-united).
- 1901-02: 10 of 10 (bishop-auckland, bristol-rovers, darwen, glossop-north-end, lincoln-city, luton-town, new-brompton, northampton-town, oxford-city, walsall).
- 1902-03: 10 of 10 only after adding the I1 rows (6 played the intermediate round and lost there or went on; barnsley, glossop-north-end, luton-town, newton-heath are R1 entrants).
- Exceptions: none.

## Clubs with no record (slug of the printed name; no clubs created)
allsops, altofts, apsley, avalon-rovers, aylesbury-united, basingstoke, bedford-queens-works, berkhamsted-town, birkenhead, black-lane-temperance, boleyn-castle, boston-town, bridgwater, brighton-amateurs, brighton-and-hove-rangers, brighton-athletic, bristol-east, bury-st-edmunds, channing-rovers, chatham-amateurs, chelmsford, chippenham-town, chiswick, colchester-town, cray-wanderers, croydon-wanderers, denaby-united, deptford-town, derby-hills-ivanhoe, desborough-town, earlestown, eastbourne-old-town, eastbourne-swifts, freetown, frizington-town, frizington-united, frizington-white-star, glastonbury, godalming, grangetown-athletic, grantham-avenue, great-harwood, great-yarmouth-town, grimsby-all-saints, halesowen, hampstead, harwich-and-parkeston, haydock, hemsworth, hove, hucknall-town, hudsons, irthlingborough-town, keswick, kings-lynn, kirkley, leighton-cee-springs, london-welsh, lowestoft-town, luton-amateur, lynn-swifts, maidenhead-norfolkians, mansfield-foresters, market-harborough-town, mexborough-st-johns, montrose-works, newhall-red-rose, newhaven-cement-works, north-hants-ironworks, nuneaton-town, padiham, prudhoe, raunds-town, redhill, richmond-association, richmond-town, rochdale-town, rossendale-united, rothwell-town-swifts, roundel, royston-united, shaddongate-united, shoreham, south-shields-athletic, st-helens-recreation, st-helens-town, st-leonards, st-peters-albion, stanley-united, stockton-st-johns, street, sunderland-royal-rovers, sunderland-west-end, swinton-town, thornaby, thornaby-utopians, thornhill-united, trawden-forest, tunbridge-wells, turton, vulcans, wandsworth, war-office, wath-athletic, west-croydon, west-ham-garfield, west-hartlepool, whiteheads, whitwick-white-cross, wigan-united, willesden-town, wolverton-town, wombwell-town, woodford, worthing, wycliffe.
Close but different staged records, not used: `birkenhead-lnwr`, `west-hartlepool-ner`, `west-hampstead`/`crescent-hampstead` (for Hampstead), `south-shields`, `tunbridge-wells-rangers`, `hastings-and-st-leonards` (for St Leonards), `west-ham-united` (for West Ham Garfield).

## Gaps
- 1898-99, 1899-1900, 1903-04, 1904-05: no free list of qualifying ties. Wikipedia has qualifying pages only for 1900-01 to 1902-03 (404 for the others; 1904-05 redirects to the main page); the season pages print qualifying rounds as prose only. stevesfootballstats.uk has no page after 1896-97 (404). Their CSVs are unchanged.
- No second source per round; the fetch summary may have dropped bold or footnote detail.

## Next
1. Qualifying ties for 1897-98, 1898-1900 and 1903-05 from any free page that prints them (club histories, FCHD if the fetch tool is allowed).
2. Club records for slug clubs that played several ties (Sunderland Royal Rovers, Thornaby, Hudsons, Luton Amateur, St Helens Recreation).
3. A second-source check of the 1900-03 scores.

## Fold (R-522, 2026-12-04)
- `incoming/R-522/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
