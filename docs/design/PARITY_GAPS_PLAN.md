# Parity gaps plan: short, mid and long goals for the ten biggest gaps (PARITY-01)

Producer, 2026-12-01: "The biggest gaps is a great starting point; we should be able to analyze and plan short, mid
and long term goals with each feature and integrate them as planned."
**Status: a proposal. Nothing here is decided until the producer answers R-FUT-D24 to D31 (section 15).**
The short horizon is carded in [SEASON_DEC_2026.md](SEASON_DEC_2026.md) (chunks 14 and 15); the mid and long horizons
are listed in [../ROADMAP.md](../ROADMAP.md) under "Parity horizons". Nothing was run or played for this plan.
Paths are under `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/` unless written in full.

## 1. Where the game stands

A feature ledger (120 features, 17 groups, kept outside this repository) compares the code on develop with thirteen
eras of the Championship Manager and Football Manager series. Three old-school editions are the baselines.

| Baseline | Features counted | Has | Partial | Planned | Missing | Parity today | Has only |
|---|---|---|---|---|---|---|---|
| CM1 (1992) | 29 | 20 | 8 | 0 | 1 | **83%** | 69% |
| CM2 (1995-96) | 45 | 23 | 17 | 0 | 5 | **70%** | 51% |
| CM 01/02 (2001) | 74 | 28 | 26 | 1 | 19 | **55%** | 38% |

**The score:** take the features the edition had; leave out those that are anachronisms in 1888 (19 rows: substitutes,
cards, loans, transfer fees, press conferences...); then Has counts 1, Partial one half, Planned and Missing 0.
Many CM1 and CM2 cells rest on recall, so read those two figures as drafts. The Futtoboru column is from reading code,
not from play.

**How to read this document.** Sections 2 to 11 take the ten gaps in the ledger's order. Each has: what CM did; the
form the feature takes in 1888 (VISION pillar 1: no anachronisms by default); what the code has today; the goals per
horizon; the risks. Era facts are marked **sourced** (a source is named) or **placeholder** (D30: the lane may use a
number marked `placeholder`; it is listed for review and never tuned early). Every goal names its AI side (D31).

**Horizons.**

| Horizon | Dates | What it is | Releases |
|---|---|---|---|
| **Short** | 2 to 23 Dec 2026 | The December season: WORKSTATION to 15 Dec, BOOK3PRO to 23 Dec | `v0.6.2-alpha`, `v0.7.0-alpha` |
| **Mid** | Jan to Mar 2027 | After the break: a hand-played 1888-89, then the 1889-90 pack | v0.8, v0.9 (names are proposals) |
| **Long** | to 1.0 and after | Seasons to 1891-92 and the 1891 laws; then packs | 1.0, later packs |

**Sizes.** A short item is a lane card with its minutes. Mid and long items are S (under a day), M (one to two days)
or L (more); each is cut into lanes of 90 minutes or less when its turn comes. **Machines** for mid and long items
are a suggestion by package owner (both machines are equals, D8).

**The engine.** The match engine stays frozen (D40-2). Where a goal needs a change in the instant result
(`engine/simulation/InstantMatchEngine.java`), the row says **needs R-FUT-D24** and is not assumed.

## 2. Gap 1: nothing to decide during a match on the default path

- **What CM did:** from CM1 the manager read commentary and changed shape and men while the match ran.
- **The 1888 form:** the secretary does not shout from the touchline. There are **no substitutes** (sourced: the laws;
  a hurt man plays on as a passenger or the side plays short). **The captain leads on the field** (sourced at
  medium-high confidence: `docs/data/history/RECRUITMENT_1888-1900.md` 6.4), so the secretary's orders go to him before kick-off and at the change
  of ends. The game's form is therefore: orders to the captain, one word at the interval, and a choice about a hurt
  man. The length of the interval is a **placeholder** (the laws of 1888 give the change of ends, not a rest of fixed
  length). Umpires and a referee off the pitch until 1891 (sourced: `era/` data).
