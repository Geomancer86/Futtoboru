# R-54 research: season 1893-94 structure (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-54`: 0 errors (warnings only).

## Written
- `era/events.json` 10 news events: both final tables and champions (Aston Villa; Liverpool unbeaten), the three test matches of 28 Apr 1894, the 1894 elections, Ironopolis dissolved, FA Cup 1894 semi-finals/quarter-finals and the final with both XIs.
- `grounds.json` 1 (manor-ground-plumstead); `places.json` 1 (plumstead, coordinates only); `text/en/history.json` 4 clubs (royal-arsenal, newcastle-united, middlesbrough-ironopolis, rotherham-town).
- `seasons/1893-94/squads.json` 7 squads: liverpool (19), newcastle-united (24), royal-arsenal (25), notts-county (24), burslem-port-vale (21), bolton-wanderers (final XI only), middlesbrough-ironopolis (6 full-name men); `people.json` new men (placeholder births, 1865).
- `proposed/staging_corrections.json`: royal-arsenal nameHistory + notes, St James' Park and Paradise Ground notes, 6 Newcastle men Scotland (flags on the season page).
- Staged already, nothing needed: clubs newcastle-united, middlesbrough-ironopolis, rotherham-town, liverpool, newcastle-east-end; grounds st-james-park-newcastle, paradise-ground-middlesbrough, clifton-grove-rotherham, anfield; places newcastle-upon-tyne, middlesbrough, rotherham; events league-1893-woolwich-arsenal-elected, -second-division-expanded-to-15, press-1893-liverpool-admitted-second-division.

## League format 1893-94
- First Division 16 clubs x 30 games; Second Division 15 clubs x 28 games (up from 12); 2 points a win; order by points, then goal average then goals scored. The League page says goal average was only introduced in 1894-95 and applied retroactively in its tables (Burnley and Blackburn level on 34).
- Tests (28 Apr 1894, neutral grounds, three matches): Liverpool 2-0 Newton Heath (Ewood Park, 5,000); Small Heath 3-1 Darwen (Victoria Ground, 3,000); Preston 4-0 Notts County (Olive Grove, 8,000). Liverpool and Small Heath promoted; Preston stayed; Darwen, Newton Heath, Notts County in the Second. 
- Re-election covered the bottom four of the Second Division in 1894 (Northwich 15th did not apply, Ardwick and Rotherham re-elected), the bottom three from 1894-95. 1894 entrants: Bury, Burton Wanderers, Leicester Fosse (Second Division 16 clubs 1894-95). Vote counts and the meeting day are not online (Wikipedia pages and club pages).
- Totals: First 240 matches 939 goals (avg attendance 7,012; Everton 13,520); Second 210 matches, 861 goals. Top scorers Jack Southworth 27 (First), Frank Mobley 23 (Second). Records in the Villa and Liverpool events.
- FA Cup 1893-94: 106 teams at the first qualifying round; Notts County (Second Division) 4-1 Bolton, Goodison Park, 31 Mar 1894; first Second Division winners; Logan hat-trick.

## Conflicts and gaps
- The League page's summary calls Middlesbrough Ironopolis and Northwich "relegated" while the tables show them dissolved / resigned: kept as dissolved (Ironopolis page) and not applying (Northwich page). Ardwick and Rotherham are "re-elected" on the League page; the Rotherham page does not mention it.
- Arsenal renamed Woolwich Arsenal in 1893 (history page) vs 1891 (club page, via R-26): both noted. Arsenal season table includes friendlies and has odd rows (Henderson 18 v 32 goals; two Jeffery rows). Newcastle's three goalkeepers etc. have nationality by flag only.
- Notts County page row for Shelton's goals disagrees internally (1 v 0).
- Wolves 5-2 / 4-2 Stoke dispute is in the page, not relevant here.
- No 1893-94 squads (dead or empty pages / 404): Bolton, Grimsby Town, Lincoln City season pages 404; Burton Swifts, Walsall, Crewe, Ardwick, Rotherham, Northwich, Darwen, Accrington have no season page tried (404 pattern as R-15) and no Wikipedia squad table. Clubs still with no or thin 1893-94 squad: Grimsby, Lincoln, Burton Swifts, Walsall, Crewe, Ardwick, Rotherham, Northwich, Darwen, Bury (not in League), Everton (13 from R-43), Bolton (final XI only).
- Not done: birth years of the new men (no Wikipedia player pages read), managers/secretaries, the Invicta Ground record, 1891 census for Plumstead (page gives only 1921), rents/capacities in 1893.
- Third-party sites not used; no refusals or bot checks met.

