# R-462 research: 1888-93 club heritage sites and fchd (D57)

Branch `ws/R-R-462`, 2026-12-03. Free sources, fetch tool only. Result: source ceiling; 8 moves, 1 minimal club.

## Output
- `seasons/1889-90/squads.json`: Archie Goodall Aston Villa to Derby 1889-05 (Wikipedia: "In May 1889 Goodall joined Derby County"); John Goodall Preston to Derby 1889 (year only; his article gives no month); Harry Plackett Derby to Forest 1889-04 ("In April 1889 ... not retained by Derby County and he moved to Nottingham Forest"); Bill Hodder Notts County to Forest 1889-09. Plackett and Hodder are listed in the Forest entry only because the move validator needs the man in a squad of the move (note says so).
- `seasons/1890-91/squads.json`: Hodder Kidderminster Olympic to The Wednesday 1891-01 ("left in January 1891 and signed for The Wednesday").
- `seasons/1891-92/squads.json`: Harry Wood (core harry-wood-1868) Wolves to Walsall 1891-07 ("re-signed for Walsall Town Swifts" in July 1891) and back to Wolves 1891 (year only).
- `clubs.json`: minimal `kidderminster-olympic` (origin club of the Hodder move; staged `kidderminster` notes say Olympic merged into Kidderminster F.C. in 1890, the Hodder article does not explain the Jan 1891 date).
- No correction rows, no history entries: nothing with a printed day-level date that is not already staged.

## Sites tried
- fchd.info: league positions/cup results per club, no moves, officials or grounds; the home page links no club pages directly. Nothing staged.
- Wikipedia external links of Notts, Blackburn, Bolton, Wednesday, Derby, Preston, Wolves: only official sites, BBC, Owlstalk, dcfcfans; no heritage or supporters' history site. Wolves Heroes (wolvesheroes.com) is 1950s-2000s plus a cast list of debut order only. pnehistory.co.uk does not resolve. thorotonsociety Notts page: HTTP 425.
- dcfc.co.uk "The History of Derby County": only "March 19 1892 ... first time at the Baseball Ground", already staged (era events/officials files).
- Wikipedia player pages read: Hodder, Bakewell (Derby until 1890 or 1891 per infobox vs text, Notts 1891: years only), Plackett, Widdowson (Forest to Notts: "by December 1888", debut 8 Dec 1888; back to Forest 1890: not staged, no joining month), Billy May (Notts signing date disputed 1 Jul 1887 / Nov 1888: not staged), J. Goodall, A. Goodall, Charlie Mason (no transfers), Harry Wood, Oswald, Southworth, Jimmy Ross, Trainer, Brayshaw (years only).
- Archie Goodall Preston to Aston Villa 1 Oct 1888 is printed but Aston Villa 1888-89 is a core squad (staging cannot replace it), so not staged as a move.

## County cup finals (season printed, no day)
Wikipedia tables give season only (so no history entries): Lancashire Cup 1889-90 Burnley 2-0 Blackburn Rovers (Accrington), 1890-91 Bolton 3-1 Darwen (Anfield), 1891-92 Bury 2-0 Blackburn Rovers (Deepdale), 1892-93 Preston 2-0 Bolton (Ewood Park); Sheffield Challenge Cup 1891-92 Sheffield United 2-1 Wednesday reserves; Derbyshire Cup 1891-92 Derby County 5-0 Long Eaton Rangers; Notts 1890-91 Forest 2-1 Ruddington (Town Ground); Birmingham Senior Cup 1889-90 St George's 5-3 Walsall Town Swifts (doubled as an Alliance match), 1890-91 Villa 4-2 Stoke, 1892-93 Villa 3-0 Walsall. Dates need newspaper sources.

## Gaps and next
1. Club heritage sites for these seven clubs are not findable through Wikipedia links; try club-site history pages by name via the fetch tool (swfc.co.uk history, rovers.co.uk, bwfc.co.uk) one by one.
2. Dates of the county cup finals (newspaper-based; Wikipedia season pages per club sometimes name them).
3. Bakewell Derby-to-Notts 1891 and Widdowson 1890 need months.

## Fold (R-462, 2026-12-03)
- `incoming/R-462/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 2 differing, 1 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 2 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1889-90/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
