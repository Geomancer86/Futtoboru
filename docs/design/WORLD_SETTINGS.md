# World settings: Historical, Living History, Sandbox (DSN-WORLD-D, D61 Q-2 and Q-3, track F9)

Status: **design only, nothing built.** Written 2026-12-04 against develop `6f5b59c5`; the code named below was read,
nothing was run. Read with: [../VISION.md](../VISION.md) (pillar 2 and the Never list), [WORLD_DIVERGENCE.md](WORLD_DIVERGENCE.md)
(how closely a career follows history: a different dial, see section 1), [ERA_EVENTS_PROPOSAL.md](ERA_EVENTS_PROPOSAL.md),
[STAGING_SCHEMA_PROPOSALS.md](STAGING_SCHEMA_PROPOSALS.md) section 11 and `docs/data/staging/proposed/activation_ACT-01.json`
(on `origin/research`), ROADMAP D61.

## 1. What this page decides

D61 Q-2 approved three **world settings**. They answer one question: **who decides when a rule or an invention arrives?**

| Setting | Who decides | Default | Label on screen |
|---|---|---|---|
| **Historical** | the calendar: every rule arrives on its sourced date, as today | yes | none |
| **Living History** | the world: simulated meetings vote the rules in when pressure builds; disasters come from the world's state | no | "The game's own history" |
| **Sandbox** | the player: picks rules at New Game | no | "Anachronism" |

Two dials, kept apart so they never get tangled:

- **World setting** (this page): when do laws, technology and events arrive?
- **World divergence / source** (WORLD_DIVERGENCE: real start, guided, invented men, invented world): who is in the
  world? Any setting combines with any divergence choice, except that WORLD_DIVERGENCE option B ("guided by the record")
  and Living History contradict each other (B leans AI choices to what happened; Living History lets rules differ), so
  the New Career screen greys B when Living History is on.

Vision check. Pillar 1 (era truth) holds in all three: a law never arrives before the invention or the need it answers,
and every real rule keeps its sourced text. Pillar 2 ("history is the start, never the script"): Historical is
the sourced calendar of **inputs** (class I of WORLD_DIVERGENCE section 2); Living History turns those inputs into
**outcomes** of the simulation, which is closer to pillar 2, not further. Never: "no anachronisms by default" holds
(Historical is default; Sandbox is labelled and off at New Game); "no scripted history" holds (a disaster is a
hazard with a cause, never an event on a date, section 5).

## 2. The activation fields (what the data says)

Every rule, equipment or authority event in `era/events.json` carries four optional fields (STAGING_SCHEMA_PROPOSALS §11;
first triage of 78 events in ACT-01: Q 11, V 37, T 14, E 16, S 0; 14 coded, 64 not):

| Field | Meaning | Read by |
|---|---|---|
| `activation` | **Q** quality of life, on in all seasons, no vote. **V** votable. **T** technology floor. **E** event. **S** sandbox only. Absent = `E` | all three settings |
| `earliest` | T: the invention or first-use date; V: an optional date before which no meeting may pass it | Living History, Sandbox |
| `pressure` | V: the pressure word that drives the vote (vocabulary in section 4) | Living History |
| `coded` | every effect param has a code reader. False = news only or unmapped | build rule below |

**How they are read at load.** `EraProfile.parse` reads the four fields into `EraProfile.Event` (new optional record
components, defaults above; old files parse unchanged). Nothing else in the loader changes. The validator (later) checks
the enum, that `earliest` is a date, that a T event has `earliest`, and that a V event with `coded: true` has a
`pressure`. A mod's events use the same fields.

**Build rule.** A V event that is not coded cannot be voted: it appears in the meeting minutes as "carried, no effect
yet" and is listed in the placeholder register (PH-01). So 40 of the ACT-01 events with a real effect and no reader
are work for the F6 rules lanes, not for this page.

**What each class does in each setting.**

