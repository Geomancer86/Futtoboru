# RB3-ARG73R: Metropolitano and Nacional 1973-1976 (Argentina, first level) + the Regional qualifiers

## Sources
- https://www.rsssf.org/tablesa/arg73.html (Javier Roimiser, updated 2 Oct 2005), arg74.html (O. J. Gorgazzi, 15 Oct 2005),
  arg75.html (Gorgazzi, 3 Apr 2014), arg76.html (Ciullini / Gorgazzi, 2 Sep 2009; only the first-level part is staged, the
  page goes on with Primera B, C, D).
- https://www.rsssf.org/tablesa/argint73.html .. argint76.html (Torneo Regional, Pablo Ciullini; updated 23 Oct 2024, 25 Aug 2011,
  21 Jul 2011, 5 Sep 2013; source printed: Clarin, La Nacion, Los Andes).
All eight pages answered HTTP 200 to a plain GET (no bot check, no header tricks). The raw HTML was parsed with scripts (tags
stripped, entities decoded), not summaries; the scratch parsers live in `.scratch/` (untracked). Every score, date and venue is what the
page prints. Confidence: high for the numbers (every printed table re-summed), medium as a whole: one source per year, es Wikipedia /
El Grafico not read. Method and file shapes are those of the sister batch RB3-ARG69R.

## Files (naming and CSV shapes of RB3-ARG69R)
Results: `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note` (venue = printed `[at X]`/`at X`, "at " dropped;
attendance empty, RSSSF prints none for these rounds). Tables: `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`
(note = RSSSF status word + label; printed values are never overwritten by the re-sum). Extra file kind (not in the sister batch):
`qualifiers_<year>_argentina-nacional.csv` = `season,club_id,printed_name,route,source` (the "QUALIFIED TO NACIONAL" list of each Regional page).

| Year | Files (rows) |
|---|---|
| 1973 | metropolitano results 272 (17 clubs, 34 rounds, one bye a round) / table 17 (computed); nacional results 231 (A 105, B 105, intergroup 15 = 30 clubs, plus Final Round 6) / tables nacional-a 15, -b 15, -final-round 4 (computed); regional results 138; qualifiers 13 |
| 1974 | metropolitano results 168 (A 72, B 72, intergroup 18, final tournament 6) / tables A 9, B 9, second-place-playoff 2, final-tournament 4; metropolitano_playoff 1; nacional results 352 (A-D 72 each, intergroup 36, final tournament 28) / tables A-D 9 each, final-tournament 8; reducido results 3 / table 3; regional results 122; qualifiers 18 |
| 1975 | metropolitano results 380 / table 20; nacional results 284 (A-D 56 each, intergroup 32, final tournament 28) / tables A-D 8 each, final-tournament 8; prelibertadores 1; regional results 92; qualifiers 12 |
| 1976 | metropolitano results 353 (A 110, B 110, A v B 22, championship group 66, relegation group 45) / tables A 11, B 11, championship-group 12, relegation-group 10; nacional results 290 (A, B 56 each, C, D 72 each, A v B 16, C v D 18) / tables A, B 8 each, C, D 9 each; nacional_playoff 9 (playoff A, playoff D, 4 quarter-finals, 2 semi-finals, final); prelibertadores 1; regional results 92; qualifiers 11 |
Totals: 49 files = 17 results files (2,789 result rows incl. Regional), 28 table files (260 rows), 4 qualifier files (54 rows).

Stage names: `metro`, `group-a..d`, `intergroup` (1976: `intergroup-ab`, `intergroup-cd`), `final-round` (1973), `final-tournament`, `playoff`,
`reducido`, `championship-group`, `relegation-group`, `playoff-group-a/-d` (1976 group-winner playoffs), `quarterfinal`, `semifinal`, `final`,
`pre-libertadores`. Regional: `stage` = `regional-<page stage>` (`first-stage`, `preliminary-stage`, ... `sixth-stage`, `final-stage`, and for the
zone pages of 1973/74 `group-winners-<semifinals|final|first-stage>`, `group-losers-<...>`, `winners-vs-losers-<final|playoff>`); `round` = zone or group plus
leg (`zone-bonaerense-leg1`, `group-c-leg2`; 1976 final stage just `leg1`/`leg2`). `[6]2-2[5]` on the page is a shoot-out: stored as the
90/120-minute score plus note `penalties 6-5`.

