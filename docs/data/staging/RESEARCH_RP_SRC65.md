# RP-SRC65 feasibility (2026-12-08): result NEGATIVE, no usable source found

5 fetches + 3 searches used. No data file proposed.

## (1) Neil Brown post-war league players database (neilbrown.newcastlefans.com)
- Loads? NO. One fetch of the home page: `getaddrinfo ENOTFOUND` (DNS failure, host does not resolve). Not retried, no variant tried.
- A WebSearch for the database plus Carlisle United 1965-66 returned no page of it (only 11v11, StatsCrew, Wikipedia). The site could not be located by search either.
- Full births / per-season per-man / club 1965-66 list from one page: not checkable. Counts: 0. Yield for Carlisle, Orient, Portsmouth, Bury, Ipswich, Rotherham: 0 (stopped early as instructed).
- Recommendation: dead. Only revisit if the producer supplies a working URL.

## (2) Scottish club stats sites (Clyde, Morton, Partick Thistle, St Mirren, Stirling Albion)
Search results (no fitbastats season URL surfaced):
- worldfootball.net `/teams/partick-thistle/<year>/2/` (squad with DOB, season in URL): fetch returned HTTP 402 = dead. Not retried.
- 11v11.com `/teams/carlisle-united/tab/players/season/1966/` (English control): HTTP 403 = dead.
- national-football-teams.com `/old/club/<id>/1965_1/<Club>.html` (Albion Rovers 1965/66 seen in results, birth dates per search snippet): HTTP 429 = dead, not retried. Not a target club anyway.
- statscrew.com roster/stats pages for Partick Thistle, Stirling Albion, St Mirren, Carlisle 1965: seen in search only, not fetched. The search tool reported no player names or births in their text, so judged no yield without spending a fetch.
- londonhearts.com, thecelticwiki.com, rsssf, spfl.co.uk, Wikipedia: season/fixture/league pages only, no squads with births.
- No site found per club family that prints 1965-66 squads with full births. Clyde, Morton: nothing surfaced at all.

| Source | Loads | Full births | Per-season per-man | Club list from one page | Yield |
|---|---|---|---|---|---|
| neilbrown.newcastlefans.com | no (DNS) | unknown | unknown | unknown | 0 |
| worldfootball.net | 402 | (snippet says yes) | season in URL | would be | 0 reachable |
| 11v11.com | 403 | unknown | season in URL | would be | 0 reachable |
| national-football-teams.com | 429 | (snippet says yes) | season in URL | would be | 0 reachable |
| statscrew.com | not fetched | none per search | season in URL | roster page, apparently empty | ~0 |

## Recommendation
Nothing to build from these sources; the birth-bearing databases that surfaced all block automated fetches. Identity rule for any later build: only pages that name the man at the club in 1965-66 (the URL-season sites above would satisfy it, but are blocked). Keep the 1965-66 Div 2 and Scottish shortfall on the existing sourced routes (club histories, Wikipedia squad/season pages, museum/archive pages).

## Fold (RP-SRC65, 2026-12-09)
- `incoming/RP-SRC65/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
