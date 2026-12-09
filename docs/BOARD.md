# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**D70 (producer, 5 Dec): scale lanes down when the Jenkins queue fills; no standalone test/soak/calibration cards; visible QoL, features, UI/UX, seasons, countries, clubs, rules first. Windows Soak is manual only.**

**Notice to both PMs (2026-12-05 evening, WS PM): D69 — there is no feature freeze** (producer: "We do not have a feature freeze, we need to keep pushing new features, QoL and content"). The D57 freezes (12/20 Dec) and the 9 Dec lever wait are void, so keep pulling feature, QoL and content cards every day. Tags ship whatever develop holds (D68). Season 3 (1890-91) and Season 2.5 are merged; Season 4 (1891-92) is half done. New Game has eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26). A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| TB-05..TB-12 | WS, gaffer session (D90/D91 tactics board; producer 9 Dec) | ws/TB-xx | 2026-12-09 |
| ENG-AI65 + TAC66-DSN + TAC66-01 + SUCC-04..18 | WS | 2026-12-08 | FUT-05 F12 AI 1965 shapes on ECS (works, test only); modern tactics design + fullBacks ECS bug (D31); D83 succession build cards |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| TS-02a/b (B3 next v2; 5.4b): a - August First XI v Reserves trial match, up to 4 trialists, AI too (Opus); b - 1889+ gate (~£19, placeholder) + paper line per trialist | BOOK3PRO | `b3/TS-02a` | 2026-12-07 |
| FIX-ALLIANCE-AM (D31: amateur old-boys/university/gentlemen clubs - Old Brightonians, Oxford University, Corinthians - elected into the 1889 Football Alliance in the parity career) | BOOK3PRO | `b3/FIX-ALLIANCE-AM` | 2026-12-08 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
**Producer 6 Dec: B3 runs a polish round like the Season 2.5 patch (fixes, QoL, features, UI/UX) and fleshes out the ECS
engine and the match graphics; WS runs the 1965 start (START_1965.md).** WS never takes a card from this list; whoever
merges a card deletes its row (CLAUDE.md "Before you start"). Old rows ECO-16, CONT-01+03, TRF-14/15/17/18, W65-14,
MGR-12, C2-15 were already merged by WS (`b3/ECO-16` duplicates `ws/ECO-16`: drop it). Sources: the 1965 review gaps
(open bugs, QoL, UI/UX per area) and MATCH_VIEWER_PLAN / MATCH_ERA_ATMOSPHERE. Numbers are `placeholder` (D30); every
screen card adds a headless layout test (D46). B3 cuts more POL/VIEW/ENG cards from what it finds and adds them here.
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|

## B3 research: Argentina 1965 and after (producer 2026-12-09)
Producer: BOOK3PRO helps the research track as much as it can, on **Argentina 1965-66 and the seasons after**, beside its 3 code lanes.
How: each batch runs the lane brief of `docs/data/staging/PLAN.md` unchanged, on branch `b3/R-<id>`, writing ONLY in `docs/data/staging/incoming/<id>/`.
The B3 PM copies the finished branch's `incoming/<id>/` folder onto `research` as one commit (`git checkout origin/b3/R-<id> -- docs/data/staging/incoming/<id>`; never a branch merge: lanes branch from develop), no fold; the WS research PM folds it and records it in PLAN.md, which stays WS's file.
WS research PM: add these ids to the PLAN.md queue as `running (B3)`, and hand B3 any Argentina batch you would rather it took (log line).

