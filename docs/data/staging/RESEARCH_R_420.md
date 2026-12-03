# R-420: Pack A start state 1893-94 (D56): sourced men for the short clubs

Start count (`--pack-ready 1893-94`): Forest 8, Darwen 6, Newcastle 4 (24 placeholders), Grimsby 7, Burton Swifts 2, Walsall 5, Ironopolis 3, Crewe 5, Rotherham 3, Northwich 2, Ardwick 11 (already enough; two staged Grimsby ids are duplicate pairs, so its true count is lower).

## Sources
- **lfchistory.net game pages** (free, fetched with the fetch tool): the Liverpool 1893-94 Second Division matches print the *opposition* XI with full names (ids 4458 Walsall 11 Nov, 4462 Ironopolis 2 Sep, 4463 Burton Swifts 21 Oct, 4464 Newcastle 25 Nov, 4466 Crewe 28 Dec, 4467 Northwich 28 Mar, 4469 Grimsby 31 Mar, 4470 Rotherham 6 Jan, 4473 Rotherham 13 Jan, 4478 Crewe 24 Mar, 4479 Northwich 3 Feb, 4480 Burton Swifts 3 Mar, 4481 Grimsby 30 Dec, 4482 Newcastle 4 Nov, 4483 Ironopolis 7 Oct, 4484 Walsall 9 Dec). Only full-name entries were staged; initial-only entries (W Guest, T Barlow, E Hickton, J Burrows, S Barnett, A Hall, R Cook, JW Davies, S Cox, W Furniss, E Lawrence, G Watts, J Garbutt, G MacKay, JG Deakin, J Bell, JM Mooney, A Bartlett, WM Fairburn, W Broadhead, E Cutts...) are skipped. The same site has pages for the Port Vale, Lincoln, Ardwick, Small Heath, Arsenal and Notts County matches (ids 4456-4487) not used here.
- Wikipedia infoboxes/career tables read from the articles (Stokes, Perry, Bastock, Rowan, Tommy Walker, Lewis Campbell, Horne, McKnight, Grewer, Oliver, Cooper, Allport, Adams, Sandy Wallace, Longden, Percy Watson, Hobson, William Smith), the Wikipedia Ironopolis club article (1893-94 squad list with first names), Wikidata P54 full statements (Burton Swifts, Darwen, Ironopolis, Walsall, Crewe, Rotherham, Northwich, Forest).
- Dead/empty: Wikipedia has no 1893-94 season pages for Forest, Grimsby, Walsall, Darwen; the Fandom Burton Swifts wiki answered HTTP 402; crewealex.net returned an empty page to the fetch tool.

## Result (staged sourced men per club, before -> after)
| club | before | after (sourced) | how |
|---|---|---|---|
| Newcastle United | 4 | 26 | 22 placeholders lifted by `proposed/staging_corrections.json` (Wikipedia season table prints full name + apps; also in the 4 Nov / 25 Nov 1893 XIs on lfchistory) |
| Darwen | 6 | 11 | 3 Wikidata/Wikipedia spans lifted (Owen, Sutherland, R. Smith) + John McKnight (new) + Johnny Horne (reused johnny-horne-1862) |
| Burton Swifts | 2 | 14 | 7 new from two XIs + Perry, Bastock, Rowan, Stokes, Tommy Walker (lift) |
| Rotherham Town | 3 | 11 | Hobson, McCormick, Pickering lifted; Longden reused; 4 new (Turner, Barr, Simmonite, Rae); Leatherbarrow stays listed from 1892-93 |
| Northwich Victoria | 2 | 9 | 6 new + Pat Finnerhan reused; **still 2 short** |
| Middlesbrough Ironopolis | 3 | 18 | 8 new, Grewer/Oliver/Wallace/Cooper reused, Bach/Seymour/McReddie lifted (see conflicts) |
| Grimsby Town | 7 | 14 listed, 12 distinct (two staged duplicate pairs: McCairns, Jones) | 4 reused ids placed + 3 new |
| Walsall | 5 | 12 | Holmes lifted, Dunn reused, 5 new |
| Crewe Alexandra | 5 | 10 | 5 new; **1 short** (no more full names; Crewe Heritage Trust site not readable) |
| Nottingham Forest | 8 | 11 | Allsopp and Brodie lifted; William Smith (Wikipedia: Forest 1890-94) placed |
| Ardwick | 11 | 11 | no change |

## Conflicts and cautions (kept as printed, nothing merged by name alone)
- Newcastle lifts: confidence only; births still unknown (1865 placeholder year), nationality as staged.
- Ironopolis squad already listed Chatt (left for Aston Villa Aug 1893), Archibald Hughes (Bolton Wanderers 1893-94) and Thomas McCairns (Grimsby 1893-98); these three are the staged "3" and probably belong to 1892-93: the club article's 1893-94 squad list prints them, but their own articles disagree. McReddie: club article lists him in 1893-94, his article says Ironopolis 1891-93, Stoke 1893-94.
- Burton Swifts XIs print "Frederick Ekins" while Wikipedia/Wikidata have George Ekins (staged `george-ekins-1871`): not merged, Frederick not added.
- Robert Macbeth (Rotherham 1893 per infobox, 2 apps) not added: staged `robert-macbeth-1866` vs Wikipedia born 1862.
- Harry Bradshaw (Northwich to Oct 1893) not added: already in the Liverpool 1893-94 squad.
- Same-name ids not merged (see person notes): Jack Mates (Chirk), Walter Cartwright (Newton Heath), James Peake (Port Vale), Joe/Joseph O'Brien, Robert Smellie (Queen's Park), Thomas Hunter, George Millar, Alec Boggie, Joe Barr.
- `staging_corrections.json` here lifts `placeholder` -> `unverified` only (`old` checked by hand against staging people.json); `validate --incoming` does not apply it.

## Still short after this batch
Northwich Victoria (9 of 11), Crewe Alexandra (10 of 11); every other participant has 11+ by the `--pack-ready` rule, but the quality is "named in a line-up or club article", not an appearance record.

## Next
1. Crewe and Northwich: the Wikipedia "1893-94 Northwich Victoria season" page lists surnames only; Crewe Heritage player pages (crewealex.net) need another path (not a bot-check workaround).
2. Use the other lfchistory pages (Port Vale, Lincoln, Ardwick, Small Heath, Arsenal, Notts County, Birmingham) to refresh those 1893-94 squads with full-name XIs.
3. First Division clubs (Darwen, Forest) in 1893-94: Everton/Blue Correspondent and lfchistory pages of the First Division visits could add XIs.

## Fold (R-420, 2026-12-03)
- `incoming/R-420/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 37 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 9 differing, 9 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `northwich-victoria` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `crewe-alexandra` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `rotherham-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `burton-swifts` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `middlesbrough-ironopolis` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