## Verification
Every table the pages print (24: 1974 x10, 1975 x6, 1976 x8) was re-summed from its result rows (P W D L GF GA Pts, 2 points a win, intergroup
matches counted into the table of each club, awards as stored). All 24 equal the printed table; no unexplained mismatch. Where a page prints a
table twice (summary at the top and again after the matches) the two blocks are identical. One deduction explained by the page itself:
Banfield 2 points (1975 Nacional group C, "Banfield, 2 points deducted"): printed 7, results re-sum 9; kept as printed, row note says so.
1973: arg73 prints no table at all, so the four 1973 tables are **computed** from the printed results (note says "computed", order by points
then goal difference, tie-breaks not printed; the champions come from the page text "won the championship in this round"). 1973 sanity: 272
Metropolitano rows = 17 x 16 and every club has 32 matches; Nacional A and B have 105 rows each = 15-club single round.
- **Page anomaly 1973 Nacional:** the San Martin (Tucuman) v Atletico (Tucuman) derby (4-0, 21 Oct) is printed under Group B round 4, and the
  same pairing appears again in the Inter Group round 12 (3-4 for Atletico). San Martin is a Group A club in all its other 14 matches. The Group B
  row is kept with `stage=group-b` as printed; in the computed Group B table it counts for Atletico only (15 played) and Gimnasia y Esgrima (Jujuy)
  has 14 matches printed (the other 14 clubs have 15). Not resolved without a second source.

## Results in one line
- 1973: Metropolitano Huracan champion (46 pts, computed; the page marks the title as won in a round-32 match, Huracan 1-2 Gimnasia LP, Ref. Ithurralde,
  line-ups printed); Nacional Rosario Central (Final Round 18-29 Dec among Atlanta, River, San Lorenzo, Rosario Central; 29 Dec San Lorenzo 1-1 Rosario Central
  at River decided it; line-ups, Ref. Coerezza printed). 30 clubs in two groups of 15 plus one intergroup match.
- 1974: Metropolitano Newell's Old Boys (Final Tournament 5 pts, Rosario Central 3, Boca 2, Huracan 2; Boca beat Ferro 2-0 in the second-place playoff on 22 May);
  Rosario Central v Newell's abandoned 2-2 (88') on 2 Jun, awarded 2-2 on 14 Jun. Nacional San Lorenzo (Final Tournament 11 pts, deciding match v Ferro 22 Dec,
  tickets 43,000); Reduced Tournament (Libertadores): Rosario Central 4 pts, Newell's 2, San Lorenzo 0.
- 1975: Metropolitano River Plate (55 pts, 20 clubs; Huracan 51); Nacional River Plate (Final Tournament 12 pts); Pre-Libertadores Estudiantes 3-2 Huracan
  (25 Jan 1976, at Racing). Page prints no relegation text.
- 1976: Metropolitano Boca Juniors (Championship Group 19 pts, 12 clubs), San Telmo last in the Relegation Group "[Relegated]"; Nacional Boca Juniors (final 1-0 River,
  22 Dec at Racing, tickets 69,090); Pre-Libertadores River 4-1 Huracan (29 Dec). Primera B 1976 promotions (Platense, Lanus) are on the same page, not staged here.

