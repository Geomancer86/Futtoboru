# HIST-02 research: season 1890-91 (lane C, 2026-12-01)

Files in this folder use the core record shapes. They are validated by copying them into a temp staging layout
(`clubs/grounds/people/places.json`, `era/events.json`, `text/en/history.json`, `seasons/1890-91/squads.json`) and
running `tools/data/validate_staging.py`: 0 errors. Only records new to core are staged; clubs, grounds and men already
in core are referenced by their core ids.

## Counts
clubs 3, grounds 5, people 10, places 23, events 9, squads 6 (of 24 clubs), history_en 3 clubs.

## Competitions 1890-91 (Wikipedia season pages)
- Football League (12): Everton (champions), Preston North End, Notts County, Wolverhampton Wanderers, Bolton Wanderers,
  Blackburn Rovers, Sunderland (new, 23 pts after a two-point deduction), Burnley, Aston Villa, Accrington, Derby County,
  West Bromwich Albion. Stoke not re-elected. Bottom four re-elected for 1891-92 (Villa, Accrington, Derby, WBA).
- Football Alliance (12): Stoke (champions), Sunderland Albion, Grimsby Town, Birmingham St George's, Nottingham Forest,
  Darwen, Walsall Town Swifts, Crewe Alexandra, Newton Heath, Small Heath, Bootle, The Wednesday. Stoke replaced Long Eaton
  Rangers; Stoke and Darwen went up to the League in 1891, Sunderland Albion resigned.
- New clubs vs core: `sunderland`, `newton-heath`, `darwen`. Core already has the other 21 (core `walsall` = Walsall Town
  Swifts, `sheffield-wednesday` = The Wednesday).

## Grounds in 1890-91 (core ids reused unless listed in grounds.json)
Everton anfield; Preston deepdale; Notts County trent-bridge; Wolves **molineux** (moved Sept 1889, core only has dudley-road);
Bolton pikes-lane; Blackburn ewood-park; Sunderland **newcastle-road**; Burnley turf-moor; Villa wellington-road;
Accrington thorneyholme-road; Derby racecourse-ground; WBA stoney-lane; Stoke victoria-ground; Sunderland Albion
blue-house-field; Grimsby abbey-park; Birmingham St George's cape-hill; Forest **town-ground-nottingham** (opened 2 Oct 1890,
a move this season; core only has gregory-ground); Darwen **barley-bank**; Walsall chuckery-ground; Crewe
alexandra-recreation-ground; Newton Heath **north-road**; Small Heath muntz-street; Bootle hawthorne-road; Wednesday olive-grove.
Reused core grounds were not re-checked for 1890-91 beyond what the Wikipedia pages above state.

## Sources
Wikipedia season, club, ground and law pages (URLs on each record). Verified = cited page states it; the rest unverified.

## Gaps (honest)
- Squads: only 6 of 24 clubs, and short. Wikipedia has 1890-91 season pages with squad tables only for Everton, Sunderland,
  Burnley, Stoke (Villa and WBA pages give scorers only). 404 or no page: Preston, Wolves, Bolton, Blackburn, Notts County,
  Derby, Accrington and all Alliance clubs except Stoke. Men without a sourced birth date were left out and are named in each
  squad's `notes`. No positions, fanTiers or ratings staged (the validator warns "no position" only).
- Population: the 1891 census could not be reached (visionofbritain.org.uk refused; no cited Wikipedia page carries 1891).
  The 8 populations given are the 1881 figures of Wikipedia's historical list (rounded to 100), confidence unverified. 14 places have none.
- Place `area`: Grimsby, Crewe etc. use the catch-all `england-other`; no lat/lon.
- Events: the Football League annual-meeting day for 1890 is not stated by any fetched page (month certainty). The Scottish
  League founding date 20 April 1890 is from memory and unconfirmed (marked unverified). The reason for Sunderland's two-point
  deduction and the Stoke/Notts County FA Cup handball of 14 Feb 1891 were not confirmed (the FA Cup page did not mention it).