- **In the code today:** the instant result plays the whole match in one step from the frozen sheets
  (`engine/simulation/InstantMatchEngine.java:53`); it stores goal minutes only. Commentary, orders at a dead ball
  and one interval talk exist only in the opt-in Watch view on the frozen engine (`match/watch/Commentary.java:21`,
  `match/ecs/ai/MatchCommand.java:19`, `match/ecs/ai/TeamTalk.java:24`). Weather is drawn and shown but the instant
  result does not read it (`engine/simulation/MatchWeather.java`).

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | CMP-01, BUG-04, PT-C02b (existing cards) | The minute ticker on the instant result; Watch only with the beta engine; the why line | 60 + 45 + 90 min | WS | as carded | none | any match can be opened | v0.6.2-alpha |
| Mid | CMP-02 | The reporter's lines in the ticker: period sentences built from the stored goals, injuries and the why codes | S | WS | CMP-01, PT-C02b | text only | every match | v0.8 |
| Mid | MATCH-01 | The instant result in two halves, with the score at the change of ends shown before the second half is played | M | B3 | **R-FUT-D24**; CMP-01 | none new; the calibration bands must hold | every match, both clubs | v0.8 |
| Mid | MATCH-02 | Orders to the captain: standing orders set before kick-off ("if we lead at the change, keep it tight") and one word at the interval | M | B3 | MATCH-01 | effect sizes: placeholder | AI captains get orders by the club's style, through the same function | v0.8 |
| Mid | MATCH-03 | The hurt man at the interval: keep him on as a passenger, move him to the wing, or play short | S | B3 | MATCH-01 | effect sizes: placeholder (the passenger rule exists) | the same rule for AI sides | v0.9 |
| Long | MATCH-04 | The toss: ends and the wind; frost, mud and wind reach the instant result | M | B3 | MATCH-01; a calibration pass (CAL-01) | weather effects: placeholder until calibrated | every match | 1.0 |
| Long | MATCH-05 | The 1891 laws in the result: the penalty kick and who takes it, goal nets, the referee on the pitch | L | B3 | the 1891-92 pack; MATCH-01 | sourced (`era/` data) | every club | 1.0 |
| Long | MATCH-06, STAT-01 | Orders at a dead ball in the watched match on the default path; the reporter's count (shots, corners) | L | WS | E-06 (the physics engine becomes the default, D36-1) | none | every match | after E-06 |

**Risks.** MATCH-01 changes the calibrated instant result: without R-FUT-D24 option A the mid items of this gap do not
start, and the gap closes only with E-06. A two-half result must reproduce the full-match bands exactly (4.45 goals,
59/17/24), so MATCH-01 is "same distribution, split in time" first and effects second. An interval that only adds a
click breaks the pace target: with no standing order set, "Play match and continue" must still be one press.

## 3. Gap 2: the men have no feelings (morale, talks and fines)

- **What CM did:** morale per player from CM3; fines and discipline from CM 99/00; private talks came with FM.
- **The 1888 form:** a man's **spirits**, read in words by the trainer and the captain; a word in the committee room
  or a letter; **club fines** for drink, absence or a missed train. Derby's Morley missed a match at Bolton and
  apologised in writing (sourced: the Derby County minute book of 1888-89, press description). Fines and suspensions
  for drink are attested in club histories but no minute text of 1888-92 was found: medium confidence, amounts
  **placeholder**.
- **In the code today:** no morale value on the player at all (`data/Player.java:96`: injury, fans, registration and
  condition only). A per-player fan tier exists (`engine/fans/FanMeter.java:122`). The only card that touches the
  gap is the stretch item F9.

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | MOR-01a | A man's spirits: one value per man and what moves it (picked or left out, results, his wage against what he asked, a fine, a long injury). No effect on results | 90 min | B3, lane 2 | sitting 1 report; **R-FUT-D26** | movers and weights: placeholder | every man of every club, same rule | v0.6.2-alpha |
| Short | MOR-01b | Spirits in words on the team sheet, the squad list and the player page; the trainer's Monday note names the lowest man | 60 min | B3, lane 2 | MOR-01a, PT-C02c, QOL-04 | word bands: placeholder | none (a read-out) | v0.6.2-alpha |
| Short | DIS-01 | A discipline case by letter: accept the apology, fine him, or leave him out on Saturday (F9, promoted from the stretch list) | 90 min | B3, lane 2 | BUG-01, MOR-01a; **R-FUT-D26** | offence kinds: sourced in kind; rate and fines: placeholder | AI secretaries answer their own cases by the same function | v0.7.0-alpha |
| Mid | MOR-02 | The unhappy man: he asks for his release, or goes home, with his reason; answer by letter | M | B3 | MOR-01b, SQD-01 | thresholds: placeholder | AI clubs get and answer the same requests | v0.8 |
| Mid | MOR-04 | A word with a man: praise, warn, promise a place; a promise is written in the minute book and remembered | M | B3 | MOR-01b | effects: placeholder | AI secretaries speak to their lowest man | v0.8 |
| Mid | MOR-03 | Spirits reach the result as a small side factor, like condition | S | B3 | **R-FUT-D24**; CAL-01 | factor: placeholder, then calibrated | every club | v0.9 |
| Long | VH-1 to VH-7 (existing design), DIS-03 | Drink, the pledge and the club's rule book: a posted scale of fines, repeat offenders, the committee's vote | L | B3 | VH-1 research | VH-1 sources | every club's policy | 1.0 |

**Risks.** A value nobody can read is one more hidden number: MOR-01a without MOR-01b is not done. If spirits moved
the result before a calibration pass, every seeded band would shift: December kept it off the match until D45/D47; MOR-03 merged 2026-12-02 as a small placeholder factor (weight 0.1), inside the CAL-00 bands with no seeded re-pins.
Three movers that all follow results would make spirits a copy of the table: selection and wage must weigh as much.

