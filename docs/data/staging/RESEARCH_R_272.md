# R-272: Australia, New Zealand, Iraq, Kuwait, North Korea, Indonesia (partial)

Validated: `python tools/data/staging.py validate --incoming R-272` -> 0 errors. Every page read through the fetch tool (a small model's read of each en.wikipedia page); numbers as printed. Dates not printed are year-end with `dateCertainty: year`.

## Done (323 events, 23 clubs en + es, 10 grounds, 4 squads)
- Australia: 1875-1922 colonial/state football as printed on "Soccer in Australia" (Woogaroo 1875, Cricketers FC 1879, Wanderers 3 Aug 1880, NSW English FA 1882, Balgownie Rangers and first inter-colonial 1883, Victoria/Queensland 1884, Canale Cup 1894, WA 1896, Commonwealth FA 1911, first national team 17 Jun 1922); the NSL first season (2 Apr 1977, 14 clubs) and every NSL champion 1977 to 2003-04 with tables (all 14-16 clubs 1977-83 and 1984 conferences; top 4-6 later) and grand finals as far as the season pages print them; the end of the NSL (Crawford Report, A-League 2005). Clubs: South Melbourne, Marconi Stallions, Sydney Olympic, Adelaide City, Sydney City (Hakoah), Heidelberg United, Melbourne Knights, Perth Glory; grounds Lakeside, Marconi Stadium, Adelaide City Park, Olympic Village, Knights Stadium.
- New Zealand: Chatham Cup (presented 14 Dec 1922) and every winner 1923-2004 as printed (1937 and 1941-44 not held, 1952 shared), National League winners 1970-2003 with format per era, the 2004 transition; clubs Mount Wellington, Christchurch United, Gisborne City; 1982 World Cup squad men (already staged by R-209) linked to clubs in 1982 squads (Gisborne City, Mount Wellington, South Melbourne, Adelaide City).
- Iraq: league founding (18 Aug 1974), regional leagues 1948, champions 1973-74 to 2009-10 (cancelled 1984-85, 2002-03, 2003-04); clubs Al-Quwa Al-Jawiya, Al-Zawraa, Al-Shorta, Al-Talaba.
- Kuwait: league official from 1961-62, champions to 2009-10, 1990-91 not held; clubs Al-Arabi, Kuwait SC, Qadsia.
- North Korea: league as printed (1960-83 champions unknown, 1984-2017 champions, 2017-18 first Premier League season); club April 25.
- Indonesia: PSSI founding 19 Apr 1930, Perserikatan champions and runners-up 1930-1994, Galatama 1979-1994 with finals scores, the 1994 merger; clubs Persija, Persib, PSMS, Persebaya.
- Squads of 1966 (North Korea) and 1938 (Dutch East Indies) were already staged (R-179, R-130); their clubs (Moranbong, Kigwancha, Rodongja, 8 February, Amrokgang; VIOS Batavia, HBS Soerabaja, Jong Ambon, Hercules...) have no club pages here.

## Gaps
- NSL finals: bracket scores and dates of most finals 1984-1999 not extractable (pages' brackets garbled); 1989-2003 season dates not printed; tables beyond the top 6 for 1985-2004; 2002-03 grand final details (page cut at 100,000 characters).
- The NSL champions page and the season pages disagree in places (kept as printed in the notes): 1977 Sydney City vs Eastern Suburbs; 1988 runner-up Sydney United vs Sydney Croatia; Heidelberg vs Fitzroy United in the 1977 club list.
- Sydney City page: "Sydney City" had no stand-alone page (404); facts come from the Sydney Hakoah page. Sydney Olympic and Perth Glory grounds not printed with capacities for the NSL years.
- Chatham Cup runners-up, scores, venues and the National League runners-up 1970-92, champions' dates: not printed. Miramar Rangers, Manurewa, Napier City Rovers, Waitakere City, North Shore United, Central United, Hanimex United and Preston Makedonia clubs not staged.
- Iraq: runners-up, tables and dates not printed; 2013-14 and 2019-20 and later seasons not staged; Al-Minaa, Al-Jaish, Salahaddin, Al-Rasheed, Erbil, Duhok no club pages. Al-Quwa Al-Jawiya page name `Al-Quwa_Al-Jawiya` (the `_SC` form 404s).
- Kuwait: Kazma, Al-Salmiya, Al-Jahra no club pages; Al-Arabi capacities not mapped to grounds (not staged). North Korea: no 1966 clubs pages, no 1960-83 data. Indonesia: PSM Makassar, Persis Solo, PSIM, Persipura, PSIS and Galatama clubs (NIAC Mitra, Pelita Jaya, Krama Yudha Tiga Berlian...) have no club pages; Dutch East Indies match 1938 and the NIVB 1914-30 competition not read beyond the Perserikatan page.
- Grounds figures are the capacities printed today, not those of the years the clubs used them; coordinates not read for any ground; no places staged.
- Persib's founding date: infobox and body text disagree (Persib name 1933 or 1934); kept as printed.

## Next
1. Club pages and NSL grand-final matches (separate pages "1996 National Soccer League Grand Final"...), NSL Cup, tables beyond the top 6, 1977-83 finals series; A-League founding.
2. Chatham Cup final pages by season (runners-up, scores), NZ clubs listed above, the OFC Champions League 1987 Adelaide City.
3. Iraq/Kuwait/Indonesia remaining club pages, Iraq Stars League 2010-26, Perserikatan season pages, Galatama clubs, DPR Korea clubs of 1966 (Wikipedia has little).

## Fold (R-272, 2026-12-02)
- `incoming/R-272/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 323 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1982/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