## Notes and special cases
- Abandoned matches are not rows; the replay or award is: 1974 Rosario Central v Newell's (award 2-2 stored), Central Norte v Boca (abd 0-3 in 84', awarded 0-3), Aldosivi v Ferro
  (abd 0-2 in 74', awarded 0-2); 1973 Kimberley v Atlanta (abd 1-2, awarded 0-2, award stored); 1975 Estudiantes v Huracan (abd at 1-2, awarded 0-2, award stored);
  1976 Atlanta v Estudiantes (awarded 1-0, originally 0-1), Ferro v Velez (awarded 2-0, originally 2-2), Atletico Tucuman v San Martin (T) (abd 1-0 in 37', awarded 1-0).
  Rows with an award store the awarded score and say so in `note` ("awarded score stored (RSSSF: ...)"); Banfield-River (1975) is printed 0-2 with `[awd originally 1-2]`.
  1975 matches "abandoned ... score stood" (Banfield 5-1 Temperley, River 2-0 Racing, Argentinos v River) keep their printed score and the page's remark.
- Regional rows with a printed remark carry it in `note` (suspended matches 1975, Huracan (SR) lost the points for an ineligible player 1976, "Later Centenario won points" 1973);
  Regional tie-breaks "qualified to Nacional" are copied as printed.
- Regional pages print no tables (knock-out ties and home-and-away legs), so there is nothing to re-sum there; match counts follow the page.
- 1976 pages print scorers for most matches and the 1974/75 pages only for deciders; none staged (no column).
- 1975 Nacional intergroup rounds are rounds 1 and 9; the group files run rounds 2-8 and 10-16, as the page prints them.
- Club ids: develop/core ids for Metropolitano clubs (as ARG69R: `club-atletico-huracan`, `quilmes-cricket-club` for Quilmes, `all-boys` for the Buenos Aires club, `san-lorenzo-mar-del-plata-1965`, ...);
  `club-atletico-tucuman`, `club-atletico-temperley`, `instituto-atletico-central-cordoba`, `club-sportivo-independiente-rivadavia`, `aldosivi`, `platense`,
  `club-atletico-san-telmo`, `gimnasia-y-esgrima-de-mendoza`, `godoy-cruz-antonio-tomba` from core. Interior clubs that RB3-ARG67F staged/resolved use its ids
  (`proposed/club_resolutions_RB3-ARG67F.json`, e.g. `cipolletti`, `bartolome-mitre-posadas`, `atletico-uruguay-concepcion-del-uruguay`, `tesorieri-la-rioja`,
  `guarani-antonio-franco-posadas`, `sportivo-patria-formosa`, `villa-congreso-viedma`, `velez-sarsfield-catamarca`, `talleres-canadon-seco-santa-cruz`,
  `atletico-de-la-juventud-alianza-san-juan`, `juventud-antoniana-salta`, `rosario-puerto-belgrano-punta-alta`, `huracan-comodoro-rivadavia`, `deportivo-mandiyu`).
  **Unresolved (no staged club), ids end `-ar-unresolved`: 84 distinct, 653 id uses** (all Regional-only clubs plus Altos Hornos Zapla, Jorge Newbery (Junin), Puerto
  Comercial (Bahia Blanca), Atletico Regina (Rio Negro), Huracan (San Rafael), Atletico Ledesma, San Martin (Formosa), Colon (San Justo)...). Id slug = printed full name + town.
- Identity decisions (assumptions, a pair fix is a PM job): the many abbreviations of the Regional pages were folded to one printed full form per club
  (Atl. Uruguay (CdU) = Atletico Uruguay (CU) = C.A. Uruguay (Entre Rios) = Club Atletico Uruguay (Entre Rios); Atletico Ledesma (GSM/LGSM/Jujuy), Ledesma (GSM) and bare "Atletico Ledesma"
  = one club; Rosario Pto. Belgrano (PA/BB) = Rosario Puerto Belgrano; "Junin (Mendoza)" = Atletico Junin (Mendoza) (same 1974 zone, assumed); "Estacion Quequen (Neuquen)" 1975 read as the
  Necochea club (printed once against San Lorenzo (MdP); the Necochea form is printed beside it); bare "Sportivo Patria" (1976 Nacional) = Sportivo Patria (Formosa); Comunicaciones (Concordia) is not
  Comunicaciones (Paso de los Libres); Atletico Parana (E. Rios/ER) = staged `atletico-parana` but Atletico Parana (San Nicolas) is another club; Huracan (SR) = San Rafael, Huracan (CR) = Comodoro Rivadavia).
  Typos read through: "Grimnasia y Esgrima LP", "Indpendiente", "Eentre Rios", "San Martin (Tucuman" (missing bracket), "champonship".
- Page 1973 prints names "Ferro Carril Oeste", "Kimberley (MdP)" etc. in short form; all mapped by alias, none dropped (every row has two ids).

## Gaps
- Scorers, line-ups, referees and ticket counts printed for the deciders (1973 Metropolitano Huracan-Gimnasia; 1973 final-round, 1974 both finals (tickets 40,495 and 43,000), 1975 both (55,324 and 36,887),
  1976 final (69,090)) and the full 1976 scorer lists are not in these files. Top scorers lists (1976) not staged.
- Venue is empty for league rounds where RSSSF prints no `[at]`. No attendances. 1973 has no printed tables (computed); relegation is not printed on arg73-arg75, only San Telmo 1976.
- Regional pages carry no tables; the Regional leagues feeding "regional leagues performance" qualifiers (Cordoba, Tucuman, Mendoza, Mar del Plata ligas) are not on these pages.
- Second source (es Wikipedia, El Grafico) not read; the 1973 Tucuman derby duplicate (above) is unconfirmed.

## Next ideas
1. Resolve the 84 `-ar-unresolved` Regional clubs (es Wikipedia / federation pages) and stage them with grounds and places; start with the 1973-76 Nacional guests (Altos Hornos Zapla, Jorge Newbery Junin, Puerto Comercial, Atletico Regina, Atletico Ledesma, Huracan San Rafael).
2. Scorers and line-ups of the finals and last-round deciders 1973-76 (arg73-arg76) plus the 1976 Top scorers, and the 1973 Tucuman derby check against es Wikipedia.
3. Primera B 1973-76 (the second-level pages next to these: promotion/relegation feeder for the 1965-pack-era careers) and the 1977 Metropolitano/Nacional batch.

## Fold (RB3-ARG73R, 2026-12-09)
- `incoming/RB3-ARG73R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
