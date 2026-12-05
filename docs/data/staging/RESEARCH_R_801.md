# R-801: 1925-26 exact births (start season; squads 1765 men)

Result: 1 refinement and 23 placeholder births written (`proposed/staging_corrections.json`, 46 rows: 24 `born` + 22 `confidence placeholder -> unverified`); `proposed/core_births_R-801.json` is `[]` (no squad man of 1925-26 is a core person). Scratch count over the 1765 squad entries (102 clubs): exact (full date, not -01-01) 1218 (69.0%) -> 1242 (70.4%); bare-1865 placeholders 451 -> 428 (25.6% -> 24.2%); all 24 were non-exact before, none exact-by-fill. (The brief's 70.2% / 24.2% use another denominator; deltas are +24 exact, -23 placeholders.)

Method (as R-794): Wikipedia API intro extracts, `titles=Name` with redirects, 20 titles per request, one request at a time (about 22 requests), then the infobox of section 0 (`rvsection=0`, 12 titles per request, 3 requests) for the club and year range. Men whose only candidate page was a disambiguation page were read only if it listed a footballer entry under the same name. Pages were read through the fetch tool, which paraphrases infobox lines: dates were taken from the lead extract and the infobox and agreed in all 24 written cases. No site was dead. No Wikidata.

Targets by script: 1765 staged men in the 102 squads; 96 non-exact births (year-only, month, -01-01) and 451 bare-1865 placeholders; only 1 had an own article in its sources (the rest were name lookups). Looked up: all 95 non-foreign non-exact men and 451 - 86 foreign-club placeholders skipped = about 280 of the placeholders (chunks 0-14 of 19; see Not searched).

## (1) Refinement written
arthur-bacon-1905 (Derby County): staged 1905-01-01 (year-only filler) -> 1905-03-31; article career Derby County 1925-1927.

## (2) Placeholders resolved (own article prints a full date, staged club inside a year range covering 1925-26, name ties)
alf-strange (Port Vale 1924-27; "Alf Strange" redirects to Alfred Strange) 2 Apr 1900; arthur-childs (Darlington 1923-28) 25 Apr 1904; billy-probert (Fulham 1925-27) 15 Jan 1893; bob-turnbull (Chelsea 1925-28) 22 Jun 1894; charlie-baines (Barnsley 1920-31) 9 Feb 1896; jack-townrow (Clapton Orient 1918-27; redirect to John Townrow) 28 Mar 1901; steve-spargo (Burnley 1925-29; Stephen Spargo) 29 Dec 1903; elliot-pilkington (Oldham 1911-26) 2 Apr 1890; albert-langford (Swansea 1923-27) 16 Oct 1899; albert-legge (Wolves 1923-28) 8 Feb 1903; angus-meikle (Portsmouth 1922-27) 7 Feb 1900; billy-pease (Northampton 1919-26) 30 Sep 1899; billy-spencer (Stoke 1925-38) 15 May 1902; harry-thoms (Derby 1922-28) 16 Nov 1896; johnnie-rankin (Charlton 1925-30) 10 May 1901; syd-plackett (Derby 1921-27) 21 Sep 1896; teddy-ivill (Oldham 1924-32) 7 Dec 1898; wilf-milne (Swansea 1920-37; Wilfred Milne) 24 Mar 1899; ben-olney (Derby 1921-27) 30 Mar 1899; dick-burgess (QPR 1925-27) 23 Oct 1896; ernie-cockle (Northampton 1924-27) 12 Sep 1896; frank-chipperfield (Ashington 1923-29) 2 Dec 1895; reg-freeman (Middlesbrough 1923-30) 20 Dec 1893. Each gets `born`; 22 of the 23 (those with confidence `placeholder`) also get `confidence placeholder -> unverified` (elliot-pilkington was already `unverified`).

## Conflicts, not written (printed date disagrees with the staged year)
| id | club | staged | printed |
|---|---|---|---|
| bob-preston-1900 | plymouth-argyle | 1900 | 1895 (Heart of Midlothian, Plymouth Argyle, Torquay; year only) |
| harry-rae-1896 | brentford | 1896-01-01 | 22 Oct 1895 |
| jimmy-stephenson-1894 | watford | 1894-01-01 | 10 Feb 1895 |
| bill-arblaster-1900 | merthyr-town | 1900-01-01 | 10 Oct 1892 |

## Read and not written
- Same year/month printed but no full day: Rees Williams (Sheffield W) Jan 1900; Billy Goodwin (Southend) Jan 1892; Fred Binks (Walsall) Jan 1899; Potter Smith (Merthyr: Jul 1901; also the Cardiff placeholder potter-smith-1865, career has Cardiff but no range read); Herbert Butterworth (Nelson) Q3 1902; Joe Astley Apr 1899 (Manchester United, staged Newton Heath).
- -01-01 printed (not exact): Teddy Barton (Tranmere) 1 Jan 1904.
- Year only, nothing to add: Eddie Lloyd, Reuben Butler, Peter Logan, Stan Hillier, Bert Fishwick, Danny Bew, Norman Findlay, Sid Bedford, Billy Poole, Tom Sayles, Arnold Birch, Donald Duckett, Frank Blew, John Bramley, Teddy Groves, Allan Bottrill, Billy Leitch, Laurence Lunn, Harry Wootton, Eli Turner, Jack Nock, Allan Mathieson, Andrew Findlay, Jock Bradford, Frank Bowden, Tommy Brown, Billy Hampson, David McMullan, Peter Shevlin.
- Full date printed but club or years not tied: Hugh Richmond (QPR 1925-26 fits, but lead prints 9 Mar 1895 and the infobox read 8 Feb 1895; held until a second source decides); Eddie Edmonds (staged Clapton Orient; article has Brighton 1925-29, Orient 1929-32); Harry Salt (QPR 1926-27 only); Bert Lumberg (Wrexham 1929-30); Walter Picken (Rotherham United 1924-25 only); Wilf Edwards (article Crewe, Lincoln; staged West Ham); Reg Wilkinson (article Sunderland; staged Brighton); Lance Richardson (South Shields, no infobox, no years); Algy Wilkinson, John Hillhouse (Wrexham / Rochdale listed, no years); Billy Fergusson, Cecil Halkyard, Fred Mason, Jack Cawthra, Charlie Ramsden (full dates, no infobox, club years not read).
- Not searched: the 86 foreign-club placeholders (Valentigney, Longa, Bern, Austria Wien, Ferencvaros, Juventus, Bologna, Grasshoppers, Sparta, Marseille; a first batch of 80 titles returned only Aime Durbec, staged Andre, name does not tie) and about 85 placeholders of the last chunks (list order after Ashington: Barrow, Rochdale, Rotherham, Southport, Wigan, Durham City, New Brighton, Hartlepools, Accrington, Chesterfield, Aberdare, Walsall rest, Wrexham rest): left for R-802.

## Notes for the PM
- Staged squads put 9 Newton Heath men and others (Liverpool, Notts County, Royal Arsenal) in 1925-26 with placeholder ids named after pre-1900 clubs; the club ids look like leftovers (Newton Heath was Manchester United from 1902). Not touched.
- `python tools/data/staging.py validate --incoming R-801` and `squad_age_check.py` results: see the commit message / report.

## Fold (R-801, 2026-12-05)
- `incoming/R-801/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_births_R-801.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
