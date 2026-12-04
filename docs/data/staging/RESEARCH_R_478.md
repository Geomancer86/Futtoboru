# R-478 research: staged Blue Correspondent gate events written into the results / FA Cup CSVs (D57)

By script (`.scratch/fill.py`, not committed): the 182 `press-18xx-gate-*` events in `era/events.json` (1888-89..1892-93) were parsed for every printed
figure; a crowd is written only when the event is a League or FA Cup match, home/away and date match exactly one CSV row, the CSV attendance is empty,
and every printed figure is the same number (a single figure counts; a quote that prints two figures, a range, receipts or "at kick-off" is a spread).
Checked by git diff: only the `attendance` and `source` cells of the one changed row differ; source = old source + ` att:<event id>`.

## Cells filled
| File | Filled |
|---|---|
| facup_1889-90.csv | 1: R2 1890-02-01 Stoke v Everton 5,000 (`press-1890-gate-stoke-everton-0201`: Lancashire Evening Post "before 5,000", Liverpool Courier "about 5,000") |
| all other files | 0 |

Why so few: the Blue Correspondent pages cover Everton matches only, R-418/R-421 already wrote the Wikipedia crowds into most of those rows, and where two or more papers
print a figure they nearly always differ. 11 events carry the same crowd as the CSV already has (nothing to do).

## Counts
- 182 gate events: 44 not League/FA Cup (friendlies, county cups, tour matches: no CSV row), 104 figure spreads left empty or caveated, 12 not matched, 10 conflicts, 11 already equal, 1 filled.

## Conflicts (CSV kept; event figures all agree but differ from the filled cell)
| Event | CSV file | Date | Match | CSV | Event |
|---|---|---|---|---|---|
| press-1888-gate-derby-county-everton-1020 | results_1888-89.csv | 1888-10-20 | derby-county v everton | 2000 | 3000 |
| press-1888-gate-stoke-everton-1215 | results_1888-89.csv | 1888-12-15 | stoke v everton | 1500 | 2000 |
| press-1889-gate-wolverhampton-wanderers-everton-0916 | results_1889-90.csv | 1889-09-16 | wolverhampton-wanderers v everton | 2000 | 4000 |
| press-1889-gate-everton-wolverhampton-wanderers-0930 | results_1889-90.csv | 1889-09-30 | everton v wolverhampton-wanderers | 4000 | 8000 |
| press-1890-gate-everton-burnley-1227 | results_1890-91.csv | 1890-12-27 | everton v burnley | 8000 | 12000 |
| press-1891-gate-everton-notts-county-0103 | results_1890-91.csv | 1891-01-03 | everton v notts-county | 12000 | 11000 |
| press-1892-gate-newton-heath-everton-1019 | results_1892-93_first.csv | 1892-10-19 | newton-heath v everton | 4000 | 3000 |
| press-1891-gate-accrington-everton-0926 | results_1891-92.csv | 1891-09-26 | accrington v everton | 3500 | 6000 |
| press-1891-gate-derby-county-everton-1024 | results_1891-92.csv | 1891-10-24 | derby-county v everton | 6000 | 8000 |
| press-1891-gate-everton-wolverhampton-wanderers-1212 | results_1891-92.csv | 1891-12-12 | everton v wolverhampton-wanderers | 10000 | 2000 |

