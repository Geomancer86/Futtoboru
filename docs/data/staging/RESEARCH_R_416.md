# R-416 (1888-93 FACTS, D57): Blue Correspondent full read, floors for CAL-E

## What the pages are
The Blue Correspondent monthly pages (`bluecorrespondent.co.uk/<season>/<month><year>.html`, 100,000-character offsets, fetch tool only)
transcribe the Liverpool papers (Mercury, Courier, Daily Post, Echo, Football Echo) plus Athletic News, Cricket and Football Field, Lancashire
Evening Post, Sporting Life and many away-town papers, but **only for Everton's matches** (League, Cup, friendlies, Combination, reserves).
The brief's hope that they report every club's League matches is wrong: R-412 saw the same. League incidents in matches not played by Everton
are not on these pages, so every count below is a floor of Everton matches (about 22-26 League games a season plus Cup ties).
Page lengths (characters): 1888-89 Sep 207833, Oct 237864, Nov 156720, Dec 176419, Jan 156391, Feb 130244, Mar 145568, Apr 176883, May 119099;
1889-90 Sep 245041, Oct 175310, Nov 274790, Dec 254128, Jan 139014, Feb 135665, Mar 163715, Apr 177153, May 127137; 1890-91 Sep 190363, Oct 202259,
Nov 185217, Dec 236831, Jan 232869, Feb 184495, Mar 191419, Apr 193151; 1891-92 Sep 424033, Oct 405370, Nov 169830; 1892-93 Sep 381337, Oct 395551,
Nov 240690, Dec 355370, Jan 387133, Feb 423840, Mar 298871, Apr 259328.

## Months read (R-412/R-386/R-388 chunks re-read where they did not cover gates)
- 1888-89: Sep-Apr in full; May 0-100k (nothing).
- 1889-90: Sep-Apr in full; May 0-100k.
- 1890-91: Sep-Apr in full (Oct 200000-202259 and Mar/Apr tails covered by the second chunk); May not read.
- 1891-92: **partial**: Sep 0-200k of 424033, Oct 0-200k of 405370, Nov 0-170k (full). Dec 1891-Apr 1892 and the rest of Sep/Oct not re-read
  (R-386 read those Everton pages for penalties; gates, weather and rulings of 1891-92 are NOT covered).
- 1892-93: Sep (100k-end; 0-100k by R-412), Oct 200k-end, Nov 200k-end, Dec 200k-end, Jan, Feb, Mar, Apr in full; May not read.

## Counts (events in `era/events.json`, all newsOnly, confidence unverified)
| Season | gates (League/Cup match, figures as printed) | penalty events | sendings-off | weather/postponement/abandonment | League rulings |
|---|---|---|---|---|---|
| 1888-89 | 21 | 1 (pre-law word) | 0 | 2 (Stoke 15 Dec darkness; Blackburn 5 Jan fog/frost) | 2 (Dick complaint; Blackburn replay) |
| 1889-90 | 27 | 1 (pre-law word) | 0 new (Parry, Doyle, Wykes already staged) | 6 | 1 (players moving between clubs) |
| 1890-91 | 23 | 2 (pre-law word) | 0 (Brandon/Doyle 'ordered off' to file irons: not dismissals) | 0 new (frost/fog events already staged) | 1 (Groves, 'the Council') |
| 1891-92 | 10 (partial read) | 0 new | 0 | 0 new (Darwen 8 Sep darkness inside the gate row) | 0 |
| 1892-93 | 33 | 5 (28 Jan Holt missed; 12 Jan McInnes; 17 Dec two to Notts; 29 Oct Geary missed (conflict); 23 Jan Cup, WBA) | 0 | 3 | 1 (Emergency Committee replay order) |

