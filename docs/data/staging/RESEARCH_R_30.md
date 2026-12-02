# R-30: Argentina 5 (births of 1902-05 internationals, Quilmes split, R-27 pairs)

## Sources read
en.wikipedia: Jorge Brown, Ernesto Brown, Alfredo Brown, Jose Buruca Laforia, James Oswald Anderson, Charles Dickinson (footballer), Thomas Patrick Moore (footballer), Juan Enrique Hayes, Alumni Athletic Club, Lomas Athletic Club, Copa Lipton, 1902 Uruguay v Argentina football match, Carlos Lett. es.wikipedia: Jorge Brown. national-football-teams.com (Forrester, Moore). El Grafico 1959/1946 notes on Arturo Forrester (search snippets). CIHF bulletin 41 (Gallego), pdftotext, re-read for the pairs and the Quilmes Cricket Club.
Dead: 11v11.com (403 on every page). en.wikipedia has no page for Juan Jose Moore, Weiss, Frers, Rodman, Forrester, Coste, Hooton, Leonard, Duggan, W. Buchanan, H. Jordan (search finds none).

## Counts (incoming/R-30)
1 club (quilmes-cricket-club), en+es history, 10 corrections (5 births: Jorge Gibson Brown 1880-04-03, Dickinson 1881-05-05, Buruca Laforia 1884-05-16 (born Atalaya, Spain), Thomas Patrick Moore 1872-08-17, Forrester 1884-06-29 (single source, unverified); Moore twin notes; 2 same-man notes; 1 quilmes-rovers note).

## Quilmes split (the PM applies the moves)
Staged `quilmes-rovers` = three clubs. `quilmes-club` and `rovers-athletic-club-quilmes` already exist (R-27); R-30 stages `quilmes-cricket-club` (founded 5 Nov 1897, Quilmes Athletic from 14 Oct 1901). Moves:
- `seasons/1900/squads.json`: entry `club: "quilmes-rovers"` (the 15 Aug 1900 XI, 0-5 v English High School) -> `club: "quilmes-cricket-club"`. Its note already says "the club is Quilmes Athletic Club".
- `proposed/officials.json`, `club` -> `quilmes-cricket-club` (all dated 1897-11-05): william-morgan-1865-quilmes-rovers-president-1897-11-05, f-cobby-1865-quilmes-rovers-treasurer-1897-11-05, f-a-williams-1865-quilmes-rovers-secretary-1897-11-05, j-pembroke-jones-1865-quilmes-rovers-captain-1897-11-05, a-j-simmons-1865-quilmes-rovers-committee-1897-11-05, a-t-lovett-1865-quilmes-rovers-committee-1897-11-05, g-earle-1865-quilmes-rovers-committee-1897-11-05, joseph-thomas-stevenson-1865-quilmes-rovers-founder-1897-11-05 (Stevenson was elected and declined, "remains the most enthusiastic playing member"; role "founder" is loose). Row ids contain "quilmes-rovers": rename to quilmes-cricket-club.
- No squad of 1893 or 1895 sits on quilmes-rovers (1893 is on quilmes-club already; no 1895 Rover's XI found).
- `text/en|es/history.json` entry `quilmes-rovers` (says "joined the Quilmes Cricket Club in November 1897"): rewrite as Rover's A.C. text under `rovers-athletic-club-quilmes`, or retire; the Cricket Club has its own text in this folder.
- `era/events.json`: 1893 league events say "Quilmes Rovers" (it was Quilmes Club); 1895 table "Quilmes Rovers" = Rover's A.C. Correction suggested only in a note (no event field edited).
- Clubs: after the moves, retire `quilmes-rovers` (its correction note says so). Rover's A.C. did not continue into Quilmes Cricket Club; CIHF says the new club inherited a small balance of the "extinct Quilmes Rovers".
- Correct dates: Quilmes Cricket Club first game v Belgrano Athletic 6 Jan 1898 (the Standard of 7 Jan); football from Mar 1898; the "third place in 1900" is from the La Nacion 1916 article quoted by CIHF.

## R-27 unsure pairs
- Resolved (same club, same match 22 Apr 1893, two lists of the same XI): gordon-flores-1865 = je-gordon-1865; gahan-flores-1865 = lj-gahan-1865 (notes corrections). Squad rewrite: `seasons/1893/squads.json` flores-athletic: drop gordon-flores-1865 and gahan-flores-1865 (keep je-gordon-1865, lj-gahan-1865; the correction notes carry the identity). Caution: the two lists still disagree on other names (Syer, Murphy, Fothergill ...); only these two are treated as the same men.
- Not settled (CIHF bulletin 41 gives surnames only: "Fothergill; Penman, Francis (capitan); Tucker, Wilson, Moffatt; Lamont, Moffatt, Muir, Beaumont, Morgan", and committee lists with initials F.B. Muir (Rover's 1895), E. Morgan (Quilmes C. on the 1893 board)): penman-quilmes/nc-penman, francis-quilmes/f-francis, muir-quilmes/f-b-muir, morgan-quilmes/edward-morgan-1865, fothergill-quilmes/fothergill-flores (the XI of 23 Apr is the opponent of Flores 22 Apr: a Fothergill on both sides suggests a list error), m-mcadam/joseph-francis-macadam (initials M vs J.F.). A shared surname alone is not proof; leave as is.

## Births still missing (1865 placeholders kept)
Juan Jose / Eugenio Moore (twins, brothers of T. P. Moore), Walter and Carlos J. Buchanan, Weiss (Gottlob Eduardo), Frers (Pablo), Rodman (John Burnett Tannahill), Duggan (Eduardo Patricio; E. L. Duggan?), Coste, Hooton, Leonard, Jordan brothers, Mack, W. Leslie, E. O. Morgan: no page with a birth found (en/es Wikipedia absent, 11v11 forbidden, national-football-teams lacks birth). Alfredo Carrow Brown (b. 1 Dec 1886) is not staged; Alumni 1904 top scorer, Argentina 1906.
1901-05 XIs: only 20 Jul 1902 (staged) and 15 Aug 1905 Copa Lipton exist in the staged events; the 1903 Argentine XI was not found (en Wikipedia results page names no one); 1901 and 1904 not read.

## Next
1. Spanish sources (Historia y Futbol, Informe Argentina on RSSSF/AFA) for 1903-04 Argentina XIs and the births of the Moore twins, Weiss, Frers, Rodman, Duggan.
2. Add Alfredo Carrow Brown and the other Brown brothers (Carlos, Tomas, Diego, Juan) from es Wikipedia as people.
3. 1895 census Tomo II (still open from R-24/R-27).

## Fold (R-30, 2026-12-01)
- `incoming/R-30/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 9 new, 0 identical, 1 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('club', 'quilmes-rovers', 'notes')` differs from the top-level record (top-level kept, sources/notes merged)