## Events not matched
- `press-1889-gate-stoke-everton-1111`: 0 rows on 1889-11-11 (league) fig 3000
- `press-1890-gate-everton-aston-villa-0106`: 0 rows on 1890-01-06 (league) fig 4000
- `press-1890-gate-west-bromwich-albion-everton-0324`: 0 rows on 1890-03-24 (league) fig 4000
- `press-1890-gate-west-bromwich-albion-everton-0908`: 0 rows on 1890-09-08 (league) fig 3000
- `press-1892-gate-everton-bolton-wanderers-0901`: 0 rows on 1892-09-01 (league) fig 10000
- `press-1892-gate-newton-heath-everton-0926`: 0 rows on 1892-09-26 (league) fig 5000
- `press-1893-gate-everton-notts-county-0114`: 0 rows on 1893-01-14 (league) fig 9000
- `press-1892-gate-everton-newton-heath-0315`: 0 rows on 1892-03-15 (league) fig 4000
- `press-1892-gate-nottingham-forest-everton-0324`: 0 rows on 1892-03-24 (league) fig 2000
- `press-1892-gate-burnley-everton-report-0412`: 0 rows on 1892-04-12 (league) fig 7000
- `press-1892-gate-everton-blackburn-rovers-smalley-benefit-0411`: 0 rows on 1892-04-11 (league) fig 3000
- `press-1892-gate-everton-bolton-wanderers-0418`: no figure printed
(Most are report-date or re-dated entries: the event day is not a CSV date for that pair; none were guessed by team pair alone.)

