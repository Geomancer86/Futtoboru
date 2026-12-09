# R-27: Argentina 4 (CIHF studies, Flores, Quilmes, Banfield, Lobos, Lomas officials)

## Sources read
- CIHF bulletin 41 (J. Gallego, "El nacimiento del Quilmes Atletico Club", 2006): full history of the Quilmes clubs 1889-1901 with newspaper notes (The Standard, Herald, River Plate Sport and Pastime): Quilmes Club XI of 23 Apr 1893, league board of 1893 with club affiliations, 1895 Rover's A.C. committee, 1897 Quilmes Cricket Club committee, colours.
- Flores blog "Rugby con Historia" (http://rugbyconhistoria.blogspot.com/2013/06/historia-del-flores-athletic-club.html): Flores founding officers and committee, ground, colours, XI of 22 Apr 1893 with first names.
- es.wikipedia: Lomas Athletic, Lobos Athletic (19 founders), Banfield, Lanus Athletic, Belgrano Athletic, Alumni, Eliseo/Ernesto/Juan Domingo Brown, Carlos Lett. en.wikipedia Lomas Athletic.
- CIHF bulletins 1-68 text-scanned (PDFs, pdftotext): only no. 41 has 1890s club material; nos. 12, 27, 64 give club dates and colours (Lobos, Rosario AC, Banfield, Belgrano, Alumni facts). Nos. 51/52/62 etc. are modern.

## Counts (incoming/R-27)
73 people, 2 clubs (quilmes-club, rovers-athletic-club-quilmes), 70 official rows, 13 corrections, squads: Flores 1893 (11 with first names), Quilmes Club 1893 (11), Banfield 1899 (1) and 1900 (3).

## Findings
- Quilmes: the 1893 side was the Quilmes Club (not Rovers), the 1895 side Rover's A.C.; the club of 1900 (today's Quilmes) is the Quilmes Cricket Club of 5 Nov 1897. Staged `quilmes-rovers` conflates three clubs (correction note added; the 1900 squad stays on it).
- Flores: the blog's 22 Apr 1893 XI and the English Wikipedia list name different men (only Gordon, Syer, Gahan, Murphy overlap); both kept. Blog says the match was lost 4-2 to Quilmes (Gahan, Syer scored).
- Banfield 1899-1900 named men are few; Lobos list is founders (19), not a team.
- Births: only Wikipedia births for Eliseo Brown (1888-10-29), Ernesto Alejandro Brown (1885-01-07), Carlos Arturo Lett (1885-11-04), as corrections. Juan Dodds Brown vs Juan Domingo Brown not merged.
- No census births found: Mase's census/civil-record method has no other CIHF study of this type online (cihf.com.ar has no other club study; only the Retiro PDF).

## Gaps / dead ends
- 1895 census Tomo II: INDEC dataset page unreachable (timeout) and no other copy found; Flores and Belgrano figures not obtained.
- No line-ups found for Lomas Academy, Rosario Athletic, Belgrano 1896-98, Lanus, B&AR; Yametti's book is not online. es Wikipedia pages Rosario Athletic/Quilmes Rovers 404 or give no names.
- es.wikipedia pages for Jorge Brown, Juan Jose Moore, Forrester, Duggan, Frers, Weiss, Rodman, Coste, Hooton, Leonard, W. Buchanan, H. Jordan returned 404 (en pages not tried).

## Unsure id pairs
penman-quilmes/nc-penman, francis-quilmes/f-francis, muir-quilmes/F. B. Muir, morgan-quilmes/edward-morgan-1865, fothergill-quilmes/fothergill-flores, je-gordon/gordon-flores, lj-gahan/gahan-flores, m-mcadam/Joseph Francis Macadam. Needed squad rewrites if confirmed: none applied.

## Next
1. en.wikipedia pages of the Alumni/Belgrano internationals (Jorge Brown, J. J. Moore, Forrester, Duggan, Frers, Weiss, Rodman) for births.
2. 1895 census Tomo II via INDEC PDF (try again) for Flores and Belgrano partidos.
3. The Standard / Herald line-up notes quoted in other CIHF-style studies (Gallego) for Lomas, Rosario AC.

## Fold (R-27, 2026-12-01)
- `incoming/R-27/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 73 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/officials.json`: 70 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 12 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1893/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1899/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'ernesto-brown-1865', 'firstName')` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893/squads.json: `flores-athletic` differs from the top-level record (top-level kept, sources/notes merged)
