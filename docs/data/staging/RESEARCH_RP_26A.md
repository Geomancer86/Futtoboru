# RP-26a: continental cups 1965-66 (strength anchor for club_strength)

Sources, one request at a time: Wikipedia "1965-66 European Cup" (three reads), "1965-66 European Cup Winners' Cup" (two reads, text past character 200,000 not read), "1965-66 Inter-Cities Fairs Cup" (two reads, text past character 200,000 not read), "1965 Copa Libertadores" (one read), RSSSF https://www.rsssf.org/sacups/copa65.html (Libertadores 1965), https://www.rsssf.org/ec/ec196566det.html (European Cup) and https://www.rsssf.org/ec/ec196566.html (Cup Winners' Cup and Fairs Cup overview). Wikidata not used. Page text was read through the fetch tool's summary, so spellings and cell text are as that tool returned them. Competition ids follow docs/design/CONTINENTAL_CUPS.md (`european-cup`, `cup-winners-cup`, `fairs-cup`, `copa-libertadores`); competitions are continental, so no `country` field.

| Competition | File | Ties | Rows | Gaps |
|---|---|---|---|---|
| European Cup 1965-66 | `europeancup_1965-66.csv` | PR 15, R1 8, QF 4, SF 2 (two legs), F 1 = 30 ties | 58 | R1 Anderlecht v Derry City second leg not played (forfeit, no row); semi-final attendances blank; one preliminary date blank |
| Cup Winners' Cup 1965-66 | `cupwinnerscup_1965-66.csv` | R1 15, R2 8, QF 4, SF 2 (two legs), F 1 = 30 ties | 59 | many first-leg and second-leg attendances not printed; RSSSF prints no dates or venues for this cup |
| Fairs Cup 1965-66 | `fairscup_1965-66.csv` | R1 16, R2 16, R3 8, QF 4, SF 2, F 1 = 47 ties plus 9 play-offs/replays | 104 | many dates/venues/attendances not printed in the text read |
| Copa Libertadores 1965 | `copalibertadores_1965.csv` | 18 group matches, 2 semi-final groups (4 legs + 2 play-offs), final 2 legs + play-off | 27 | Deportivo Galicia v Peñarol (8 February) score blank; no attendances except the final; 1966 edition not staged |

## European Cup 1965-66
- Round labels: `PR` preliminary round (RSSSF calls it the first round), `R1` first round (RSSSF: second round), `QF`, `SF`, `F`. Internazionale (holders) had a bye past `PR`. Home side of each row = the side hosting that leg as printed.
- Wikipedia and RSSSF agree on every score and almost every date. Differences: Vorwärts Berlin v Drumcondra second leg (Wikipedia summary 22 September, RSSSF 22 October 1965) so the date is blank; Internazionale v Dinamo București second leg (Wikipedia summary 16 December, RSSSF 15 December), RSSSF used; Benfica v Levski Sofia RSSSF prints 08-12-95, read as the typo for 1965. Wikipedia printed no coin toss or play-off in this edition.
- Anderlecht 9-0 Derry City (23 November 1965): Derry forfeited the second leg (RSSSF: UEFA did not allow Brandywell for it). No second-leg row is staged; the tie stands 9-0.
- APOEL's home leg v Werder Bremen was played in Hamburg (Volksparkstadion) as printed.
- Final: Real Madrid 2-1 Partizan, 11 May 1966, Heysel Stadium, Brussels, 46,745, referee Rudolf Kreitlein; RSSSF prints no date. Real Madrid winners.
- Semi-finals: attendances not staged (the summary returned a figure equal to a quarter-final one, so it was not trusted). Venues of all four legs follow the home side.
- Clubs: all reuse existing ids except two new (`boldklubben-1909-1965` Odense, `stade-dudelange-1965`; neither merged with `odense-boldklub` / `f91-dudelange` on the name alone). Continuous-club mappings: Real Madrid `madrid-fc`, Manchester United `newton-heath`, Internazionale `internazionale-milano`, 17 Nëntori Tirana `kf-tirana`, Vorwärts Berlin `fc-vorwaerts-frankfurt`, Dinamo `dinamo-bucuresti`.
- Countries: ids reused from core as the club records carry them (Partizan `serbia`, Sparta `czech-republic`, Derry `ireland`, Werder Bremen and Vorwärts `germany`). Missing as 1965 states (no id): Yugoslavia, Czechoslovakia, East Germany, West Germany, Northern Ireland, USSR.
- Edition `european-cup-1965-66` (31 clubs) added to incoming `seasons/1965-66/season.json` (all existing content kept); competition `european-cup` in incoming `competitions.json`.

## Cup Winners' Cup 1965-66
- Round labels `R1`, `R2`, `QF`, `SF`, `F`. West Ham United (holders): Wikipedia's table prints a walkover v Czarni Żagań (Poland), RSSSF a bye; no row staged, Czarni Żagań has no id. Wikipedia and RSSSF agree on every score; dates, venues and attendances are Wikipedia's only.
- Dukla Prague v Honvéd (second round) 4-4 on aggregate, Honvéd through on away goals as printed by both (the first away-goals rule use in a UEFA cup).
- Dynamo Kiev's quarter-final home leg v Celtic was played at the Dinamo Stadium, Tbilisi, on 26 January 1966 (postponed from 19 January at Celtic's request, weather) as printed.
- Final: Borussia Dortmund 2-1 Liverpool after extra time, 5 May 1966, Hampden Park, Glasgow; Wikipedia 41,657, RSSSF 41,000 (Wikipedia staged), referee Schwinte (France).
- Clubs: two new (`sc-wiener-neustadt-1965`, not merged with the 2008 club of the same name; `reipas-lahti-1965`). Mappings by continuous club: Atlético Madrid `athletic-club-de-madrid`, Știința Cluj `fc-universitatea-cluj`, CSKA Cherveno Zname `cska-sofia`, Go Ahead Eagles `go-ahead-deventer`, Rennes `stade-rennais-fc` (as the staged French edition), Dynamo Kiev `dynamo-kyiv`, Magdeburg `magdeburg` (1965).
- Countries without a 1965 id: Soviet Union (Dynamo Kiev carried as `ukraine`), East Germany (`germany`), West Germany (`germany`), Czechoslovakia (`czech-republic`), Yugoslavia (`croatia`), Northern Ireland (`ireland`). Edition `cup-winners-cup-1965-66` (31 clubs), competition `cup-winners-cup`.

