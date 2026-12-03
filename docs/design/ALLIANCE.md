# The Football Alliance 1889-92, playable (ALL-D)

Status: **design only, nothing built.** Producer decision **D-3 = C**: the Alliance is a second competition the secretary
can manage in. Read with [SEASON_PACKS.md](SEASON_PACKS.md) (D-1 = A, D-2 = A), [WORLD_DIVERGENCE.md](WORLD_DIVERGENCE.md) §6,
`docs/analysis/GAP_1.0_2026-12-02.md` row 16 (ALL-01a/b replaced by the cards in §9). Code checked on develop `7208005c`.

## 1. What history gives (sourced; reference for D17, rules for the game)
Sources: [A] https://en.wikipedia.org/wiki/Football_Alliance · [T1] https://en.wikipedia.org/wiki/1889%E2%80%9390_Football_Alliance ·
[T2] https://en.wikipedia.org/wiki/1890%E2%80%9391_Football_Alliance · [T3] https://en.wikipedia.org/wiki/1891%E2%80%9392_Football_Alliance ·
[FL91] https://en.wikipedia.org/wiki/1891%E2%80%9392_Football_League · [FL92] https://en.wikipedia.org/wiki/1892%E2%80%9393_Football_League ·
[RSSSF] https://rsssf.org/tablese/engfootalliancehist.html (listed, not yet read) · staging `RESEARCH_1889-90/1890-91/1891-92.md`.

- **Origin [A].** The 1888-89 "Combination" (clubs left out of the League; started by J. G. Hall of Crewe) ended in April
  1889 unfinished. Its remaining clubs, with Grimsby back in, formed the Alliance (first called "Northern Counties League");
  a May 1889 meeting at the Midland Hotel, Derby arranged fixtures. Exact founding day: **not found** (placeholder).
  President John Holmes, also president of The Wednesday [A]. Crewe, Forest and Walsall Town Swifts were elected by ballot
  for the last places over Long Eaton Rangers, Halliwell and Witton; Sunderland Albion missed the meeting, and Long Eaton
  took a place over Witton on the chairman's casting vote (Harry Mitchell); Albion still played 1889-90 [A].
- **Format [A, T1].** 12 clubs, home and away (22 matches), 2-1-0, goal average. The bottom four seek re-election at the
  Alliance's meeting and **may not vote**. The champions' prize: a blue silk flag "Alliance Champions" (no money) [A].