## 4. Gap 3: the committee cannot be asked for anything

- **What CM did:** the board watched and sacked; requests to the board arrived around CM 99/00.
- **The 1888 form:** the committee is the club. It picks the eleven (sourced: `docs/data/history/RECRUITMENT_1888-1900.md`),
  votes on wages, and hears **motions** at its weekly meeting; the members question the accounts at the annual
  meeting (sourced: Everton's annual meetings of 1888 and 1890, press transcriptions). Supporters show their mood at
  the gate and at the annual meeting.
- **In the code today:** a named committee with hidden patience, a weekly judgement and a wage vote
  (`engine/committee/CommitteeManager.java:322`); the committee screen has no input (`tables/club/CommitteeScreenTable.java:36`);
  finances are read-only (`tables/finances/FinancesScreenTable.java:64`); fan tiers per player with no effect downstream
  (`engine/fans/FanMeter.java:122`).

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | WHY-01a/b, BUG-08, BUG-09, FIN-02, D36-8a/b, AGM-01a/b (existing cards) | The committee's reasons on screen; debt reaches its mood; the forecast; committee night; the annual meeting with three questions | as carded | WS, B3 | as carded | as carded | as carded | v0.6.2-alpha, v0.7.0-alpha |
| Mid | COM-01 | A motion put to the committee, one a month: a wider wage band, money for an advert or a week away, a ground work. The vote is shown by name | M | B3 | WHY-01b, D36-8b; a played season | vote weights: placeholder | AI secretaries put motions by the same rule | v0.8 |
| Mid | FAN-01 | The supporters' mood for the club, in words, with its causes; it is heard at the annual meeting | S | B3 | AGM-01b | bands: placeholder | every club | v0.8 |
| Mid | FAN-02 | The mood reaches the gate and the committee's judgement | S | B3 | FAN-01; CAL-01 (it tunes the gate model) | placeholder, then calibrated | every club | v0.9 |
| Long | GRD-03 | Landlord and patron choices, the limited company (Small Heath 1888, Everton 1892: recall, to be sourced) | L | B3 | GRD-01; research | to be sourced | every club by its history | 1.0 or a later pack |

**Risks.** A motion with a flat chance is a dice button: COM-01 needs the WHY read-out so the player can predict the
vote. Monthly motions are on the December OUT list (Motion 5) and stay there.

## 5. Gap 4: no way to learn more about a man

- **What CM did:** scouts sent on assignments from CM2; attribute masking in CM 01/02; trial players came with FM.
- **The 1888 form:** no scouts (a named scout is an anachronism before 1900). The secretary, a committee man or the
  trainer **goes to watch** a man play, for a day and a train fare; a man is asked to a **trial in a practice match**,
  and the press judges trialists in print (sourced: `docs/data/history/RECRUITMENT_1888-1900.md`; designed in
  [RECRUITMENT_AND_TRIALS.md](RECRUITMENT_AND_TRIALS.md) sections 3.3 and 5). Fares are a **placeholder**.
- **In the code today:** five sources bring names (`engine/recruitment/CandidateSources.java:126`); what the club
  thinks narrows with minutes seen (`engine/recruitment/Perception.java`), and the hook to add minutes exists
  (`Perception.watch`, `engine/recruitment/Perception.java:503`) but no player action calls it. No trial of any kind.
  AI clubs pick by true ability while the player sees estimates (a D31 gap).

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | PT-C04a/s/b (existing cards) | Each judge's opinion, sort and filter, compare with the man he would replace | as carded | B3 | as carded | as carded | as carded | v0.6.2-alpha |
| Short | SCT-01 | Send a man to watch him: choose who goes, pay the fare, read his report on Monday; the range narrows | 90 min | B3, lane 2 | PT-C04a, BUG-06; **R-FUT-D25** (amends Motion 5) | fare by distance: placeholder | AI clubs send their trainer to watch their first choice, same function and fare | v0.6.2-alpha |
| Mid | SCT-02 | A trial in a practice match, on the instant result: the trialist plays, gets a mark, and every judge present has seen ninety minutes | M | B3 | FS-01c, SCT-01; **R-FUT-D27** (amends D28 Q4) | none new | AI clubs give trials by the same path | v0.8 |
| Mid | SCT-03 | AI clubs choose signings and retentions through their own judges' estimates, not true ability | M | B3 | PT-C04a | none | this is the AI side | v0.8 |
| Long | R-06a to R-06c (existing design) | Trial scenes on the physics engine: drills and a small-sided match you can watch | L | WS, B3 | E-06 | as designed | as designed | 1.0 or later |

**Risks.** SCT-03 moves every seeded signing; it is re-pinned on purpose and lands early in the mid horizon, before
the hand-played season is used as a baseline. A watch trip that always pays for itself is not a decision: the fare
and the lost day must matter, so the fare stays a visible placeholder until sourced.

## 6. Gap 5: the trainer is furniture

- **What CM did:** from CM3 the backroom staff were hired and dismissed on a market.
- **The 1888 form:** one **trainer**, often a former sprinter or pedestrian, engaged and dismissed by the committee.
  Everton paid their trainer about 79 pounds in 1889-90, more than the secretary's 57 (sourced: Everton's balance
  sheet of 1890, press transcription). There is no other staff to hire: no assistant, no scout, no physio.
