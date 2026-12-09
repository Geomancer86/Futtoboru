# R-729: exact births, pilot 1892-93 / 1893-94 (D61 gate G2, 55.8% / 48.4%)

Result: 0 refinement rows written (both proposed files are empty `[]`); exact-births % unchanged (55.8 / 48.4).

Targets by script: pilot squad men (core + staging people), birth not exact (year, year-month, -01-01), minus bare-1865 placeholders and the 8 ids of R-725 = 183 men (160 staged, 23 core).
Method: Wikipedia lead (action=query extracts, name and name "(footballer)", 19 batches, all 183 men). A full day is printed for only 12 men; for none does it refine the staged value.
Club-history sites: lfchistory.net (Liverpool, birth list by country) gave full dates; mufcinfo.com (Colville, Mathieson, Henrys, Brady, Graham: birth "Unknown"); avdb.co.uk (JS page, nothing readable); 11v11 and national-football-teams are dead, not used.

## Conflicts (full date printed, disagrees with staged; not written, a second source decides, R-471)
| id | staged | printed | source |
|---|---|---|---|
| charlie-parry-1870 (Everton) | 1870 | 25 Dec 1869 | en.wikipedia.org/wiki/Charlie_Parry |
| peter-turnbull-1875 (Burnley) | 1875 | 30 Dec 1873 | en.wikipedia.org/wiki/Peter_Turnbull_(footballer) |
| fred-nidd-1869 (Everton) | 1869 | 9 Jan 1870 | en.wikipedia.org/wiki/Fred_Nidd (clubs not in lead) |
| james-orr-1871 (Darwen) | 1871-12 | 24 Jul 1871 | en.wikipedia.org/wiki/James_Orr_(footballer) (no club in lead) |
| allan-maxwell-1870 (Darwen) | 1870-01-01 | 2 Apr 1869 | en.wikipedia.org/wiki/Allan_Maxwell (Darwen, Everton, Stoke) |
| gavin-crawford-1867 (Royal Arsenal) | 1867-01-01 | 24 Jan 1869 | en.wikipedia.org/wiki/Gavin_Crawford_(footballer) |
| john-givens-1865 (Liverpool) | 1870-01 | 2 Aug 1871 | lfchistory.net/players/631 (Wikipedia "John Givens (footballer)" prints January 1870: two sources disagree) |
| davy-henderson-1865 (Liverpool) | 1868-11 | 1 Dec 1868 | lfchistory.net/players/660 (month differs) |

Not conflicts: Joe Schofield (Wikipedia 1 Jan 1871) and Sam Donnelly (1 Jan 1874) print a -01-01 date, which does not count as exact. Liverpool james-henderson (1870) and john-mccartney (1868) are 01 Jan on lfchistory, no help.

## Left listed (Wikipedia prints month-year only, staged agrees, no day found)
Thornber 1866-06, Lewis Campbell 1864-04, Ted Evans 1868-04, Jimmy Robertson 1868-07, Davy Christie 1867-01, Alf Underwood 1869-04, Charlie Henderson (Grimsby) 1870-04, Jos Randles 1865-06, John Nash 1867-12, Meshach Dean 1870-03, Billy Heames 1869-07, Charlie Howlett 1864-09, Teddy Jolley 1871-06, Dick Danks 1865-03, Mick Richardson 1872-12, Pat Finnerhan 1872-03, Jock Fleming 1864-09, David Skea 1871-02.
The rest print the year only or have no article.

## Fold (R-729, 2026-12-04)
- `incoming/R-729/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_births_R-729.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