## Fairs Cup 1965-66
- Round labels `R1`, `R2`, `R3`, `QF`, `SF`, `F`; a play-off or replay is its own row with suffix `-PO` (R1 2, R2 2, R3 4, SF 2 = 10). Sixteen clubs had a first-round bye. RSSSF's overview prints leg scores, the second leg in first-named-team order; the second leg's home side is the other club. Wikipedia supplies dates, venues, attendances where printed; where it printed none the date cell is blank and the source cell says so.
- Coin tosses: Milan over Strasbourg (first-round play-off 1-1 a.e.t., San Siro, 7 November 1965), Barcelona over Hannover 96 (third-round play-off 1-1 a.e.t., Hannover), Chelsea over Milan (third-round play-off 1-1 a.e.t., San Siro). Semi-finals were two-leg ties followed by a replay after a toss for the venue (Leeds and Barcelona won the toss to play at home): Barcelona 5-0 Chelsea (25 May 1966), Leeds United 1-3 Real Zaragoza at Elland Road (11 May 1966; RSSSF prints "3-1, in Zaragoza" for it, Wikipedia the Elland Road match, staged as Wikipedia).
- The four third-round play-offs all carry 2 March 1966 in the fetch summary; staged as returned and noted in each row, re-check on promotion. Espanyol v Sporting play-off 15 December (Barcelona per RSSSF); Milan v CUF play-off 29 December 1965 (San Siro).
- Wikipedia's text said "Wiener won 8-2 on aggregate" for PAOK; the scores 2-1, 0-6 give 7-2 (RSSSF 2-7); the scores are staged. RSSSF prints "(aet)" against Dunfermline v Zaragoza (quarter-final) without explanation; noted in the row.
- Final (September 1966, so after the season's other cups): Barcelona 0-1 Real Zaragoza (14 September, Camp Nou, 70,000), Zaragoza 2-4 Barcelona a.e.t. (21 September, La Romareda, 35,000); dates, venues and attendances from RSSSF (Wikipedia's text read printed none). Barcelona winners 4-3 on aggregate.
- Clubs: two new (`us-luxembourg-1965`, not merged with `union-luxembourg`; `b1903-1965`). Already staged by RP-19c with a 1965 id and reused: `dos-1965`, `cuf-barreiro-1965`. Continuous-club mappings: Royal Antwerp `antwerp-fc`, Spartak Brno `fc-zbrojovka-brno`, SC Leipzig `1-fc-lokomotive-leipzig`, Steagul Roșu Brașov `fc-brasov-1936`, Újpesti Dózsa `ujpest-fc`, RFC Liégeois `rfc-liege`, Stade Français `stade-francais` (the page's club of that name in 1965; identity as the staged record).
- Countries: no id for East Germany (Leipzig carried as `germany`), Northern Ireland (Glentoran `ireland`), Yugoslavia (Red Star `serbia`, NK Zagreb `croatia`), Czechoslovakia, West Germany. Edition `fairs-cup-1965-66`, competition `fairs-cup`.

## Copa Libertadores 1965
- Round labels `G1`-`G3` (first-round groups), `SF-A`/`SF-B` (semi-final groups) with `-PO` play-offs, `F` and `F-PO`. Independiente (holders) had a bye to the semi-finals. Wikipedia and RSSSF agree on every printed score; Wikipedia gives venues by city (RSSSF names Monumental for the Buenos Aires semi-final matches and play-offs; staged as the city). Colombia sent no club.
- Deportivo Galicia v Peñarol (8 February 1965): Wikipedia prints no score (a footnote says Galicia's points were taken for an irregular line-up and awarded to Peñarol); RSSSF prints 0-0 with the same note. Goals are left blank rather than stage a score that was not played as printed.
- Final: Independiente 1-0 Peñarol (9 April, La Doble Visera, Avellaneda, 45,000), Peñarol 3-1 Independiente (12 April, Centenario, Montevideo, 45,000; one Wikipedia table read as 1-3, its summary and RSSSF 3-1, staged 3-1), play-off Independiente 4-1 Peñarol (15 April, Estadio Nacional, Santiago, 40,000). Semi-final play-offs: Independiente v Boca 0-0 a.e.t. (5 April; Independiente through on goal difference), Peñarol 2-1 Santos (31 March, Buenos Aires).
- Clubs: all reuse existing ids; Peñarol = `curcc` (same club, name from 1913), Independiente `club-atletico-independiente`, Santos `santos-futebol-clube`, Universitario `universitario-de-deportes`. No new club. The edition id `copa-libertadores-1965-66` follows the season-folder rule; it is a calendar-year 1965 competition (February-April 1965). Competition `copa-libertadores`.
- Not staged: Copa Libertadores 1966 (out of the time box).

## Fold (RP-26a, 2026-12-06)
- `incoming/RP-26a/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