- **In the code today:** every club has a trainer with a judgement, made by the game (`engine/recruitment/StaffRoles.java:65`);
  he is one of the four kinds of observer and his quality enters training (`engine/training/Training.java`). He
  cannot be engaged, dismissed or replaced, and there is no screen for him.

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | PT-C02a, TR-2t (existing cards) | The trainer speaks: his Monday note, and plan templates | 90 + 60 min | B3 | as carded | as carded | as carded | v0.6.2-alpha |
| Mid | TRN-01 | Engage and dismiss the trainer: advertise the post, read the applicants in words, the committee votes the wage, a week's notice | M | B3 | BUG-10, D36-9b (the job market for secretaries only) | wage: sourced for one club, the bands placeholder | covered by TRN-02 | v0.8 |
| Mid | TRN-02 | AI clubs change trainers by the same path; a dismissed trainer is on the market | S | B3 | TRN-01 | none new | this is the AI side | v0.8 |
| Long | TRN-03, TR-1 to TR-8 (existing design) | The trainer's methods: walks, baths, diet, the week away; what a better man changes | L | B3 | TR-8 research | TR-8 sources | AI profiles (TR-6) | 1.0 |

**Risks.** D36-9 removes every post but the secretary from the job board: TRN-01 must add the trainer's post without
bringing back modern professions. With one trainer per club the market is thin: about 35 posts in the world.

## 7. Gap 6: no second eleven

- **What CM did:** CM3 added reserve squads with their own fixtures.
- **The 1888 form:** a second eleven ("the Reserves", "the Swifts", an "A" team) that plays friendlies and, in some
  districts, local competitions on the same Saturdays. Reserve men were paid less: one club's minutes give 5s for a
  reserve match against 10s for the first team (sourced: the Derby County minute book, press description). Blackburn
  named a reserve side on Christmas Day 1890 to save men for Boxing Day (sourced). Which local leagues reserve sides
  joined in 1888-92 is **not researched**: placeholder.
- **In the code today:** "reserves" are only the men off the sheet (`tables/squad/TeamSheetEditor.java:184`); no second
  sheet, no second-team fixture. Dated practice matches arrive with FS-01c.

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | none | Nothing in December: it is a new system with a cost in simulation time for every club | | | | | | |
| Mid | RES-01 | The second eleven: a second sheet (the committee picks it unless you do) and Saturday friendlies on the instant result | L | B3 | FS-01c, FC-01a; **R-FUT-D28** | match pay: sourced for one club; gates: placeholder | every League club runs one by the same path | v0.9 |
| Mid | RES-02 | Who plays there: trialists, men back from injury, men left out; minutes count for condition, marks and what the judges have seen | M | B3 | RES-01, SCT-02 | none new | same rule | v0.9 |
| Long | RES-03 | Reserve competitions as data, per season pack | M | B3 | research per pack | to be sourced | every club in the data | 1.0 or later |

**Risks.** A second match per club per Saturday doubles the off-screen simulation; RES-01 needs a time budget
before it is cut. Squads of 1888-89 are small (204 squad places are still placeholders): a second eleven may show
that the data cannot fill it.

## 8. Gap 7: the squad is frozen between Aprils

- **What CM did:** release, transfer-list, and renew a contract at any time.
- **The 1888 form:** no transfer fees and no retained-and-transfer system before 1893. An engagement runs to 30 April;
  a club can **let a man go** during the season, and he may then sign elsewhere, with the Council's consent for a
  second League registration (sourced: `era/` data and the registration rules in the game). What a released man was
  paid is a **placeholder**.
