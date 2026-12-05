# R-716: births for staged short-form men (D61 Q-5 gate deficit)

Branch `ws/R-R-716`, 2026-12-04. Sonnet lane. Lists read: RESEARCH_R_595 ("Listed, not written"), R_708 and R_712 (Bury, Leeds, same-surname skips); R-713 had no RESEARCH file on its branch (its two Notts County men were checked from the brief); R_702 holds ratings evidence only, no variant-name list.

## Method
Per man, the raw wikitext of the Wikipedia article (`index.php?title=...&action=raw`) was read: article title, infobox `name` and `full_name`, `birth_date`, `years/clubs` rows, bold lead name. A man is tied only when the one page prints the staged short form (title or infobox name) AND a bold/full long form, with the staged club and years covering EVERY staged season of the id, and a birth printed. Redirect titles and disambiguation pages were not counted; "(footballer, born ...)" titles were taken from the disambiguation page or a title search. Ages checked 15-45 in every staged season of each id (script on the staged squads: 0 implausible; `squad_age_check` has no scratch-path option, so the rows were checked against the squads directly, same rule).

## Result
`proposed/staging_corrections.json`: 60 men = 120 rows (born, confidence placeholder -> unverified), source = the article URL, notes = the printed forms and the club years. Born as printed: 57 full dates, 2 year-only (Eli Turner 1893, Bill Thompson 1899), 1 month-only (Fred Binks 1899-01).

Per club: Wrexham 3 (Noel Edwards, Archie Longmuir, Jimmy Lyons); Rotherham 2 (Brelsford, Lee); Coventry 5 (Dougall, Bellas, Jerry Best, Fred Herbert, Joe Rowley); Rochdale 2 (Billy Bertram, Willie Brown); Walsall 1 (Binks); Notts County 3 (Daly, Billy McLeod 1919-20, Tommy Gibson 1919-20); Hartlepools 3 (Lilley, Bobby Best, Wensley); Wigan Borough 3 (Scorer, Salt, Nelis); Bury 6 (Gale, Fred Heap, Cyril Matthews, Billy Harrison, Billy Richardson, Jack Ball); Leeds 3 (Billy Jackson, Ernie Hart, Bobby Turnbull); Nottingham Forest 3 (Spaven, Barratt, Bill Thompson); Preston 3 (Russell, Gillespie, Bobby Crawford); South Shields 1 (Crown); Stockport 1 (Bocking); Bradford PA 2 (Duffield, Poyntz); Halifax 1 (Gadsden); Crewe 2 (Yates, Eli Turner); Orient 1 (Jack Tonner); Portsmouth 1 (Moffatt); Accrington 1 (Gummery); Durham City 2 (Stokoe, Jackie Stephenson); Leicester 2 (Kenny Campbell, Godderidge); Burnley 1 (Len Hughes); Sheffield United 1 (Webster); Middlesbrough 1 (Sandy Cochrane); Chelsea 2 (Thain, Odell); Northampton 2 (Lockett, Jeffs); Luton 2 (George Dennis, Bob Graham).

Printed forms tying them (staged form on the page title/infobox, long form in the bold lead): e.g. "Fred Heap" / "Frederick Heap"; "Jack Ball (footballer, born 1900)" / "John Ball"; "Jimmy Dougall" / "James Hendry Dougall"; "Kenny Campbell" / "Kenneth Campbell"; "Bert Duffield" / "Albert Duffield, commonly known as Bert Duffield"; "Sandy Cochrane" / "Alexander Fraser Cochrane, known as Sandy or Alex Cochrane". Where the printed first name equals the staged one (Noel Edwards, Arthur Gale, Walter Gummery, Albert Thain, Percy Barratt, Thomas Jeffs, William Lockett ...) the page prints the staged form as title/infobox name and the longer name (middle names) in the bold lead. Two ties rest on the title only (infobox/lead print the long form): Willie Brown (title "Willie Brown (footballer, born 1900)"), Bobby Turnbull (title "Bobby Turnbull", infobox/lead "Robert Turnbull").

## Left listed, not written
- Page prints only the long form: Steve Spargo (Burnley; "Stephen Spargo", no "Steve"), Tom Helsby and Len Barry ("Tom Helsby"/"Len Barry" appear only in a citation title; Barry's Notts years also end 1927 against staged 1927-28), Ted Bennett (Wrexham; no Wrexham page found, the Edward Thomas Bennett page lists Man City, Norwich, Swansea), Eddie Edmonds (no staged Brighton id found).
- Years do not cover every staged season: Bill Ashurst (Notts 1920-26, staged 1926-27), Bob Turnbull (Chelsea 1925-28, staged 1924-25), Jack Holland (Wrexham printed as "1925" only; Crewe 1925-26).
- Name not a short form: Tommy Wyper ("Henry Thomas Hartley Wyper", Accrington) and Tom Adamson (staged Bury `thomas-adamson-bury-1865` is the already-sourced `tom-adamson-1901`, a dedupe candidate, not a birth job).
- Birth conflict: Jimmy Branston (lead 1879, infobox 1894), Joe Campbell (lead 1894, infobox 1904). Not found: Joe Campbell (other title), Edwin Groves (no staged short form at Walsall).
- Not looked up: R-595 men at clubs with no staged short-form id (checked by script), and R-702 (no variant list in it).
- John Stephenson (Durham) is a second staged id of the same man as Jackie Stephenson; not merged, only the Jackie id written.

## Same page, other staged ids (not written: outside the listed men)
Arthur Gale at West Bromwich (1931-36) and Chester (1936-38); Cyril Matthews at Notts (1928-29 vs staged 1929-30, not covered), Stockport (1930-31) and Chester (1931-32); Bobby Turnbull at Bradford PA (1918-25); Billy McLeod / Tommy Gibson at Leeds City, Lincoln, Forest (separate unverified ids with 1865 still); Fred Heap, Percy Barratt etc. have no other ids.

## Next
1. Fold, then re-run `pack_gate` for 1925-26 and 1919-20.
2. Optional: write the "Same page, other staged ids" rows (Turnbull BPA, Gale WBA/Chester, Matthews Stockport/Chester) in a later batch.

## Fold (R-716, 2026-12-04)
- `incoming/R-716/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 120 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
