# RP-26a: continental cups 1965-66 (strength anchor for club_strength)

Sources, one request at a time: Wikipedia "1965-66 European Cup" (three reads, text past character 261,010 limit not needed), RSSSF https://www.rsssf.org/ec/ec196566det.html. Wikidata not used. Page text was read through the fetch tool's summary, so spellings and cell text are as that tool returned them. Competition ids follow docs/design/CONTINENTAL_CUPS.md (`european-cup`, `cup-winners-cup`, `fairs-cup`, `copa-libertadores`); competitions are continental, so no `country` field.

| Competition | File | Ties | Rows | Gaps |
|---|---|---|---|---|
| European Cup 1965-66 | `europeancup_1965-66.csv` | PR 15, R1 8, QF 4, SF 2 (two legs), F 1 = 30 ties | 58 | R1 Anderlecht v Derry City second leg not played (forfeit, no row); semi-final attendances blank; one preliminary date blank |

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