- **In the code today:** retain or release only in the 16-30 April window (`engine/contracts/ContractManager.java:47`);
  an open offer cannot be withdrawn; on 1 May the game signs men for the player (BUG-12); rival clubs approach the
  player's men, never an AI club's (`engine/recruitment/Poaching.java:1`).

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | R-07w, BUG-12, RET-01, BUG-05 (existing cards) | Withdraw an offer; the 1 May proposal; asking wages and refusal reasons; the counter-offer answers | as carded | B3, WS | as carded | as carded | as carded | v0.6.2-alpha, v0.7.0-alpha |
| Short | SQD-01 | Release a man in mid-season: the cost is shown first; he joins the men any club may approach | 75 min | B3, lane 2 | BUG-06, BUG-12; **R-FUT-D26** | pay-up rule: placeholder | AI clubs deep in debt release their least-picked man, same function | v0.7.0-alpha |
| Mid | SQD-02 | Better terms in mid-season: raise a man's wage to keep him when another club calls, or as a reward | S | B3 | MOR-01b | none new | AI clubs do the same when approached | v0.8 |
| Mid | SQD-03 | Open to offers: a circular names the men you would let go; AI clubs approach each other's men too | M | B3 | SQD-01 | approach rates: placeholder | this closes the AI gap | v0.8 |
| Long | (pack) | The retained-and-transfer system and fees arrive with the 1893 pack, after 1.0 | L | | later packs | sourced per pack | every club | after 1.0 |

**Risks.** A free release would let the player dump wages at will: the pay-up cost and the committee's word must
bite. AI releases move seeded squads: re-pinned on purpose.

## 9. Gap 8: no discipline

- **What CM did:** bookings, sendings-off and suspensions from the first edition.
- **The 1888 form:** no cards (never-list). The referee, off the pitch until 1891, could have a man **ordered off**;
  the Football Association could **suspend** him. A club could suspend its own man (section 3). Rates and the length
  of FA suspensions in 1888-92 are **not sourced**: placeholder, with a research lane first. No League fine for a late
  or weakened team could be confirmed.
- **In the code today:** only injury and registration make a man unavailable (`engine/injuries/Availability.java:15`;
  the class already names suspension as the next reason). ROADMAP's E-03 lists rare sendings-off for the physics
  engine; the instant result has none.

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | DIS-01 | The club's own discipline, with "suspended by the club" as a new reason a man cannot play (card in section 3) | 90 min | B3, lane 2 | as in section 3 | as in section 3 | as in section 3 | v0.7.0-alpha |
| Mid | H-DIS | Research: sendings-off and FA suspensions 1888-92, with sources and a confidence | S | either | none | this is the data | | v0.8 |
| Mid | DIS-02 | Ordered off, then suspended by the FA by letter with dates. In the instant result the man rides the existing "man off the field" input, so the engine code does not change | M | B3 | H-DIS; **R-FUT-D29** | rates and lengths: placeholder until H-DIS | every club, same roll | v0.8 |
| Long | (with MATCH-05) | The referee on the pitch from 1891: his decisions are final; protests | M | B3 | the 1891-92 pack | sourced (`era/` data) | every club | 1.0 |

**Risks.** DIS-02 does not edit `InstantMatchEngine`, but it feeds it one more man off the field: rare, yet goals per
game fall a little. The producer may read that as engine work (R-FUT-D29). A suspension the player cannot foresee
reads as a random punishment: the letter must give the offence and the dates.

## 10. Gap 9: gate and ground are not levers

- **What CM did:** CM never let the manager set prices; ground and facility upgrades came with CM 99/00. Here the era
  gives more than the old games did.
- **The 1888 form:** **the price at the gate.** Burnley charged 4d and Bolton 3d and 6d, the stand extra, in 1888-89;
  smaller grounds 2d to 4d (sourced: `docs/data/history/GROUNDS_1888-89.md`, in `economy.json`). A friendly crowd fell
  in 1891 when League prices were charged (sourced). Season tickets at 12s 6d and a guinea (sourced: Everton, 1890).
  A **League minimum** existed early but its amount and year are **not confirmed**: it is left empty in the data, not
  enforced. **Ground works in the close season:** stands paid for by a president (370 pounds, 1887-88) and new
  turnstiles (1889-90) are sourced examples (Everton); a general price list is a placeholder.
- **In the code today:** each club's admission is data, by standing and kind of match (`data/ClubEconomy.java:64`,
  read by `engine/temporal/MatchScheduler.java:42`); capacity, rent and ownership are data (`data/Stadium.java:46`).
  Nothing can be set or built.

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | FC-01c (existing card) | The gate book: expected and actual takings | 75 min | B3 | as carded | as carded | as carded | v0.6.2-alpha |
| Short | GATE-01 | The price at the gate: set the admission for League, cup and friendly matches in sourced steps; the gate book shows what it did | 90 min | B3, lane 2 | FC-01c; **R-FUT-D25** (amends Motion 5) | steps 2d to 6d: sourced; how the crowd answers: placeholder; League minimum: empty | AI clubs price through the same function and keep their data price this season | v0.6.2-alpha |
| Mid | GATE-02 | AI clubs raise and lower prices; holiday and cup prices; season tickets and subscriptions set at the annual meeting | M | B3 | GATE-01, AGM-01b | ticket prices: sourced for one club; the rest placeholder | this is the AI side | v0.9 |
| Mid | GRD-01 | Ground works in the close season: a stand, banking, fencing, press seats; by the club's money or a patron's loan; ready by a date | M | B3 | AGM-01b, COM-01; the rollover | two sourced examples; the price list placeholder | AI clubs build by their balance, same list | v0.9 |
| Mid | GRD-02 | Turnstiles and gatemen: less of the gate goes missing | S | B3 | GRD-01 | the purchase: sourced; the leakage: placeholder | same rule | v0.9 |
| Long | GRD-03 | Landlord, patron and company (section 4); a move of ground | L | B3 | research | to be sourced | by each club's history | 1.0 or later |

