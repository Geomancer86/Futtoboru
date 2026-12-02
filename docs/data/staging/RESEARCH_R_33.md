# R-33: Leicestershire Football Archive PDFs (Fosse 1889-93) + 1891 census / coordinates

## Result
- `people.json`: 37 new men (all 1865 placeholders, no source gives a birth year).
- Squads (10 entries): Leicester Fosse 1890-91 (4), 1891-92 (6), 1892-93 (6); Loughborough Town 1890-91 (5), 1891-92 (5), 1892-93 (8); Rotherham Town 1892-93 (the champions' XI of 2 Apr 1893, 11 men); Burton Wanderers, Doncaster Rovers, Wednesbury Old Athletic 1892-93 (1 each, Rest of the League XI of the same match). Never a copied squad: every man is named in the cited PDF text for that season.
- `proposed/staging_corrections.json`: 19 place rows: Aberystwyth 1891 population 6,725 (USD), lat/lon for 9 places (Aston, Bom Retiro, Consolacao, Bras, Humaita, Niteroi, Banfield, Lanus, El Prado).

## Sources
Leicestershire Football Archive PDFs, fetched with the normal fetch tool (saved by the tool outside the repo) and read with PyMuPDF: Midland League 1891-92 and 1892-93 (match narrative and tables), FA Cup 1889-90, 1890-91 (Fosse v Burton Wanderers 4 Oct 1890 line-up; Loughborough ties), FA Cup 1892-93, Friendly Matches "Results & Match Details" 1889-90, 1890-91, 1891-92, 1892-93, Midland Alliance 1890-91.
Place data: Vision of Britain mirror (test.visionofbritain.org.uk unit 12826965), MediaWiki coordinates API.

## Findings on the source
- The Results & Match Details PDFs (friendlies) are tables of results with scorers by surname only and almost no line-ups; the Fosse appears with "AN Other" or a few surnames. No XI with first names. The Midland League PDFs give narrative with some full names; the only full XIs with first names are the 2 Apr 1893 Championship Match (Rotherham Town v Rest of the League). FA Cup PDFs give XIs with initials only (Fosse v Burton Wanderers 1890: C. Walker, S. Rowson, C. Davis, E. A. Nuttall, R. Perry, J. Johnson, J. Flint, J. Murdoch, H. Webbe, J. Attar, H. Johnson).
- The Fosse's 1892-93 PDF narrative is dated "1893" in places for autumn 1892 events (typo in the source); seasons here follow the PDF file.
- Loughborough 1889-90 FA Cup XIs (Bosworth, Spiby, Griffin, Cockain, Peters, Price, Coltman, Gibson, Simpson, Kelham, Cross; and Wilders, Rodgers, A. Smith in the replay): initials only, not staged.

## Gaps
- Surname-only Fosse men (Mouel, Webb, Lord, Hufton, Johnson, Flint, Murdoch, Perry, Davis "C.", Southwell, Atkins): no first names. Amos Atkins (named in the narrative, "played one, missed one") has no season/match, not staged.
- Opponents (Burton Wanderers 1890 XI, Derby Midland, Derby St Luke's, Doncaster, Grantham, Burslem Port Vale, Gainsborough, Wednesbury): initials or surnames only; Kettering (Albert Peters, Harry Dixon in the Rest XI) has no staged club.
- Friendlies 1889-93 name no Fosse XI.
- Places still without a 1891 population (the mirror's USD unit pages are not findable by search; municipal borough/RSD figures would not be the town): Burslem, Kidderminster, Shrewsbury, Aldershot (only a registration sub-district figure, 25,595, exists: not used), Newtown, Ruthin, Builth Wells, Ruabon, Rhos, Rhostyllen, Johnstown, Brymbo, Chirk, Cefn Mawr, Higher Walton, South Bank, Birtley, Newton Heath, Small Heath, Kennington, South Shore, Witton, Halliwell, Heeley, Hendon, Lenton, Fallowfield and the Scottish, Irish and non-British places (their 1891 censuses are not on the mirror; the Scottish/Irish ones are separate censuses).
- Ballynafeigh: Wikipedia redirects to a District Electoral Area (coordinates would be wrong), no lat/lon.

## Unsure id pairs
- `jimmy-atter-1865` = "J. Attar" of the 1890 FA Cup line-up: same initial, by name.
- `william-sharpe-1865` (mufcinfo: Newton Heath, Ardwick, Loughborough, Arsenal) reused for Loughborough 1892-93 ("William Sharpe from Ardwick").
- `harry-thickett-1865`: the Rotherham Town full-back of April 1893; a Harry Thickett also appears for Sheffield United, not checked.
- `william-lowe-1865` ("Kiddy" Lowe, Fosse) is not Loughborough's F. Lowe.

## Next
1. Kettering (club, ground, place) with the 1892-93 Midland League entrants Mansfield Town and Newark, and the Kettering Cup 1889-93 PDFs.
2. Leicestershire Senior Cup finals 1890-91 and 1891-92 and the Midland Alliance 1890-91 PDF (Fosse/Loughborough full XIs).
3. Wikipedia player pages for births of Dorrell, Thraves-era Fosse men, Carnelly, Leatherbarrow, Thickett, Capes.

## Fold (R-33, 2026-12-01)
- `incoming/R-33/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 37 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1892-93/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1891-92/squads.json: `leicester-fosse` differs from the top-level record (top-level kept, sources/notes merged)
