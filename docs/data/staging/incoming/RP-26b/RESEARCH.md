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