| Class | Historical | Living History | Sandbox |
|---|---|---|---|
| Q | on from the event date (or from the start) | same | same |
| V | on its sourced date | enters by vote; may come earlier, later or never within the bounds of section 4 | picked by the player; any date |
| T | on its event date | cannot fire before `earliest`; then on its date or by vote | the player may pick it at any date (labelled) |
| E | on its date | wars: on their date; disasters and scandals: hazards (section 5) | wars off unless picked |
| S | hidden | hidden | pickable only here |

## 3. Historical: unchanged, and guarded

Historical is today's game. It reads `EraRules.at(date)` with the profile exactly as loaded; no ledger, no meetings, no
hazards, no new random stream. The activation fields are parsed and ignored.

**The guard (a card, not a promise).** `HistoricalIdentityTest`: (1) for dates 1888-09-01, 1891-09-01, 1900-01-01 and
1925-09-01, `EraRules.at(date).asMap()` is equal with the new code and with a pinned dump taken before the change;
(2) a 3-season bot run on a fixed seed produces the same table hash as before; (3) a new Historical save writes no key
beyond today's (section 8); (4) loading an old save gives mode Historical. The test lives in the same lane as the first
code card (W-02) and every later card runs it as one of the guards.

## 4. Living History

### 4.1 The idea in one paragraph

Before the career's start date the world is history: every V and T rule dated earlier is in force. After the start,
each V rule that has not yet happened waits for a **motion**. A motion forms when the world's pressure on that rule's
subject has been high for long enough; a **body** meets on a fixed date each year; the members **vote**; the rule passes
or is carried over. In a quiet world a rule comes late; in a bloody one it comes early. The historical date is only a
reference point (the **anchor**): it sets where the bounds sit.

### 4.2 Bodies and meetings

The body of each rule is its event's `authority`. Meetings are on the calendar the era data already knows, and are
data (`era/bodies.json`, new, per country): body id, name, month, members, weights, majority.

| Body | Meets | Members and weight (as sourced in the pack) | Majority | Passes |
|---|---|---|---|---|
| **IFAB** | June, once a year (from 1886) | one seat per founding association; weights and majority as the pack sources them | the pack's (two thirds of the weight in the 1880s pack data, to be verified) | the laws of the game: `rules.*`, `pitch.*`, `ball.*` |
| **FA** | AGM in June, council monthly in season | clubs and county associations by the pack's roster | simple majority; two thirds for a law change | FA rules, cup rules, amateur and professional status |
| **League AGM** | late May or June | the member clubs, one vote each | three quarters for the League's own rules, the sourced rule in `league.*` | `league.*` (size, divisions, promotion, wages, retain and transfer) |
| national bodies (SFA, FAW, IFA...) | per pack | per pack | per pack | their own `league.*` and, through IFAB, laws |

A pack with no body data for an authority falls back to "the authority decides on its date" (that rule behaves as in
Historical and says so in the minutes). So Living History grows pack by pack, never as a wall of missing data.

### 4.3 The pressures and how they are measured

