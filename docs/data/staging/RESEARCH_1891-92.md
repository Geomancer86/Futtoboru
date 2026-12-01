# HIST-03 research: season 1891-92 (lane C, 2026-12-01)

Same shape as `incoming/1890-91`. Validated by copying 1890-91 + these files (plus the two lane-D ids `davy-brodie-1863`,
`davy-christie-1867`) into a temp staging layout and running `tools/data/validate_staging.py`: 0 errors. A second run with
the top-level staging pack merged in shows only clashes between top-level and `incoming/1890-91` (see below), none from
1891-92.

## Counts
clubs 3, grounds 3, people 50 (11 with a sourced birth date or year, 39 placeholders), places 2, events 11, squads 6 (of 26 clubs),
history_en 3 clubs. Also fixed: Scottish League founding date in `incoming/1890-91/events.json`.

## Competitions 1891-92 (Wikipedia season pages)
- Football League (14): Sunderland (champions, 42 pts, no draws), Preston 37, Bolton 36, Aston Villa 30, Everton 28, Wolves 26,
  Burnley 26, Notts County 26, Blackburn 26, Derby 24, Accrington 20 (re-elected, 7 votes), West Bromwich Albion 18 (spared the
  vote as FA Cup holders), Stoke 14 (re-elected, 6 votes), Darwen 11 (failed re-election). Stoke and Darwen joined from the Alliance.
- Football Alliance (12, its last season): Nottingham Forest (champions, 33), Newton Heath 31, Small Heath 29, The Wednesday 28,
  Burton Swifts 26, Crewe Alexandra 18, Ardwick 18, Bootle 18, Lincoln City 17, Grimsby Town 16, Walsall Town Swifts 15,
  Birmingham St George's 11 (disbanded). New: Ardwick, Burton Swifts, Lincoln City. Sunderland Albion left for the Northern League.
  Forest, Newton Heath and Wednesday elected to the League; the rest went to the new Second Division (1892).
- New clubs vs core and staging: `ardwick`, `burton-swifts`, `lincoln-city`. Everything else is already core or staged.

## Grounds 1891-92 (core or staged ids reused)
Sunderland newcastle-road; Everton anfield (last season; Goodison Park opened 24 Aug 1892, not staged: after the season);
Preston deepdale; Bolton pikes-lane; Villa wellington-road; Wolves molineux (staged in 1890-91); Burnley turf-moor;
Notts County trent-bridge (core also has meadow-lane-1886, not re-checked); Blackburn ewood-park; Derby racecourse-ground;
Accrington thorneyholme-road; WBA stoney-lane; Stoke victoria-ground; Darwen barley-bank; Forest town-ground-nottingham;
Newton Heath north-road; Small Heath muntz-street; Wednesday olive-grove; Crewe alexandra-recreation-ground; Bootle
hawthorne-road; Grimsby abbey-park; Walsall chuckery-ground; Birmingham St George's cape-hill. New in this folder:
hyde-road (Ardwick, 1887), john-o-gaunts (Lincoln, 1884-95), peel-croft (Burton Swifts, years unknown). Reused grounds were not
re-verified for this season.

