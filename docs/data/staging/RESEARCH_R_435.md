# R-435: FA Cup qualifying rounds 1893-94 to 1897-98 (PACK A, D56/D57)

Files: `docs/data/facup_1893-94.csv` .. `facup_1896-97.csv` (Q rows added at the top; existing proper-round rows unchanged, `git diff` shows insertions only). Test edit: `tools/data/test_pack_ready.py` `test_facup_csv_shape` now allows blank goals on Q rows (walkovers, as in the 1888-93 files).

## Rows added
| Season | Rows | Source |
|---|---|---|
| 1893-94 | 129 | stevesfootballstats.uk/fa_cup_1893-94.html |
| 1894-95 | 163 | stevesfootballstats.uk/fa_cup_1894-95.html |
| 1895-96 | 197 | stevesfootballstats.uk/fa_cup_1895-96.html |
| 1896-97 | 210 | stevesfootballstats.uk/fa_cup_1896-97.html |
| 1897-98 | 0 | no source (see Gaps) |

## Conventions
- Codes: Q0 preliminary (1894-95, 1895-96, 1896-97), Q1..Q4, Q5 (1896-97 only: five qualifying rounds), replays Q0r..Q5r, second replays Q2r2/Q3r2/Q4r2. Blank goals = walkover or scratching (note in the source column). `results_csv_to_json.py` skips every `Q*` row, so Q5 needs no change.
- Wikipedia has no qualifying-rounds page for 1893-94 to 1897-98 (404 / red link, also for 1897-98); stevesfootballstats.uk was the only free page with ties. It prints no dates for 1893-94, 1894-95, 1895-96 (date column blank); 1896-97 prints dates (undated rows blank: Q0r Romford v Sittingbourne, Q1 1st Scots Guards v Windsor & Eton, Q2/Q3 walkovers).
- Pages were read through the fetch tool's page summary; scores and home/away order are as printed there. "Walkover"/"Scratched" markers that the page lays out beside a tie rather than naming a side are kept in the source note ("page prints Walkover ..."); the printed score is kept.
- Name spellings regularised in ids only (Swalwell, Fusiliers, Training Battalion); no score, date or team inferred.

## R1 path check (Q final-round winners = non-exempt R1 entrants)
- 1893-94, 1895-96, 1896-97: the 10 final-round winners (Q4; Q5 in 1896-97) are exactly the 10 non-exempt R1 entrants (22 R1 clubs never appear in Q rows).
- 1894-95: same 10 clubs; two id mismatches against the existing R1 rows, which were left unchanged: R1 uses `fairfield` (Sunderland 11-1 Fairfield) while the Q rows use the staged `fairfield-droylsden`; Barnsley St Peter's is `barnsley` in both (R1R Liverpool 4-0 Barnsley).
- Exceptions: none beyond the id mismatches above. Follow-up: rename `fairfield` in the 1894-95 R1 row (it has no club record).

## Unsure id pairs (decided)
- Barnsley St Peter's -> `barnsley` (the R1/R1R rows use `barnsley`; the club was St Peter's until 1897).
- "Chesterfield" (1895-96 pages) -> `chesterfield-town` (the R1 row of that year uses it). Staged `chesterfield-fc` is left unused: probably the same club, a duplicate record.
- Ilkeston Town -> `ilkeston-town-1882` (R-433 record: Midland League from 1893-94). Burslem Port Vale -> `burslem-port-vale`. Manchester City (1895-96 Q1, scratched) -> `ardwick` (club id; renamed April 1894). Bangor City -> `bangor`. Woolwich Arsenal -> `royal-arsenal`. West Herts -> `west-herts` (staged table-only record; `watford-rovers` took the name West Herts in 1893, so the two records are probably one club).
- Wolverton / Wolverton LNWR -> `wolverton-lnwr`; Sheffield -> `sheffield-fc`; Newark -> `newark-fc`; Chesham -> `chesham-town`; Kettering Town -> `kettering`; Matlock -> `matlock-town` (R-431 decisions).
- Not clear from the page: Prelim 1895-96 rows with unnamed opponents (Newcastle United v Leadgate Exiles "Scratched", Newtown "Walkover", Barnton Rovers "Scratched") are NOT staged (never infer a pairing): 3 ties missing in 1895-96 Q0.
- 1893-94 Q1 Newtown 4-4 Macclesfield Town with "Walkover" printed after it: score kept, replay Macclesfield 5-1.

## Clubs with no staged/core record (slug of the printed name; no clubs created)
1st-coldstream-guards, 1st-scots-guards, 2nd-scots-guards, 3rd-grenadier-guards, ardsley, ashby-albion, bacup, barking-woodville, beeston-humber, birkenhead-lnwr, black-diamonds, brandon-rovers, bristol-south-end, buckley, bulwell-united, carlisle-city, civil-service, clay-cross-town, coalville-town, crescent-hampstead, croydon-park, dover, eastbourne, eastleigh-lswr, eastville-rovers, eastwood-town, enfield, faversham, gresley-rovers, hebburn-argyle, hereford-thistle, hexham-excelsior, hinckley-town, hucknall-portland, hunslet, hurst-nook-rovers, jarrow, kimberley, kings-own-rifles, leeds, leicester-ymca, lewisham-st-marys, leytonstone, llandudno-swifts, london-united, mid-kent, middlewich-rangers, moss-bay-exchange, newstead-byron, nomads, north-wingfield, notts-wanderers, old-castle-swifts, oswaldtwistle-road, oxford-city, oxford-cygnets, parkgate-united, peterborough, port-sunlight, reading-amateurs, redditch-town, rendal, royal-engineers-training-battalion, royal-ordnance, royal-scots-chatham, royal-scots-fusiliers, sheepbridge-works, singers-coventry, sittingbourne, slough, smethwick-carriage-works, south-west-ham, st-lukes, stafford-rangers, staple-hill, stapleford-town, swadlincote, swalwell-axwell-rovers, swanscombe, thames-ironworks, tonge, trafalgar, vampires, wallsend-park-villa, walsingham, warrington-st-elphins, watford-st-marys, wath-upon-dearne, wellington-afc, west-norwood, weymouth, wrockwardine-wood

## Gaps
- 1897-98: no free source. Wikipedia 1897-98 FA Cup prints only the qualifying dates (Sat 18 Sep, 25 Sep, 16 Oct, 30 Oct, 20 Nov 1897 and 11 Dec 1897 for the fifth round; the page's "1898" is a typo, as printed) and the "qualifying rounds" link is red; stevesfootballstats.uk has no 1897-98 page (404; the all-seasons list stops at 1896-97). `facup_1897-98.csv` unchanged.
- No dates for 1893-94 to 1895-96 qualifying ties; no second source for any round.

## Next
1. 1897-98 qualifying rounds from another free page (club histories, a Wikipedia club-season page, FCHD if it allows the fetch tool) and dates for 1893-96.
2. Club records for the slug clubs that played several ties (Royal Ordnance, Wellington AFC, Hebburn Argyle, Sheepbridge Works, Wath-upon-Dearne, Royal Engineers Training Battalion, Vampires, Swanscombe).
3. Fix `fairfield` in the 1894-95 R1 row; decide `chesterfield-fc` vs `chesterfield-town`, `west-herts` vs `watford-rovers`.

## Fold (R-435, 2026-12-03)
- `incoming/R-435/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
