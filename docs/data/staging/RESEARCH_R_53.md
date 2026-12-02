# R-53: category births 3 (lane, 2026-12-01)

Model: Sonnet. Normal fetch tool only (WebFetch on the en.wikipedia.org MediaWiki API, no blocks met). Method as R-49: `list=categorymembers` with `cmstartsortkeyprefix`/`cmendsortkeyprefix`, then `prop=extracts&exintro`. The categories were not paged title by title from A to Z: Manchester City was paged A to "Bur" (about 200 titles) and the other ranges were read by sort-key prefix for every surname of a staged 1865 placeholder in that club's squads (Ardwick 25 men, Small Heath 16, Burslem Port Vale 19, Sheffield United 11, Newton Heath 16; Birmingham A to "Bennett", Port Vale from "Gillespie" to "Healy" plus targeted ranges). So titles with a surname that no staged placeholder carries were not read.

## Output
`proposed/staging_corrections.json`: 22 men, 41 rows. 16 get a new born (3 also a country fix: David Weir england, Fred Jones wales); 5 (Banks, Barton, Clarke, Hallam, Walton) already carried the right birth and only get the confidence row.

## Matched, not applied (unsure)
- David Robson (b. 21 Mar 1873, Scottish, Man City, Wolves...): staged Ardwick defender from 1890-91 would be 17; extract gives no years.
- Jimmy Yates (b. 2 Nov 1869, English, in Man City category): extract names only Southampton 1900; Ardwick 1892-93 not shown.
- William Lambie (Ardwick 1892-93): Wikipedia William Allan Lambie b. 10 Jan 1873 is already staged as william-lambie-1873 (Queen's Park); the Ardwick man may be the same, extract shows no clubs.
- Harry Howard (Sheffield United, staged 1897-98): page title says born 1871, text says 1875 (Blackerhill/Rotherham); conflict.
- Alf Wood: Wikipedia b. 30 Jun 1876 (Villa, Vale, Derby, Stoke), too young for the staged Port Vale 1892-93 half-back; probably a different man.
- James Smith (james-smith-1865-2, Port Vale 1892-93): Wikipedia has James Smith b. 1873 (Kilmarnock, Port Vale) and a Scottish James Smith (Third Lanark, Clyde, Port Vale, Fulham); not decidable.
- Billy Pratt: two Wikipedia men (b. 1872, Small Heath from 1889; b. 1874, 139 games); the 1872 man is applied as probable.
- Charlie Harrison (Newton Heath 1889-90): Wikipedia's Charlie Harrison b. 1861 left Newton Heath for Bolton about 1888 (already excluded in the staged note); the Manchester United footballer page has no birth.

## Pages found, no birth date (nothing to correct)
William Douglas (Dundee-born goalkeeper, Ardwick/Newton Heath/Derby), Adam Carson (d. 1935, Glasgow Thistle, Newton Heath, Liverpool, Ardwick), John Milne (English, Ardwick and Bolton), Charlie Short, Wilton Lines, Charles Garner, C. McAlpine, W. Jones, George and James Mountford, Johnny Lander, Tommy Walker, William McFarlane (Port Vale); Joe Brady, Walter Hill, William Mellor, Sandy Wallace, Samuel Dobson (born Preston, no date), Frederick H. Davies (Sheffield United); Edgar Wilson, T. Craig, William Sharpe, James Colville, James Hendry, Joe Kinloch (born Blackburn), Andrew Mitchell, John Davies (Newton Heath). Joe Davies (b. 12 Jul 1864, Welsh, Newton Heath and Wolves) is the R-10 Davies question, not touched. Walter Bowman (Canadian, b. 11 Aug 1870) is a different man from the Ardwick Bowman.

## No Wikipedia page found in the category
Ardwick: Tom Haydock (Billy Haydock b. 1936 is another man), Hodgetts, Boggie, Baker, Hopkins, Middleton, Morris, Robinson, Ferguson (Willie Ferguson is Celtic/Burnley), Rushton, Whittle, Russell, Steele, Armitt, Stones, Angus (Jack Angus b. 1868 is another first name), Bowman. Small Heath: W. Kendrick. Vale: Downwood, W. E. Powell, Smith (see above). Sheffield United: William Johnson. Newton Heath: Pedley, Felton, Denman, Slater, Sneddon, James Brown, Charlie Harrison (see above).

## Gaps
The WebFetch summariser sometimes garbled extracts (Bob Hill given as Glentoran/Linfield); only facts that match the staged man's club and name were used, and Hill was not used.

## Next
1. Sheffield Wednesday, Preston, Derby, Wolves, Stoke, Notts County categories for the remaining placeholders (same targeted-range method).
2. A heritage-site pass (Port Vale "Vale Park Beautiful", Small Heath Alliance) for the 40 men with pages but no birth.
3. Dedupe check: john-mcvicker-1865 into john-mcvicker-1868 and david-weir-1865 into david-weir-1863 (if that id exists), both now sourced to Wikipedia pages naming Ardwick.

## Fold (R-53, 2026-12-01)
- `incoming/R-53/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `proposed/staging_corrections.json`: 41 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
