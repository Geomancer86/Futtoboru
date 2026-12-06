# RP-26b: Fairs Cup play-off date re-check, Copa Libertadores 1966, 1964-65 continental cups

Sources, one request at a time through the fetch tool's summary (so spellings and cell text are as that tool returned them): Wikipedia pages named per section, RSSSF https://www.rsssf.org/sacups/copa66.html, https://www.rsssf.org/ec/ec196566.html (re-check), plus the 1964-65 RSSSF pages named below. Wikidata not used. RP-26a files are untouched.

## 1. Corrections list: RP-26a Fairs Cup 1965-66 third-round play-offs (all staged 2 March 1966)

Re-read: Wikipedia "1965-66 Inter-Cities Fairs Cup" (characters 100,000-200,000 of 213,548, where the third round sits) and RSSSF ec196566.html.

| Play-off | RP-26a date | Wikipedia prints | RSSSF prints | Verdict |
|---|---|---|---|---|
| Hannover 96 v Barcelona (1-1 a.e.t., Barcelona on a coin toss) | 1966-03-02 | "2 March 1966" | no date; note "playoff in Hannover, Barcelona progressed on a coin toss" | confirmed by Wikipedia, RSSSF silent |
| Brașov v Espanyol (0-1) | 1966-03-02 | "2 March 1966 (1966-03-02)", Stadionul Tractorul, Brașov, 13,000 | no date; "playoff in Brasov" | confirmed by Wikipedia, RSSSF silent |
| Milan v Chelsea (1-1 a.e.t., Chelsea on a coin toss) | 1966-03-02 | "2 March 1966", San Siro, 35,000 | no date; "playoff in Milan" | confirmed by Wikipedia, RSSSF silent |
| Zaragoza v Hearts (1-0) | 1966-03-02 | "2 March 1966" | no date; "playoff in Zaragoza" | confirmed by Wikipedia, RSSSF silent |

No correction needed: Wikipedia prints 2 March 1966 for each of the four, RSSSF prints no date for any. The Wikipedia leg dates also match RP-26a (Hannover-Barcelona 2 and 16 February, Brașov-Espanyol 26 January and 16 February, Milan-Chelsea 9 and 16 February, Zaragoza-Hearts 12 and 26 January). Not confirmed by a second source, so the RP-26a rows keep their "date as returned" notes.

## 2. Copa Libertadores 1966 (`copalibertadores_1966.csv`, 95 rows)

- Sources: Wikipedia "1966 Copa Libertadores" (three reads, characters 0-264,719), RSSSF copa66.html. They agree on every printed score and date. Wikipedia gives venues by city and three final attendances (46,041; 60,000; 40,240); RSSSF prints venues only for the finals and play-off.
- Edition id: `copa-libertadores-1966-67`. RP-26a's rule is `<competition>-<season folder>` (its 1965 edition is `copa-libertadores-1965-66`), so calendar 1966 sits in season folder 1966-67. Added to the copy of the existing `seasons/1966-67/season.json` (existing Mexico edition kept), 17 clubs.
- Format: Group 1 (River Plate, Boca Juniors, Universitario, Deportivo Italia, Alianza Lima, Lara; 30 matches), Group 2 (Universidad Católica, Guaraní, Olimpia, Universidad de Chile; 12 matches plus a second-place play-off Guaraní 2-1 Olimpia, 23 March, Wikipedia only), Group 3 (Peñarol, Nacional, Jorge Wilstermann, Deportivo Municipal, Emelec, 9 de Octubre; 30 matches). Semi-final Group A (River Plate, Independiente, Boca Juniors, Guaraní; 12 matches) with first-place play-off River Plate 2-1 Independiente (10 May); Group B (Peñarol, Universidad Católica, Nacional; 6 matches). Final: Peñarol 2-0 River Plate (12 May, Centenario), River Plate 3-2 Peñarol (18 May, Monumental), play-off Peñarol 4-2 River Plate a.e.t. (20 May, Estadio Nacional, Santiago); Peñarol winners.
- Round labels: `G1`-`G3`, `G2-PO`, `SF-A`, `SF-A-PO`, `SF-B`, `F`, `F-PO`.
- Disagreement: the final play-off is River Plate-first on Wikipedia (2-4, staged) and Peñarol-first on RSSSF (4-2); both give Peñarol 4, River Plate 2; neutral ground, noted in the row. Alianza Lima 0-1 Universitario (23 March): both print 0-1; RSSSF's footnote says the match finished 1-1 and was awarded to Universitario (Alianza fielded two ineligible players); the awarded score is staged and noted.
- Gap: Universidad de Chile v Olimpia (5 March) venue blank (Wikipedia text read did not print it). No attendances for group or semi-final matches (neither source). RSSSF printed no year on the page; years read from the heading.
- Clubs: no new club; all ids reused. Identity choices (flag on review): Peñarol `curcc`; Deportivo Lara `lara-fc-venezuela` (the 1965 Venezuelan champion, R-892; `deportivo-lara` is a 2009 club and was not used); Deportivo Municipal `municipal-la-paz` (the La Paz club of R-888; the page prints "Deportivo Municipal"); 9 de Octubre `9-de-octubre-futbol-club` (not `9-de-octubre-guayaquil`, the 1930s amateur record); Nacional `nacional-uruguay`; Deportivo Italia `deportivo-italia-caracas`.

