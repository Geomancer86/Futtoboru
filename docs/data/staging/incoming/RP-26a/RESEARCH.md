# RP-26a: continental cups 1965-66 (strength anchor for club_strength)

Sources, one request at a time: Wikipedia "1965-66 European Cup" (three reads), "1965-66 European Cup Winners' Cup" (two reads, text past character 200,000 not read), RSSSF https://www.rsssf.org/ec/ec196566det.html (European Cup) and https://www.rsssf.org/ec/ec196566.html (Cup Winners' Cup overview). Wikidata not used. Page text was read through the fetch tool's summary, so spellings and cell text are as that tool returned them. Competition ids follow docs/design/CONTINENTAL_CUPS.md (`european-cup`, `cup-winners-cup`, `fairs-cup`, `copa-libertadores`); competitions are continental, so no `country` field.

| Competition | File | Ties | Rows | Gaps |
|---|---|---|---|---|
| European Cup 1965-66 | `europeancup_1965-66.csv` | PR 15, R1 8, QF 4, SF 2 (two legs), F 1 = 30 ties | 58 | R1 Anderlecht v Derry City second leg not played (forfeit, no row); semi-final attendances blank; one preliminary date blank |
| Cup Winners' Cup 1965-66 | `cupwinnerscup_1965-66.csv` | R1 15, R2 8, QF 4, SF 2 (two legs), F 1 = 30 ties | 59 | many first-leg and second-leg attendances not printed; RSSSF prints no dates or venues for this cup |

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
