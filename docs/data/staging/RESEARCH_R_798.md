# R-798 research: 1925-26 evidence rows (D61 G2) and positions

Branch `ws/R-R-798`, 2026-12-05. Output: `proposed/evidence_R-798.json` (225 rows, R-790 shape), `proposed/positions_R-798.json` (75 rows).

## Method
- Staged 1925-26 squad men listed by script (core + staging people, certain dedupe drops removed): 95 clubs; none had a 1925-26 evidence row before.
- Wikipedia season pages through the fetch tool, one page at a time; the tool summarises, so numbers are the page's table as relayed. The category "English football clubs 1925-26 season" lists only 19 season pages (plus Aston Villa); those were read, and a few guesses outside it (Everton, Burnley, Leeds, Tottenham, Sunderland, West Brom, Sheffield United, Newcastle, West Ham, Notts County, Swansea) 404.
- Match: exact printed name to the staged name within the club's 1925-26 staged squad; no name was shared by two staged men at one club. Blank cells (QPR, Brentford cup column) stay null, not 0.
- 1926 FA Cup final page: Bolton Wanderers cup-winner (9 of 11 matched), Manchester City (staged `ardwick`) cup-finalist (11 of 11). Captains Joe Smith and Jimmy McMullan. The page prints the two line-ups under swapped headings; names were grouped by club as the relay stated. Final line-up positions (DF/MF/FW) not written.
- Huddersfield Town (champions 1926): all 24 matched men with printed League apps carry honours champion 1926 Football League.
- Cardiff (C) marks: Jimmy Nelson and Jimmy Blair are named captain only for part of the season in the text; not written as captain. Brentford: Alex Graham (c) printed, but staged name differs (see below), so no captain row.

## Result
Evidence rows per club (season table): huddersfield-town 24, liverpool 18, small-heath 11, ardwick 12 (+ final), queens-park-rangers 27, brentford 15, nelson 22, burslem-port-vale 12, rochdale 23, southampton 11, stoke 14, cardiff-city 27; bolton-wanderers 9 (final line-up only). Total 225 rows (Ardwick final rows merge into the 12 table rows plus 11 final rows).
Positions added per club: huddersfield 5, liverpool 3, small-heath 5, chelsea 5 (page lists positions only, no statistics, so no evidence rows), qpr 12, brentford 5, nelson 12, port-vale 3, rochdale 10, southampton 3, stoke 4, cardiff 8 = 75. Mapping: GK goalkeeper, FB full-back, HB half-back, FW forward (Nelson page IF/OF/CF forward); DF, MF and dual labels (Joe Nicholson HB/FW) not written; men with a position in other files skipped.

## Pages without a usable table
404: Everton, Burnley, Leeds United, Tottenham, Sunderland, West Brom, Sheffield United, Newcastle, West Ham, Notts County, Swansea Town, Bolton Wanderers, category "Football League by team". Page with no squad statistics: Manchester United, Arsenal, Blackpool, Bradford City, Newport County, Tranmere Rovers, Celtic, Aston Villa. Southampton table cut off at Harry Yeomans (his figures not read).

## Printed names not matched (short/long form differs or man not in the staged squad; skipped)
Liverpool: Jimmy Garner, Jimmy Jackson, Dave McMullan, Tommy Reid, Bert Shears (staged James, James, David, Tom, Albert); Elisha Scott, Jock McNab, not staged. Birmingham: Harry Hibbs, Joe Bradford, Frank Bowden, Wally Harris, Ernie Islip, Ted Linley, Jack Russell (staged long forms), Eli Ashurst, Harry Bruce. Manchester City: 14 men not staged under the printed name. QPR: Sid Sweetman, Jock Paterson, Harry Johnson. Brentford: Percy Whitton, Alex Graham and others not staged. Nelson: Clement Rigg (staged Clem). Port Vale: Bob Connelly, Alfred Strange, Tom Cooper. Stoke: Bob McGrory, Harry Davies. Cardiff: Jack Evans (staged Herbie Evans is a different printed name). Bolton final: Billy Jennings (staged William), Ted Vizard (staged Edward Thomas).

## Not done
Caps (no page printing 1925-26 international line-ups read). Huddersfield captain not printed. lfchistory not read (Liverpool already covered by the Wikipedia table). Other clubs have no Wikipedia season page.

## Fold (R-798, 2026-12-05)
- `incoming/R-798/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-798.json`: 225 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-798.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
