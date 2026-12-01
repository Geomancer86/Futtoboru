# R-02: FA Cup 1888-89 to 1891-92 (research notes)

## Sources
Wikipedia: `1889/1890/1891/1892 FA Cup final` (line-ups, scores, attendance) and `1888-89 .. 1891-92 FA Cup` round pages
(quarter-finals, semi-finals, notable results). The pages were read through a summarising fetch, so the side attribution of
the 1889, 1890 and 1891 line-ups was matched to goalscorers by the reader, not stated by the page.

## Done
- All four finals: both XIs named (88 men). 77 reused ids; 7 + 4 = 11 new men in `people.json`.
- `seasons/1889-90..1891-92/squads.json`: only the finalists' men missing from the staged squad (Sheffield Wednesday nil,
  Blackburn 1890-91 +2, Notts County 1890-91 +6, WBA 1891-92 +2, Villa 1891-92 +5).
- 1888-89: Preston and Wolves finalists were already complete in core, so no `proposed/core_corrections.json`.
- `era/events.json`: 6 news-only events (1889 final, Chatham 10-1 WBA, 1891 final, 93rd Highland Regiment run,
  Forest 14-0 Clapton, Stoke beating Preston and Villa). The 1890 and 1892 finals were already staged.

## Gaps
- Semi-final and quarter-final line-ups: the FA Cup season pages carry none; club season pages are the only route.
  Not done in this batch.
- Placeholders (1865, country guessed): andrew-mcgregor-1865, tom-mcculloch-1865, john-baird-1865, coombe-hall-1865,
  sandy-ferguson-1865, jack-hendry-1865, william-locker-1865-2. Wikipedia pages at guessed titles for McGregor, McCulloch, Baird 404.
- 1892 final attendance: staged event says 32,710; the final page gave 32,710 in one fetch and 32,810 in the season page. Unresolved.
- Venues of 1890-91 and 1891-92 semi-finals and of most quarter-finals are not on the pages.

## Unsure id pairs
- `jack-devey-1866` / `john-devey-1866` (same birth date, almost certainly one man; used john-devey-1866).
- `sandy-ferguson-1865` vs `archibald-ferguson-1863` (Derby, Edinburgh); `jack-hendry-1865` vs `billy-hendry-1865` (Stoke, b.1869);
  `william-locker-1865-2` vs `william-locker-1865` (Stoke) / `arthur-locker-1865` (Notts County).
- `abraham-hall-1863` is a generated filler, not Blackburn's Hall.
- Wednesday keeper 1890: used `jim-smith-1863` (staged, sourced to the 1890 final).

## Non-League clubs seen in the cup rounds (feeds R-08)
1888-89: Chatham (quarter-final), Birmingham St George's. 1889-90: Bootle, The Wednesday (Alliance), Derby Midland, Lincoln City,
Sheffield United, Small Heath, Grimsby Town. 1890-91: 93rd Highland Regiment (Aldershot), Luton Town, Watford, Swindon Town,
Ipswich Town, Clapton, Casuals, Halliwell, Kidderminster, Darwen; Stoke, Nottingham Forest and The Wednesday were outside the
League that year. Already staged: Chatham, Bootle, Birmingham St George's, Halliwell, Darwen, Small Heath, Lincoln City, Grimsby.
Not yet staged: Derby Midland, Sheffield United, Clapton, Casuals, Kidderminster, Luton, Watford, Swindon, Ipswich, 93rd Highland Regiment.

## Next
1. Club season pages for the semi-finalists (Bolton 1890, WBA 1889, Sunderland 1891, Forest 1892) for their semi XIs.
2. Amateur sides in the cup (Casuals, Clapton, Old Etonians, Old Carthusians) as Corinthian-era line-ups.
3. Resolve the placeholders above from englandstats and Notts County / Aston Villa history sites.

## Fold (R-02, 2026-12-01)
- `incoming/R-02/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1890-91/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