## Scottish League founding date (fix)
`press-1890-scottish-league-first-season` in `incoming/1890-91/events.json` had 20 April 1890 from memory. Wikipedia's
Scottish Football League page says the league "was inaugurated on 30 April 1890" (and that Renton's secretary wrote to 13
clubs in March 1890; all but Queen's Park and Clyde accepted); the Scotsman SFL history agrees on 30 April. Now day
certainty, verified, with those sources. The meeting venue (Holton Hotel was a guess) was not found. Lane D's top-level
`press-1890-scottish-league-formed` already used 30 April.

## Gaps (honest)
- Squads: only 6 of 26 clubs. Wikipedia 1891-92 season pages with squad tables exist only for Sunderland, Everton, Burnley, Stoke;
  Villa and WBA pages name players only in match text (partial lists staged). 404 for Preston, Bolton, Wolves, Blackburn, Forest,
  Newton Heath, Notts County; Derby has no season page. No Alliance club squads at all.
- Birth years: Wikipedia individual pages were fetched for about 20 men; 39 men are `placeholder` with year 1865 (name and
  club from the season page, no birth year looked up). Ballham (c. 1864), Turner (1865), McLean (1868), Espie (1868) are
  year-only. Millar born 1871 per his page, which contradicts itself on his age. Several fetches returned 404 (Hill, Schofield,
  Dunn, Evans, Campbell...); the web tool summarises pages, so birth facts are unverified, not verified.
- Skipped as ambiguous: John Oliver and John Smith (Sunderland), Lewis Campbell, Charlie Hare, James Brown (Villa), Tom Perry (WBA).
- Positions, fanTiers and ratings not staged. No populations for the two new places (1891 census not reached).
- Events: meeting days for the June 1891 and May 1892 League annual meetings, the Alliance merger and Liverpool's formation
  were not on the fetched pages (month certainty, unverified). Sunderland Albion's departure is undated, so not staged. The
  first penalty scored by Sunderland (Hughie Wilson, at Bolton) is undated. Penalty, linesmen, goal nets, 14 clubs and the
  1892 Second Division already exist in core `era/events.json` and were not duplicated.
- Event `press-1892-everton-anfield-dispute` and Liverpool formation are Everton/Liverpool news only (no effects).

## Ids that may clash
- Core `jimmy-hannah-1868` is used for the Sunderland Jimmy Hannah (Wikipedia: born 17 March 1869, Sunderland Albion then
  Sunderland). Staged `david-hannah-1867` (Ireland) is a different man.
- Matched to core or staged by name and nationality only: `bob-kelso-1863`, `david-jardine-1867`, `hugh-galbraith-1866`,
  `jack-keenan-1865`, `sandy-lang-1865`, `bill-mcfettridge-1865`, `robert-haresnape-1866`, `jack-devey-1866`, `jimmy-warner-1865`,
  `george-woodhall-1864`, `charlie-perry-1864`, `billy-bassett-1869`.
- New ids that look like core ones: `duncan-mclean-1868` vs core `tom-mclean-1863`; `hope-robertson-1868` vs core
  `sandy-robertson-1860`; `john-tunnicliffe-1865` vs core `billy-tunnicliffe-1865`; `william-graham-1865` vs core `willie-graham-1866` (Preston).
- Placeholder ids use `-1865`; when a real birth year is found the id stays (D11: ids never change).
- Top-level staging (lane D) and `incoming/1890-91` overlap on clubs `darwen`, `newton-heath`, grounds `north-road`, `barley-bank`,
  people `andrew-hannah-1864`, `dan-doyle-1864`, `alex-latta-1867`, and 21 place ids; whoever merges must drop one copy.
  Nothing in 1891-92 overlaps the top-level pack.
- Event message keys `era.<id>` have no text in `text/*` yet.

## FOLD-02 (lane D, 2026-12-01): folded into the top-level staging files
- `incoming/1891-92/` merged by id into `clubs/grounds/people/places.json`, `era/events.json`, `text/en/history.json`;
  squads moved to `seasons/1891-92/squads.json`. The folder is gone. This file was its RESEARCH.md.
- Differing duplicates (top-level record kept, sources unioned, both notes kept): people `james-logan-1865`, `jimmy-hill-1865`,
  `alexander-mclardie-1865`, `daniel-spiers-1865`, `alec-stewart-1865`, `billy-dunn-1865`, `sammy-nicholls-1865` (1889-90
  placeholders also named in 1891-92; the lane said there was no overlap). No club, ground, place, event or history overlaps.
- One man, one id (surname match over core + staging, birth year +-2): `billy-dickson-1865` -> staged `billy-dickson-1866`
  (Aston Villa, Scotland) and `james-cowan-1865` -> staged `jimmy-cowan-1868` (Aston Villa, Scotland); staged ids dropped,
  squads rewritten. Core `jimmy-hannah-1868` / staged `david-hannah-1867` confirmed different men.
- Unsure pairs, left separate: `billy-forrester-1865` (Stoke 1891-92) vs core `tom-forrester-1865` (Stoke 1888-89);
  `william-graham-1865` (Burnley) vs core `willie-graham-1866` (Preston, Scotland); `john-tunnicliffe-1865` vs core
  `billy-tunnicliffe-1865`; `ted-evans-1865` vs core `edward-evans-1860`; `alec-stewart-1865` vs staged `willie-stewart-1870`;
  `jimmy-hill-1865` vs core `jack-hill-1866`/`ted-hill-1865`; `hope-robertson-1868` vs core `j-robertson-1865`.

## SQUADS-02 (lane D, 2026-12-01): thin 1890-91 and 1891-92 squads filled
- Source: national-football-teams.com club-season pages (`/club/<id>/<year>/<Name>.html`: birth date, land of origin). Club ids: Villa 659,
  Blackburn 661, Bolton 662, Everton 665, Wolves 677, Notts County 715, Stoke 13251, Crewe 681, Grimsby 712, Preston 695, Sunderland 688,
  WBA 699, Derby 683, Accrington 18974, Forest 694, Burnley 684 (some seasons use the `<year>_1` form). The site lists only a handful of men per
  club (those with a record), so squads are still short. Squads were extended by union with the existing ones; each squad's `notes` names the page.
- New clubs with a squad: blackburn-rovers, bolton-wanderers, wolverhampton-wanderers, notts-county, crewe-alexandra, grimsby-town,
  preston-north-end, derby-county, accrington, nottingham-forest (both seasons). 26 new men (unverified, birth date from the site).
- Placeholders upgraded (id kept, true date in `born`, note says "id year is a placeholder", confidence unverified): `charlie-athersmith-1865`
  (1872-05-10), `joe-schofield-1865` (1871-01-01), `james-logan-1865` (1870-06-24), `willie-groves-1865` (1868-08-20), `jack-reynolds-1865`
  (1869-02-21), `john-murray-1865` (1865-04-24), `tom-wylie-1865` (1870-04-05, = Thomas Wyllie of the site: same club, nation and role).
  `duncan-mclean-1868` got the day (1868-01-20).
- Date conflicts left as they were (staged vs site): `alex-latta-1867` 09-01/09-07, `jack-hillman-1871` 10-30/05-01, `jimmy-millar-1871`
  1871-02-10 (Wikipedia) / 1870-03-02 (site; the Sunderland "Jimmy Miller"). Core men whose core date differs from the site (core untouched):
  `albert-aldridge-1863`, `archie-goodall-1865`, `bob-kelso-1863` (core says England, site Scotland), `jimmy-turner-1865`, `seth-powell-1862`.
- Unsure pairs: core `jack-devey-1866` / `john-devey-1866` are one man twice (same date; Villa squad uses jack-devey); core `william-gunn-1865` /
  `billy-gunn-1858` likewise (Notts squad uses billy-gunn-1858); core `william-rose-1865` vs staged `william-rose-1861` (Wolves GK; squad uses 1861);
  `john-mcvicker-1868` (Accrington, Ireland) vs core `william-mcvicker-1867`/`harry-mcvicker-1865` (Linfield); `robert-roberts-1866` (WBA, Wales) vs
  `bob-roberts-1864`; `tom-perry-1871` vs core `charlie-perry-1864` (brothers? not merged).
- Gaps: no Football Alliance squads except Forest, Stoke, Crewe, Grimsby (none on the site for Sunderland Albion, Birmingham St George's,
  Walsall, Bootle, Newton Heath, Small Heath, The Wednesday, Darwen, Lincoln, Ardwick, Burton Swifts; Wikipedia season pages 404). FA Cup
  line-ups were not mined (no time-boxed source reached). Positions and ratings not staged.