- **Members.** 1889-90 [T1]: The Wednesday (champions, 32), Bootle, Sunderland Albion, Grimsby Town, Crewe Alexandra,
  Darwen, Birmingham St George's, Newton Heath LYR, Walsall Town Swifts, Small Heath, Nottingham Forest, Long Eaton Rangers.
  1890-91 [T2]: Stoke (champions, 33; out of the League in 1890) for Long Eaton (to the Midland League); rest unchanged.
  1891-92 [T3]: Forest (champions, 33), Newton Heath, Small Heath, Wednesday, Burton Swifts, Crewe, Ardwick, Bootle, Lincoln
  City, Grimsby, Walsall Town Swifts, Birmingham St George's. Stoke and Darwen went to the League (14 clubs); Sunderland
  Albion resigned (over paying half the visitors' train fares [A]; T2 says for the Northern League); Ardwick, Burton Swifts,
  Lincoln elected from eight applicants, Lincoln by one vote over Sheffield United [A].
- **Discipline as reference [T1-T3].** 1889-90 St George's v Albion result reversed (2 points awarded, 21 played);
  1890-91 Forest -2 (unregistered man); 1891-92 Grimsby and St George's -2 (ineligible men); Stoke nearly expelled for a
  friendly that clashed with an Alliance date (£10 fine refused) [A].
- **League relation.** 1890: Alliance clubs Bootle, Darwen, Grimsby, Newton Heath, Sunderland Albion applied and were
  refused (staging event, unverified). 1891: Stoke and Darwen elected (League to 14). 1892 [FL91]: Wednesday 10 votes,
  Forest 9, Newton Heath 6 elected to a First Division of 16; the Second Division of 12 [FL92] took eight Alliance clubs
  (Small Heath, Burton Swifts, Crewe, Ardwick, Bootle, Lincoln, Grimsby, Walsall) plus Darwen, Sheffield United, Northwich
  Victoria, Burslem Port Vale. St George's (insolvent) folded.
- **Gates and wages.** No Alliance average found (the 1890-91 infobox has "?"). Newton Heath 1889-90 Alliance home gates
  1,000-5,000 (https://en.wikipedia.org/wiki/1889%E2%80%9390_Newton_Heath_LYR_F.C._season); League average 1889-90 about
  5,500 (https://en.wikipedia.org/wiki/1889%E2%80%9390_Football_League, figure unverified). Alliance clubs paid
  professionals (Stoke, Forest, Wednesday were professional). Gate and wage levels are **placeholder** (D30) until RS-89.

## 2. Design choices
1. **The Alliance is a second `League` of the main authority**, not a new authority. Nearly every engine loop already
   iterates `mainAuthority.getLeagues()` (fixtures, completion, meetings, next season, results, paper, history, committee).
   It gets a data id (`football-alliance`) and the code stops treating "any league" as "the Football League" (§5).
2. **It is founded in the running game by a rule, not loaded as a 1889-90 edition.** A dated founding (May 1889) sends
   invitations from a sourced list; who accepts and who fills empty chairs comes from the save (D17, SEASON_PACKS choice 3).
   After the founding, membership changes only through the game's own votes.
3. **Two meetings in a fixed order each May:** the League's annual meeting first (Alliance clubs among the applicants),
   then the Alliance's meeting (its bottom four, its vacancies, League losers among the applicants).
4. **Same systems for every Alliance club (D31):** team sheet, contracts, recruitment, friendlies, committee, gates,
   discipline, annual meeting, secretary hiring. Matches through `MatchSimulator` like every other match.
5. **The secretary's choices:** accept or refuse the Alliance invitation; apply (or not) to the League; apply to the
   Alliance after losing a League place; take an Alliance post on the job market; fixture clashes (a friendly on an
   Alliance date is fined, as Stoke's was).
6. **D-1 = A:** on 1 May 1892 the recorded seasons end; this world has no Second Division, so the Alliance goes on
   "beyond the packs" (Q2). The merger event is read and ignored with a letter, like `league.divisions`.

## 3. Career start (D-2 = A) and the job market
New Game offers 1888-89 only. `NewCareerBuilder.clubsFor` already offers **every club of the country** (35 in core,
including ten 1889 Alliance clubs: Wednesday, Forest, Bootle, Sunderland Albion, Grimsby, Crewe, St George's, Small Heath,
Walsall, Long Eaton). So the player can already start outside the League and be invited to found the Alliance in May 1889.
`JobManager` advertises posts at every club, so a League secretary can move to an Alliance club from 1889 too.
**Recommendation (Q1 A):** keep D-2 = A; on the New Game club step mark these clubs "Combination club: a new league is
talked of for 1889" (era-true hint, no promise; the invitation still follows the rule). Darwen and Newton Heath must
exist in the 1888 world (they were founded 1870/1878) with ≥ 11 men to be invited (§7). No start-in-1889 option.

## 4. How it runs in the game
**Founding (once, `AllianceFounding`, a daily step after `authority schedule`).** On the founding day (rule: the League's
1889 annual meeting + `foundingAfterDays`, placeholder 7, so the founding never precedes the vote):
1. Invitations: the competition record's `foundingInvitations` (the twelve 1889-90 clubs, sourced). A club in the League
   in the save, or with < 11 men or no ground, is skipped. A club voted out of the League in this save is invited first.
2. AI clubs accept by rule (seeded: standing as `ReElectionManager.standing`, placeholder threshold); the player's club
   gets a letter "Join the Alliance?" with a reply-by date (default if unanswered: the committee accepts, via delegation).
3. Empty chairs (to `chairs` = 12) go to the best remaining non-League clubs of the country by standing (ballot = the
   same `tally` with the accepted founders as voters). Fewer than 6 clubs: no Alliance this year, a letter says why;
   the founding retries at the next close season (never a crash, INV-01).
4. Create `League` "Football Alliance" (rules 2-1-0 goal average from `EraRules`), its 1889-90 edition with dates from
   the calendar and fixtures from `LeagueFixtureGenerator` (odd count: byes, already handled).
**Season.** Fixtures on the League's Saturdays (`SeasonCalendar`, own `calendar` block optional); played off-screen
unless the player's club is in it; table, top scorer, best defence as for the League; champion gets an honour (flag),
`prize` 0 from data. A friendly arranged by any club on its Alliance date is a clash: the Alliance fines it (£10,
sourced for Stoke 1891) through the discipline path (DIS-02); the AI never books one (FriendlyArranger skips the date).
**May, in order.** (a) both seasons complete; (b) League AGM: applicants include Alliance clubs, whose standing uses
their **Alliance table** (`tableRecord` on the Alliance edition) plus a small `ALLIANCE_BONUS` (placeholder); an elected
Alliance club leaves the Alliance at once (its chair becomes a vacancy); (c) Alliance meeting, the day after the League
AGM or its own completion + `annualMeetingAfterDays`, whichever is later: retiring = bottom four, places = retiring +
vacancies (+ clubs below 11 men), voters = members not retiring, applicants = non-members of any league with ≥ 11 men
and a ground, League losers always invited to apply; (d) both next seasons generated.
**Player letters.** Applying to the League (any non-member club): "Apply to the League?" yes/no before the AGM (today
`ReElectionManager.open` draws the player's application with the AI dice; this becomes the player's choice, the AI keeps
the dice). Losing a League place: "Seek a place in the Alliance?". Alliance re-election: notice, canvass (RE-01), result,
same as the League's. A club outside both: the paper reports both meetings.

## 5. What changes in code (verified by reading)
| Where | Today | Change |
|---|---|---|
| `data/League` | no data id; `ReElectionManager.ruleFromData` maps league to competition **by name** | `dataId` (additive save field; null in old saves = `football-league` for the first league); a `Leagues` helper: `footballLeague(game)`, `alliance(game)`, `of(game, club)` |
| `AuthorityManager.checkAndScheduleLeagueFixtures` | a league with no played League match gets fixtures from `getSeasonStartDate()` = **the game's start date** | skip any league that has an edition; the Alliance's first edition is made by the founding with explicit dates |
| `AuthorityManager.generateNextSeason` | start hard-coded 1 Sep | calendar `league.opens` (SEA-01) for both leagues |
| `completeLeagueSeason` | `LEAGUE_CHAMPION_PRIZE`/`RUNNER_UP` constants for **every** league; four URGENT letters to the player for **every** league | prizes per competition record (Alliance 0 + honour); full letters only to members, else one NORMAL paper line |
| `ReElectionManager.hold` | elected club added to this league, **not removed from another**; `eligibleApplicants` includes other leagues' members | a move removes the club from the old league (and from its pending vote); applicants for the Alliance exclude League members; meeting order (§4) |
| `ReElectionRule` | one rule per competition record | `afterCompetition` (Alliance meets after `football-league`), `chairs` |
| `MatchResultRecorder.findLeagueForMatch`, `LeagueStandingsManager` | league matches carry **no `competitionId`**; the league is found by membership; table counts live on `Club` | invariant: a club is in at most one league (test); set `competitionId`/`competitionEditionId` on new league fixtures (additive) |
| `ContractManager.isLeagueClub`/`hasLeagueClubs`, `StartingTerms` | **any** authority league = League standing | `football-league` only; Alliance clubs get the new `alliance` band (§7) |
| `AuthorityManager.getCupParticipantClubs` | all leagues' clubs (first edition only) | CUP-02's rule names League + Alliance explicitly |
| `ClubHearsay.leagueScore` | level ≤ 1 = top | Alliance `level` 2 (scores 10-60 like a lower level) |
| `CommitteeManager.leagueOf`, `SeasonSummaryLetter`, `WeeklyPaper.leaguesOf`, `HistoryProvider`, `CompetitionsScreenTable` | already generic over leagues | Alliance committee targets (placeholder: top half, "apply to the League" motion); paper column for the other league |
| `tables/authority/AuthorityScreenTable` | `getLeagues().get(0)` | lists both (or the Football League by id) |
| `system/loaders/ScriptsLoader` | league creation hard-coded 17 April, from edition participants | not used for the Alliance (founding is engine code reading the competition record) |

## 6. Screens
- **Competitions:** two leagues (name, clubs, "founded May 1889"). League detail is generic (`LeagueTableData`); the title
  and the honours line come from the competition (flag, not money).
- **Fixtures / club / home dashboard:** already follow `Club.currentLeague`; set it for Alliance members.
- **History:** each competition's seasons as its own section (table, champion, meeting outcome: elected/left).
- **Paper:** Alliance results and table weekly (short when the player is outside it); both meetings reported; the
  founding as a news item (staged event `press-1889-football-alliance-formed`, authority to become `football-alliance`).
- **Letters:** invitation, applications, Alliance re-election (D46 words + stars on the canvass where it judges).
- **New Game:** the "Combination club" tag (§3). Headless layout test for every screen touched (D46).

## 7. Data (staging first, D42; core from 16 Dec)
- `competitions.json` **new** `football-alliance`: type LEAGUE, level 2, `founded` (May 1889, placeholder day),
  `foundingAfterDays` 7 (placeholder), `foundingInvitations` (12, sourced T1), `chairs` 12, `reElectionPlaces` 4,
  `reElectionFrom` 1889, `retiringMayVote` false, `afterCompetition` `football-league`, `annualMeetingAfterDays` 7
  (placeholder), `prize` {champion 0, honour "flag"}, sources [A, T1-T3].
- Clubs: Darwen, Newton Heath (staged) into the 1888 world with grounds and **≥ 11 men** (staged men + generated
  placeholders); Ardwick, Burton Swifts, Lincoln City, Sheffield United (staged) as non-League clubs from `founded`.
- `contracts.json` band `alliance` (between `other` and `league`, placeholder); `economy.json` gate factor for Alliance
  matches (placeholder ~0.5 of a League gate, D30; RS-89 to source).
- Reference only (D17): `results_1889-90..1891-92` Alliance CSVs, `history.json` Alliance meetings (1889 ballot, 1890
  Stoke in, 1891 three elected), real tables. Never read by play.
- Era schema: authority enum gains `football-alliance` (staging open question 1). Events: founding, 1890 Stoke joins,
  1891 Albion resigns (news only), 1892 merger (effect read and ignored per D-1 A).
- Gaps for research: founding day, AGM dates 1889-92, Alliance gates, squads of Bootle, Darwen, Albion, Long Eaton,
  St George's (none named in staging).

## 8. Divergence (WORLD_DIVERGENCE §6, world A)
| Case | What the game does |
|---|---|
| A real founder is elected to the League in May 1889 | skipped; its chair goes to the next club by standing |
| A League club is voted out in 1889 (history: none) | invited first to the founding; else applies next May |
| Stoke stays in the League in 1890 | not an applicant; the Alliance chair goes to whoever its meeting elects |
| The player's club refuses the invitation | stays outside: friendlies and cup; may apply next year |
| An Alliance club falls below 11 men or has no ground | its chair is declared vacant at the meeting (letter); no crash |
| Fewer applicants than vacancies | the Alliance plays with fewer clubs (byes); never below 6, else it lapses with a letter |
| The Alliance champion is elected to the League | leaves the Alliance before the next fixtures; history keeps its title |
| 1892 | the Alliance continues (D-1 A, Q2); the merger is a news letter "in the record..." |
| A club history folded (St George's) | goes on unless the save's money says otherwise (no insolvency rule in 1.0) |

## 9. Build cards (B build, R research, T test; ≤ 90 min each)
**ALL-00 (R) · Alliance research pack** · Player: a sourced Alliance (founding, invitations, meetings, gates). Scope:
`docs/data/staging/incoming/ALL-00/`: the competition record proposal, 1889 invitations and ballot, 1890/1891 meeting
outcomes (`history.json`), three results CSVs, gate figures for any Alliance club, squads for the five unnamed clubs,
Darwen/Newton Heath 1888-89 men. AI: n.a. Data: sourced or listed as gap. Tests: `validate_staging.py` 0 errors. 90 min.

**ALL-01a (B) · League ids and one-league invariant** · Player: nothing visible yet; the world can hold a second league.
Scope: `data/League.dataId`, `Leagues` helper, `ReElectionManager.ruleFromData` by id, `ContractManager.isLeagueClub`,
`StartingTerms`, `AuthorityScreenTable`, prizes per competition (`prize` in record, constants as fallback). AI: all clubs
same path. Save: additive field, old saves map the first league. Tests: id mapping; old save fixture loads; wage band of
a club in a second test league is not `league`. 75 min. Needs: none.

**ALL-01b (B) · The founding** · Player: in May 1889 a letter invites the club to the new Alliance; the paper reports
who joined. Scope: new `engine/season/AllianceFounding` (daily step + `day_order.txt`), invitation letter with choice,
ballot for empty chairs, League + first edition + fixtures with explicit dates; `checkAndScheduleLeagueFixtures` skips
leagues with editions. AI: every invited club decides by the same rule. Data: test fixture record (core after 16 Dec).
Save: a new league (additive). Tests: seeded founding picks 12; founder in League skipped; < 6 lapses; player refusal;
fixtures dated in 1889-90. 90 min. Needs: ALL-01a.

**ALL-01c (B) · Alliance season and meeting** · Player: the Alliance table ends; its bottom four seek re-election;
the champion gets the flag. Scope: `ReElectionRule` (`afterCompetition`, `chairs`, vacancies), `ReElectionManager`
(order, moves remove from old league, Alliance applicants exclude League members), `completeLeagueSeason` letters gated
to members, `generateNextSeason` for both. AI: voters and applicants by the same weights. Save: none new. Tests: two
seeded seasons; a club never in two leagues; meeting after the League AGM; vacancy from an elected club filled. 90 min.
Needs: ALL-01b.

**ALL-01d (B) · Applying to the League** · Player: "Apply to the League?" each spring for a non-member club; an
Alliance club's case rests on its Alliance place; a club voted out is offered the Alliance. Scope: `ReElectionManager.open`
(player's application by letter, AI by dice), `standing` with Alliance `tableRecord` + `ALLIANCE_BONUS` (placeholder),
loser letter. AI: unchanged dice. Tests: Alliance champion's standing > mid-table non-member; player choice respected;
no reply = committee default. 75 min. Needs: ALL-01c.

**ALL-01e (B) · Money, men and the committee in the Alliance** · Player: Alliance wages and gates sit between the League
and the rest; the committee expects a top-half finish and an application. Scope: `alliance` contract band, gate factor
(`ExpectedGate`/gate path), `CommitteeManager` targets, `ClubHearsay` level 2, fixture-clash fine via DIS-02,
`FriendlyArranger` skips Alliance dates. AI: all clubs by the same band and rules. Data: placeholders listed in PH-01.
Tests: band per standing; AI books no clash; a player clash is fined once. 75 min. Needs: ALL-01a.

**ALL-01f (B) · Screens and paper** · Player: sees the Alliance in Competitions, History, club pages and the paper;
New Game tags Combination clubs. Scope: `CompetitionsScreenTable`, league detail honours line, `HistoryProvider`
sections, `WeeklyPaper` other-league column and meeting reports, New Game club step tag, bundle keys ×4. AI: n.a.
Tests: headless layout test per screen at 1280x720; `LanguageBundleKeysTest`. 90 min. Needs: ALL-01c.

**ALL-01g (B, data) · Alliance into core** · Scope: competition record, Darwen/Newton Heath in the 1888 world with ≥ 11
men, later clubs with `founded`, `alliance` band, era events with authority `football-alliance` (schema), `assign_ids.py`,
`validate.py`, `pytest tools/data`. Tests: GameData load test (record parses, invitations resolve). 90 min.
Needs: ≥ 16 Dec, ALL-00, D-4.

**ALL-01h (T) · Four seasons with an Alliance club** · Scope: seeded `PlayerBot` career started at an 1888 non-League
club through 1892-93 (Jenkins slow tier, `@Tag("slow")`): founding, three Alliance seasons, meetings, a League
application; invariants (one league per club, chairs ≤ 12, INV-01 no dead end), determinism (same seed, same tables),
day-time budget with 6 extra matches a Saturday. 60 min. Needs: ALL-01c, ALL-01d.

Order: ALL-00 and ALL-01a in parallel → ALL-01b → ALL-01c → ALL-01d / ALL-01e → ALL-01f → (16 Dec) ALL-01g → ALL-01h.
Total ≈ 11 h of lanes.

## 10. Questions for the producer (pick-lists, recommended first)
- **Q1 How does a player reach the Alliance?** **A (rec):** New Game 1888-89 at any club (as today) with Combination
  clubs tagged; the founding invitation or the job market brings him in · B: also a "start on 1 May 1889" option (needs
  D-2 B start state for 1889) · C: job market only, no tag.
- **Q2 The Alliance after 1 May 1892 (D-1 A)?** **A (rec):** it goes on beyond the packs, same rules · B: it dissolves
  with a letter, members back to friendlies (a player at an Alliance club loses his competition) · C: becomes a Second
  Division (D-1 C, ≈ 5 more cards).
- **Q3 Founding members?** **A (rec):** sourced invitation list, filtered by the save, empty chairs by ballot · B: no
  list, the twelve best non-League clubs by standing (less history, more divergence).
- **Q4 Alliance matches under ECS (after E-06)?** **A (rec):** same engine as every match (VISION pillar 3); the day
  budget test watches the cost · B: instant result for Alliance matches the player does not play.