A pressure is a number 0-100 per word, measured from the save once a month (1 of each month, after the day's matches)
over a rolling window of the last **three seasons** (one season in the first year of a career, so nothing starts
at zero by default: the baseline of section 4.4 fills the window). 50 means "as the era baseline"; the measure is a ratio
to the baseline of the same date, so a rule that raises goals does not keep the pressure on forever.

| Pressure word | Measured from | Raw measure | Direction |
|---|---|---|---|
| `injuries` | `engine/injuries` records and match logs (`injury caused by a foul` flag on the incident) | injury-days per 1 000 player-matches, and the share caused by fouls | high = rise |
| `scoring` | results (League and cups, all countries in the world) | goals per match | far from baseline either way (a rule can answer too few and too many; each V event carries `direction`) |
| `crowd-safety` | `engine/grounds`, gates against capacity, ground incidents | share of matches with a gate above 90% of safe capacity, plus injuries to spectators | high = rise |
| `solvency` | `engine/finances` of every club | share of clubs with a negative balance two quarters running, and failures | high = rise |
| `wages` | `engine/contracts` | wage bill over income, median and top 10% | high = rise |
| `competitiveness` | tables | share of titles won by the same club, gap between first and fifth | high = rise |
| `discipline` | `engine/discipline` | cautions, suspensions and fights per match | high = rise |
| `officiating-disputes` | match logs (appeals, abandoned or protested matches) | disputes per 100 matches | high = rise |
| `league-size` | competitions | applicants per place; clubs outside the League | high = rise |
| `time-wasting`, `fixture-congestion` | match logs; the calendar | stoppages per match; matches in the busiest 14 days | high = rise |

A measure needs a reader before it joins the vocabulary (the ACT-01 rule "add words only with a reader"). First cards
build the six that have data today: `injuries`, `scoring`, `crowd-safety`, `solvency`, `competitiveness`, `wages`.
The rest read as 50 (neutral) until their reader exists, and their rules then follow the anchor date, which is
Historical behaviour.

**The pressure ledger** is part of the save: for each word, the last 36 monthly values (small integers), the streak
(months above the formation level) and the date of the last meeting that treated it. It is derived data: it can be
rebuilt from the save's records, but is saved so a later change to a measure does not rewrite the past.

### 4.4 How a motion forms, votes and passes

Steps, run at each body's meeting date (all random draws from the stream `fork("meetings").fork(<body>).fork(<year>)`,
so the same seed and the same world give the same meetings):

1. **Candidates.** Every V event of the body that is not yet in force, not before its `earliest`, and whose requirements
   (`requires`, and any T floor it names) are in force.
2. **Motion forms** when the event's pressure has been at or above **60** for **three months in a row** (or ten months
   of the last twelve), at the last measure before the meeting. Pressure 60 to 80 puts it on the agenda as a *proposal*;
   above 80 as an *urgent motion*. The proposer is a member chosen by stake (the club or association hurt most: most
   injured players, biggest deficit); the player's club is chosen like any other, so the secretary can be the proposer.
3. **Support.** Each voter's support is a sum of small terms, each shown in the minutes ("why" lines, VISION):
   the pressure level; the voter's own state (a club with many injured men favours the safety law; a club in the red favours
   a wage cap; a champion distrusts a levelling rule); the voter's rivalry or friendship with the proposer; the era's
   conservatism (a body that has just changed a rule is slower to change it again); and a draw within a band so a
   close vote is really close.
