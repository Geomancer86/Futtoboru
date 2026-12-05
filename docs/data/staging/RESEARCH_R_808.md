# R-808: 1965-66 start season (substitutes law 1965)

Sources: Wikipedia "1965-66 Football League" (final tables and the four results grids), "1965-66 FA Cup", "1965-66 Manchester City F.C. season" (two dates). Free fetch only; no Wikidata.

## Files
- `seasons/1965-66/season.json`: First, Second, Third, Fourth Division editions (22/22/24/24 clubs as printed) and the FA Cup (round-3 clubs as printed). Competition ids: `football-league`, `football-league-second`, `football-league-third` (core id, level 3; the 1958 re-split Third/Fourth is not modelled by the 1921-26 North/South ids) and a NEW id `football-league-fourth` that does not exist in core or staging competitions.json: the PM must add it (level 4, bottom places seek re-election, 1958-59 onwards, 4 up/4 down).
- `league_table_1965-66_{first,second,third,fourth}.csv`: printed tables, each checked (W+D+L=P, 2W+D=Pts, sum GF = sum GA).
- `results_1965-66_first.csv`, `_second.csv`: 462 rows each from the grids. Dates blank except two Manchester City games from the club season page (Man City 3-1 Portsmouth 13 Nov 1965; Portsmouth 2-2 Man City 8 Jan 1966).

## Table check (rows vs printed table)
- First: all 22 clubs W/D/L/GF/GA equal.
- Second: all 22 equal. The grid read gave Manchester City v Portsmouth 3-0 (GF/GA off by one against the printed table); the Man City club season page prints 3-1, which makes the table add up, so 3-1 is used (grid and club page agree on every other cell).
- Third, Fourth: tables only (no grids requested).

## Gaps and decisions for the PM
- No League Cup edition: participants and dates not fetched; the League Cup competition id does not exist in core or staging either.
- Dates: footballsite.co.uk club pages not fetched (time); 922 of 924 result rows have blank dates.
- Calendar: League opens/closes not printed on the League page; given as `unverified` placeholders.
- FA Cup participants: 62 of the 64 round-3 clubs. No club id for Folkestone Town and Corby Town (not invented; the two ties are Folkestone Town 1-5 Crewe Alexandra and Plymouth Argyle 6-0 Corby Town). `altrincham`, `bedford-town`, `hereford-united` exist and are used.
- Club ids reused from the 1925-26 staging convention: Manchester City `ardwick`, Manchester United `newton-heath`, Arsenal `royal-arsenal`, Birmingham City `small-heath`, Leicester City `leicester-fosse`, Leyton Orient `clapton-orient`, Gillingham `new-brompton`, Port Vale `burslem-port-vale`, Bournemouth `afc-bournemouth`, Millwall `millwall-athletic`, Southport `southport-central` (a second id `southport-fc` also exists), Chesterfield `chesterfield-fc`, Stoke City `stoke`, Workington `workington` (not `workington-afc-original`). Every club of the four divisions has an id.
- Wikipedia text on 1965-66 mentions no substitutes law on the League page; the law (1965) is not sourced here.

## Fold (R-808, 2026-12-05)
- `incoming/R-808/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1965-66/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