Floors for CAL-E, Everton matches only, adding what R-412 already staged:
- Sendings-off in League matches printed on these pages: 1888-89 0, 1889-90 2 (Parry; Doyle and Wykes at Wolves, three men), 1890-91 0, 1891-92 0, 1892-93 1 (Ted Evans, Stoke).
- Penalty kicks 1892-93, League plus Cup, Everton matches: Geary missed 29 Oct or 5 Nov (see conflict), Geary missed 24 Dec (Burnley), Holt missed 28 Jan (Stoke),
  Kelso scored 18 Feb (Cup) and 25 Feb (Accrington), McInnes 12 Jan (Forest, sources differ), two to Notts 17 Dec (unnamed), one to WBA in the Cup (unnamed):
  at least 8 awards in Everton League and Cup matches 1892-93, 3 scored of 6 with a known outcome. 1891-92 stays at the R-386 floor (4 Everton matches with a penalty).
- Pre-law 'penalty' wording (1888-91): the press used 'penalty' and 'penalty kick' for free kicks near goal before the 1891 law (Howarth 1888, Notts 'two successful penalties' Dec 1889,
  Preston Nov 1890, Burnley Dec 1890). These are not counted as penalty kicks.
- Weather stops printed: League matches shortened or stopped in Everton games 1888-93: Stoke 15 Dec 1888 (darkness, 15 min early), Blackburn 5 Jan 1889 (35 min each way,
  frost/fog, later replayed by order), Villa 6 Jan 1890 (35 each way, rain), Newton Heath 26 Sep 1892 (darkness, 15-16 min early, replayed by order). Postponed or abandoned
  for weather: Burnley 8 Oct 1889 and 14 Dec 1889 (rain, mist; competition not stated), Burnley postponed by fog before 8 Feb 1890. No printed League frost postponement 1890-91 besides the staged ones.
- League rulings with bodies named: Notts v Dick complaint (committee, Nov 1888); replay of Blackburn 5 Jan (Apr 1889); consent rule (Jan 1890); Emergency Committee replay order (Oct 1892).

## Attendances
The 139 events include 114 gate rows, one per match, with every figure as printed and its newspaper (figures often differ by 2:1 between papers, e.g. Everton v Preston 16 Nov 1889: 'nearer 18,000'
Field, 'very near 20,000' Mercury; a writer judged 15,000 liberal). Receipt sums (pounds) are given where printed. Dates are the match day where the extract names it, otherwise the report date (the note says so).
Gates for the Cup final 25 Mar 1893 (2,500 pounds, 40,000 to 50,000) and the FA Cup semi-final tie at Bramall Lane (840 v 340 pounds, conflict as printed) are staged too.

## Conflicts and unsure (for the PM)
- Geary's missed penalty at Bolton: R-412 staged 5 Nov 1892 (Field, Evening Post); the Mercury of 31 Oct 1892 headed 'BOLTON WANDERERS 4 EVERTON 1' says 'Fred Geary missed a penalty kick' for the Saturday 29 Oct match, same referee (Lewis). One is probably a wrong date; both staged, flagged.
- 22 Sep 1888 crowd: extracts file it under Everton v Aston Villa, the caution item names Aston Villa v Everton; staged as Aston Villa v Everton.
- Sunderland v Everton crowds are printed under 15/17 Nov 1890 and 20 Dec 1890; home side not certain.
- Everton 1892 Sep 'v Bolton Thursday 1 Sep' and 'v Sheffield United 5 Sep': League status inferred from position, flagged in the notes.
- The gate dates marked 'report date' are not match days.
- Page extractor (fetch tool) summarises each chunk; no page text was copied, every quote is the tool's quote of a short phrase.

## Gaps and next
1. 1891-92 Sep 200k-end, Oct 200k-end, Dec-Apr 1892 for gates, weather, rulings (about 25 chunks); May of every season (League AGM, last gates).
2. A live source for League matches that Everton did not play (all clubs): the Blue Correspondent has none.
3. R-412 gaps: Notts Forest v Everton 12 Jan 1893 'penalty' resolved here (McInnes, sources differ); WBA v Everton 17 Oct 1892 'free-kick as a penalty to Robertson' stays unclear.

## Fold (R-416, 2026-12-03)
- `incoming/R-416/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 139 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
