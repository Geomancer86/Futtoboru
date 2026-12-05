# R-799 research: short-name pass for 1919-20 and 1925-26 evidence (D61 PM rule)

Branch `ws/R-R-799`, 2026-12-05. Output: `proposed/evidence_R-799.json` (19 rows, R-790 shape), `proposed/positions_R-799.json` (2 rows).

## Method
- Re-read only the season pages and cup-final pages R-797/R-798 used (Wikipedia raw wikitext, one request at a time). Candidates: staged squad men of that club and season with no evidence row yet.
- Rule (all must hold): same club and season, same surname, printed first name equals the staged first given name ignoring case or is a listed diminutive of it (Harry, Joe, Jimmy/Jim, Ted/Ned, Bill/Billy, Tom/Tommy, Dick, Bob, Jack, Fred, Sam, Charlie, Alf, Bert, Ernie, Wally), exactly one such candidate in the squad. The printed form must be the diminutive; a printed full name against a staged short name is not on the list and is not matched.
- "Candidate" counts staged men whose first name passes the rule: Jack Evans (Cardiff) has Herbie Evans beside him in the squad, but Herbie is not a candidate for the printed "Jack".
- Figures are the page's own; blank cells stay null (QPR: Third Division South apps, goals blank). Goals/apps not printed are never inferred.
- Positions only for matched men with no staged position: Bob Connelly (HB) and Percival Whitton (FW).

## Matches (19 rows)
- 1919-20 aston-villa: Sam Hardy = Samuel Hardy (cup-winner 1920 from the final line-up; staged position exists).
- 1925-26 liverpool 3: Jimmy Garner = James, Jimmy Jackson = James, Bert Shears = Albert.
- 1925-26 small-heath (Birmingham) 4: Ted Linley = Edward A., Ernie Islip = Ernest, Harry Hibbs = Henry Edward, Frederick Castle (identical first name).
- 1925-26 burslem-port-vale 1: Bob Connelly = Robert.
- 1925-26 stoke 3: Jack Eyres = John, Bob McGrory = Robert Gerald, Tommy Dawson = Thomas.
- 1925-26 southampton 2: Tom Parker, Fred Titmuss (identical; the earlier lane's table was cut off before the "left before the end" rows).
- 1925-26 brentford 1: Percival Whitton (identical in the squad table; the appearances table prints "Percy Whitton", the only Whitton on the page; apps 25, goals 5, cup 2).
- 1925-26 queens-park-rangers 1: Harry Johnson = Henry (9 apps, 2 goals).
- 1925-26 cardiff-city 1: Jack Evans (identical, 7 apps, 0 goals, cup 0).
- 1925-26 bolton-wanderers 2: Billy Jennings = William, Ted Vizard = Edward Thomas (cup-winner 1926, final line-up; no apps printed).
Season totals: 1919-20: 1; 1925-26: 18.

## Not matched, by reason (52 men, no row)
- Printed full form of a staged short name; the rule only allows a printed diminutive (3): Tom Bennett (Liverpool 1919-20, page prints Thomas Bennett), Alfred Strange (Port Vale, staged Alf), Clement Rigg (Nelson, staged Clem).
- Printed first name not on the list, or a different first name (14): Kenny Campbell (staged Ken), Sandy Mutch (staged Alex), Spud Murphy (staged Billy), Dave McMullan (staged David), Tommy Reid (staged Tom), Tom Cooper (staged Tommy), Sid Sweetman, Jock Paterson (QPR), Billy Bottrill (staged Allan), Wally Harris (staged Wallace), Joe Bradford (staged John), Jack Russell (staged Cecil John), Frank Bowden (staged Frederick), Harry Davies (staged Harold Augustus).
- More than one candidate (2): Andy Ducat (two staged Villa ids), Bill Pierce (QPR 1925-26: staged William Pierce and Bill Pierce).
- Printed with no figures at all, so a row would carry nothing (21): QPR 1919-20 Len Hill, Harry Gould, Ted Price, Ben Marsden, Tom McGovern, Mick O'Brien, Bert Middlemiss, Roy Faulkner, Jack Manning; QPR 1925-26 Joey Cunningham, John Young, Cecil Gough, George Charlesworth, Fred Hawley, Harry Salt, John Hamilton, George Goddard, Jimmy Lofthouse, Percy Varco, Joe Wilcox; Huddersfield 1925-26 Jacky Slicer (squad list only).
- Not printed on the page read, so no printed man to match (12): Seth King (Huddersfield 1919-20), Albert Kay, Leonard Thompson, Bert Turner, Stan Hauser (Birmingham 1919-20), Reginald Forrester (Stoke 1919-20), Thomas Howarth (Brentford 1919-20), Joseph O'Beirne (Nelson), William Relph (Brentford 1925-26, transfer table without figures), Albert Sykes, Edmund Eli Wood, Edmund Martin Harvey (Birmingham 1925-26).
- Not reread: clubs whose pages the earlier lanes did not read (Cardiff 1919-20 list is positions only; Bolton 1919-20; Southampton 1919-20; Aston Villa 1925-26; others).

## Check
`python tools/data/staging.py validate --incoming R-799`

## Fold (R-799, 2026-12-05)
- `incoming/R-799/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-799.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-799.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