4. **Vote.** Support at or above the body's majority carries. Close votes (within 5% of the line) are recorded as
   "narrowly". A failed motion keeps its streak and returns next year with 5 points of extra pressure ("the matter
   will return"), so rules cannot be blocked for ever.
5. **Commencement.** A passed rule takes effect on the next 1 September (or the sourced commencement offset of the
   event), with the event's own `adoptionSeasons` ramp (EraProfile.Effect). The inbox gets the announcement the
   existing `EraEventScheduler` sends, with new minutes text (section 7).

**Bounds.**

| Bound | Rule |
|---|---|
| Earliest | `max(event.earliest, anchor minus 8 seasons)`; and never before the career's start date. A V event with no `earliest` has the 8-season default; a T floor in `requires` always applies. |
| Latest | **anchor plus 8 seasons**, the "long stop": at that meeting the rule passes with a "carried by custom" mark (the world drifted, the habit became the law). Q events have no bounds. |
| Rate | at most 3 laws per body per year, urgent motions first; a stack of passed rules waits a year, so a bad season does not rewrite the rulebook in one June. |
| Sequence | chains in `requires` are kept (the penalty area is painted before the law that uses it). |

The bounds are what make Living History fair: a player who knows history is never certain, and a run is never
unrecognisable. Producer may widen or narrow the 8 (open question 3).

**Calibration of the first numbers.** All of 60, 3 months, 8 seasons, 5 points are `placeholder` (D30) and live in
`era/livinghistory.json`, not in code. No tuning until playtesters complain (no early calibration rule).

### 4.5 Technology floors (T)

A T event is an invention: it fires on its sourced date, but **never before `earliest`** and, if the event needs a
V rule, the rule cannot pass before the floor. In Living History a T event may also arrive **later** than its date
when the world is poor: a T event with `pressure: solvency` or `wages` waits until the median club could afford it
(an optional `affordability` line in the event, a card for the data lane). Floors protect pillar 1: no goal nets before
the net exists, no floodlights before the lamps.

### 4.6 Events (E): wars, then hazards

- **Wars and dated records** (E, no hazard) fire on their date in every setting except Sandbox with them off. Their
  effects (call-ups, fixtures, attendances) are the sourced events as today.
- **Disasters and scandals** are never scripted (D17, VISION Never). In Living History each is a **hazard** (section 5).
- Dated records of things the world decides (a club's founding, a champion) are **not** events: they are outcomes,
  produced by the simulation.

## 5. Disasters and scandals from the world's state

A hazard has a **kind**, a **cause measure** read from the save, a **monthly chance** and an **effect**. The chance is
`base x cause`, drawn from `fork("hazards").fork(<kind>).fork(<yyyymm>)`. Bases are `placeholder` and tiny (a stand
collapse is rare in a well-kept league).

| Hazard | Cause measure (state) | Effect | Feeds pressure |
|---|---|---|---|
| Crowd crush or stand collapse | gate over safe capacity at big matches; old timber stands (ground age, capacity history); weather | dead and injured spectators, a ground closure, a fine; press campaign | `crowd-safety` |
| Fatal accident on the pitch | rough play and no goalkeeper protection; injury rate | a death, fixture postponed, the coroner's inquest | `injuries` |
| Bribery or match-fixing scandal | a club in debt, a win bonus culture, low wages | a suspension, a points deduction, a banned official | `discipline`, `solvency` |
| Club collapse | negative balance for four quarters, falling gates | the club folds or is taken over; a place opens | `solvency`, `league-size` |
| Pitch invasion or riot | big derbies, rivalry, a crowd over capacity, a decision disputed | an abandoned match, a closed end | `officiating-disputes`, `crowd-safety` |
| Fraud by an official | a secretary with the money and a weak auditor | a missing fund, a sacking | `solvency` |

A disaster is never an event the game announces ahead of time; it happens, the press covers it (section 7), and the
**next pressure measure rises**, which may produce a motion at the next meeting (a ground-safety law after a collapse).
That chain is the story: it comes from the simulation. Hazards use the state the game already tracks; each needs its
own reader card, and a hazard whose cause measure does not exist is simply not rolled.

Historical never rolls hazards; the real disasters of the sourced record (Ibrox 1902) stay dated news and effects, as today.

## 6. Sandbox

The player chooses the rules; the game labels it for what it is.

**What is picked.** At the New Career World step the preset dial gains a fourth value, **Sandbox**, labelled "Anachronism:
you choose the rules; no meeting will vote". It opens a **Rule book** panel: one row per V, T and S event (name, sourced
date, class, on or off, a date picker limited by `earliest` unless "ignore technology floors" is ticked). Each row
shows what it does ("Penalty kick: awarded for a foul inside 12 yards"), taken from the event's own message text.
Defaults: all rules on their sourced date, so a Sandbox with nothing changed is Historical with a label.

**What Sandbox adds** that no other setting has: S events (modern ideas: substitutes, cards, back-pass rule), floors lifted
on request, wars off, hazards off or on (two ticks), and the tactic era gates lifted (this is today's
`WorldOptions.ANACHRONISM`, TAC-13: it becomes one of the rows rather than a separate setting).

**How it grows from the code.**

| Today | Becomes |
|---|---|
| `WorldOptions.ANACHRONISM` ("true" lifts tactic era gates) | stays the tactic row; Sandbox sets it on when the player ticks "modern tactics" |
| `RealismPreset` HISTORICAL, BALANCED, CUSTOM; TODO "Sandbox preset" | adds `LIVING` and `SANDBOX`; each preset sets `worldMode`, inflation and (Sandbox) a default rules list |
| `RealismPreset.apply()` sets inflation | also sets `worldMode`; a hand change of a governed row turns the dial to Custom, as today |
| `nonDefault(game)` badges | adds `worldMode`, and "sandbox rules: N changed" |

**Rules for fairness to the other settings.** Sandbox saves are **marked** (`worldMode = sandbox`), never mixed with
history screens (the "Players of the era" and "Rules of the game" history lists show the real date; the rule in force
shows "your pick"), and any record or achievement tag reads "Sandbox". A Sandbox career can **not** be switched to
Historical later; Historical can not be switched to Sandbox (the setting is fixed for the save, like the engine pick).

## 7. AI clubs, the press, the player

**AI clubs** get every system the player's club has (CLAUDE.md D31). They are voters, proposers and users:

- **At meetings** they vote by the support formula of section 4.4, with their stance computed from their own state
  (the same function the player sees in the "why" line). A rival that is hurt by a rule opposes it; a collapsing club
  wants the wage cap.
- **After a rule** they adapt: a club with a deep squad is less hurt by a safety law; clubs that cannot afford a T
  invention buy it later (nets, boots, a ground upgrade) according to money, as in the existing systems.
- **In hazards** a club's own risk (ground, debts) is what the hazard reads, so AI clubs have bad luck on the same terms.

**The press** reacts at three moments, through the existing inbox and the press systems:

| Moment | Message | Source of text |
|---|---|---|
| a pressure crosses 60 | an editorial ("Too many hurt this winter") with the number in plain words | new keys `world_press_<word>_rising` |
| a meeting | the minutes: who proposed, who voted how, narrowly or not, the "why" lines | new keys `world_minutes_*`; formatted by `EraEventScheduler.build`-style code |
| a hazard | a news story of the event and, a month later, an inquest or campaign | per-hazard keys |

A rule that passes is announced the same way era events already are (`ERA_EVENT` message, AUTHORITY category), so
inbox handling, "announced" ids in the save and tests stay as they are. All new keys go in
`mods/language/fragments/en_uk/WORLD-*.properties` (CLAUDE.md).

**The player** is a member of the meeting wherever the club has a vote: League AGM (always, as a member), FA AGM (if the
club's status allows). The secretary may second a motion, whip a rival, abstain, or speak, with no new screens beyond
the inbox letter and a "Meeting" card in the existing Authorities page. A rule the player's club helped carry names the
club in the minutes.

## 8. What a save stores

All new content is optional and absent in Historical, so old saves load unchanged and `saveVersion` stays 3 (optional
text values as CRAM-WORLD did), unless `SaveCodec` cannot take a list-valued field (then a version step, BOOK3PRO's call).

| Key / field | Where | Content | Historical writes it? |
|---|---|---|---|
| `worldMode` | `SaveGame.world` map (TreeMap of text) | `living` or `sandbox`; absent = historical | no |
| `rulesLedger` | `SaveGame` list (new, optional) | per V/T event: id, state (`pending`, `inForce`, `carried`, `failed`), date in force, body, tally, mark (`vote`, `custom`, `picked`) | no |
| `pressureLedger` | `SaveGame` (optional) | per pressure word: 36 monthly values, streak, last treated date | no |
| `meetingLog` | `SaveGame` (optional) | one line per meeting: body, date, motions and tallies (feeds the Authorities page and the minutes) | no |
| `hazardLog` | `SaveGame` (optional) | hazards that fired, with their cause values | no |
| `announcedEraEvents` | existing | unchanged; a rule passed by vote adds its id | same as today |
| `sandboxRules` | `world` map or list | the picked rules and dates (Sandbox only) | no |

Load builds the **game's scheduled profile**: `EraProfile.withSchedule(ledger)` gives a profile whose events take the
ledger's date in force (not the sourced one; `null` for pending). `EraRules.profile()` returns that profile when the
game has a ledger, else the loaded profile untouched, so a Historical game goes down exactly today's path. The
seed is the career seed (`SaveGame.seed`) and the streams are named forks, so a save plus a seed reproduces the future.

## 9. The governing-body career (GB-1..GB-4, D61 Q-3)

The governing-body career is the **same machinery with a seat at the table**: it adds roles, not systems.

| Step | Seat | What the player does | Vote |
|---|---|---|---|
| **GB-1** | the club's delegate to the League AGM, then the FA | speaks and votes for the club; seconds motions | one vote, as the club |
| **GB-2** | League management committee | drafts the agenda, hears appeals and fixture disputes, proposes motions | a committee vote, and the chair breaks ties |
| **GB-3** | FA council | the same at national level; admits clubs; names selection committees | a council vote |
| **GB-4** | president | sets the agenda, receives deputations, holds a casting vote; speaks in public | a casting vote |

Each step is reached by being asked (Standing) and by the club's own situation; the club career continues beside it
(a side role). In Living History and Sandbox the role is complete; in Historical it is **ceremonial**: the player takes
the seat and may vote, but the outcome of a V event is the sourced date (the vote is shown, cannot change the date;
pillar 2 and the Historical guard). A GB-1 delegate is therefore the only part of the career in every setting.

**The five judgement indices** (words + 1-5 stars, D46; each computed from the same ledgers as section 4.3, so the player
sees why):

| Index | Measures | Raw sources |
|---|---|---|
| **Safety** | people not hurt | `injuries`, `crowd-safety`, and hazard deaths |
| **Spectacle** | the game worth watching | `scoring` near baseline, gates, `fixture-congestion` |
| **Solvency** | clubs still standing | `solvency`, `wages`, failures |
| **Fairness** | the contest honest | `competitiveness`, `discipline`, `officiating-disputes` |
| **Standing** | the player's weight in the room | votes won against votes cast, invitations, press |

The indices are measured every season end, with the previous season for trend. A rule the player proposed that passes
is judged by the next three seasons' change in the pressure it answered (Safety index up after a safety law: the
secretary sees it). No index ends the career; failing all low for three seasons loses a seat. An index never feeds a
match (D17).

The meeting machinery of section 4 has hooks, not copies, for this: `Motion.proposer`, `Voter.stance`, `Body.members`,
`Agenda.order`. Each GB step is one card (section 10) that adds seat data, a screen row and one index reader.

## 10. Build cards (45-minute lanes, in dependency order)

Sizes: S one session, M a long one, L must be split. Each card keeps the Historical guard green. Lane model tiers per
CLAUDE.md; none needs the engine. W-01..04 are the base; everything after depends on W-03.

| # | Card | Size | Depends | Content |
|---|---|---|---|---|
| W-01 | World mode key and presets | S | none | `WorldOptions.WORLD_MODE`, `recordMode/mode`, `nonDefault` badge; `RealismPreset.LIVING` and `SANDBOX` (inert); New Career World step row and "why" lines; keys in `WORLD-01.properties` |
| W-02 | Activation fields at load and the Historical guard | S | none | optional components on `EraProfile.Event`; parse; ACT-01 fields merged into core `era/events.json`; `HistoricalIdentityTest` (section 3) |
| W-03 | Scheduled profile and ledger | M | W-02 | `EraProfile.withSchedule`; `SaveGame` optional fields; `EraRules` reads the game's profile; round-trip test; identity test for `living` with an empty ledger |
| W-04 | Pressure ledger, six readers | M | W-03 | monthly measure for injuries, scoring, crowd-safety, solvency, competitiveness, wages; windows; unit tests on synthetic worlds |
| W-05 | Meetings: bodies, motion, vote, bounds | M | W-04 | `era/bodies.json` (IFAB, FA, League AGM for 1888-1893), `era/livinghistory.json` constants, the meeting date hook in the daily engine, formation, support, long stop, rate limit; seeded determinism test |
| W-06 | Minutes and press | S | W-05 | inbox letters, editorials, "why" lines, Authorities page Meeting card; keys |
| W-07 | AI stance and adaptation | S | W-05 | stance function; AI clubs vote; T-event purchase lag |
| W-08 | T floors and E wars | S | W-03 | `earliest` enforced in all settings that use it; wars dated; `affordability` optional line |
| W-09 | Hazards: crowd and collapse, club collapse | M | W-04 | the two hazards with readers; press follow-ups; pressure feedback test |
| W-10 | Hazards: scandal, accident, riot, fraud | M | W-09 | the rest, one reader each |
| W-11 | Sandbox: Rule book panel and S events | M | W-01, W-03 | picks, dates, "ignore floors", labelled in the save and history screens; finishes the `RealismPreset` Sandbox TODO |
| W-12 | Living History options and Rules page | S | W-05 | Settings World tab rows (read only), a "Rules of the game: when and how" list with the vote |
| W-13 | GB-1 delegate seat | M | W-05, W-07 | delegate role, player motions and seconding, the five indices as readers (Standing first) |
| W-14 | GB-2 committee | M | W-13 | agenda, appeals, tie-break |
| W-15 | GB-3 council and GB-4 president | L: split in two | W-14 | country-level meetings, casting vote, the four other indices |

Order for the next lanes: W-01 and W-02 together, W-03, W-04, W-05, then W-06 and W-07 in parallel, W-08 anywhere
after W-03, W-11 after W-03, W-09 and W-10, W-12, then GB. Data lanes (the F6 track) keep coding ACT-01's 40 uncoded V
events in parallel: each coded event widens what Living History can vote.

## 11. Questions, answered (D63, producer 2026-12-04)

**Answers:** 1-9 as recommended below; **10: GB-1 now**, built alongside W-01..W-07 without waiting for the pilot pack
(the chain W-01, W-02, W-03, W-04, W-05, W-07, then W-13; GB-2..4 still one per pack).

1. **Historical and the GB career.** In Historical, is the governing-body seat ceremonial (the vote is shown, the sourced date holds)?
   *Recommended: yes.* The alternative (the player really changes history) is Living History by another name.
2. **Does Living History mix with "guided by the record" (WORLD_DIVERGENCE option B)?**
   *Recommended: no, greyed.* They contradict each other; B stays Historical-only.
3. **How wide are the bounds?** *Recommended: eight seasons each side of the anchor, three laws per body per year.*
   Wider: more variety, less recognisable; narrower: close to Historical.
4. **Can a career switch settings later?** *Recommended: no, fixed for the save* (like the engine pick). Alternative: a one-way
   Historical to Living History switch at a season start.
5. **Are real disasters kept in Living History?** *Recommended: no, only the sourced consequence laws are optional; a real
   disaster date is not replayed* (never scripted; the world rolls its own). Alternative: keep the real ones as dated
   news in all settings.
6. **Sandbox and divergence.** *Recommended: independent.* The Sandbox preset sets rules; the "invented world" choice is
   still the WORLD_DIVERGENCE row. Alternative: Sandbox implies the invented world.
7. **Achievements and records in Sandbox.** *Recommended: tagged "Sandbox" and kept in a separate list from the other two.*
8. **Names.** *Recommended: "Historical / Living History / Sandbox", the label "The game's own history" under Living
   History, "Anachronism" under Sandbox.* Producer may rename.
9. **Pressure words with no reader at first** (discipline, officiating-disputes, time-wasting, fixture-congestion, league-size):
   *recommended: neutral until built, the rule follows its anchor date.* Alternative: hold those rules out of Living
   History until measured.
10. **GB career pace.** *Recommended: GB-1 first, GB-2..4 one per pack as D61 Q-3 says, no GB role until the pilot pack
    (1892-93) reaches L2.*