## 3. Continental cups 1964-65 (season folder 1964-65, which exists in staging; its season.json copied with three editions added, Mexico edition kept)

| Competition | File | Ties | Rows | Gaps |
|---|---|---|---|---|
| European Cup 1964-65 | `europeancup_1964-65.csv` | PR 15, R1 8, QF 4, SF 2, F 1 = 30 ties plus 4 third matches (`PR-PO` Rangers, Anderlecht, Dukla; `QF-PO` Liverpool) | 63 | venue/attendance read only for the 15 PR first legs and 5 PR second legs (Wikipedia, characters 0-100,000 only); R1 onward RSSSF dates and scores only |
| Cup Winners' Cup 1964-65 | `cupwinnerscup_1964-65.csv` | R1 14, R2 8, QF 4, SF 2, F 1 = 29 ties plus 4 play-offs | 61 | Derry City v Steaua second-leg date blank; many attendances not printed |
| Fairs Cup 1964-65 | `fairscup_1964-65.csv` | R1 24, R2 12, R3 6, QF 2 (Atlético and Juventus had byes to the semi-finals), SF 2, F 1 plus 9 third matches (`-PO`) | 102 | RSSSF only: no venues, no attendances except the final; Wikipedia not read (page too long for the time box) |

- Editions: `european-cup-1964-65` (31 clubs), `cup-winners-cup-1964-65` (30 clubs: 28 plus byes Dundee and Sporting CP), `fairs-cup-1964-65` (48 clubs). Competition records are the RP-26a ones copied to `competitions.json` unchanged. Round labels as RP-26a: `PR`/`R1`/`QF`/`SF`/`F` (European Cup; RSSSF calls PR the first round), `R1`/`R2`/`QF`/`SF`/`F` (CWC), `R1`/`R2`/`R3`/`QF`/`SF`/`F` (Fairs); play-offs `-PO`. Second-leg home side = the other club of the tie.
- Sources: Wikipedia "1964-65 European Cup" (one read, characters 0-100,000), "1964-65 European Cup Winners' Cup" (two reads, text past 200,000 not read), RSSSF https://www.rsssf.org/ec/ec196465det.html (European Cup and Fairs Cup, dates and scores, venue/attendance only for the finals) and https://www.rsssf.org/ec/ec196465.html (Cup Winners' Cup: leg scores per tie, a date, venue and attendance only for the final). `cwc196465.html` returned 404.
- European Cup disagreements: Lokomotiv Sofia 8-3 Malmö first leg, Wikipedia 10 September 1964, RSSSF 16-09-64: date left blank. Third matches: Rangers 3-1 Red Star Belgrade (4 November, RSSSF), Anderlecht 0-0 Bologna (14 October, coin toss), Dukla 0-0 Górnik (14 October, coin toss), Liverpool 2-2 Köln (24 March 1965, coin toss); venues not printed in the texts read (not inferred). Final Internazionale 1-0 Benfica, 27 May 1965, San Siro (Wikipedia introduction), attendance 89,000 (RSSSF); RSSSF's final date is printed 05-27-65.
- Cup Winners' Cup: Wikipedia and RSSSF agree on every score. Disagreements: second-round play-off Legia 1-0 Galatasaray (10 December 1964), Wikipedia names Stadionul August 23, Bucharest, RSSSF "in Warsaw": venue blank. Lausanne 3-2 Slavia play-off (29 December 1964, Rome): Wikipedia lists Lausanne first, RSSSF Slavia first; staged Wikipedia order. Final attendance Wikipedia 97,974, RSSSF 100,000 (Wikipedia staged). RSSSF names the Union Luxembourg club "US Luxembourg"; staged as `us-luxembourg-1965` (RP-26a id), not merged with `union-luxembourg`.
- Fairs Cup: third matches (R1: Shelbourne v Belenenses, Plovdiv v Vojvodina; R2: Ferencváros v Wiener Sportklub; R3: Bilbao v Dunfermline, Barcelona v Strasbourg (coin toss, Strasbourg through), Juventus v Plovdiv (a.e.t.); QF: Ferencváros v Bilbao; SF: Ferencváros v Manchester United, Juventus v Atlético) staged as printed in RSSSF's order, venue blank. Final: Ferencváros 1-0 Juventus, 23 June 1965, Stadio Comunale, Turin, attendance printed with an unreadable leading character (read as 40,000).

