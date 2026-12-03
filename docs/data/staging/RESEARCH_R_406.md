# R-406: 1895-96, 1896-97, 1897-98 (PACK A, D56)

Branch `ws/R-R-406`. Files: `seasons/<s>/season.json`, `seasons/<s>/history.json`, `clubs.json` (2 cup clubs), `proposed/newcomers_<s>.json`. Validation: `staging.py validate --incoming R-406` gives 0 errors except `core/pack.json seasons not contiguous` (1893-94 and 1894-95 are R-405's; clears when both are folded). `squad_age_check.py` 0.

## Sources read (fetch tool)
Wikipedia: 1894-95 to 1897-98 Football League, Football League test matches, English Football League, Match fixing in English football, 1895-96/96-97/97-98 FA Cup and 1896/97/98 FA Cup finals, Loughborough F.C., Walsall F.C., Gainsborough Trinity, Luton Town, Wigan County, Hucknall St John's, Liverpool season pages 1895-98; the1888letter.com test-matches page; thecityground.com re-election list.
Dead or refused: englishfootballstats.co.uk (ECONNRESET on every fetch), stevesfootballstats.uk 1895-96 page (redirect to an error page), southportcentral.co.uk (403). Wikipedia pages for Woolwich Arsenal, Aston Villa, Derby, Sheffield United, Burnley, Preston 1895-96 season either 404 or print no squad table. Web search summaries were used only to find URLs, never staged.

## Per season: what is pack-ready

`validate_staging.py --pack-ready` only knows 1889-90 to 1892-93 (it needs `docs/data/league_table_*.csv` and `results_*.csv`, which do not exist for 1895-98), so no report exists; the counts below are my own (sourced = person not `placeholder` and with sources).

### 1895-96
- season.json: editions First (16) + Second (16) as reference, FA Cup (32 in round 1 proper, `format` with 22 exempt, real entry), calendar (league opens/closes, cup dates). history.json: both final tables, cup final, May AGM, test matches.
- Squads: 11 of 32 member clubs have a staged squad; **21 have none**: aston-villa, derby-county, bolton-wanderers, blackburn-rovers, preston-north-end, burnley, bury, sheffield-united, nottingham-forest, west-bromwich-albion, grimsby-town, burton-wanderers, royal-arsenal, leicester-fosse, darwen, notts-county, burton-swifts, loughborough, lincoln-city, rotherham-town, crewe-alexandra.
- Clubs with a squad (sourced/listed): everton 22/23; sunderland 14/16; stoke 23/23; sheffield-wednesday 11/12; wolverhampton-wanderers 10/11; small-heath 32/32; liverpool 20/22; ardwick 23/29; newcastle-united 8/17; newton-heath 10/13; burslem-port-vale 22/27.
- Under 11 sourced: wolverhampton-wanderers 10/11, newcastle-united 8/17, newton-heath 10/13.
- Newcomers (`proposed/newcomers_1895-96.json`): 89 men first placed in a staged squad this season, per club: everton 6, sunderland 2, stoke 10, wolverhampton-wanderers 5, small-heath 19, liverpool 9, ardwick 11, newcastle-united 10, newton-heath 7, burslem-port-vale 10.

### 1896-97
- season.json: editions First (16) + Second (16) as reference, FA Cup (32 in round 1 proper, `format` with 22 exempt, real entry), calendar (league opens/closes, cup dates). history.json: both final tables, cup final, May AGM, test matches.
- Squads: 8 of 32 member clubs have a staged squad; **24 have none**: sheffield-united, derby-county, preston-north-end, sheffield-wednesday, bolton-wanderers, bury, wolverhampton-wanderers, nottingham-forest, west-bromwich-albion, blackburn-rovers, sunderland, burnley, notts-county, newton-heath, grimsby-town, gainsborough-trinity, leicester-fosse, royal-arsenal, darwen, walsall, loughborough, burton-swifts, burton-wanderers, lincoln-city.
- Clubs with a squad (sourced/listed): aston-villa 11/11; liverpool 21/23; everton 22/26; stoke 29/29; small-heath 23/23; newcastle-united 12/20; ardwick 15/28; blackpool 10/21.
- Under 11 sourced: blackpool 10/21.
- Newcomers (`proposed/newcomers_1896-97.json`): 76 men first placed in a staged squad this season, per club: aston-villa 1, liverpool 4, everton 8, stoke 13, small-heath 9, newcastle-united 7, ardwick 14, blackpool 20.

### 1897-98
- season.json: editions First (16) + Second (16) as reference, FA Cup (32 in round 1 proper, `format` with 22 exempt, real entry), calendar (league opens/closes, cup dates). history.json: both final tables, cup final, May AGM, test matches, the May 1898 end-of-test-matches / 18-club / automatic-promotion decision.
- Squads: 9 of 32 member clubs have a staged squad; **23 have none**: sunderland, wolverhampton-wanderers, everton, sheffield-wednesday, aston-villa, west-bromwich-albion, bolton-wanderers, preston-north-end, notts-county, bury, blackburn-rovers, burnley, newton-heath, royal-arsenal, leicester-fosse, luton-town, gainsborough-trinity, walsall, grimsby-town, burton-swifts, lincoln-city, darwen, loughborough.
- Clubs with a squad (sourced/listed): sheffield-united 11/11; nottingham-forest 10/11; liverpool 30/30; derby-county 11/11; stoke 25/25; newcastle-united 14/21; ardwick 15/19; small-heath 20/20; blackpool 8/17.
- Under 11 sourced: nottingham-forest 10/11, blackpool 8/17.
- Newcomers (`proposed/newcomers_1897-98.json`): 65 men first placed in a staged squad this season, per club: sheffield-united 7, nottingham-forest 6, liverpool 10, derby-county 3, stoke 10, newcastle-united 9, ardwick 8, small-heath 7, blackpool 5.

## Gaps (not filled; no filler)
- Squads: most First and Second Division clubs have no staged squad for 1895-98 (lists above). No club season page with a squad table was found for them; the staged XIs come from FA Cup finals (R-60/R-62), Everton, Liverpool, Stoke, Small Heath, Newcastle, Newton Heath, Manchester City and Port Vale pages already folded. Liverpool 1895-98 was compared name by name with the Wikipedia season pages: complete (only Jimmy Ross is a differently keyed id, `jimmy-ross-1865`, already staged).
- Votes: not printed on any fetched page for the May 1895, 1896, 1897 or 1898 meetings; days and places not found; the 1898 proposer not found (one search summary named Charles Sutcliffe; no fetched page does, so not staged). Grimsby's 1897 automatic-promotion proposal is from the1888letter page, undated.
- League calendar: no results csv exists for these seasons, so the last League day of each season is not sourced (the cup and test dates are). `closes` for 1895-96 is a `placeholder`.
- Match venues, scorers and attendances of the 1896-98 test matches are not printed (only the 1898 Stoke-Burnley venue: Victoria Ground); the 1895 attendances belong to R-405.
- Cup: the previous-run exemption round and the first-draw date are placeholders (as in 1892-93); round dates between round 1 and the semi-finals not read; Hucknall St John's founding year not printed; Barnsley's 1896-97 entry is Barnsley St Peter's (club `barnsley`).
- Sources conflict: Walsall's return (Walsall page: 'a year later' and a Midland League spell; League page: new club in 1896-97); how Rotherham and Crewe left in 1896 (resigned vs failed re-election); Loughborough replaced Walsall after Millwall Athletic declined (Loughborough page); the City Ground list pairs failed with replaced clubs, which is the list's pairing, not a printed vote.

## Era changes
All needed League events already exist as staged `era/events.json` records with sources: league-1895-loughborough-elected-walsall-out, league-1896-blackpool-gainsborough-walsall-elected, league-1897-luton-elected-burton-wanderers-out, league-1898-eighteen-clubs-blackburn-newcastle, league-1898-second-division-new-clubs, and core league-1898-automatic-promotion (`league.promotion` AUTOMATIC, `topDivisionClubs` 18). **Not staged anywhere (R-405's range, noted for the PM):** `league.reElectionBottom` 4 to 3 from 1894-95 (Wikipedia 1896-97 League page: 're-election was required of the clubs which finished in the bottom three' from 1894-95 to 1920-21) and `league.promotion` TEST_MATCHES for 1892-98 (the 1893 event is news-only). Both would need new core era events; nothing in 1895-98 itself needs a new event.

## Next batch ideas
1. Squads for the 1895-98 First Division clubs from club history sites (Villa, Derby, Sheffield United, Preston, Burnley, Bolton, Sunderland, Blackburn, Forest, WBA, Bury): Wikipedia has no season squad tables for them.
2. League dates: a results source (Wikipedia club season pages with fixture lists such as Liverpool's) to derive the last League day and midweek days for 1895-98.
3. 1895-98 AGM votes from newspaper transcriptions (playupliverpool has 1892-93 pages; none found for 1895-98 yet).

## Fold (R-406, 2026-12-03)
- `incoming/R-406/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/newcomers_1895-96.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/newcomers_1896-97.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/newcomers_1897-98.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895-96/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895-96/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896-97/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896-97/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897-98/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897-98/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