| Id | Batch | Status | Branch |
|---|---|---|---|
| RB3-ARG66SQ | Primera 1966 (20 clubs) squads and men: line-ups and squad lists (RSSSF, es Wikipedia season and club pages, national-football-teams club pages), ids reused, births via Wikidata | merged (research 39f3ce865) | AFA 1966 chronicle PDF: 20 clubs, 536 line-up entries, 237 new men (217 on 1865), 299 reused; needs develop's ARG65-LINEUP-DATA men on research before the fold; 68 unsure pairs in RESEARCH.md |
| RB3-ARG67R | Metropolitano 1967 and 1968: tables and results (RSSSF), Nacional 1968 results, champions, relegation by promedios | merged (research 531f4d805) | 22+22 Metro tables, 484 Metro results + 6 finals, Nacional 1968 (16, 120 + 3-way decider), Promocional 1967-68, Reclasificatorio 1967-68; all tables re-sum; single source RSSSF; provisional ids huracan-cnq / atletico-de-la-juventud |
| RB3-ARG69R | Metropolitano and Nacional 1969-72: tables and results, Regional qualifiers' results | merged (research 9dd7d74a5) | 9fdcf18a9: Metro/Nacional/Petit/Reclasificatorio/Regional 1969-72, 52 files, 19/20 tables re-sum (1969 Nacional Union 10 vs 12 kept as printed), 51 -ar-unresolved Regional clubs |
| RB3-ARG67SQ | Primera 1967-68 squads and men (the Metropolitano clubs), ids reused | merged (research 65c93b9f2) | AFA 1967 + 1968 chronicle PDFs: 32 clubs a year, 813 + 905 entries, 1226 new men (170 Wikidata births), 84 reused; 130 unsure same-name pairs in RESEARCH.md; San Martin Mendoza 67, Huracan Corrientes 68, Huracan Ing. White 68 not staged |
| RB3-ARG65CD | Primera C and D 1965-66: results where printed, squads where printed | merged (research 1d2ba798f) | es Wikipedia: C 1965+66 306+306 results, D 1965 228 + playoff 3, D 1966 248; D zone tables; re-sum = develop's C/D tables; 6 GP-PP awards without score; C 1965 Reducido winner not printed |
| RB3-ARG66B | Primera B 1967-72 (+ check of develop's 1966 B files): club lists, tables, results, promotion (RSSSF second-level sections) | merged (research 85b918764) | RSSSF arg2-66..72: 17 tables, 1,821 results 1967-72 + 1966 dates overlay/promedios/playoff; 13/17 re-sum (4 printed-table faults noted); develop 1966 B Tigre v Central Cordoba 10 Dec: RSSSF 1-1 vs es Wikipedia 3-0 |
| RB3-ARG67F | finals and deciders 1967-68: scorers, line-ups, referees (RSSSF arg67/arg68); es Wikipedia season pages as second source (attendances, venues); resolve Huracan (CNQ) and Atletico de la Juventud via argint67/68 | merged (research 8e277fc19) | 28 finals/deciders (12 both XIs, 5 verified), 62 men (26 sourced births), 48 new clubs, 53/53 unresolved ids resolved; fold after RB3-ARG66SQ (15 of its men) |
| RB3-ARG67CD | Primera C and D 1967-72: tables, results, promotion (es Wikipedia season articles, RSSSF arg2/arg3 pages; same shapes as RB3-ARG65CD) | merged (research 77138884d) | es Wikipedia: C 2,070 results + 26 tables, D 16 tables + brackets (no D results printed), movements, participants; printed-table faults noted; 6 -ar-unresolved clubs; Talleres RE id duplicate in staging |
| RB3-ARG65SC | top scorers and referees 1965-72, all four levels, as printed (RSSSF + es Wikipedia) | merged (research 3dd23c27a) | 943 scorer rows (Primera 787, B 108, C 48), referees for 3,683 Primera matches, 220 men (50 referees); RSSSF B 1967-70 rows came via fetch summary: re-check before promotion; validator re-run pending (B3 PM) |
| RB3-ARG69SQ | Primera squads and men 1969-70 (Metro + Nacional clubs), ids reused, AFA chronicle PDFs first | merged (research 65a373837) | AFA 1969 + 1970 chronicle PDFs: 27 clubs a year, 711 + 762 entries, 482 new men (no births: es Wikipedia/Wikidata 429), 555 reused; 308 unsure pairs; validator 638 unknown-person = 413 ids from 66SQ/67F/67SQ (fold those first) |
| RB3-ARG67SQ2 | 1967-68 follow-up: the 3 clubs RB3-ARG67SQ left out (San Martin Mendoza 67, Huracan Corrientes 68, Huracan Ingeniero White 68, using RB3-ARG67F's club ids) + Primera B 1967-68 line-ups from the same AFA chronicle PDFs where printed | merged (research 61a385b67) | 3 clubs, 68 entries, 63 new men (Sa 1945 the only birth); no Primera B chronicles exist on the site; validator 5 errors = refs into 67SQ/67F (fold those first) |
| RB3-ARG71SQ | Primera squads and men 1971-72 (Metro + Nacional clubs) from the AFA chronicle PDFs, same method as RB3-ARG69SQ | merged (research b7f28e2fe) | AFA 1971 + 1972 chronicles: 28 + 26 clubs, 973 + 684 entries, 600 new men, 631 reused; 375 unsure pairs; validator 779 unknown-person = research-only ids (fold after 69SQ) |
| RB3-ARGBIRTH | births for the 1865-placeholder men of RB3-ARG66SQ/67SQ/69SQ, most-used first (es Wikipedia -> Wikidata, honouring 429s) | merged (research 69d56d84c) | 33 births / 201 tried (Wikidata api 429s, ~1/min); covered only 66SQ/69SQ/67F (735 men), missed 67SQ/67SQ2/71SQ/65SC |
| RB3-ARG73R | Metropolitano and Nacional 1973-76: tables, results, finals, relegation, Regional qualifiers (RSSSF raw HTML, same shapes as RB3-ARG69R) | merged (research 525385799) | 2,789 results, 28 tables (24 printed re-sum, 1973 computed), qualifiers; champions Huracan/Rosario C. 73, Newells/San Lorenzo 74, River 75 x2, Boca 76 x2; 84 -ar-unresolved Regional clubs; 1973 Tucuman derby printed twice |
| RB3-ARG73B | Primera B 1973-76: tables, results, promotion/relegation (RSSSF arg2-73..76 raw HTML, same shapes as RB3-ARG66B) | merged (research 23e114742) | RSSSF arg2-73..76: 1,524 results, 24 tables (re-sum; printed faults noted), playoffs, promotion tournaments, 22 movements; 1 unresolved (Deportivo Armenio) |
| RB3-ARG73CL | resolve the 84 -ar-unresolved Regional/Nacional guest clubs of RB3-ARG73R (es Wikipedia club pages, RSSSF argint73..76), same file shape as RB3-ARG67F's club_resolutions | merged (research 950069145) | 84/84 resolved: 83 new (38 sourced, 45 stubs from Torneo Regional tables), 1 fold; 8 town corrections to 73R; validator 0 errors; fold before 77CL |
| RB3-ARG73CD | Primera C and D 1973-76: tables, results, promotion (es Wikipedia season articles + RSSSF arg3/arg4 pages; same shapes as RB3-ARG67CD) | merged (research 3f0b0ee47) | es Wikipedia: C 1,428 results + 7 tables (2 printed faults), D 12 tables + 2 playoffs (no D results anywhere); RSSSF 1976 agrees; 7 new -ar-unresolved |
| RB3-ARG77R | Metropolitano and Nacional 1977-80: tables, results, finals, relegation, Regional qualifiers (RSSSF raw HTML, same shapes as RB3-ARG73R) | merged (research 8b5e8821e) | 2,948 results, 42 tables (re-sum; Huracan 1978 +1 printed; 1980 Metro/Nacional computed), 46 qualifiers; champions Metro River 77/79/80 + Quilmes 78, Nacional Independiente 77/78, River 79, Rosario C. 80; 120 -ar-unresolved |
| RB3-ARG77B | Primera B 1977-80: tables, results, promotion/relegation (RSSSF arg2-77..80 raw HTML, same shapes as RB3-ARG73B) | merged (research f66a4ef58) | 1,334 results, 4 tables, 2 playoffs, 27 movements; 1977/79/80 re-sum exact, 1978 differs by 3 later point awards + 2 unexplained GF/GA |
| RB3-ARG77CL | resolve the 120 -ar-unresolved clubs of RB3-ARG77R (Nacional guests first), same shapes as RB3-ARG73CL | merged (research 0dd74bf4f) | 120/120 resolved: 34 shared with 73CL, 85 new (25 sourced, 60 stubs), 1 fold; 8 unsure pairs; validator 0 errors; fold after 73CL |
| RB3-ARGBIRTH2 | births for the remaining ~2,640 placeholder men of all B3 incoming people files (65SC 220, 66SQ 217, 67F 36, 67SQ 1056, 67SQ2 63, 69SQ 482, 71SQ 600, minus ARGBIRTH's 201): one Wikidata SPARQL query per club and year (P54 with dates), 429s honoured | merged (research 420a17ca0) | 199 births / 2,364 tried (95 medium, 104 low), 8 conflicts, 16 two-id pairs; Wikidata ceiling reached (few 1965-72 men, almost none for interior/second-tier clubs) |
| RB3-ARG77CD | Primera C and D 1977-80: tables, results, promotion (es Wikipedia season articles + RSSSF; same shapes as RB3-ARG73CD) | merged (research d2ed89e00) | es Wikipedia: C 1,483 + D 1,475 results, 19 table files, movements, participants (+capacity column); printed faults noted; D 1978 final round 16 PP-PP without scores; 4 new -ar-unresolved |
| RB3-ARG81R | Metropolitano and Nacional 1981-84: tables, results, finals, relegation (promedios), Regional qualifiers (RSSSF raw HTML, same shapes as RB3-ARG77R) | merged (research 8fd776f7d) | 3,315 results, 463 table rows (printed re-sum bar noted faults; 1981/1983 tables computed), 53 qualifiers, 1984 relegation averages; 183 -ar-unresolved (137 new); 49 Regional table rows contradict their results (kept) |
| RB3-ARG81B | Primera B 1981-84: tables, results, promotion/relegation (RSSSF arg2-81..84 raw HTML, same shapes as RB3-ARG77B) | merged (research d3837cbba) | 1,848 league results (22 clubs x 42 rounds a year), 45 playoff rows, promedios 1983-84, 32 movements; 1984 re-sums exact, other years differ by awards/suspensions/unexplained printed faults (noted) |
| RB3-ARG81CL | resolve the 137 new -ar-unresolved clubs of RB3-ARG81R (Nacional guests first); reuse RB3-ARG73CL/77CL ids | merged (research d2d180b4c) | 183 ids: 51 shared (73CL/77CL), 3 staged, 13 folds, 116 new (24 articles, 92 stubs); 13 unsure pairs; validator 0 errors |
| RB3-ARG81CD | Primera C and D 1981-84: tables, results, promotion (es Wikipedia season articles + RSSSF; same shapes as RB3-ARG77CD) | merged (research 99cad12c7) | es Wikipedia: 2,032 results (C 1,562 incl. Reducido; D 1981 433, D 1983-84 playoffs only, D 1982 none printed), 26 table files, C promedios 1983-84; 2 printed faults noted |
| RB3-ARG85R | Primera 1985-86 to 1987-88 (first European-calendar seasons) + Nacional 1985: tables, results, Liguilla/pre-Libertadores, promedios, relegation (RSSSF raw HTML, same shapes as RB3-ARG81R) | merged (research 9144a5f7e) | 2,929 results, 413 table rows (Primera re-sums exact; Nacional 1985 groups computed; 24 Interior rows contradict results), promedios, 29 qualifiers, club-name fold list; 162 new -ar-unresolved |
| RB3-ARG85B | Primera B / Primera B Nacional 1985-86 to 1987-88 (the 1986 split into B Metropolitana and B Nacional): tables, results, promotion (RSSSF raw HTML, same shapes as RB3-ARG81B) | merged (research c8b79ec60) | 2,112 league + 147 playoff results, promedios (bar 1986 Apertura), 74 movements; re-sums with printed faults noted; B Metropolitana sits on RSSSF arg3 pages |
| RB3-ARG88R | Primera 1988-89 to 1990-91 (Apertura/Clausura from 1990-91): tables, results, Liguillas, promedios, relegation (RSSSF raw HTML, same shapes as RB3-ARG85R) | merged (research 1ead14b36) | 1,212 results, 6 league tables, 3 promedios, 1988-89 shoot-out table; champions Independiente 89, River 90, Newells 91 (playoff v Boca); printed faults noted; no new unresolved clubs |
| RB3-ARG85CL | resolve the 162 new -ar-unresolved clubs of RB3-ARG85R (after RB3-ARG81CL; reuse its ids) | merged (research 55f38cc09) | 174 ids: 28 staged/core folds, 6 in-batch folds, 47 article records, 94 stubs; 21 unsure pairs; validator 0 errors |
| RB3-ARG85CD | Primera C and D 1985-88 (incl. the 1986 Apertura C; from 1986-87 C is the fourth level under B Metropolitana): tables, results, promotion (es Wikipedia + RSSSF arg3/arg4; same shapes as RB3-ARG81CD) | merged (research a950f4d75) | es Wikipedia: 1,787 results, 16 tables (exact re-sums; C 1987-88 4 printed typos), 5 promedios, participants, movements; D zone results not printed after 1985; no new unresolved |
| RB3-ARG88B | lower levels 1988-89 to 1990-91: Nacional B, B Metropolitana, Primera C and D (RSSSF arg2/arg3/arg4 + es Wikipedia; same shapes as RB3-ARG85B / RB3-ARG85CD) | merged (research 468ae113b) | B Nacional + B Metro: 2,138 league + 186 playoff results, 8 tables, 6 promedios, 64 movements; C/D podiums only (no RSSSF arg4 pages, no es Wikipedia season articles); 9 new -ar-unresolved |
| RB3-ARG91R | Primera 1991-92 to 1993-94 (Apertura/Clausura): tables, results, Liguillas, promedios, relegation (RSSSF raw HTML, same shapes as RB3-ARG88R) | merged (research bf24ff530) | 1,151 results, 120 table rows (all re-sum), 3 promedios, 1992 playoff + Octogonal; champions River 91A/92 playoff, Newells 92C, Boca 92A, Velez 93C, River 93A, Independiente 94C |
| RB3-ARG91B | Nacional B + B Metropolitana 1991-92 to 1993-94 (+ C/D where any source prints them): tables, results, playoffs, promedios, movements (RSSSF arg2/arg3 raw HTML; same shapes as RB3-ARG88B) | merged (research a18932531) | B Nacional + B Metro: 2,270 league + 127 playoff results, tables, promedios, 64 movements; C/D: tables, 94 Reducido/final results, promedios (no round results printed); 14 new -ar-unresolved |
| RB3-ARG94R | Primera 1994-95 to 1996-97 (Apertura/Clausura): tables, results, promedios, relegation (RSSSF raw HTML, same shapes as RB3-ARG91R) | merged (research c408e2913) | 1,142 results, 120 table rows (re-sum bar Talleres -2 printed), promedios 1994-95 + 1995-96 (last 6), 2 Libertadores playoffs; 3 points a win from 1995-96 as printed |
| RB3-ARG97R | Primera 1997-98 to 1999-2000 (Apertura/Clausura): tables, results, promedios, relegation (RSSSF raw HTML, same shapes as RB3-ARG94R) | merged (research 5d57f3f19) | 1,159 results (incl. Libertadores, promotion and Nacional B playoffs), 120 table rows, promedios 1998-99 + 1999-2000, qualification tables; printed faults flagged |
| RB3-ARG94B | lower levels 1994-95 to 1996-97: Nacional B, B Metropolitana, Primera C and D (RSSSF arg2/arg3 raw HTML + es Wikipedia for C/D; same shapes as RB3-ARG91B) | merged (research 02e03b6a2) | B levels: 2,460 league + playoff results, tables, promedios; C/D tables, playoffs, promedios (no round results printed); 117 movements; 16 new -ar-unresolved (movements only) |
| RB3-ARG00R | Primera 2000-01 to 2002-03 (Apertura/Clausura): tables, results, promedios, relegation and promotion playoffs (RSSSF raw HTML, same shapes as RB3-ARG97R) | merged (research 9b3a577f9) | 1,152 results (1,036 with scorers), 180 table rows, 3 promedios, qualification lists; printed faults flagged; 1 new -ar-unresolved (Huracan Tres Arroyos) |
| RB3-ARG97B | lower levels 1997-98 to 1999-2000: Nacional B, B Metropolitana, Primera C and D (RSSSF arg2/arg3 + es Wikipedia; same shapes as RB3-ARG91B) | merged (research 2bc0899fe) | B Nacional + B Metro 1997-2000, C + D 1998-99 and 1999-2000 (results, tables, playoffs, promedios); C/D 1997-98 + movements -> RB3-ARG97B2 |
| RB3-ARG03R | Primera 2003-04 to 2005-06 (Apertura/Clausura): tables, results, promedios, relegation and promotion playoffs (RSSSF raw HTML, same shapes as RB3-ARG00R) | merged (research c9a41293f) | 1,152 results (1,012 with scorers), 160 table rows (all half rows re-sum), 4 promedios, 4 qualification tables; Almagro-Boca 2005 double defeat in the note |
| RB3-ARG97B2 | finish RB3-ARG97B: Primera C and D 1997-98 (es Wikipedia) + argall movements 1997-98..1999-2000 | merged (research 1ecc958ce) | C + D 1997-98: 99 table rows, 33 promedios, 30 playoff rows (all checks pass); 81 movements; 8 new -ar-unresolved (movements only) |
| RB3-ARG06R | Primera 2006-07 to 2008-09 (Apertura/Clausura): tables, results, promedios, relegation and promotion playoffs (RSSSF raw HTML, same shapes as RB3-ARG03R) | merged (research ed009aa13) | 1,156 results (2007 Apertura playoff, 2008 triangular), 143 table rows all re-sum, 3 promedios, qualification lists |
| RB3-ARG00B | lower levels 2000-01 to 2002-03: Nacional B, B Metropolitana, Primera C and D + argall movements (RSSSF arg2/arg3 + es Wikipedia; same shapes as RB3-ARG97B/97B2) | merged (research 4f419beff) | 4,212 league + 180 playoff results, 553 table rows (105 differ from re-sums: audit RB3-ARG00BQ), 17 promedios, 80 movements; 8 new -ar-unresolved |
| RB3-ARG03B | lower levels 2003-04 to 2005-06: Nacional B, B Metropolitana, Primera C and D + argall movements (same shapes as RB3-ARG00B / 97B2) | merged (research 3c475ca30) | ~4,300 rows: results (B Metro/C/D 2004-05 tables only), tables, playoffs, promedios, 79 movements; 64 printed-fault notes; 14 new -ar-unresolved |
| RB3-ARG00BQ | audit RB3-ARG00B: classify its 105 table/re-sum differences (parser vs printed fault), fix parser misses in a corrections file | merged (research 5256166e0) | 105 rows: 2 parser (one San Martin SJ id slip, 1 correction row), 96 printed faults, 7 awards/deductions; results match pages game for game; RB3-ARG00B is clear to fold with it |
| RB3-ARG09R | Primera 2009-10 to 2011-12 (Apertura/Clausura, Inicial 2012): tables, results, promedios, relegation playoffs (Promocion) (RSSSF raw HTML, same shapes as RB3-ARG06R) | merged (research 056f4e394) | 1,153 results (Promocion playoffs, 2011 19th-place match; River 2011 relegation stored as the 0-1 award, 1-1 in the note), 120 table rows all re-sum, 3 promedios; no scorers printed |
| RB3-ARG04W | B Metro, Primera C, Primera D 2004-05 round results from es Wikipedia (RSSSF prints tables only); cross-check against RB3-ARG03B's tables | merged (research f1a867b50) | source ceiling: no 2004-05 round results on es Wikipedia either; cross-check finds 4 unnoted deductions in RB3-ARG03B (apply at fold) |
| RB3-ARG06B | lower levels 2006-07 to 2008-09: Nacional B, B Metropolitana, Primera C and D + argall movements (RSSSF arg2..arg5; same shapes as RB3-ARG03B) | merged (research 7de057bb5) | 4,513 results + 157 playoff, 398 table rows (re-sum bar 10 printed deductions, 4 awards, few faults), 238 promedios, 61 movements (season-page NB lines; argall ends 2005-06) |
| RB3-ARG12R | Primera 2012-13 Inicial/Final, 2013-14 Inicial/Final, 2014 Transicion, 2015 (30 clubs): tables, results, promedios, relegation, champions' finals (RSSSF arg2013..arg2015, same shapes as RB3-ARG09R) | merged (research d482ed621) | 1,422 results (title matches 2013/2014, 2015 liguillas), 168 table rows all re-sum, promedios 2013-14 + 2015, 2015 qualification; new club Crucero del Norte needs a record |
| RB3-ARG16R | Primera 2016, 2016-17, 2017-18, 2018-19, 2019-20 (Superliga): tables, results, promedios, relegation, qualification (RSSSF arg2016.., same shapes as RB3-ARG12R) | merged (research 8b8187176) | 1,683 results, 192 table rows all re-sum, 5 promedios, 61 qualification rows; champions Lanus 16, Boca 17, Boca 18, Racing 19, Boca 20; 2020 relegation annulled as printed |
| RB3-ARG09B | lower levels 2009-10 to 2011-12: Nacional B, B Metropolitana, Primera C and D (RSSSF arg2..arg5-2010..2012; same shapes as RB3-ARG06B) | merged (research a1a901439) | 4,382 rows: B Nacional + B Metro 2009-12, C + D 2009-11 (C/D 2011-12 not on RSSSF), 62 movements; printed faults noted |
| RB3-ARG91CL | resolve the -ar-unresolved clubs of RB3-ARG91B, 94B, 97B, 97B2, 00R, 00B, 03B, 06B not resolved by 73CL/77CL/81CL/85CL (same method as RB3-ARG85CL) | running | `b3/R-RB3-ARG91CL` |
| RB3-ARG12B | lower levels 2012-13 to 2015: Nacional B, B Metropolitana, Primera C and D (RSSSF; same shapes as RB3-ARG06B/09B) | running | `b3/R-RB3-ARG12B` |
| RB3-ARG20R | Primera 2020 Copa de la LPF, 2021, 2022, 2023 (Copa de la Liga + league): tables, results, promedios, relegation, finals (RSSSF arg2021.., same shapes as RB3-ARG16R) | running | `b3/R-RB3-ARG20R` |

## Ready to take (2026-12-05 evening, WS PM; either machine, claim above first; D69: no freeze)
**1965 era (D72/D73), in dependency order; WS pulls 4 at a time, B3 may claim any card whose deps are merged:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| RP queue (research PM) | RESEARCH_PLAN_1965 RP cards on 2 of the 5 research lanes (D73 Q4), strength inputs first: 1965-66 England/Scotland/Argentina clubs, squads, results; gameplay > research, generated fill allowed | research | RESEARCH_PLAN_1965 |

**Regens with the 1965 start (D75 amended, REGENS.md §11):** RG-1a/1b, RG-2, RG-3a/3b ride the WS 1965 track (claim above; RG-1a/1b in flight). After them, one standing regen lane works RG-4 → RG-13 → P5 in order (either machine, claim first).

**Fix first (red):**
| Card | What | Model | Needs / source |
|---|---|---|---|

**Content: the career chain, in order (D56):**
| Card | What | Model | Needs / source |
|---|---|---|---|
| R-1891-GAPS (research PM) | the 7 Season 4 G1/G2 gaps from PACK-91 below, as R-cards | research | BOARD Season 4 list |
| RES-PACK-A (research PM) | research lanes move from LATAM 1931-35 to **England 1894-95 to 1897-98** (D67: the next pack's season): season.json inputs (editions, calendar, cup format), history (AGMs, votes, elections), squads, newcomer `from`. Southern League 1894 founding and Test matches 1893-98 | research | PACKS_ROADMAP §4 |
| PACK-94 | season-1894-95 follow-on pack (L1) when RES-PACK-A lands. Rule epoch: the referee takes full control 1894 (D60 P1, era event + reader); the Southern League AI-run. Then PACK-95, PACK-96, PACK-97 in order (automatic promotion replaces Test matches 1898) | Sonnet (+Opus if the law moves results) | D61 manifest |

**Countries:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| ARG-PLAY-5..8 | Argentina (D71), after ARG-PLAY-3/4: **5** New Game card line, English default text with Spanish available (D71 Q7), Buenos Aires press (The Standard, Buenos Aires Herald) and officials; **6** pack manifest + gates to L2, squads of 16+; **7** START-ARG91: 1891 first-league start from staged R-16 (D71 Q1); **8** ARG-PRE: pre-league "beginnings" start with full club growing + jump-ahead-with-digest (D71 Q2/Q5), after research R-ARG-PRE (1867-1890: clubs, schools, railway/works sides, matches, tours) | Sonnet (8: Opus design) | D71, ARGENTINA_PLAYABLE.md |

**Gameplay:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| Trial scenes (R-09+) | designed (§5.4b); built as TS-01..03 in "B3 next" | — | RECRUITMENT_AND_TRIALS §5.4b |

**QoL (QOL2 after-report open items, futtoboru-private ui-ux-inventory-2026-12-04/after.html):**
| Card | What | Model | Needs / source |
|---|---|---|---|

**Season 4 1891-92 G1/G2 gaps (from PACK-91, research PM: take as R-cards):** (1) 1891-92 wage bands + economy (copied from 1890-91); (2) FA Cup qualifying rounds Q1-Q4, opening day, first draw date; (3) Irish League 1891-92: 25 missing games, dates, final table; (4) Scottish League 1891-92 has 12 clubs, game AI league 11 (add clyde, leith-athletic); (5) Football Alliance squads (Newton Heath, Small Heath, Wednesday, Bootle, Walsall, Lincoln, Ardwick, Burton Swifts, Darwen, Birmingham St George's), ~39 placeholder birth years, positions + ratings; (6) staged squads with no loaded club (broxburn-shamrock, clyde, falkirk, kilmarnock, llanberis, montrose, mossend-swifts, old-etonians); (7) 1891-92 midweek day, Scotland/Ireland rollover date.

**Research card R-ARG-GOLD (research PM):** annual paper-peso/gold premium 1884-1940 (della Paolera & Ortiz dataset, Williams 1920 tables) + 1890s 'amateurismo marron' evidence (under-the-counter pay, jobs) for ARG-PLAY-4.

**Producer 5 Dec: performance is not a goal** (slow New Game/Continue is fine): no speed or memory-trim lanes; fix only real freezes.

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| BOOK3PRO + WORKSTATION | Engine (ECS) and viewer | **6 Dec (producer): B3 fleshes out the ECS engine and graphics.** B3 owns `match/ecs/view/**` and new ECS work. WS keeps only what its open 1965 lanes touch: `match/ecs/body/Shape*`, `SubstitutionSystem`, `brains.json` anchors, `MatchWatchView`/`WatchMenTable` (TAC65-02/05/06/08/09/10); ask in the log before editing those until those lanes merge. |

## Blocked
| Item | Blocker |
|---|---|
| (none) | E-06 done (ECS default, D53); season 2 ships as the 1889-90 start pack |
