# R-428: FA Cup qualifying rounds 1888-89, 1890-91, 1891-92, 1892-93

Files: `docs/data/facup_1888-89.csv`, `facup_1890-91.csv`, `facup_1891-92.csv`, `facup_1892-93.csv` (Q rows added at the top; existing proper-round rows unchanged).

## Rows added
| Season | Rows | Source |
|---|---|---|
| 1888-89 | 130 | Wikipedia "1888-89 FA Cup qualifying rounds" |
| 1890-91 | 133 | Wikipedia "1890-91 FA Cup qualifying rounds" |
| 1891-92 | 140 | Wikipedia "1891-92 FA Cup qualifying rounds" |
| 1892-93 | 161 | stevesfootballstats.uk/fa_cup_1892-93.html (Wikipedia has no qualifying page for 1892-93: red link) |

## Conventions
- Round codes: Q0 preliminary (1890-91, 1892-93), Q1..Q4, replays Q1r..Q4r, second replays Q1r2, Q3r2, Q4r2 (as R3r2). Blank goals = walkover or scratching (as the 1888-89 R1r row).
- Source column = page URL plus a note (void, disqualified, walkover, replay of...). The CSV has no winner column; bold marks were used only to cross-check.
- Pages were read through the fetch tool's page summary; scores and home/away order are as printed there. Where a page note said "disqualified", the printed score is kept.
- `tools/data/results_csv_to_json.py` now skips rows with round Q*, so core `results.json` (1888-89) stays unchanged (core is frozen to 15 Dec); `--check` is green. DriftMetrics ranks Q* as 0, so cup reach is unaffected.

## Checks and exceptions (R1 entrants vs qualifying)
- 1888-89, 1890-91, 1892-93: the 10 Q4 winners are exactly the 10 non-exempt R1 entrants; the other 22 R1 clubs never appear in Q rows.
- 1891-92: Q4 Casuals 1-2 Chatham, Chatham disqualified (page note); Casuals is the R1 entrant. Chatham is the only Q4 score-winner not in R1.
- 1889-90 (already staged) also checks 10 of 10.

## Anomalies kept as printed
- 1888-89: Q1 replay and second-replay dates are printed 1889 on the page; written as 1888 (page order is Oct 1888). Sunderland v Newcastle East End Q3 is dated 10 Nov (page: "as printed"). Walkover rows with no date given are left blank: Cleethorpes Town v Netherfield (Q2), Cliftonville v Liverpool Stanley (Q3), Grimsby Town v Gainsborough Trinity and Sunderland Albion v Sunderland (Q4). Chester v Over Wanderers (Q2) is printed although Over Wanderers was disqualified in Q1.
- 1890-91: Hurworth 0-14 Stockton and Reading 0-2 Ipswich Town: the summary said the page prints the score for the winner; kept in column order. Disqualification notes: Burton Swifts v Sheffield United, Newark v Beeston, Great Bridge Unity v Kidderminster, Middlesbrough v Darlington, Wednesbury Old Athletic v Small Heath.
- 1891-92: Southampton St Mary's 7-0 Reading (Q2) and Royton v Halliwell (Q1) "home team disqualified" as printed. Q3 Stockton v Middlesbrough Ironopolis 1-1 twice, second replay 2-5.
- 1892-93: Stockton v Whitby: page prints 0-0 and "Whitby scratched", row is a walkover with blank goals. Higher Walton v Ashton-under-Lyne replay walkover: team order and date not printed (order as listed). Gainsborough Trinity v Chesterfield Town: void tie and replay both print 4-2. Stockport County v Halliwell: void 4-0, replay 4-2 aet. Kilnhurst and Rotherham Town dated 22 Oct, Newark 27 Oct, as printed.
- Not read: no free FA record found. Fetch summaries may have lost bold/footnote detail; a second source per round is a next batch.

## Id decisions
- Mapped to staged ids: Attercliffe attercliffe-fc, Beeston beeston-fc-nottinghamshire, Chatham chatham-town (the 1889-90 CSV uses `chatham`, not a staged id; left), Over Wanderers winsford-united (nameHistory; 1889-90 CSV uses slug `over-wanderers`), Schorne College schorne-college-fc, Whitburn whitburn-fc-england, Kettering/Kettering Town kettering, Matlock/Matlock Town matlock-town, Millwall Rovers/Athletic millwall-athletic, Southampton St Mary's southampton, Linfield Athletic linfield, Walsall Town Swifts walsall, Wrexham AFC wrexham, Sheffield Heeley heeley, Derby St Luke/St Luke's derby-st-lukes, 93rd Highland Regiment 93rd-highland-regiment, Windsor Phoenix/Phoenix Athletic windsor-phoenix-athletic, Old Cranleighans/Cranleighians old-cranleighans (spelling variants).
- Unsure pairs left as separate slugs: flint (Flint Town United flint-town-united-fc?), wolverton (Wolverton L&NWR?), thorpe v norwich-thorpe, chesham v chesham-generals, grantham v grantham-town v grantham-rovers, scarborough (staged, 1879 club) v scarborough-rangers, sheffield (Sheffield FC? not staged).

## Clubs with no staged/core record (slug of the printed name)
1st-highland-light-infantry, 1st-sherwood-foresters, 2nd-west-kent-regiment, ashford-united, ashton-under-lyne, astley-bridge, aston-shakespeare, barnard-castle-athletic, barnton-rovers, basford-rovers, bath-city, beeston-st-johns, bishop-auckland-church-institute, blyth, boston, bristol-st-george, buxton, carlisle, chesham, chesham-generals, chester-st-oswalds, city-ramblers, cleethorpes-town, clifton, clifton-association, clinton, clitheroe, crouch-end, crystal-palace-school-of-engineering, darlington-st-hildas, darlington-west-end, denton, derby-st-lukes, dulwich, ecclesfield, eckington-works, erith, fairfield, finedon-revellers, flint, folkestone, gedling-grove, grantham, grantham-town, gravesend, greenhalghs, hartford-st-johns, hednesford-town, hendon, hereford, hitchin, horncastle, hurst, hurworth, ironbridge, irwell-springs, jardines, langley-green-victoria, langley-mill-rangers, leadgate-park, leeds-albion, leys-recreation, liverpool-caledonians, liverpool-stanley, loftus, lyndhurst, maidstone, mellors, mickley, morpeth-harriers, mossbay-exchange, nantwich, netherfield, newark, newbury, north-meols, norwich-thorpe, old-cranleighans, old-foresters, old-harrovians, old-hill-wanderers, owlerton, park-grange, polytechnic, poole, prescot, rawtenstall, redcar, rendel, rhosllanerchrugog, riddings, rochester, rotherham-swifts, rothwell, royal-engineers, royton, rushden, scarborough-rangers, seaham-harbour, sheffield, somerset-rovers, spennymoor, stourbridge, sunderland-olympic, surbiton-hill, sutton-town-afc, thorpe, tow-law, vale-of-llangollen, wakefield, walkley, wellingborough-town, west-hartlepool-ner, west-hartlepool-rovers, whitby, willington-athletic, windsor-phoenix-athletic, wolverton

## Next
1. A second source for the qualifying rounds (club histories, FA Cup archive pages) to confirm winner marks and the 1892-93 void/replay entries.
2. Club records for slug clubs that played several ties (Chester St Oswalds, Buxton, Ecclesfield, Boston, Newark, Jardines, Owlerton, Hurworth, Loftus, Rendel, Clifton).
3. Fix the 1889-90 ids `chatham` and `over-wanderers`.

## Fold (R-428, 2026-12-03)
- `incoming/R-428/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
