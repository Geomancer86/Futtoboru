# R-386 research (1892-93 Second Division leftovers, 1891-92 penalties, 1890-91 frost)

## 1. 1892-93 squads (Wikipedia infoboxes + Wikidata P54 spans, unverified)
Counted first: Walsall 4, Burton Swifts 6, Crewe 6, Northwich 7, Darwen 9, Bootle 9 sourced men.
Added 5 men (all existing ids, no new person record): Burton Swifts +1 (walter-perry-1865), Northwich +3 (harry-fecitt-1864,
robert-macbeth-1866, rowland-pennington-1870), Bootle +1 (john-whitehead-1865, placeholder lifted by a correction row).
Now: Walsall 4 (Siddons and Haynes were already there), Burton Swifts 7, Crewe 6, Northwich 10, Darwen 9, Bootle 10.
Checked and left out:
- Hope Robertson: Wikipedia infobox 'Bootle 1892, 10 apps' but the staged Everton 1892-93 row (Wikipedia squad page) holds him; the two sources conflict, nothing added.
- Felix Mooney: infobox Bootle 1891-1892 (not 1892-93). Billy Hughes: already staged. Johnny Holt, Weir, Keary: no 1892-93 year.
- Robert Macbeth's Burton Swifts 1892 (no season printed): not staged at Burton Swifts.
- Wikidata rows for Darwen/Crewe/Walsall carry no further man with a span covering 1892-93 that is not staged; Darwen, Crewe: no new man found.
- Burton Swifts category players (Hay, Waterson, Fisher, Needham, Knibbs, Walley): infoboxes give 1890 or 1896+ years, none 1892-93.
- id pair to check: william-siddons-1864 (staged) and billy-siddons-1864 (core) are one man and both sit in the Darwen 1891-92 squad.
- Robert Macbeth: core id robert-macbeth-1866 (Accrington 1888-89 page) v Wikidata b. 1862; same man by name and clubs.
Dead sources: stevesfootballstats.com (no host; the site is stevesfootballstats.uk), web.archive.org (the fetch tool refuses it), Welsh Newspapers Online (403).

## 2. 1891-92 penalties (the staged results are not separate match events, so one press event per penalty)
Read in full: Blue Correspondent Everton pages Sep 1891 to Apr 1892 (newspaper reports of Everton's matches only) and the Wikipedia season
articles of Sunderland, Stoke, Aston Villa, Burnley, WBA, Bolton, Derby, Everton (the others are 404). Found:
- 14 Sep 1891 Wolves 5-0 Accrington, Billy Heath scored (already staged: press-1891-first-league-penalty-molineux, Wikipedia).
- 19 Sep Bolton 4-3 Sunderland: Hughie Wilson scored (Wikipedia, Sunderland season).
- 17 Oct Bolton 1-0 Everton: Holt named as taking 'the penalty kick'; outcome not printed.
- 25 Dec Everton 0-4 Sunderland: Wilson missed, Williams saved. 5 Mar 1892 Everton 1-0 Stoke: Latta missed, Brookes saved.
Not staged, as unclear: Sunderland v Everton 3 Oct (Sunderland Daily Echo: referee 'penalised' McLean's handling, J. Campbell scored from 'the kick'; Liverpool Echo calls it a free kick after a foul by Holt); Wolves v Everton 21 Nov (Liverpool Mercury: 'from the place kick devey scored', the word penalty is not used).
Gap: matches of the other clubs not played against Everton (no day-by-day source that prints them found).

## 3. 1890-91 frost
No page read names a League or FA Cup postponement for the frost. stevesfootballstats.uk's dated results carry no note. Staged as events what is printed: the Everton v Blackburn
frost protest (29 Nov), the Notts County v Sunderland fog abandonment (13 Dec), the League's replay order after ground protests (17 Jan), the void FA Cup first-round ties (17 Jan, reason not printed) and
the general quotes of 26-30 Jan. Newspapers on archive.org were not reachable by search (fetch tool: no index).

## next
- R-386b: penalties of 1891-92 from other clubs' day-by-day pages (Wolves complete history, Sunderland and Aston Villa histories).
- Frost postponements from Welsh/Scottish newspaper full text if a source other than the dead ones turns up.

## Fold (R-386, 2026-12-03)
- `incoming/R-386/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1892-93/squads.json: `burton-swifts` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `northwich-victoria` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