## Unsure id pairs (reuse/new decisions of the generator)
- new james-henderson-1865-3 (James Henderson, liverpool) vs existing/other james-henderson-1865
- harry-jeffrey-1865 reused for Harry Jeffrey (newcastle-united) by surname + first initial
- james-miller-1865 reused for James Miller (newcastle-united) by surname + first initial
- robert-crielly-1865 reused for Robert Crielly (newcastle-united) by surname + first initial
- willie-graham-1865 reused for William Graham (newcastle-united) by surname + first initial
- joseph-mckane-1865 reused for Joseph McKane (newcastle-united) by surname + first initial
- thomas-crate-1865 reused for Thomas Crate (newcastle-united) by surname + first initial
- jock-sorley-1865 reused for Jock Sorley (newcastle-united) by surname + first initial
- joseph-wallace-1865 reused for Joseph Wallace (newcastle-united) by surname + first initial
- new james-boyle-1865-2 (James Boyle, royal-arsenal) vs existing/other james-boyle-1865
- new billy-heath-1865-2 (Billy Heath, royal-arsenal) vs existing/other billy-heath-1865
- new james-henderson-1865-4 (James Henderson, royal-arsenal) vs existing/other james-henderson-1865
- david-howat-1865 reused for David Howat (royal-arsenal) by surname + first initial
- new walter-shaw-1865-2 (Walter Shaw, royal-arsenal) vs existing/other walter-shaw-1865
- new arthur-worrall-1865-2 (Arthur Worrall, royal-arsenal) vs existing/other arthur-worrall-1865
- new arthur-watson-1865-2 (Arthur Watson, notts-county) vs existing/other arthur-watson-1865
- archie-osborne-1869 reused for Archie Osborne (notts-county) by surname + first initial
- joe-frail-1865 reused for Joe Frail (burslem-port-vale) by surname + first initial
- new hugh-mackay-1865-2 (Hugh Mackay, burslem-port-vale) vs existing/other hugh-mackay-1865
- george-youds-1865 reused for George Youds (burslem-port-vale) by surname + first initial
- billy-elson-1865 reused for Billy Elson (burslem-port-vale) by surname + first initial
- fred-farrington-1865 reused for Fred Farrington (burslem-port-vale) by surname + first initial
- bob-mccrindle-1865 reused for Bob McCrindle (burslem-port-vale) by surname + first initial
- jimmy-scarratt-1865 reused for Jimmy Scarratt (burslem-port-vale) by surname + first initial
- james-smith-1865-2 reused for James Smith (burslem-port-vale) by surname + first initial
- alf-wood-1865 reused for Alf Wood (burslem-port-vale) by surname + first initial
- billy-beats-1865 reused for Billy Beats (burslem-port-vale) by surname + first initial
- meshach-dean-1865 reused for Meshach Dean (burslem-port-vale) by surname + first initial
- Notts County's `arthur-watson-1865-2` is a new man; staged `arthur-watson-1865` is Sheffield United 1892-93 (probably the same, unconfirmed). `james-logan-1865` (born 1870-06-24) reused for the Notts County hat-trick man. Port Vale men reused by surname and first-name stem from the club's 1892-93 squad. The Liverpool `james-henderson-1865-3` and Arsenal `james-henderson-1865-4` may be one man or two; Newcastle `jock-sorley`, `joseph-wallace` etc. were reused from the Hearts-match staging (newcastle-east-end 1892-93).

## Next batches (ideas)
1. 1893-94 clubs still without squads: Grimsby, Lincoln, Burton Swifts, Crewe, Walsall, Ardwick, Rotherham, Northwich, Darwen via the bluecorrespondent 1893-94 pages (R-41 notes: surnames only) and Wikipedia player pages for births of the 86 new men.
2. Invicta Ground and Arsenal 1891-93 (Royal Arsenal, Kent Senior Cup, London Charity Cup), Arsenal's first League secretary; Newcastle East End/West End merger 1892.
3. League AGM minutes 1893 and 1894 (votes), if a source with vote counts exists.

## Fold (R-54, 2026-12-01)
- `incoming/R-54/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 86 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 6 new, 0 identical, 1 differing, 1 squads unioned
- `text/en/history.json`: 2 new, 0 identical, 2 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `middlesbrough-ironopolis` differs (the longer text kept, sources unioned)
  - text/en/history.json: club `rotherham-town` differs (the longer text kept, sources unioned)