## Figure spreads left empty (League / FA Cup rows; printed figures disagree, or the note carries a caveat)
Format: event id (home v away, event date): distinct figures found; reason. Figures below 1,000 are receipts in pounds, not crowds.
- `press-1888-gate-everton-notts-county-0915` (everton v notts-county, 1888-09-15): [8000, 9000]; 9000 (Liverpool Mercury); 8000 (Athletic News)
- `press-1888-gate-aston-villa-everton-0922` (aston-villa v everton, 1888-09-22): [4000, 5000]; 4000 (Cricket and Football Field); 5000 (Liverpool Mercury)
- `press-1888-gate-bolton-wanderers-everton-0929` (bolton-wanderers v everton, 1888-09-29): [5000, 6000]; 5000 (Cricket and Football Field); 5000 (Liverpool Mercury); 6000 (Athletic News)
- `press-1888-gate-everton-aston-villa-1006` (everton v aston-villa, 1888-10-06): [10000, 12000]; 10000 (Cricket and Football Field); 12000 (Liverpool Mercury); 10000 (Birmingham Daily Post)
- `press-1888-gate-notts-county-everton-1013` (notts-county v everton, 1888-10-13): [3000, 4000]; 3000 (Lancashire Evening Post); 3000 (Cricket and Football Field); 4000 (Liverpool Mercury); 4000 (Athletic Ne
- `press-1888-gate-everton-derby-county-1027` (everton v derby-county, 1888-10-27): [5000, 8000]; 5000 (Cricket and Football Field); 8000 (Liverpool Mercury)
- `press-1888-gate-everton-bolton-wanderers-1103` (everton v bolton-wanderers, 1888-11-03): [6000, 8000]; 8000 (Cricket and Football Field); 6000 (Liverpool Mercury); 6000 (Athletic News)
- `press-1888-gate-everton-burnley-1124` (everton v burnley, 1888-11-24): [7000, 8000]; note caveat: may belong
- `press-1888-gate-west-bromwich-albion-everton-1201` (west-bromwich-albion v everton, 1888-12-01): [1500, 7000]; note caveat: conflict
- `press-1888-gate-preston-north-end-everton-1222` (preston-north-end v everton, 1888-12-22): [7000, 8000]; 8000 (Cricket and Football Field); 8000 (Birmingham Daily Post); 7000 (Athletic News)
- `press-1889-gate-everton-blackburn-rovers-0105` (everton v blackburn-rovers, 1889-01-05): [5000, 6000]; several figures in one quote: between 5,000 and 6,000
- `press-1889-gate-everton-stoke-0112` (everton v stoke, 1889-01-12): [6000, 7000]; 6000 (Cricket and Football Field); 7000 (Liverpool Courier); 6000 (Athletic News)
- `press-1889-gate-everton-preston-north-end-0119` (everton v preston-north-end, 1889-01-19): [14000, 15000]; 15000 (Cricket and Football Field); 15000 (Liverpool Courier); 14000 (Lancaster Gazette)
- `press-1889-gate-wolverhampton-wanderers-everton-0126` (wolverhampton-wanderers v everton, 1889-01-26): [200, 3000, 4000]; several figures in one quote: between 200 and 3000
- `press-1889-gate-everton-wolverhampton-wanderers-0209` (everton v wolverhampton-wanderers, 1889-02-09): [6000, 8000, 10000]; 6000 (Cricket and Football Field); 8000 (Athletic News); 10000 (Liverpool Courier)
- `press-1889-gate-everton-west-bromwich-albion-0223` (everton v west-bromwich-albion, 1889-02-23): [8000, 10000]; 8000 (Cricket and Football Field); 10000 (Liverpool Courier)
- `press-1889-gate-everton-blackburn-rovers-0330` (everton v blackburn-rovers, 1889-03-30): [6000, 7000]; 7000 (Cricket and Football Field); 6000 (Athletic News); 6000 (Liverpool Courier)
- `press-1889-gate-everton-blackburn-rovers-0907` (everton v blackburn-rovers, 1889-09-07): [12000, 14000]; 12000 (Cricket and Football Field); 14000 (Athletic News); 14000 (Liverpool Mercury)
- `press-1889-gate-everton-burnley-0914` (everton v burnley, 1889-09-14): [11000, 12000, 13000]; several figures in one quote: between 12,000 and 13,000 spectators
- `press-1889-gate-bolton-wanderers-everton-0921` (bolton-wanderers v everton, 1889-09-21): [4000, 5000, 6000]; several figures in one quote: not more than 4,000 or 5,000 spectators
- `press-1889-gate-everton-bolton-wanderers-0928` (everton v bolton-wanderers, 1889-09-28): [8000, 9000, 10000, 12000]; several figures in one quote: some 8,000 or 9,000
- `press-1889-gate-derby-county-everton-1005` (derby-county v everton, 1889-10-05): [3000, 5000]; 5000 (Liverpool Mercury); 3000 (Cricket and Football Field)
- `press-1889-gate-everton-accrington-1026` (everton v accrington, 1889-10-26): [9000, 10000]; 9000 (Cricket and Football Field); 10000 (Athletic News); 10000 (Liverpool Courier)
- `press-1889-gate-everton-stoke-1102` (everton v stoke, 1889-11-02): [10000, 12000]; 12000 (Cricket and Football Field); 10000 (Liverpool Mercury)
- `press-1889-gate-burnley-everton-1104` (burnley v everton, 1889-11-04): [2000]; note caveat: postponed
- `press-1889-gate-everton-preston-north-end-1116` (everton v preston-north-end, 1889-11-16): [450, 15000, 18000, 20000]; several figures in one quote: Some estimates gave 20,000, the writer judged 15,000 a liber
- `press-1889-gate-aston-villa-everton-1123` (aston-villa v everton, 1889-11-23): [5000]; partial/receipt figure: 5,000 spectators present at kick-off
- `press-1889-gate-everton-notts-county-1207` (everton v notts-county, 1889-12-07): [4000, 5000, 6000]; 5000 (Cricket and Football Field); 6000 (Liverpool Mercury); 6000 (Sheffield Independent); 4000 (Cricket and F
- `press-1889-gate-sheffield-united-everton-1209` (sheffield-united v everton, 1889-12-09): [1000]; partial/receipt figure: quite 1,000 present (at kick-off)
- `press-1889-gate-preston-north-end-everton-1221` (preston-north-end v everton, 1889-12-21): [6000, 7000]; 7000 (Cricket and Football Field); 6000 (Preston Herald); 7000 (Lancaster Gazette)
- `press-1889-gate-blackburn-rovers-everton-1228` (blackburn-rovers v everton, 1889-12-28): [10000, 12000, 13000]; 10000 (Cricket and Football Field); 12000 (Liverpool Courier); 13000 (Liverpool Mercury)
- `press-1890-gate-everton-sheffield-united-0109` (everton v sheffield-united, 1890-01-09): [5000, 8000]; 5000 (Sheffield Independent); 8000 (Liverpool Courier)
- `press-1890-gate-everton-derby-county-0118` (everton v derby-county, 1890-01-18): [8000, 9000, 10000]; several figures in one quote: eight or ten thousand people
- `press-1890-gate-burnley-everton-0208` (burnley v everton, 1890-02-08): [6000, 7000, 8000]; several figures in one quote: between 7000 and 8000 spectators
- `press-1890-gate-everton-west-bromwich-albion-0310` (everton v west-bromwich-albion, 1890-03-10): [10000]; note caveat: report date
- `press-1890-gate-everton-derby-county-0315` (everton v derby-county, 1890-03-15): [9000, 10000, 11000, 12000]; several figures in one quote: 11,000 or 12,000 spectators
- `press-1890-gate-everton-wolverhampton-wanderers-0915` (everton v wolverhampton-wanderers, 1890-09-15): [12000, 14000]; 14000 (Liverpool Mercury); 12000 (Athletic News)
- `press-1890-gate-bolton-wanderers-everton-0920` (bolton-wanderers v everton, 1890-09-20): [0, 12000, 14000, 15000]; 14000 (Lancashire Evening Post); 12000 (Liverpool Daily Post); 15000 (Birmingham Daily Post); 0 (Liverpool Mer
- `press-1890-gate-everton-derby-county-1004` (everton v derby-county, 1890-10-04): [9000, 10000, 12000]; 10000 (Lancashire Evening Post); 9000 (Athletic News); 12000 (Liverpool Courier)
- `press-1890-gate-aston-villa-everton-1011` (aston-villa v everton, 1890-10-11): [10000, 12000]; 12000 (Liverpool Mercury); 12000 (Athletic News); 10000 (Liverpool Courier)
- `press-1890-gate-everton-bolton-wanderers-1018` (everton v bolton-wanderers, 1890-10-18): [10000, 12000]; 12000 (Liverpool Mercury); 10000 (Liverpool Courier); 10000 (Athletic News); 12000 (Athletic News)
- `press-1890-gate-everton-west-bromwich-albion-1025` (everton v west-bromwich-albion, 1890-10-25): [7000, 8000, 9000]; 8000 (Lancashire Evening Post); 9000 (Liverpool Courier); 7000 (Athletic News); 8000 (Liverpool Mercury)
- `press-1890-gate-notts-county-everton-1101` (notts-county v everton, 1890-11-01): [10000, 13000, 14000]; several figures in one quote: estimated at from 13,000 to 14,000
- `press-1890-gate-blackburn-rovers-everton-1108` (blackburn-rovers v everton, 1890-11-08): [10000, 12000, 13000, 14000, 15000]; several figures in one quote: some ten or twelve thousand persons
- `press-1890-gate-sunderland-everton-1117` (sunderland v everton, 1890-11-17): [12000]; note caveat: report date
- `press-1890-gate-preston-north-end-everton-1124` (preston-north-end v everton, 1890-11-24): [12000, 15000]; note caveat: report date
- `press-1890-gate-everton-blackburn-rovers-1129` (everton v blackburn-rovers, 1890-11-29): [10000, 11000, 12000, 14000]; 10000 (Liverpool Courier); 12000 (Birmingham Daily Post); 14000 (Liverpool Mercury); 11000 (Lancashire Evening
- `press-1890-gate-wolverhampton-wanderers-everton-1206` (wolverhampton-wanderers v everton, 1890-12-06): [8000, 10000, 12000]; several figures in one quote: before 10,000 spectators (also 8,000 to 10,000)
- `press-1890-gate-derby-county-everton-1213` (derby-county v everton, 1890-12-13): [3000, 4000, 5000]; 5000 (Lancashire Evening Post); 4000 (Derby Daily Telegraph); 3000 (Liverpool Courier)
- `press-1890-gate-sunderland-everton-1220` (sunderland v everton, 1890-12-20): [7000, 8000, 12000]; note caveat: report date
- `press-1890-gate-everton-accrington-1226` (everton v accrington, 1890-12-26): [408, 14000]; partial/receipt figure: the gate was 408 pounds
- `press-1891-gate-everton-aston-villa-0102` (everton v aston-villa, 1891-01-02): [9000, 10000]; 10000 (Liverpool Mercury); 10000 (Liverpool Courier); 9000 (Athletic News)
- `press-1891-gate-everton-preston-north-end-0110` (everton v preston-north-end, 1891-01-10): [489, 14000, 15000, 16000]; partial/receipt figure: 489 pounds 15s gate
- `press-1891-gate-sunderland-everton-0117` (sunderland v everton, 1891-01-17): [416, 420]; partial/receipt figure: 416 pounds
- `press-1891-gate-burnley-everton-0314` (burnley v everton, 1891-03-14): [221, 8000, 9000, 10000]; several figures in one quote: 8,000 to 9,000 at kick-off, about 10,000 expected
- `press-1891-gate-everton-bootle-0902` (everton v bootle, 1891-09-02): [6000, 7000]; several figures in one quote: 6000 or 7000
- `press-1891-gate-west-bromwich-albion-everton-0905` (west-bromwich-albion v everton, 1891-09-05): [4000, 6000]; 6000 (Lancashire Evening Post); 6000 (Liverpool Football Echo); 4000 (Birmingham Daily Post); 4000 (Athletic N
- `press-1891-gate-everton-darwen-0908` (everton v darwen, 1891-09-08): [4000, 6000, 7000]; 7000 (Liverpool Mercury); 7000 (Lancashire Evening Post); 7000 (Daily Post); 6000 (Yorkshire Herald); 4000 (Bi
- `press-1891-gate-sunderland-everton-1003` (sunderland v everton, 1891-10-03): [10000, 12000]; 10000 (Athletic News); 10000 (Liverpool Mercury); 10000 (Liverpool Football Echo); 12000 (Shields Daily News)
- `press-1891-gate-everton-preston-north-end-1010` (everton v preston-north-end, 1891-10-10): [414, 16000, 18000]; several figures in one quote: 16,000 spectators (receipts 414 pounds)
- `press-1891-gate-preston-north-end-everton-1102` (preston-north-end v everton, 1891-11-02): [10000, 12000, 15000]; note caveat: report date
- `press-1891-gate-everton-west-bromwich-albion-1109` (everton v west-bromwich-albion, 1891-11-09): [9000, 10000, 12000, 16000]; note caveat: report date
- `press-1891-gate-darwen-everton-1114` (darwen v everton, 1891-11-14): [4000, 5000]; 5000 (Sporting Life); 4000 (Athletic News)
- `press-1891-gate-wolverhampton-wanderers-everton-1121` (wolverhampton-wanderers v everton, 1891-11-21): [7000, 8000]; 8000 (Athletic News); 7000 (Liverpool Mercury)
- `press-1892-gate-everton-nottingham-forest-0905` (everton v nottingham-forest, 1892-09-05): [329, 12000, 14000]; several figures in one quote: The gate realized 329 (about 14,000 including ticket holders
- `press-1892-gate-everton-sheffield-united-0905` (everton v sheffield-united, 1892-09-05): [6000]; note caveat: report date
- `press-1892-gate-aston-villa-everton-0910` (aston-villa v everton, 1892-09-10): [10000, 11000, 12000]; several figures in one quote: between 11,000 and 12,000
- `press-1892-gate-blackburn-rovers-everton-0917` (blackburn-rovers v everton, 1892-09-17): [9000, 10000]; 9000 (Lancashire Evening Post); 9000 (Cricket and Football Field); 10000 (Athletic News); 10000 (Liverpool Mer
- `press-1892-gate-everton-newton-heath-0924` (everton v newton-heath, 1892-09-24): [220, 9000, 10000, 12000]; several figures in one quote: 10,000 to 12,000
- `press-1892-gate-everton-sunderland-1015` (everton v sunderland, 1892-10-15): [547, 550, 560, 1400, 23000, 23240, 24640]; several figures in one quote: 23,240 adults and boys plus 1,400 tickets = 24,640; over 550
- `press-1892-gate-west-bromwich-albion-everton-1017` (west-bromwich-albion v everton, 1892-10-17): [4000, 5000]; note caveat: report date
- `press-1892-gate-everton-accrington-1022` (everton v accrington, 1892-10-22): [14000, 15000]; 14000 (Cricket and Football Field); 14000 (Lancashire Evening Post); 14000 (Liverpool Daily Post); 14000 (Athl
- `press-1892-gate-bolton-wanderers-everton-1029` (bolton-wanderers v everton, 1892-10-29): [6000, 7000]; 6000 (Cricket and Football Field); 6000 (Athletic News); 7000 (Liverpool Mercury); 7000 (Liverpool Daily Post)
- `press-1892-gate-everton-sheffield-wednesday-1126` (everton v sheffield-wednesday, 1892-11-26): [268, 12000, 14000, 15000, 16000]; several figures in one quote: 12,000 or 14,000, receipts 268 pounds
- `press-1892-gate-notts-county-everton-1217` (notts-county v everton, 1892-12-17): [8000, 10000]; 8000 (Liverpool Mercury); 10000 (Liverpool Daily Post)
- `press-1892-gate-everton-burnley-1224` (everton v burnley, 1892-12-24): [10000, 11000]; 10000 (Burnley Express); 11000 (Cricket and Football Field); 11000 (Liverpool Daily Post)
- `press-1893-gate-nottingham-forest-everton-0112` (nottingham-forest v everton, 1893-01-12): [2000, 5000]; 5000 (Athletic News); 5000 (Nottingham Evening Post); 2000 (Liverpool Mercury)
- `press-1893-gate-everton-west-bromwich-albion-0114` (everton v west-bromwich-albion, 1893-01-14): [12000, 14000]; 12000 (Cricket and Football Field); 14000 (Liverpool Daily Post); 12000 (Liverpool Mercury)
- `press-1893-gate-everton-west-bromwich-albion-0121` (everton v west-bromwich-albion, 1893-01-21): [570, 573, 20000, 22000, 25000]; partial/receipt figure: 573 pounds (28 Jan)
- `press-1893-gate-stoke-everton-0128` (stoke v everton, 1893-01-28): [1000, 4000, 5000]; 5000 (Liverpool Mercury); 5000 (Lancashire Evening Post); 4000 (Athletic News); 1000 (Cricket and Football Fie
- `press-1893-gate-derby-county-everton-0130` (derby-county v everton, 1893-01-30): [625]; partial/receipt figure: 625 pounds being taken (receipts)
- `press-1893-gate-everton-nottingham-forest-0204` (everton v nottingham-forest, 1893-02-04): [5000, 25000, 27000, 30000]; several figures in one quote: some 25,000 and 30,000 spectators
- `press-1893-gate-everton-preston-north-end-0211` (everton v preston-north-end, 1893-02-11): [735, 738, 25000, 28000, 30000]; several figures in one quote: 735 pounds 10s 9d (28,000 paid)
- `press-1893-gate-everton-sheffield-wednesday-0218` (everton v sheffield-wednesday, 1893-02-18): [662, 668, 24541, 25000, 26000, 30000]; partial/receipt figure: 668 pounds 8s 2d
- `press-1893-gate-accrington-everton-0225` (accrington v everton, 1893-02-25): [4000, 5000]; 4000 (Lancashire Evening Post); 5000 (Cricket and Football Field); 4000 (Liverpool Mercury); 5000 (Liverpool D
- `press-1893-gate-everton-preston-north-end-0304` (everton v preston-north-end, 1893-03-04): [340, 840]; partial/receipt figure: 340 pounds
- `press-1893-gate-preston-north-end-everton-0316` (preston-north-end v everton, 1893-03-16): [530]; partial/receipt figure: 530 pounds
- `press-1893-gate-preston-north-end-everton-0320` (preston-north-end v everton, 1893-03-20): [790, 28545]; partial/receipt figure: 790 pounds
- `press-1893-gate-everton-wolverhampton-wanderers-0325` (everton v wolverhampton-wanderers, 1893-03-25): [2500, 35000, 40000, 50000, 68210]; several figures in one quote: 40,000 to 50,000
- `press-1893-gate-everton-blackburn-rovers-0401` (everton v blackburn-rovers, 1893-04-01): [12000, 15000]; 15000 (Liverpool Mercury); 12000 (Yorkshire Herald); 12000 (Birmingham Daily Post)
- `press-1893-gate-burnley-everton-0408` (burnley v everton, 1893-04-08): [7000, 8000]; 8000 (Cricket and Football Field); 7000 (Liverpool Mercury); 8000 (Birmingham Daily Post)
- `press-1893-gate-everton-derby-county-0415` (everton v derby-county, 1893-04-15): [10000, 12000]; 10000 (Cricket and Football Field); 10000 (Liverpool Mercury); 12000 (Yorkshire Herald); 12000 (Liverpool Dail
- `press-1891-gate-everton-blackburn-rovers-0919` (everton v blackburn-rovers, 1891-09-19): [380, 12000, 14000, 15000, 16000]; partial/receipt figure: something like 380 pounds
- `press-1891-gate-bolton-wanderers-everton-1017` (bolton-wanderers v everton, 1891-10-17): [8000, 10000, 12000]; 10000 (Liverpool Mercury); 12000 (Daily Post); 8000 (Sporting Life, 19 Oct)
- `press-1891-gate-preston-north-end-everton-1031` (preston-north-end v everton, 1891-10-31): [12000]; note caveat: not settled
- `press-1891-gate-blackburn-rovers-everton-1205` (blackburn-rovers v everton, 1891-12-05): [5000, 6000, 7000]; 5000 (Lancashire Evening Post, 5 Dec); 7000 (Lloyd's Weekly, 6 Dec); 6000 (Liverpool Mercury, 7 Dec)
- `press-1891-gate-everton-sunderland-1225` (everton v sunderland, 1891-12-25): [13000, 16000]; 13000 (Liverpool Mercury, 26 Dec); 16000 (Sunderland Daily Echo)
- `press-1891-gate-aston-villa-everton-1228` (aston-villa v everton, 1891-12-28): [10000, 12000]; 12000 (Birmingham Daily Post, 29 Dec); 12000 (Liverpool Mercury, 29 Dec); 10000 (Manchester Courier, 29 Dec)
- `press-1892-gate-everton-burnley-0102` (everton v burnley, 1892-01-02): [4000, 8000]; 4000 (Cricket and Football Field); 8000 (Lancashire Evening Post); 8000 (Athletic News, 4 Jan); 8000 (Burnley 
- `press-1892-gate-notts-county-everton-0109` (notts-county v everton, 1892-01-09): [4000, 6000]; 4000 (Lancashire Evening Post, 9 Jan); 4000 (Nottingham Evening Post, 9 Jan); 4000 (Yorkshire Herald, 11 Jan);
- `press-1892-gate-everton-burnley-fa-cup-0116` (everton v burnley, 1892-01-16): [6000, 7000, 8000]; several figures in one quote: would not number more than 6,000 or 7,000
- `press-1892-gate-everton-burnley-fa-cup-replay-0123` (everton v burnley, 1892-01-23): [265, 9000, 10000, 11000, 12000]; partial/receipt figure: the total receipts amounting to 265 pounds
- `press-1892-gate-burnley-everton-0213` (burnley v everton, 1892-02-13): [7000, 8000]; 8000 (Liverpool Mercury); 7000 (Cricket and Football Field and Lancashire Evening Post); 8000 (Burnley Express
- `press-1892-gate-everton-stoke-0305` (everton v stoke, 1892-03-05): [6000, 7000]; 7000 (Lancashire Evening Post, 5 Mar); 7000 (Liverpool Mercury, 7 Mar); 6000 (Athletic News, 7 Mar); 6000 (Cri

Single-figure events held back only by a caveat in the note (report date of a postponed match, crowd at kick-off, "not settled"): `press-1889-gate-burnley-everton-1104`, `press-1889-gate-aston-villa-everton-1123`, `press-1889-gate-sheffield-united-everton-1209`, `press-1890-gate-everton-west-bromwich-albion-0310`, `press-1890-gate-sunderland-everton-1117`, `press-1892-gate-everton-sheffield-united-0905`, `press-1893-gate-derby-county-everton-0130`, `press-1893-gate-preston-north-end-everton-0316`, `press-1891-gate-preston-north-end-everton-1031`.

## Skipped (not League/FA Cup: no CSV row)
`press-1891-gate-queens-park-everton-0914`, `press-1891-gate-everton-canadians-0915`, `press-1891-gate-everton-nottingham-forest-0921`, `press-1891-gate-everton-nottingham-forest-1219`, `press-1891-gate-everton-glasgow-thistle-1226`, `press-1892-gate-everton-kilmarnock-0101`, `press-1892-gate-bolton-wanderers-everton-friendly-0130`, `press-1892-gate-stoke-everton-benefit-0201`, `press-1892-gate-everton-bootle-lancashire-cup-0220`, `press-1892-gate-everton-sheffield-united-friendly-0227`, `press-1892-gate-everton-theatricals-charity-0225`, `press-1892-gate-grimsby-town-everton-0301`, `press-1892-gate-sheffield-united-everton-0229`, `press-1892-gate-royal-arsenal-everton-0326`, `press-1892-gate-chatham-everton-0328`, `press-1892-gate-millwall-athletic-everton-0329`, `press-1892-gate-kettering-everton-0330`, `press-1892-gate-everton-glasgow-rangers-0402`, `press-1892-gate-everton-west-bromwich-albion-friendly-0406`, `press-1892-gate-everton-bury-lancashire-cup-semi-0409`, `press-1892-gate-everton-bootle-liverpool-senior-cup-0412`, `press-1892-gate-everton-sunderland-friendly-0425`, `press-1892-gate-everton-southport-central-liverpool-cup-final-0426`, `press-1892-gate-everton-burton-swifts-0430`, `press-1892-gate-everton-burton-swifts-0502`, `press-1892-gate-wrexham-everton-0507`, `press-1889-gate-newton-heath-everton-0502`, `press-1889-gate-everton-notts-rangers-bolton-0506`, `press-1889-gate-ulster-everton-0511`, `press-1889-gate-everton-darwen-0520`, `press-1889-gate-everton-preston-north-end-0521`, `press-1889-gate-everton-accrington-0525`, `press-1890-gate-everton-notts-county-0502`, `press-1890-gate-everton-darwen-0503`, `press-1890-gate-sunderland-albion-everton-0510`, `press-1890-gate-everton-burnley-0512`, `press-1890-gate-everton-sunderland-albion-0517`, `press-1890-gate-everton-bolton-wanderers-0521`, `press-1890-gate-everton-birmingham-st-georges-0524`, `press-1890-gate-everton-bootle-0526`, `press-1891-gate-everton-blackburn-rovers-0501`, `press-1891-gate-everton-paisley-abercorn-0504`, `press-1891-gate-everton-moss-end-swifts-0511`, `press-1893-gate-everton-sunderland-friendly-0501`

## Fold (R-478, 2026-12-03)
- `incoming/R-478/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