**Risks.** GATE-01 adds an elasticity nobody has measured: with the price untouched nothing moves, and the number
stays a listed placeholder until the calibration pass. Gate prices and ground works are on the December OUT list
(Motion 5): GATE-01 enters only by R-FUT-D25; ground works stay out. A price that is always best at one step is not
a decision; the first played weeks will show it.

## 11. Gap 10: baseline quality of life

- **What CM did:** by 2001 the series had search, filters, comparison, notes and keyboard play.
- **The 1888 form:** the same tools in the desk's dress: a "To answer" tray, a pencil note in the book, a finder.
  None is an anachronism; they are how the player reads the simulation.
- **In the code today:** no search box anywhere in play (`tables/inbox/InboxScreenTable.java:318`); sorting on the
  squad list only (`tables/squad/PlayersListTable.java:126`); the player page has no button
  (`tables/player/PlayerDetailScreenTable.java`); a toast manager with one caller (`screens/MainGameScreen.java:143`);
  Space does not Continue (`screens/MainGameScreen.java:186`).

| Horizon | Id | Goal | Size | Machine | Needs | Data (D30) | AI side (D31) | Release |
|---|---|---|---|---|---|---|---|---|
| Short | DESK-01b/c/d, DESK-02, QOL-01, QOL-04, QOL-05, QOL-06, PT-C04s, PT-C04b, FC-01d (existing cards) | Reply tray, keys, squad columns, filters, compare, deadlines, likely opponents | as carded | WS, B3 | as carded | none | none | v0.6.2-alpha |
| Short | QOL-12 | A pencil note on a man, kept in the save and marked in the squad list | 45 min | WS, lane B | QOL-04, SAVE-01 | none | none (the secretary's own book) | v0.6.2-alpha |
| Short | QOL-11 | Find: one box in the top bar for men, clubs, letters and notes | 75 min | WS, lane B | DESK-02, QOL-12 | none | none | v0.6.2-alpha |
| Mid | QOL-13 | Sort and filter on the lists still without them: the job board, match history, the gate book | S | WS | D36-9b | none | none | v0.8 |
| Mid | QOL-14 | The letter tray: search inside it, and file a letter away | S | WS | DESK-01b, QOL-11 | none | none | v0.8 |
| Long | MOD-01 | A drop-in folder for language and data packs; themes | M | WS | the pack format frozen at 1.0 | none | none | 1.0 |

**Risks.** Search must not leak what the club does not know: QOL-11 finds only men the club has heard of.

## 12. The other Missing and Partial rows

Rows of the ledger outside the ten gaps, grouped. "Not planned" rows stay Missing on purpose (R-FUT-D30).

| Group | Rows | Horizon | Id | Note |
|---|---|---|---|---|
| Match day | 2D pitch view; highlights and match speed; match statistics; weather and pitch; touchline shouts; team instructions | Long | MATCH-04, MATCH-06, STAT-01 | All wait for E-06 or for the calibration pass |
| Match day | Spoken commentary; 3D match view | Not planned | | Sound is not gameplay; no new viewer |
| Tactics | Set-piece takers | Long | MATCH-05 | The penalty kick arrives in 1891; the attributes exist |
| Tactics | Individual player instructions; positions with and without the ball | Not planned | | Eleven named places is the era's tactic; an opt-in anachronism at most |
| Training | Individual or group training focus | Long | TR-2 (existing design) | With the training design, after TR-8 research |
| Medical | Treatment choices | Long | MED-01 | The trainer's sponge, a bone-setter, rest: with VH-1 research |
| Scouting | Player career history; generated players | Mid | HIST-01, AGE-01 | A career table once a second season exists; pools replace men who retire |
| Scouting | Real-player database | Long | H-lanes, PH-01 | 204 squad places are placeholders; 1.0 asks a source per record |
| Staff | Assistant and delegation | Long | DEL-01 | "Leave the eleven to the committee" for a run of weeks |
| Youth | Ageing and retirement | Mid | AGE-01 | Needed before the second season is played: with the 1889-90 pack |
| Media | Newspaper coverage | Mid | NP-01 to NP-03 (existing) | Other clubs' results and one line of rumour |
| Career | Career record | Mid | AN-02 (existing) | The record book needs two played seasons |
| Career | Manager reputation; the manager's own contract | Short | BUG-10, AGM-01b (existing) | Standing checked; the salary paid; re-engagement at the meeting |
| Career | Several managers on one machine; network play | Not planned | | One career; a hot-seat mode could be asked for after 1.0 |
| World | AI managers change jobs; the world beyond your division | Long | JOB-02, WLD-01 | To be traced and played; a second competition arrives with a later pack |
| Interface | Skins and themes | Long | MOD-01 | With the mod folder |
| Saving | Community mods; custom leagues and databases | Long | MOD-01, the four packs | Seasons as data packs is the 1.0 definition |
| Saving | Official data editor; in-game editor | Not planned | | The data is open JSON in the repository |

## 13. Timeline

| When | Tag | Enters (new ids in bold) | Gaps moved |
|---|---|---|---|
| 2-12 Dec | `v0.6.2-alpha` (15 Dec) | the carded chunks 1-8 and 10-11; **SCT-01, MOR-01a, MOR-01b, GATE-01** (BOOK3PRO lane 2, 7-11 Dec); **QOL-12, QOL-11** (WORKSTATION lane B, 11 Dec) | 1 (ticker), 2, 3 (why), 4, 9, 10 |
| 16-18 Dec | `v0.7.0-alpha` (23 Dec) | chunks 9, 12, 13; **DIS-01** (16 Dec), **SQD-01** (18 Dec) | 2, 3, 7, 8 |
| January 2027 | | the hand-played 1888-89; H-DIS; SCT-03; decisions D24 and D27 to D29 take effect | baseline for the mid horizon |
| February 2027 | v0.8 | **CMP-02, MATCH-01, MATCH-02, MOR-02, MOR-04, COM-01, FAN-01, SCT-02, TRN-01, TRN-02, SQD-02, SQD-03, DIS-02, QOL-13, QOL-14** | 1, 2, 3, 4, 5, 7, 8, 10 |
| March 2027 | v0.9 | the 1889-90 pack (PK-01) with **AGE-01, HIST-01**, AN-02, NP-01 to NP-03; **MATCH-03, MOR-03, FAN-02, RES-01, RES-02, GATE-02, GRD-01, GRD-02** | 1, 2, 3, 6, 9 |
| to 1.0 | 1.0 | packs 1890-91 and 1891-92; **MATCH-04, MATCH-05, TRN-03, RES-03, MED-01, GRD-03, DEL-01, JOB-02, WLD-01, MOD-01**; VH-1 to VH-7, TR-1 to TR-8 | 1, 2, 5, 6, 9 |
| after E-06 | | **MATCH-06, STAT-01**; R-06a to R-06c | 1, 4 |

New items: **8 short** (cards), **27 mid** (CMP-02, MATCH-01 to 03, MOR-02 to 04, COM-01, FAN-01, FAN-02, SCT-02,
SCT-03, TRN-01, TRN-02, RES-01, RES-02, SQD-02, SQD-03, H-DIS, DIS-02, GATE-02, GRD-01, GRD-02, QOL-13, QOL-14,
AGE-01, HIST-01), **13 long** (MATCH-04 to 06, STAT-01, DIS-03, TRN-03, RES-03, MED-01, GRD-03, DEL-01, JOB-02,
WLD-01, MOD-01). Month names for v0.8 and v0.9 are proposals; a 0.x.0 tag needs the hand-played script (D36-1).

**December capacity, honestly.** WORKSTATION has 28 lane-days (two lanes, 2-15 Dec). The merge of PT-D01 and PT-D02
gave lane B back 11 and 12 Dec. This plan uses **one** of them (Fri 11 Dec, 120 minutes) and leaves 12 Dec for fixes;
about 9.5 lane-days of 28 (34%) stay reserved. BOOK3PRO may run a second lane since 1 Dec: the six cards take six of
its days (7, 8, 9, 11, 16 and 18 Dec; 8 hours 15 minutes of lane time), all after sitting 1's report as Motion 4 asks;
its other days stay for sitting fixes, so more than a third of BOOK3PRO's lane-days are still reserved. Nothing
carded before is displaced. The scarce resource is the four sittings: the eight cards add six check lines to sitting
3 and two to sitting 4. If a sitting's fix list is longer than a day, the PM drops parity cards in this order:
MOR-01b with MOR-01a, GATE-01, SQD-01, DIS-01, QOL-11, SCT-01, QOL-12.

## 14. Expected parity after each horizon

The same scoring as section 1, applied to the status each row would have **if every item of the horizon lands and is
played**. These are ceilings, not forecasts.

| After | CM1 | CM2 | CM 01/02 | What moved |
|---|---|---|---|---|
| Today (1 Dec 2026) | 83% | 70% | 55% | |
| Short, the 56 cards already planned | 86% | 76% | 62% | 16 rows to Has (reply tray, Continue, keys, squad list, condition, opinions, compare, forecast, why line...) |
| **Short, with the 8 parity cards** | **90%** | **81%** | **69%** | + search, notes, watch trips, mid-season release, fines to Has; morale, talks and discipline to Partial |
| **Mid** (v0.9) | **97%** | **91%** | **82%** | + in-match orders, morale, the unhappy man, the trainer, trials, motions, ground works, supporters, FA suspensions, retirement, the paper, records to Has; the second eleven to Partial |
| Mid, if R-FUT-D24 is answered B | 95% | 90% | 81% | in-match changes and morale stay Partial |
| **Long** (1.0) | **100%** | **96%** | **94%** | + the second eleven, treatment, individual training, set pieces, statistics, delegation, the world beyond the League, packs and mods |

Has-only figures for the same rows: 79 / 69 / 57 after short, 93 / 87 / 76 after mid, 100 / 96 / 93 at 1.0.
What stays Missing at 1.0 by choice: spoken commentary, individual instructions, positions with and without the ball,
several managers on one machine and network play. The 19 anachronism rows stay out of every sum.

## 15. For the producer to decide (R-FUT-D24 to D31)

These ids continue the review's series (R-FUT-D10 to D23); they are not the D-numbers of ROADMAP. Option A is what
this plan assumes. D25 and D26 change what the review voted for December: they need an answer before 7 Dec, and
until it comes the six cards of chunk 15 do not start. QOL-11 and QOL-12 need no decision.

| Id | Question | A | B | Recommended |
|---|---|---|---|---|
| **R-FUT-D24** | May the instant result change after the break? (amends D40-2 for one class) | **From January, `InstantMatchEngine` only: a two-half result (MATCH-01 to 03) and spirits as a side factor (MOR-03). `match/ecs`, the viewer and calibration targets stay frozen; the calibration contract test must hold** | Frozen until E-06: in-match decisions wait for the watched engine | **A** |
| **R-FUT-D25** | Amend Motion 5 (R-FUT-D15): two OUT items into December? | **"Go and watch him" (SCT-01) and gate prices (GATE-01) are carded on BOOK3PRO's second lane, with the fare and the crowd's answer as placeholders. Season tickets, ground works and the rest of the list stay out** | The OUT list stands; both wait for January | **A**: the hook and the price steps are in the code and data today |
| **R-FUT-D26** | Four cards outside the ranked set in December? (amends R-FUT-D14; F9 leaves the stretch list) | **Spirits (MOR-01a/b, shown in words, no effect on results), the discipline case (DIS-01) and mid-season release (SQD-01), after sitting 1** | Wait for the hand-played season | **A** |
| **R-FUT-D27** | Trials without the watched engine? (amends D28 Q4) | **A trial in a practice match on the instant result in the mid horizon (SCT-02); the scenes (R-06) stay for the physics engine** | Trials wait for R-06 | **A** |
| **R-FUT-D28** | A second eleven? | **Friendlies only, in v0.9 (RES-01, RES-02), after a time budget is measured; competitions as data later** | After 1.0 | **A** |
| **R-FUT-D29** | Sendings-off and FA suspensions on the instant result? | **In the mid horizon (DIS-02), after a research lane; the ordered-off man uses the existing "man off the field" input and the engine code is not edited** | With the 1891 laws at 1.0 | **A** |
| **R-FUT-D30** | The rows left Missing on purpose (section 14)? | **Confirmed: they are not chased, and the never-list stands** | Bring one in (say which) | **A** |
| **R-FUT-D31** | A parity figure per release? | **The ledger is re-scored at each tag and the three figures are printed in the release notes; no figure is a target by itself** | No figure | **A** |

## 16. Sources for the era facts

- Repo: `docs/data/history/RECRUITMENT_1888-1900.md` (committees pick, watching, trials, the press on trialists);
  `docs/data/history/GROUNDS_1888-89.md` and `seasons/1888-89/economy.json` (admission prices); `era/` data (laws by date).
- Everton, annual meeting of June 1888 (press transcription): https://playupliverpool.com/1888/06/12/everton-fc-the-annual-meeting-of-1888
- Everton, balance sheet and annual meeting of June 1890 (press transcriptions): https://bluecorrespondent.co.uk/1889-90/june1890.html
- Derby County minute book, February 1888 to June 1889 (press description): https://www.thelondoneconomic.com/sport/football/book-dating-back-to-1888-provides-insight-into-britains-first-professional-footballers-96840/
- Christmas football 1888-90 (the Blackburn reserve side): https://www.fourfourtwo.com/features/victorian-tradition-lost-history-football-christmas-day
- Not confirmed, and so not in data: the League's minimum admission; League fines; FA suspension lengths; fares.
- The review this plan extends: [../analysis/COUNCIL_FUT-02_2026-12-01.md](../analysis/COUNCIL_FUT-02_2026-12-01.md) (Motion 5 is the OUT list).
