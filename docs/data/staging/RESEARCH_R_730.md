# R-730 research: governing bodies of Britain 1888-1900 (GB-HIER rows)

Branch `ws/R-R-730`, 2026-12-04. `docs/design/GOVERNING_BODIES.md` is not on origin/develop, so the brief's row shape is used.

## Output
`proposed/bodies_R-730.json`: 20 rows. IFAB, FA, SFA, FAW, IFA (core ids ifab, football-association, scottish-fa, fa-wales, irish-fa reused); Football League, Football Alliance, Scottish League, Southern League, Midland League, Northern League; Lancashire, Birmingham, Staffordshire, Sheffield & Hallamshire, Northumberland, Durham, Glasgow county FAs; Northern FA (1888 rival); East of Scotland FA as an empty placeholder row (no page found).

## Read (Wikipedia only)
IFAB, The FA, SFA, FAW, IFA, Football League, Football League Second Division, Football Alliance, 1891-92 Football Alliance, Scottish Football League, History of football in Scotland, Southern League, Midland League (1889), Northern League (football), the county FA pages above. Staged `era/events.json` authority events are cited by id.
404: East_of_Scotland_Football_Association, Edinburgh_Football_Association.

## Conflicts kept, not resolved
IFAB founding place (Manchester infobox vs London text); Football League first meeting 22 vs 23 March 1888; Durham FA 25 March vs 25 May 1883.

## Null and why
Seats per delegate, majority rules (IFAB three-quarters is printed for today only), AGM calendars, committee composition, FA council and county seats, transfer powers: not printed on the free pages read. Memberships only where a page prints the list (Alliance 1891-92, Scottish League 1890-91, League 1888-89 as names, Southern League founders partly). Where only a year is printed the date is a year placeholder, noted in each row.

## Fold (R-730, 2026-12-04)
- `incoming/R-730/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/bodies_R-730.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
