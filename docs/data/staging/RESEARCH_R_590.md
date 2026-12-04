# R-590 (PACK E, D56): dated press events 1925-39, biggest gaps first

Branch `ws/R-R-590`, 2026-12-04. Fetch tool only, English Wikipedia (pages read by a small summarising model, so every event is `unverified`). No dead site touched; web search not used. Staged events were listed by script per competition and country 1925-39 before writing (era/events.json); an existing event with the same date and pair was never re-staged. No club, people or place records (no page ties name, town and era to staged ids; pages are tables).

## Staged: `era/events.json` (77 press events)
- Mitropa Cup finals 1936-39 (4, one event per final, dated at the second leg like R-122; both legs, venues, attendances).
- Brazil internationals missing before (7): friendlies v France 1 Aug 1930, Yugoslavia 10 Aug 1930 and 3 Jun 1934; Copa Rio Branco 1931 and 1932; Copa Roca 15 and 22 Jan 1939.
- Far Eastern Championship Games 1927 (3), 1930 (3), 1934 (6) and Japan v puppet-state sides 2-3 Sep 1939 (2; scope japan only, the opponents have no slug). Dutch East Indies uses slug `indonesia` as the 1938 World Cup events do.
- Copa Newton 1927-30/1937 (5) and Copa Lipton 1927-29/1937 (4), Argentina v Uruguay, year level (pages print year, score, venue, champion only); Copa Aldao 1927/28/36-39 (6, year level).
- Mexico league champions 1925-26 to 1938-39 (13 seasons; Primera Fuerza then Liga Mayor, season certainty) plus the cancelled 1930-31.
- India: IFA Shield finals (11) and Durand Cup finals (12), year level, only rows where winner and runner-up are printed.

## Printed mismatches kept and noted
- Japan v China, Far Eastern Games 1930: 29 May (Japan results page) v 30 May (games page); staged at month certainty. The result (3-3) is disputed on the games page (RSSSF: China gold; Japan archives: shared).
- Copa Rio Branco 1932 score: 2-1 (Brazil results page, used: has date, venue, attendance) v 2-0 (Copa Rio Branco page). The 1931 match is year-only on the Rio Branco page, day on the results page.
- Mitropa 1937: page counts 30 matches, table read has 31 rows (two play-offs); 1938: infobox 22 matches v 30 legs in the bracket.
- Copa Roca 1939: page prints year only; the Brazil page prints 15 and 22 Jan (used). The two Sao Paulo matches "postponed to February 1940" have no printed day and are not staged. The page's body text says Brazil won one 1940 match 7-1 where the table prints 2-3 (1940: out of range).

## Per competition / country: found / staged / gaps
- 1930, 1934, 1938 World Cups: every match already staged (R-120/R-130 era events: 18 + 17 + 19 matches, dated, with venues, crowds, XIs); nothing added.
- 1928 and 1936 Olympic football: every match already staged (1928: 22 events incl. replay and consolation; 1936: 16 matches plus the Peru-Austria affair); nothing added.
- Mitropa Cup 1927-35 finals and rounds staged earlier (R-122/R-127); finals 1936-39 added here. Rounds of 1936-39 print leg scores but no dates: not staged. 1932 final was scratched (staged earlier).
- South American Championships 1925-39: every edition's matches already staged (per-year event counts checked by script: 1925 6, 1926 10, 1927 6, 1929 6, plus 1935, 1937, 1939 and champion events; 1928 and 1930-34 had no edition); nothing added.
- Brazil: state leagues already staged to 1939 (R-18 line and later); national results page (1914-49) read, 7 missing matches staged. The Brazil results page after 1939 not read.
- Argentina professional 1931 and Uruguay professional 1932: already staged (liga-argentina founded 19 May 1931, first matchday 31 May, Uruguay professional league created 29 Apr 1932); champions to 1939 already staged.
- Mexico: Primera Fuerza/Liga Mayor champions staged here; Mexican national-team results pages not found (404 on four titles). 1935 and 1938 CAC Games already staged; 1926 and 1930 CAC Games football not read (the page has no per-match data for 1930; 1926 absent).
- Japan: Far Eastern Games and 1939 friendlies staged; Emperor's Cup finals 1921-1950 already staged as one event (the page prints winners by year, no dates; 1926 and 1934 winners not printed). Japan's first other fixtures: none before 1936 Olympics (staged).
- India: IFA Shield and Durand Cup are military/club cups (no national side before 1948), year level only; rows with a missing winner (IFA 1926/27/28/34; Durand 1930/33) not staged.
- Iceland (first international 1946), Albania (first 1946; federation and championship 1930, cup 1939 staged earlier): out of range / already staged. Philippines: only Far Eastern Games matches (staged here; results page title not found). Cuba: league champions 1925-39 already staged; CAC 1930 Havana silver/bronze medals only on a summary page. Dutch East Indies: 1934 Far Eastern Games (3 matches) and 1938 World Cup staged; no results page found (404).
- Argentina and Uruguay national results pages (1901-49) 404; their 1925-39 friendlies other than Copas remain unstaged.

## Next
1. Argentina/Uruguay/Mexico/Chile friendlies 1925-39 from Spanish Wikipedia or RSSSF pages (find the title), Copa Chevallier Boutell, Copa Rio Branco 1933-39, Copa de Honor Cusenier.
2. 1926 and 1930 Central American and Caribbean Games football (match pages), Mitropa 1936-39 round dates from cs/hu Wikipedia.
3. Dated Brazil national-league precursors (Taca Brasil 1959 is out of range) and Emperor's Cup finals with dates from ja Wikipedia.

## Fold (R-590, 2026-12-04)
- `incoming/R-590/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 77 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
