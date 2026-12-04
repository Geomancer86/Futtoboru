# R-552 (PACK C, D56): new countries 1905-15, internationals, Olympics, national competitions

Branch `ws/R-R-552`, 2026-12-04. Fetch tool only; sources are English Wikipedia pages (national-team results pages for Denmark, Norway, Sweden, Netherlands, Finland; Olympic football 1908/1912; champions/cup lists). No dead site touched; web search not used. Pages were read by a small summarising model, so every event is `unverified`. Before writing, staged events 1905-15 were counted per country by script (Argentina/Uruguay Copas, Spain Copa del Rey and regional titles, Italy, Brazil, Hungary-Austria, Belgium-Netherlands, France, Germany results were already staged) and each candidate was dropped if an event with the same date and both teams existed.

## Staged: `era/events.json` (112 press events, no clubs, no people)
- Internationals not yet staged (35): Denmark (England amateurs 1910/11/14, Sweden 1913 x2 and 1915 x2, Netherlands 1914, Norway 1915), Sweden-Norway 1908-15 (12 July 1908 first international of both; 11 matches), Sweden v England 1908/09/14, Sweden v Finland 1911 (Finland's first match 22 Oct 1911)/1912/1914, Russia v Sweden 1913 and 1914, Russia v Norway 1913 and 1914, Netherlands v England amateurs 1907-13 (6), Netherlands v Sweden 25 Oct 1908, Sweden v Germany already staged. Score and venue as the page prints them; no scorers or XIs were read (stated in each note).
- Olympic matches without their own event (15, 1908 and 1912), each pointing at the existing tournament summary event.
- Competitions as year/season events: Svenska Masterskapet 1905-15 (11), Norwegian Cup finals 1905-15 (11, score, venue, attendance printed, year only), Finnish championship finals 1908-15 (8 incl. 1914 not played), Danish Landsfodboldturneringen 1912-13 to 1914-15, Paraguay Primera 1906-15 (10), Istanbul League 1904-05 to 1914-15 (11), Mexico Copa Tower 1907-08 to 1914-15 (8). Dated 31 Dec of the year with `dateCertainty` year/season: no day printed.

## Per country: found / staged / gaps
- Sweden: results list 1908-15 read to 1915 (page cut at the venue of 27 Jun 1915; staged from the Norway page). Svenska Masterskapet champions staged, no final dates/scores on the page.
- Norway, Denmark, Finland, Russia: internationals above. Russia's 1912-14 matches also on Norway/Sweden pages; a Russia results page (title) not found (404). Danish pre-1912 championships (KBU) not on the page read. Finnish final dates/venues not printed.
- Netherlands: 1905-14 results read; 1915 none. Dutch matches vs Belgium/Germany/Austria already staged.
- Chile, Portugal, Russia domestic: no free page read prints champions before 1916 (en/es Wikipedia Primera Division Chile starts 1933; Chile federation page gives only 19 Jun 1895 founding and FIFA 1913/14; Portugal and RSSSF Chile/Russia URLs 404). Not staged.
- Peru: en page names Lima Cricket 1912, Jorge Chavez 1913, Lima Cricket 1914, Sport Jose Galvez 1915, but 1913/1914 are inferred from text ("second edition", "following year") so nothing staged. Mexico league 1902-22 champions not on the page read (only Copa Tower).
- Italy: championship/internationals 1905-15 already staged; Wikipedia Coppa Italia page has nothing before 1922.
- No club records created: no page tied name, town and era to a staged id, and none of the clubs in these events were checked against clubs.json (every note says so).

## Next
1. Spanish/Portuguese pages for Chile (Asociacion de Football de Santiago 1903-12), Peru 1912-15, Mexican league champions 1902-22, Portugal Campeonato de Lisboa/Porto 1906-15.
2. Russian Empire pre-1917 (St Petersburg, Moscow leagues) via ru Wikipedia/RSSSF with the exact page title.
3. Scorers and venues for the 1912 Olympic matches (Olympic Games report) and club ids for Swedish/Norwegian/Danish champions.

## Fold (R-552, 2026-12-04)
- `incoming/R-552/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 112 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
