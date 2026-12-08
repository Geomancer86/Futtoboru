# RP-H06: 1965-66 chairmen (FUT-05 H-06)

**Partial: 13 of ~56 targeted clubs have a chairman row (Division 1: 7, Division 2: 5, Scottish Division 1: 1, Scottish Division 2: 0). 2 conflicts kept (Everton, Sunderland start year). 1 half-found (Derby). Already staged before this batch (not redone): Chelsea, Arsenal, Man Utd, Burnley, West Ham, Celtic.**
Output: `proposed/chairmen_1965_66_RP-H06.json` (14 rows, person null everywhere, no birth dates).

## Found
| Club | Name as printed, term | Source | Quote |
|---|---|---|---|
| Liverpool | Sidney Cecil Reakes, 1964-1967 | playupliverpool.com all-lfc-chairmen | "1965-1966 / Sidney Cecil Reakes" |
| Leeds United | Harry Reynolds 1961-67 | mightyleeds.co.uk/chairmen.htm | "Harry Reynolds 1961-67" |
| Tottenham | Fred Wale Oct 1961 - Oct 1969 | tottenhamhotspur.com manager-list (rows are under its Chairmen section) | "Fred Wale - October, 1961 to October, 1969" |
| Newcastle | Lord Westwood 1963 - Jan 1978 | en Wikipedia William Westwood, 2nd Baron Westwood | "became chairman in 1963" / "stood down as chairman in January 1978" |
| Fulham | Tommy Trinder 1959-1976 | en Tommy_Trinder | "from 1959 until 1976, he was chairman of the club" |
| Rangers | John Lawrence 12 Feb 1963 - 19 Jun 1973 | en List_of_Rangers_F.C._chairmen | "John Lawrence \| 12 February 1963 \| 19 June 1973" |
| Ipswich | John Cobbold 1957-1976 | en John_Cobbold_(businessman) | "He chaired Ipswich Town F.C. from 1957 to 1976." |
| Crystal Palace | Arthur Wait 1958-1972 | en Arthur_Wait | "In 1958 he became the Chairman, before being replaced by Raymond Bloye in 1972" |
| Norwich | Geoffrey Watling 1957-1973 | en Geoffrey_Watling | "president and chairman of Norwich City (1957-1973 and 1996)" |
| Charlton | Michael Gliksten 1962-1982 | addickschampionshipdiary blog (single fan source) | "the chairman of Charlton from 1962 to 1982" |

## Conflict / partial
- Everton: bluecorrespondent July 1965 (Echo 30 Jul 1965): Moores resigned as chairman, directors "elected Mr. E. Holland Hughes as chairman". The en Liverpool F.C. article says Moores "was chairman of Everton from 1961 to 1973". Both rows kept, nothing decided.
- Sunderland: safcstats prints Syd Collings 1957-1969; a search summary (not re-read) said Echo 1960-1968. Both cover 1965-66; start year differs.
- Derby: en Sam_Longson "became chairman on 3 December 1965"; who chaired Aug-Dec 1965 not found. Page inconsistent on end year (1977 / 1980).

## Skipped (about 2-4 requests, nothing usable; not "not found")
- West Bromwich Albion (search only; season page 404), Sheffield Wednesday (club history page empty; Sir Andrew Stephen printed 1967-76 only), Sheffield United (category page has no dates), Aston Villa (history page names only Doug Ellis Dec 1968), Wolves, Hearts (category page, no dates), Coventry (Derrick Robins page: first took charge 1959, no end), Birmingham City (season pages 1963-64 only), Hibernian (Harry Swan en page is a baseball player: not used, no match on name).
- Dead, not retried: en 1965-66 Leeds and West Brom season pages, simple.wikipedia NUFC_Chairman, en John_Moores_(businessman) (404).
- Not attempted for time (about 40 clubs): Blackpool, Sheffield, Nottingham Forest, Stoke, Leicester, Northampton, Blackburn, Southampton, Huddersfield, Bristol City, Wolves, Rotherham, Bolton, Birmingham, Portsmouth, Carlisle, Preston, Plymouth, Bury, Cardiff, Middlesbrough, Clapton Orient, Man City-line ids (ardwick), Derby predecessor, and all Scottish clubs except Rangers (Division 2: 19 clubs, none tried).

## Method note
Search summaries were used to find a list page, then the page was fetched and quoted; only fetched quotes are staged as facts. No Wikidata, no curl. Wikipedia club articles are very long and rarely print a chairmen list; "List of X chairmen" exists for Rangers; club-history sites worked best (mightyleeds, playupliverpool, safcstats).

## Fold (RP-H06, 2026-12-08)
- `incoming/RP-H06/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/chairmen_1965_66_RP-H06.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
