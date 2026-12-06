# R-861: 1891-92 evidence, positions and births (Season 4 gaps)

Sources: en.wikipedia.org "1891-92 <club> season" pages (Sunderland, Burnley, Stoke, Small Heath, Ardwick squad statistics tables; Everton prose), the Wikipedia API (intro extracts and raw wikitext for the men's own articles), one request at a time. No site was dead. No Wikidata.

## Evidence (`proposed/evidence_R-861.json`, 88 rows) and positions (`proposed/positions_R-861.json`, 78 rows)
Sunderland 13 (League), Burnley 18 (League), Stoke 23 (League), Small Heath 24 (Alliance), Ardwick 10 (Alliance). Apps and goals as printed (League/Alliance, FA Cup apps; no cup goals field). Two printed-table oddities kept as printed and noted in the row: Burnley William Graham (League 17 + Cup 2, total printed 17) and Jack Hillman (Cup apps 0, total 28). Positions GK/FB/HB/FW only (Burnley IF/CF/OF = forward).
Skipped on purpose: Sunderland John Murray (two staged ids) and John Smith (ambiguous); Ardwick David Weir (staged "Davie Weir", position read as FW and as DF), Joe Baker (printed "James/Joe Baker"), Archibald Ferguson (staged "Archie"; his article says Ardwick only from 1894), bare DF/MF labels; Burnley John Yates (not in the table). Everton prints positions and one appearance count in prose only: not written. Aston Villa, West Bromwich, Derby, Newton Heath LYR pages print no player table; Blackburn, Lincoln, Sheffield Wednesday, Walsall, Bootle, Burton, Birmingham St George's have no 1891-92 page; Preston, Notts County, Wolves, Bolton, Accrington not fetched (no page known).

## Births (`proposed/staging_corrections.json`, 3 rows)
- Charlie Simms (Small Heath) 1865 -> 12 Feb 1859 (own article, Small Heath 1884-93).
- John Sneddon (Newton Heath) 1865 -> 1867, year only (own article, Newton Heath 1891-92), confidence placeholder -> unverified.
Read, nothing to write: Peter Bullough (Q2 1865, same year), Wilmot Turner (1865), Timothy Marsden (1865), Slotch Shaw (George Shaw, 1865): the year equals the staged one, no full date. Billy Hughes (Bootle, 1865, Caernarfon): career box Bootle 1892-93, does not cover 1891-92, not written. No birth printed: Arthur Hardy, Billy Bowes, David McFetridge (spelling differs), Joseph Irvine, William Sharpe, David Owen, Archibald Ferguson. Article is another man or none: Joseph Denman (admiral), Robert Robinson (b. 1906), Harry Middleton/William Graham/William Douglas/John Milne/Joe Baker/James Nightingale (disambiguation), and no page for James Matthew, George Bateman, James McNee, Alec Boggie, Danny Whittle, William Hopkins, Ted Hadley, Harry Davies, John Scott, John Slater. Of ~34 bare-1865 men in the target clubs, 2 written.

## Squads
No squad additions: the clubs under 11 (Walsall 1, Bootle 3, Burton Swifts 3, Birmingham St George's 5, Sheffield Wednesday 5, Lincoln 7) have no 1891-92 page and no line-up source was found (searches returned league tables only). thecityground.com prints a Nottingham Forest 1891-92 list but its columns are unlabelled and cover the FA Cup only: not used. Ardwick's page names more men (Joe Davies, Charlie Parry, John McVicker, Jack Angus) but the club already has 13: not added.

## Fold (R-861, 2026-12-05)
- `incoming/R-861/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-861.json`: 88 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-861.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