- Referee/umpire: no 1890-91 change found beyond the June 1891 linesmen law already in core (`ifab-1891-referee-linesmen`).
- Goal nets: the trial (Brodie patent 1889; first official use January 1891) is already core (`press-1889-brodie-goal-nets`,
  `press-1891-first-goal-nets`, `league-1891-goal-nets`); nothing duplicated.
- Penalty kick: core `ifab-1891-penalty-kick` is announced 1891-06-02, effective 1891-09-01, correctly not in force in 1890-91.
  Staged `ifab-1890-mccrum-penalty-deferred` is news only (no effects), `ifab-1891-penalty-area-markings` effective 1891-09-01.
- Event message keys `era.<id>` have no text in `text/*` yet.

## Ids that may clash
- Core `jimmy-hannah-1868` (Sunderland Albion in core) vs staged `david-hannah-1867` (Sunderland 1890-91): different men by the
  sources; check nobody merges them.
- Core `john-brodie-1862` (Wolves) vs the Burnley inside forward John Brodie: unresolved, left out.
- Core `frank-dyer-1867` (Bolton) vs the WBA scorer Frank Dyer: unresolved, left out.
- Core `jack-angus-1865` (born 1867, Everton) and `john-angus-1867` (Sunderland Albion GK) are two core ids; Everton uses the first.
- Matched to core by name and nationality only (unverified): `alec-brady-1865`, `david-jardine-1867`, `john-campbell-1869`,
  `peter-coupar-1866`, `john-yates-1861`, `charlie-baker-1865`.
- Staged `charlie-parry-1869` (Everton, Wales) is not core `charlie-perry-1864` (WBA).
- Lane D (HIST-01) was not pushed when this was written, so its ids were not checked: please run the validator on a merge of
  both. Place ids here (`preston`, `sunderland`, ...) and club ids `sunderland`, `darwen` are the likeliest to collide with lane D.

## FOLD-01 (lane D, 2026-12-01): folded into the top-level staging files
- `incoming/1890-91/` merged by id into `clubs/grounds/people/places.json`, `era/events.json`, `text/en/history.json`;
  squads moved to `seasons/1890-91/squads.json`. The folder is gone.
- Differing duplicates (merged, top-level record kept, sources unioned, both notes kept): clubs `newton-heath`, `darwen`;
  grounds `north-road`, `barley-bank`; people `andrew-hannah-1864`, `dan-doyle-1864`, `alex-latta-1867`,
  `charlie-parry-1869`, `ned-doig-1866`; 17 places (population filled from the 1890-91 lane where the top-level had none).
  Place conflicts: `bolton` keeps the 1891 figure 146,487 (the 1881 105,400 is in the lane's note); `nottingham` keeps ~159,000
  (extended boundary; the 1890-91 lane's 111,600 is the older borough figure). History text for `newton-heath` and `darwen`:
  the top-level (fuller) text kept; the 1890-91 lane's 3 other clubs added. Darwen finished 6th in the Alliance 1889-90
  (top text) and 6th in 1890-91 per the lane text: not contradictory.
- One man, one id (checked over core + staging people, same surname, birth year +-1): merged to the core id and the staged id
  dropped, squads rewritten: `billy-townley-1866` -> core `william-townley-1866` (same birth date), `billy-ingram-1865` ->
  core `william-ingram-1867-2` (same birth date, The Wednesday), `tom-cawley-1865` -> core `tom-cawley-1866` (same name, club).
- Unsure pairs, left as separate ids: `jim-smith-1863` (Blackburn GK, real surname Clarke) vs core `j-smith-1864` (Derby 1888-89);
  `james-weir-1865` (staged) vs core `john-weir-1865` (Everton); `jimmy-owen-1865`/`jack-owen-1866` (staged) vs core `g-owen-1865`,
  `george-owen-1865`, `hugh-owen-1864`; `jimmy-hill-1865` vs core `ted-hill-1865`; `joe-davies-1864` (Cefn Mawr) vs core
  `bob-davies-1863`/`alfred-davies-1863`; `arthur-locker-1865` vs `william-locker-1865` (both staged, 1889-90 placeholders).
  Core placeholder men (`seth-wilson`, `amos-wilson`, `dennis-hill`, `paul-williams`, ...) are generated names, not clashes.