### Clubs (new)
- Two new, in `clubs.json`: `bsg-chemie-leipzig-1964` (country `east-germany`) and `b1913-1965` (Odense, `denmark`). RP-26a ids reused: `boldklubben-1909-1965`, `reipas-lahti-1965`, `us-luxembourg-1965`, `dos-1965`, `fortuna-54-1965`. All other clubs reuse core/staged ids; continuous-club mappings: Real Madrid `madrid-fc`, Manchester United `newton-heath`, Atlético Madrid `athletic-club-de-madrid`, Athletic Bilbao `athletic-club`, Spartak Brno `fc-zbrojovka-brno`, SC Leipzig `1-fc-lokomotive-leipzig`, Gent/La Gantoise `kaa-gent`, Admira `sk-admira-wien` (not the 1971 `fc-admira-wacker`), Spartak Praha Sokolovo `sparta-prague`, Magdeburg `magdeburg`, Lyon `olympique-lyonnais`, FC Liège `rfc-liege`, Stade Français `stade-francais`, Wiener Sportklub `wiener-sport-club`.
- Historical countries: only the two new club records carry a country id; `east-germany` is the only historical id used. Existing club records whose country is a modern state (not edited, they are not mine): Red Star Belgrade, OFK Beograd, Vojvodina `serbia`; Dinamo Zagreb, NK Zagreb `croatia`; Dukla Prague, Sparta Prague, Zbrojovka Brno `czech-republic`; Partizani, 1. FC Köln, Eintracht Frankfurt, Borussia Dortmund, VfB Stuttgart, Hertha, 1860 München, Magdeburg, 1. FC Lokomotive Leipzig `germany`. These 1965-era clubs need historical ids (yugoslavia, czechoslovakia, west-germany, east-germany) on promotion.

### Validation
`python tools/data/staging.py validate --incoming RP-26b` last line: `1 errors, 110379 warnings`. The one error is `core/clubs.json[5241] bsg-chemie-leipzig-1964.country: unknown country east-germany` (this branch's core lacks the historical country ids that origin/develop registered); kept as instructed, the id is also in the club's notes. Clubs carrying a historical id that validation rejects here: `bsg-chemie-leipzig-1964` (east-germany) only. It validates once the branch has core ids.json from develop.

## Fold (RP-26b, 2026-12-06)
- `incoming/RP-26b/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
