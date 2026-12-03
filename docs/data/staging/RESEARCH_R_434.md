# R-434: player moves 1889-93 (`moves` in seasons/<s>/squads.json)

Source for every move: the man's Wikipedia article (fetch tool), infobox club spans where one season boundary is printed
(date = that boundary year) or a text sentence with a printed month/year (date = that). Nothing inferred: a move whose
page prints no year (Lambie to Clyde is the only partial case: "left in summer 1891") has the printed year or none.
Each row in the incoming files carries the club's existing `moves` (copied) plus the new ones, `players` only for the
5 men added below. NOTE for the fold: `merge_record` keeps the top-level `moves` list when it differs, so the new moves
of rows that already have moves (1891-92 small-heath/everton/preston/accrington, 1892-93 ardwick/bolton/forest/
blackburn/burton-swifts/northwich) need a manual union of `moves`.

Counts: 1889-90 4 rows / 5 moves, 1890-91 10 / 14, 1891-92 12 / 15, 1892-93 14 / 25 (rows include copied old moves).
1890-91 had none before; it now has 14 new.

## Men added to a squad (page names the club and season but staging had no entry)
Bridgewater (Sheffield United 1890-91, 18 apps), McCracken (Forest 1892-), Murray (Blackburn 1892-96), Drummond
(Sheffield United 1891-94), Bastock (West Bromwich Albion 1892-93, 26 apps). Validator needs the man in a squad of the move.

## Conflicts between sources (kept, move uses the stated date)
- Hughie Clifford: text "midway through 1891-92 signed for Celtic", infobox Celtic 1892-1893. Move in 1891-92, no date.
- Hugh Gallacher: text Celtic to Preston September 1890; infobox Preston 1892-1894 (infobox Celtic 1890-1892). Text used. Staging had him at Preston only in 1891-92.
- John Auld (Third Lanark to Sunderland): infobox 1889, text "from 1890". Not staged as a move (date unclear).
- Roddy McLeod: text January 1891 to West Brom; staging squads place him at West Brom only from 1891-92. Move filed in 1890-91.
- William Locker: page says Derby County 1889-90 then Notts County 1890-92; staging had him at Stoke 1889-90.
- Duncan McLean: infobox Everton 1890-1892, Liverpool 1892-1895 (no date in text for Liverpool).
- Dan Doyle: infobox dates Everton to Celtic at 1891 only; his Everton start (Bolton 1889 / Everton 1889-1891) is ambiguous, not staged.

## Checked, no move staged (no printed boundary, or club not in the game)
Hammond to Everton, Cain to Everton (from not named), Alec Stewart (Burnley years blank), Pennington, Thraves, Sanders,
Bob Hill (Feb 1893 SU arrival, previous club span ambiguous), McCartney (signed 1892, from not printed), Tom Brandon (page 404)
Jamieson earlier Everton spell, Hannah 1888 West Brom, Crawford from Fairfield Rangers (club not staged),
Gallacher/Dunbar Cartvale, McGhee (1888 Hibernian to Celtic is before 1888-89), Herrod to Rotherham (no date),
Humphrey Jones, Frank Watt, Hall, Hamilton, Alexander (infobox pairs unclear).

## Next
1. Club season pages ("1890-91 Sunderland A.F.C. season" etc.) and Blue Correspondent signings reports: not reached (budget spent on player articles).
2. Rest of the candidate list: men whose staged squads change club but whose page was not fetched (Sam Thomson, Bob Kelso, Alf Edge, Billy Hendry, Bob Milarvie, Will Devey, Bob Brand, John Devey, Billy Siddons).
3. 1893-94 boundary moves (Wednesday signings of 1893, Bastock to Burton Swifts 1893).

## Fold (R-434, 2026-12-03)
- `incoming/R-434/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 0 differing, 1 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 0 differing, 1 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 0 differing, 3 squads unioned
- No conflicts.
