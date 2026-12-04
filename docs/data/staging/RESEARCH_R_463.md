# R-463: birth checks, disambiguated titles, Scottish moves 1896-98 (lane, 2026-12-03)

Method: English Wikipedia player articles through the fetch tool (infobox career spans give a year boundary, printed months from the text), titles found with the Wikipedia search API. `date` is a printed month (`YYYY-MM`) or the boundary year; nothing inferred. Moves sit on the arriving club's squad of the season that holds the man (or the leaving club's squad when the arriving club's squad of that season holds nobody of the move); incoming rows carry only `moves`.

## 1. The ten placeholder men (R-458)
All ten were already corrected on research by earlier lanes (births applied, confidence `unverified`; there is no higher grade in use). Re-read each article against the staged record, club path and birth agree, so no correction row is needed:
Harry Haynes 1873-04-21 (Walsall, Wolves 1893-95, Small Heath 1895-96); Jack Reynolds 1869-02-21 (WBA, Aston Villa, Celtic 1897); Sandy Rowan 1867-10-05 (Forest 1890-91, Wednesday, Man City); Billy Draycott 1869-02-15 (Port Vale, Stoke 1892-94); Jimmy Stott 1870-11-06 (Liverpool 1893-94); Albert Flewitt 1872-02-10 (Everton 1895-96); Archie Goldie 1874-01-05 (Clyde, Liverpool 1895); George Clawley 1875-04-10 (Stoke, Southampton); Billy Beats 1871-11-13 (Port Vale, Wolves); Bobby Neill 1875-09-24 (Liverpool 1896-97, Rangers 1897). Ids stay (`*-1865`).
`goldie`: the R-458 man is `archie-goldie-1865`; `hugh-goldie-1865-3` is a different man (Hurlford, Everton, Celtic, b. 1874-02-10 staged).

## 1b. Two new birth fixes (`proposed/staging_corrections.json`, `old` checked by hand)
- `tom-brandon-1867`: 1867-10-04 to 1867-10-03 (article: 3 October 1867; club path matches).
- `harry-edwards-1870`: 1870-01-01 (Wikidata year) to 1872-09-26 (article: Henry Roby Edwards, Birmingham; Fosse 1893-94, Derby 1894-95 match).

## 2. Disambiguated titles (the 404 list of R-458)
Alec Stewart `(footballer, born 1868)`, Tom Brandon `(footballer, born 1867)`, Bob Hill `(footballer)`, Jimmy Hartley (plain title, one man), Bernard Battles = `Barney_Battles_Sr.`, Jimmy Turner `(English footballer)`, Harry Edwards `(English footballer)`, Jimmy Millar = `Jimmy_Miller_(footballer,_born_1871)` (the staged source title `Jimmy_Millar_(footballer,_born_1870)` redirects to the same man), Billy Egan = `William_Egan_(footballer)` (article name Thomas William Egan, b. 1872 Chirk; the staged man is William Egan with exactly the same club path Chirk, Ardwick, Burnley, Sheffield United, Lincoln; birth year equal, so no correction).
No article: Harry Boyd (`Harry Boyd` is an Australian rules player born 1998; `Harry_Boyd_(footballer)` 404; the staged `henry-boyd-1868` WBA/Royal Arsenal/Newton Heath man is unmatched); Tom Bayley (`Tom_Bayley_(footballer,_born_1868)` is John Thomas Bayley, Small Heath 1890-93, Walsall Town Swifts, Gainsborough Trinity, but no staged Bayley holds a squad before 1899, so no moves).
Moves staged for: Stewart (Everton to Forest 1893; Forest to Notts County 1897), Brandon (Nelson to Blackburn 1893), Egan (3 moves), Hill (Sheffield United to Ardwick 1895-11), Hartley (2), Battles (Hearts 1894, Celtic 1895, Dundee 1897-04), Turner (Stoke 1894-08, Derby 1896), Edwards (Derby 1894-05), Millar/Miller (Rangers 1896).
Not staged: Hill's Linfield to Sheffield United (Feb 1893) and Edwards' Ryton Rovers to Fosse (Oct 1893) and Egan's Fairfield to Ardwick: the `from` club is not staged; Hartley to Tottenham 1897 (Lincoln loan between); Battles' Liverpool loans and the Oct 1898 Celtic return (loan between, out of season range).

