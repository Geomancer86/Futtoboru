# R-525: identity audit of Pack B namesakes

Branch `ws/R-R-525`, 2026-12-04. Pages read: the Wikipedia articles named per row, Wikidata entity JSON for Q4786692 (Goodall), Q16066891 (Gardner), Q5672806 (Thickett). Rows in `proposed/dedupe.json` (17 certain, 3 rejected), 2 rows in `proposed/staging_corrections.json`.

## Decisions (keep <- drop, source)
- Blessington: `james-blessington-1865` <- `james-blessington-1865-2` (Leicester 1903-07), `jimmy-blessington-leicester-fosse-1865` (1904-05), `jimmy-blessington-1865` (Preston 1898-99); certain. https://en.wikipedia.org/wiki/James_Blessington (b. 28 Feb 1874; Celtic 1892-98, Preston 1898-99, Leicester Fosse 1903-09). The page prints "Jimmy" only in a cited reference title (FoxesTalk, Leicester career): a thin spot for the Jimmy ids; club + years tie them.
- Archibald Dunn: `archibald-dunn-1865` <- Grimsby id; certain (WBA 1898-1901, Grimsby 1902-04; Wikipedia Archibald_Dunn, Q28504188).
- Harry Linacre: `harry-linacre-1880` <- Forest id, Derby id; certain (Derby 1899, Forest 1899-1909). Soft: page says "1899", staged season 1898-99.
- Andy Gardner: `andy-gardner-newcastle-united-1865` <- Grimsby id; certain (table: Grimsby 1901-02, Newcastle 1902-03; b. 17 Apr 1877).
- William Ross (b. 1874): `william-ross-1874` <- Notts County, Grimsby ids; certain (Sheffield Utd 1895-97, Lincoln 1897-98, Notts County 1900-04, Grimsby 1904-05). The St Bernard's `william-ross-1865` is a different man (left alone).
- Billy Langham, Frank Foxall, Abe/Abraham Foxall: Gainsborough ids merged into the Doncaster/Notts, small-heath and Liverpool ids; certain. Frank (b. 1883) and Abe (b. 1874) Foxall are two men at Gainsborough 1903-06: kept apart.
- Sheffield United: Harry Johnson (`harry-johnson-1876`, article gives 1895-1909 at the club; the son b. 1899 is 1924-25 only) and Harry Thickett (`harry-thickett-1865`, 1893-1904; Wikidata item `harry-thickett-1873` is the same man) merged; certain. Ernest and Archie Needham are two men (rejected row); Ernest has one id.
- Archie Goodall: Derby and Glossop ids merged; certain (Derby 1889-1903, Glossop 1903-05).
- Man City William Smith: `william-smith-1865-7` ("Stockport" Smith, Man City 1897-1900) <- `william-smith-1875` (Stockport County 1900-01); certain. `william-smith-1865-8` is the "Buxton" Smith, a different man: rejected row, and a correction reverts his 1875 birth (taken from the Stockport article by mistake) to the 1865 placeholder.

## Undecided
- `william-smith-ardwick-1865` (lfchistory Ardwick 1899-1900 and 1900-01) vs the two Smiths: the 1900-01 man cannot be Stockport Smith; 1899-1900 could be either. Would be decided by a page giving initials/nicknames for the Liverpool-game XIs, or a Man City 1899-1901 appearance list by game.
- `harry-johnson-sheffield-united-1865` rests on "no other Harry Johnson at the club 1899-1904" (articles name none); a Sheffield United players list for those years would confirm.

## Birth conflicts found (not corrected, one source each side)
- Archie Goodall: staged 1864-06-19 (Wikidata Q4786692, only statement); the Wikipedia article prints 3 Jan 1865 (no footnote). Also Belfast-born Irish, staged country england.
- Harry Thickett: article "early 1872" (staged 1872); Wikidata Q5672806 28 Mar 1873.

## Next
1. Scottish ids (Hearts, Hibernian, Celtic) William Smith/John Anderson-style numbered namesakes (`william-smith-1865-2` to `-6`, `-9`) are different clubs: audit with londonhearts pages.
2. Remaining club-suffixed pairs from R-517/R-520 outside this list.

## Fold (R-525, 2026-12-04)
- `incoming/R-525/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
