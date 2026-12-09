# R-49: births via Wikipedia category pages 2, plus same-man pairs (lane, 2026-12-01)

Model: Sonnet. Normal fetch tool only (WebFetch on en.wikipedia.org MediaWiki API; no blocks met). Method as R-44: `list=categorymembers` (category names use underscores and "F.C. players", e.g. `St_Bernard%27s_F.C._players`; `St._Bernard's` returns an empty list), `cmprop=title`, split with `cmstartsortkeyprefix`/`cmendsortkeyprefix` because the fetch tool's summary truncates a 500-title page after roughly the first 40-50 titles; then `prop=extracts&exintro` in batches of 20 titles. Matching: surname + first name or diminutive + the club's category (or the extract naming the club); the extract was the only evidence, so a man whose extract names other clubs but who is in the club category is flagged "doubt" in the notes.

## Output
- `proposed/staging_corrections.json`: 142 staged men, 276 rows (born, confidence placeholder -> unverified, country where it differs). Year-only births are kept as the year. Some men already carried a birth from an earlier batch and only get the confidence row.
- `proposed/dedupe.json`: 18 pairs (see below).

## Placeholders staged in squads per club
St Bernard's 106, Leith Athletic 87, Clyde 69, St Mirren 55, Hibernian 52, Dundee 42, Abercorn 44, Cowlairs 11, Vale of Leven 23, Renton 18, Newton Heath 21, Ardwick 26, Burslem Port Vale 25, Small Heath 19, Sheffield United 17, Liverpool 20, Blackburn 2, Bolton 1, Newcastle United 2. About 142 men matched across them (a man in two clubs is one id); most Scottish placeholders have no Wikipedia page. Charlie Watts and Thomas Blyth (Newcastle United) have no footballer page; Bolton's Jim Cassidy has a page without clubs.

## Gaps and honest limits
- The fetch tool truncated big category pages, so Hibernian, St Mirren, Clyde, Dundee, Man United, Port Vale and Liverpool were read in sort-key ranges and filtered by the staged surnames; a few ranges may have been cut. For Ardwick (Manchester City), Small Heath (Birmingham City) and parts of Sheffield United and Newton Heath the category was not paged in full: names were looked up by title instead (many titles missing or disambiguation pages), so those clubs are the thinnest.
- `Category:Burslem_Port_Vale_F.C._players` is empty; the men are in `Port_Vale_F.C._players` (500+ titles, read to "Gillespie" only), so Port Vale surnames after G were matched by title only.
- No Wikipedia page or no birth date: Matthew Mullen, Edward McBain, Thomas Chambers, James Hutton, William McKay, Alexander McNeill, Barney Lee, Bob McCartney (Leith), George Drummond (the page, b. 9 Jan 1865, is the St Bernard's/Preston man; not matched to the staged Leith record), Joseph Kinloch, James Colville, John Davies, Andrew Mitchell, Adam Carson, Charles Garner, W. Downwood, Charlie Short, Wilton Lines, Jim Cassidy, Alexander Sawers.
- Not applied (name differs or too young): Jock Cameron (John Bell, b. 1879) vs James Cameron; Jimmy Haig (James Halliburton) vs Robert Haig; Will Lilley b. 1885 (staged Sheffield United placeholder is an 1890s man); Alexander Hall b. 1880; George Philip b. 1890; Davie Russell b. 1871-01-09 (Ardwick placeholder; page names Broxburn, Preston, Hearts, Celtic only; probably the existing `davie-russell-1871`, not merged); Thomas Robertson b. 1864 / b. 1877 vs the staged St Bernard's Thomas Robertson; John Murray b. 1874 vs the Renton John Murray; James Adams b. 1864 vs the St Bernard's 1896-97 James Adams; William Dunlop of Abercorn (staged initial T, page William Peden).
- Doubts kept and flagged in notes: Jimmy Hill, James May (extracts name other clubs), Allan Maxwell, Charles and James Henderson (Leith), Alex Gardener, William Brady, William M Raisbeck, Archibald W Osborne (page: Archibald Samuel), George Campbell (Dundee), James McGhee at Abercorn.
- Country corrections only where the page states it: Atherton, George Alfred Owen and Dick Wilcock wales; William Donnelly ireland; England for Port Vale, Newton Heath, Sheffield United and Malloch men whose pages say English.
- Fred Allen: the page gives July 1860; stored as "1860" (the Luton line may be another Allen).

## Dedupe decisions (proposed/dedupe.json)
Certain: Boyle (richard-boyle-1865 and richard-hill-boyle-1865 into dickie-boyle-1869), Jamieson (james-jamieson-1865 and jimmy-jamieson-1865-2 into jimmy-jamieson-1865), Ferrier (bob into robert), Battles (three ids into bernard-battles-1865), Alex King (alex-king-1865 into alexander-king-1865), Groves (-2 into willie-groves-1865). Probable: Gibson (will/william; the page gives no years, so Rangers 1894-95 is matched on name + club only), plus pairs found in this batch (Cleghorn, Paton, Russell, Cleland, Donnelly, Darroch, Kelso, Thickett/Thickitt). Undecided: john-murray-1865 vs john-murray-1865-3 (Blackburn; Wikipedia John Winning Murray b. 1865-04-24; probably the same man, check squads).

## Next
1. Page the full category lists for Man City (Ardwick), Birmingham City (Small Heath) and Port Vale from "G" on, then Sheffield Wednesday, Preston, Derby, Wolves where placeholders remain.
2. The remaining ~230 placeholders at Scottish clubs have no Wikipedia page; try Scottish club heritage pages and London Hearts player pages.
3. Dedupe pass for the probable pairs above and the ~75 same-name cross-club pairs from R-45.

## Fold (R-49, 2026-12-01)
- `incoming/R-49/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `proposed/dedupe.json`: 18 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 276 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/dedupe.json: `('dedupe', 'willie-groves-1865', 'willie-groves-1865-2', None)` differs from the top-level record (top-level kept, sources/notes merged)