## 3. Scottish clubs 1896-98
About 70 player articles read for Dundee, Rangers, Celtic, Hearts, Hibernian, St Bernard's. Moves staged (see the squads files): Dundee 1896 arrivals (Hillman 1896-06 from Everton, Kelso, Stormont 1896-05, Willocks, Burgess, McArthur) and Longair 1897; Celtic 1896-98 (King, Orr, Henderson, Goldie, Welford, Campbell, G. Allan 1897-05, Morrison to Burnley 1897-02); Rangers 1896-98 (Dickie, McCreadie, Hyslop, Turnbull, Oswald, Glen, Kerr 1897-09, Jackson to Newcastle 1897-05, Millar); Hibernian (Pryce 1896-05, Martin, Atherton); Hibs to England (Murphy and Kennedy to Stoke, Raisbeck to Liverpool 1898-05); St Bernard's (McLean, Maxwell, McNicol). Hearts: no moves in range found in the articles read (Fairbairn, Hogg, McLaren, Taylor, Baird: single-club).
Neil Kerr's September 1897 month comes from a reference title on the page (Falkirk to Rangers, 11 September 1897), noted on the move.

## Conflicts and cautions (staged squad v article)
- Pairs of one man under two ids (same article cited): `alec-stewart-1865` / `alec-stewart-1868`; `tom-brandon-1867` / `tom-brandon-1869` (births differ, 1867-10 v Wikidata 1869-02-26); `bob-kelso-1863` / `robert-robinson-kelso-1865`; `george-allan-1865` / `george-allan-1865-3`; `hugh-goldie-1865-2` / `hugh-goldie-1865-3` (Everton / Celtic); `davie-russell-1865-3` / `davie-russell-1871` (both Celtic 1896-97, article puts Hearts to 1896 and Celtic 1896-98; not staged).
- Squad seasons the article contradicts: `robert-glen-1865-3` is in Rangers 1896-97 (article: Renton to 1897, Rangers 1897-98); `william-orr-1865`, `adam-henderson-1865`, `john-campbell-1872`, `hugh-goldie-1865-3` and `james-welford-1865` have Celtic 1896-97 squad entries where the articles say 1897; `john-divers-1865` is in Celtic 1896-97 while the article has Hibernian 1893-97, Celtic 1897-98 (move not staged); `robert-foyer-1865` is in St Bernard's 1896-97 while Bob Foyers was at Newcastle United 1895-97 (not staged).
- Not staged: Meehan (Celtic May 1895; Everton 'January 1897' against '1896-98'), Gillies (Hearts, Wednesday, Fosse 1896-98, article lists clubs without months), Fraser (Small Heath November 1895 v table 1896), Henry Allan (Hearts April 1897 v infobox 1896), Joe Murphy's Stoke 1897 is on the 1896-97 squad file because no 1897-98 squad holds him.
- Hillman: Burnley return March 1898 staged on Burnley 1897-98.

## Next
1. Birth/identity dedupe lane for the pairs above; Tom Brandon 1867/1869 needs a second source for the birth.
2. Hearts and St Bernard's men with no Wikipedia article (the rest of the squads): club-history pages for 1896-98.
3. 1898-99 moves for Battles (Celtic Oct 1898), Turner (Stoke 1898), Hartley (Rangers 1903 out of range).

## Fold (R-463, 2026-12-03)
- `incoming/R-463/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 0 new, 0 identical, 4 differing, 0 squads unioned
- `seasons/1895-96/squads.json`: 0 new, 0 identical, 5 differing, 0 squads unioned
- `seasons/1896-97/squads.json`: 0 new, 0 identical, 9 differing, 0 squads unioned
- `seasons/1897-98/squads.json`: 0 new, 0 identical, 11 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `heart-of-midlothian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `lincoln-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `st-bernards` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `tottenham-hotspur` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `hibernian` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `st-bernards` differs from the top-level record (top-level kept, sources/notes merged)
