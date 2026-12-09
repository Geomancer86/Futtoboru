# R-12 research: era events, society and money 1888-92

Model: Sonnet 5.5. 20 news-only events in `era/events.json` (all `effects: []`), plus `proposed/economy_notes.md`.
`python tools/data/validate_staging.py --incoming R-12` gives 0 errors. Core untouched.

## Events by theme
- Registration and professionalism: fa-1885-professionalism-legalised (20 Jul 1885), fa-1885-residence-rule, fa-1885-professionals-must-register, press-1888-league-gate-share-twelve-pounds, press-1888-league-minimum-admission (disputed 6d vs shilling), press-1888-nick-ross-joins-everton (disputed month vs week).
- Society and money: press-1889-dock-strike-begins/won (14 Aug - 14 Sep 1889), press-1890-baring-crisis, press-1888-saturday-half-day-uneven.
- Flu: press-1889-flu-reaches-london (Dec 1889), press-1890-flu-first-wave-eases, press-1891-flu-second-wave-hull (Feb 1891), press-1892-flu-third-wave (Jan-Feb 1892).
- Weather: press-1890-great-frost-begins (25 Nov 1890), press-1891-great-frost-ends (22 Jan 1891), fa-1891-arsenal-rotherham-frost-claim (17 pound claim, 5 pound damages).
- Press and rails: press-1886-catton-joins-athletic-news, press-1888-saturday-football-specials, press-1890-sunderland-cheap-excursions.

## Effects proposed (none added)
- `league.retainAndTransfer` already switches on in core at 1893-09; nothing in 1888-92 moves it. The 1885-93 rule
  (free movement between seasons, FA registration) is the `false` baseline already.
- Gate share (12 pounds to the visitor) and minimum admission (6d) are economy rules with no era parameter. If the
  producer wants them era-driven, future `league.visitorGateShare` and `league.minAdmissionPence` parameters (set at
  1888-09-08) would fit the existing `set` op; I did not add them and the events stay news-only.
- Flu and frost: no parameter for postponed fixtures or illness. A fixture-weather hook would be an engine decision.
  The frost event is useful as a seasonal weather input (1890-91 harsh, southern Britain), and Arsenal's 5 pound
  damages shows what a secretary pays for a missed match.
- Residence rule (six miles / two years), registration, maximum wage debates of 1893: no parameter. Derby's 4 pound
  maximum proposal (Sep 1893) and the 1893 Groves 100 pound fee are after the 1.0 window, left for R-15.

## Gaps (searched, not found; do not retry the same pages)
- Any source naming a football match postponed or players ill from the 1889-92 flu: none found (two searches). The
  football-flu link in the brief is unconfirmed; the events are news-only for that reason.
- League-wide postponements in the 1890-91 frost: only Arsenal and Eastville Rovers (club level).
- 1888-92 labourer/artisan weekly wage: Vision of Britain table and the Bowley scan were unreachable or unread.
- Fog and London fog events: no source reached.
- Football Field, Sporting Chronicle: nothing beyond a one-line mention; pink/green 'uns date from 1895-1907.
- League registration rules of 1888-92 (a May 1888 line about "registration fixed for all clubs" came only from a
  search snippet): Metcalf's "Origins of the Football League" and Inglis are not online.
- Pages that refused me: nationalfootballmuseum.com (403), southportcentral.co.uk (403), 11v11.com (403),
  visionofbritain.org.uk (connection refused). Wikipedia pages History_of_professional_football_in_England,
  Early_history_of_association_football_in_England and Saturday_half-holiday do not exist (404).
- Barings crisis day (15 Nov 1890) and the Arsenal frost-claim day are from general knowledge / placeholders.

## Source caveats
Several claims rest on web-search summaries rather than a page I read in full (flagged in each event's notes):
Football Field specials, Saturday half-day, Sunderland excursions, Newcastle 1893-94 child price. Confidence is
`unverified` unless two sources agree on the date; `disputed` where sources conflict.

## No unsure id pairs (no people, clubs or grounds added).

## Next batch ideas
1. Primary-ish money data: Bowley/Vision of Britain wage tables, Metcalf and Inglis via club histories (Preston,
   Everton, Villa wage bills and gate receipts 1888-92), to replace the GAP rows in economy_notes.md.
2. Contemporary newspaper pages (Papers Past NZ reprints, Welsh Newspapers Online, Trove) for flu postponements in
   Dec 1889-Feb 1890 and the 1890-91 frost fixture lists.
3. Society calendar: Bank Holidays, Easter and Christmas fixtures, fog and snow winters 1891-92, free schooling
   (1891) and 1891 census employment shares for the club towns.

## Fold (R-12, 2026-12-01)
- `incoming/R-12/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
