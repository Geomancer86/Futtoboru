# National sides: calendar, call-ups and the national-team job (NAT-DSN, D88)

Status: **design only.** Written 2026-12-09 against develop `086129a09`. The code and data below were read; nothing was
run. This page replaces the 2026-12-06 draft (DSN-1965-NAT, commit `9245a49c3`). That draft's seven answers (D73) still
stand and are folded in. None of its NAT-02..16 cards was claimed, so §8 replaces that list. Where a card keeps its old
meaning it keeps its old id.

Producer, 9 Dec (D88, D44's 1.x item pulled forward): "playable national sides now". That means a dated international
calendar as data for every country (qualifiers, continental championships, cups, friendlies and tours, under their
period names: the Jules Rimet Cup, the Campeonato Sudamericano), call-ups from all clubs, and a national-team job (squad,
scouting, staff, the authority's budget, matches on ECS). No tournament or year in Java (D80). The work comes after the
D85 cards.

Read with: [COMPETITIONS_V2](COMPETITIONS_V2.md) (formats: groups, knockout, replays, lots),
[GOVERNING_BODIES](GOVERNING_BODIES.md) (the `internationals` and `eligibility` powers),
[MANAGER_CAREER](MANAGER_CAREER.md) (the ladder, staff posts, job market), [TACTICS_MODERN](TACTICS_MODERN.md) (the
tactics a side plays), [WORLD_1965](WORLD_1965.md) (tiers), [LEAGUE_DETAIL](LEAGUE_DETAIL.md) (detail per level),
[ERA_RULES_1946_1966](ERA_RULES_1946_1966.md) (substitutes). **No history on this page is a fact for the game.** Every
date, rule and name is "to be sourced" (§10) until research verifies it.

## 1. What exists today

| # | Where | What it does | Limit |
|---|---|---|---|
| E1 | `engine/internationals/CallUps.java` | Home Championship days (`home_championship.json`, 1889-92, placeholder): the best 11 of a nationality from every club; letter 7 days ahead; away for that day only; +3 reputation | the constants are Java: `PER_CLUB` 3, amateur bonus, SFA Anglo ban; nationality = birth country; the match is never played |
| E2 | `WorldCup1966.java` (H-14a) | the 1966 fixtures from data (`tournament_fixture`, 32 rows, VERIFY-WC66); results come from a seeded strength model, a pure function of the seed (D17: no real score read) | a year in the class name; the model is not a match; nothing is saved, so a played match could not change it. **FIX-WC-DATA is turning it into dated tournament data now; this page builds on that** |
| E3 | `WorldCupCallUps.java` (H-14b) | 22 men per finalist from every club (player and AI alike), `QUOTA` per line, away from day one until their side goes out, fame on return | a second selector beside E1; squad size and quotas are Java |
| E4 | `WorldCupView` + `tables/competitions/WorldCupScreenTable` (H-14c) | groups, bracket, champions, "your men"; results up to today | 1966 only |
| E5 | `system/data/NationalData` (NAT-01) + `internationals/competitions.json`, `selection.json`, `sides.json` | 3 tournament shapes (Home Championship, World Cup 1966, Nations' Cup 1968); selection rows (England 3, Scotland 2, Wales, Ireland, Argentina `technical-commission` from 1893 (placeholder), Uruguay); 19 sides with tier, strength, colours, grounds | loaded, read only by E2; the competitions carry int years and no name history; selection has no release rules beyond 3 booleans |
| E6 | `engine/injuries/Availability.java:140` | `CALLED_UP` lasts 1 day | no assemble/release window |
| E7 | `era/bodies.json` `powers: internationals` | which body holds the internationals power, by date (FA from 1872, placeholder) | no budget, no posts, no friendly rules |
| E8 | `engine/jobs` (`JobManager`, `Approaches`, `SecretaryMoves`, `SecretaryFame`, `StaffPosts`, `StaffHire`, `StaffOverview`), `roles/ladder.json` | club posts by dated rows, adverts, offers, approaches by reputation, AI moves, fame once a season, 5 coaching posts with effects | every post belongs to a `Club`; the career assumes the player holds a club post |
| E9 | `MatchFixture(Club home, Club away, …)`, `EcsMatchEngineAdapter`, `Club.tactics` | both engines play two `Club`s with sheets and tactics | a national side is not a Club |
| E10 | `recruitment/Shortlists`, `WatchTrips`, `Perception`, `ClubJudges` | watch lists and perceived ratings per club | per club, not per national side |

Missing: an international calendar beyond 1966; windows, tours and friendlies; national fixtures that are actually
played; caps; national managers (player or AI); national staff and budgets; tournament state in the save.

## 2. Data model (D80: data only; no country, tournament or year in Java)

All files live in `gamedata/core/internationals/`, plus season packs for editions (D56). Ids follow
STAGING_SCHEMA_PROPOSALS (no placeholder years).

1. **Tournaments** (`competitions.json`, extended): `{id, nameHistory[{from, until, name}], kind, body, format{…COMPETITIONS_V2},
   entry{…}}`. The name is the period's name, read by date. For example, the World Cup record carries "Jules Rimet Cup"
   as the period name, and the Sudamericano becomes "Copa América" only from the sourced date. `from`/`until` become dates.
   `format` and `entry` are dated blocks (`from`/`until`), so one record covers every edition.
2. **Editions** (`tournament_edition`, in the pack of the season they open): `{id, tournament, host, opens, closes,
   qualifying{groups, slots by confederation}, finals{groups as drawn}}`. A sourced edition holds the real draw and dates.
   An edition beyond the packs, or one whose entrants changed in a diverged world, is **generated** from `format` + `entry`
   (slots per confederation, seeded draw). FIX-WC-DATA's `tournament_fixture` rows stay as the sourced fixture list.
3. **Windows and tours** (`windows.json`): `{id, body, from, until, kind: friendly|tour|qualifier|finals, months or
   dates, assembleDays, releaseDays, maxMatches}`. These are the dated slots in which a body may play friendlies or
   tour. Unsourced countries use confederation defaults marked `placeholder` (D30).
4. **Release and selection rules** (`selection.json`, extended per body and date): `mode`
   (`committee|committee-manager|manager|technical-commission`), `person`, `clubMustRelease`, `leagueStops` (per
   competition kind: `home-championship`, `qualifier`, `finals`, `friendly`), `perClub`, `squad` per kind, `quota`,
   `picksAbroad`, `eligibility` (birth, parentage, residence, one-country rule), `playerMayRefuse`, `matchFee`,
   `amateurOnly`. The Java constants of E1 and E3 move here; their values are the first rows.
5. **The national job** (`posts.json`, per body and date): `{body, from, until, posts[{id: manager|coach|selector|assistant|trainer|physio|doctor|scout,
   count, appointedBy: committee|council|president, contractMonths}], budget{currency, perYear, covers[]},
   dualRole: allowed|forbidden|part-time, friendlyRule: body-arranges|manager-proposes|committee-approves}`. Money
   uses the currency and inflation rails (ERA_ECONOMY_MONEY). Each staff post's effect reuses `StaffPosts` and adds one
   new post, `doctor` (§4.3).
6. **Sides** (`sides.json`): keeps tier, strength (seed only), colours and grounds; adds `body` (the selecting authority)
   and `standingSquad` for T4 sides with no clubs in the game (D73 Q2: generated names, sourced where found).
   **`from` rule (WS PM, 9 Dec; NAT-FROM-APPLY):** a side's `from` = the first match played by the national
   association's representative side; FIFA recognition is not required. The game uses `from` only to decide whether the
   side exists (offered posts, managers, offers). A FIFA-recognised or "first official" alternative goes in the row's notes.
   Schema confidences: `medium` (= sourced) = RSSSF plus another read; `low` (= unverified) = both reads Wikipedia.

Runtime, saved per world:
- `NationalSideState` per country: manager id, staff ids, squad ids, watch list, `List<Tactic>`, aims, budget ledger,
  form/strength.
- `TournamentState` per live edition: tables, played matches, bracket, entrants.
- `NationalRecord`: results, scorers, caps, honours. Its "before the start" part is seeded from history (results only,
  D73 Q4) through `history/` (D17).

## 3. Call-ups from every club (player and AI alike)

- **One selector.** `NationalSelection` replaces the two pickers. For each fixture or tournament, the body's selection
  row on that date gives the squad size, quotas, per-club cap, eligibility and abroad rule. The selector (committee or
  manager, player or AI) picks a squad from **every club in the world** at Squads-detail or above (LEAGUE_DETAIL), plus a
  T4 standing squad. Committee picks weigh form, standing and region. A manager's picks weigh ability through his own
  perception (§4.2) and his trait.
- **Away window.** A called-up man is away from `assemble` to `release` (E6 becomes a dated window). A tournament keeps
  him away until his side goes out. The club gets a letter, and the team sheet shows "Called up (until …)".
- **League stops or not.** This is data per body and kind (`leagueStops`), and **research decides** (§10). Where the
  league stops, `CompetitionScheduler`/`AuthorityManager` leave that day free for every club. Where it plays on, clubs
  lose their men, as happened in history.
- **Club levers (D73 Q3):** the player may ask the selectors to spare a man (it costs standing with the body and works
  more often with a committee). There is no flat refusal unless `playerMayRefuse`. An injury picked up with the country
  comes back to the club with a letter, along with fatigue for the next match. AI clubs ask to spare men by the same rule
  (D31).
- **Caps and fame:** `caps`, `intGoals`, `firstCap`, `lastCap` per country on Player (optional fields, so no save bump).
  A man gains reputation per appearance, with a first-cap bonus and a medal fame event. Transfer value reads caps
  (TRANSFERS_ABROAD).

## 4. The national-team job (player)

### 4.1 Getting it
A national post appears on the job board only when the body's row on that date has a post the game can play: `manager`
or `coach`, or in a `committee-manager` era the manager who advises (he sets tactics; the committee has the final say on
the XI). An `Approaches`-style offer comes by reputation when the post falls vacant, and the player may also apply.
`SecretaryMoves` fills the post for AI candidates by the same weighing. **Club and country at once** only where `dualRole`
allows it on that date. Otherwise, taking the post leaves the club (Succession handles the club side). A career may
then run **without a club**: the national desk replaces the club menus (card NAT-14a).

### 4.2 Squad and scouting
- **Pool screen:** every eligible man, with filters (position, age, club, league, abroad, caps). Each man's rating is
  shown in words + 1-5 stars (D46), with the spread following the observer (`PerceptionStars`: the manager's own
  judgment, sharpened by his scouts' reports). Unknown men show a wide spread.
- **Watch list:** `Shortlists` keyed by the national side. Scouts go on watch trips to club matches (`WatchTrips`,
  reach by skill).
- **Pick:** squad of N (rows), then XI and bench on the team sheet. Every pick shows a why line ("form: 4 goals in 3",
  "his club would not release him").

### 4.3 Staff and budget
The staff screen reuses `StaffOverview`/`StaffHire`, with posts from `posts.json` on that date: assistant (second
string in camp), trainer (fitness), physio (injury days cut, as at clubs), doctor (new: a fitness verdict on doubtful
men before the squad is named), scouts (reach and spread). Each man is rated in words + stars. Wages and camp, travel
and friendly costs are paid from the body's dated budget, and a ledger shows them. Overspend behaviour is producer
question Q-6.

### 4.4 Friendlies, matches, press, success
- **Friendlies and tours:** these fall inside the body's windows and follow its `friendlyRule`. The player proposes an
  opponent and the opponent's body answers by its own windows and reputation (the `FriendlyArranger` letter flow,
  generalised). In committee eras the body arranges them.
- **Match:** the side plays through a transient Club stand-in (D73 decision §5.5: id from the country, the chosen men,
  no finances, never saved as a club). The player gets his sheet and tactics on ECS (default) or Classic, the watch
  screen and the era gates of TACTICS_MODERN. CAL-WATCH applies: watched and unwatched give the same record.
- **Press:** a press letter before and after each match, and tournament previews (the club press paths, keyed by side).
- **Success = reputation:** the body sets an aim per edition (qualify, a round) and per window. `NationalFame`
  (`SecretaryFame`'s rule shape) moves `Person.reputation` after each edition and once a year. Missing aims costs the
  body's confidence and can end in dismissal (Q-7). Every word and star on the job's screens follows D46.

## 5. AI national managers (D31)

Every side has a manager or selector `Person` from the selection rows: sourced where known, generated otherwise (D65).
The AI picks its squad with the same `NationalSelection` and plays tactics from `AiTactics` dated identities (TAC66,
D86 national identities). It arranges friendlies inside its windows and hires staff within its budget. It is appointed
and dismissed by the same aims and confidence the player faces. Club and national posts trade men both ways
(`SecretaryMoves` weighs national posts too). In committee eras the AI "selector" is the committee itself, and no
person is judged.

## 6. Tournaments: full or background

- **The player's side in an edition:** each of its matches is a full match day (sheet, tactics, ECS or Classic, press).
  The other matches of that edition are played on the same day by the instant result with the AI-chosen XIs, so the
  engine path is the same as for club background matches (Q-3). The tables and bracket go in `TournamentState`.
- **Player's side not in:** the whole edition runs in the background through the instant result with chosen XIs, or
  through strength for T4 sides with no squad. A club-career player may follow his country's matches on the watch
  screen (D73 Q5).
- **The club season around it:** the calendar reads `leagueStops` and the window dates. A summer finals tournament keeps
  the called-up men away (E3's rule, now from data).
- **Old saves (Q-8):** an edition already under way at load keeps the H-14a seeded model; the next edition uses
  `TournamentState`.

## 7. Save impact, randomness, guards

- `SAVE_VERSION` 14 → 15 at NAT-08 (TournamentState) and 15 → 16 at NAT-14a (a career without a club, the player's
  national post). Each step has a `SaveMigrations` entry plus a fixture save in `src/test/resources/saves/`. A save
  without national state builds it from data on load. Caps, watch lists and staff are optional fields (no bump).
- Random streams fork as `nat:<country>:<date>` for selection, `tour:<edition>:<fixture>` for matches and
  `draw:<edition>` for generated draws. Same seed = same calendar.
- **D80:** tournaments, countries, years, squad sizes, quotas and release rules all live in data. `WorldCup1966`,
  `CallUps` and `WorldCupCallUps` constants go down the ratchet (`hardcode-baseline.json`). A Testland national side
  plays a fictional tournament from data (DC-01's allowlist may only shrink).
- **D17:** real scores live only in `history/` and calibration tests. A sourced edition gives the draw and the dates,
  never the results. England are not scripted to win 1966.
- **D46:** men, staff, sides (the national standing), aims and the job offer all use words + 1-5 stars.

## 8. Cards in build order (each under 45 min; Sonnet unless marked)

| Card | Goal | Deps | Done for the player |
|---|---|---|---|
| NAT-02 CAL-SCHEMA | tournament `nameHistory` and dated blocks, `tournament_edition`, `windows.json`, `posts.json` and selection rule fields in the loader + `validate.py`; no behaviour | FIX-WC-DATA | nothing visible; validate passes sample rows |
| NAT-03 SELECT-DATA | E1 constants (per club, amateur bonus, SFA ban, side size) into selection rows; letter text by `mode` | 02 | the letter says "the selection committee has chosen" or "Mr X has named" as the date demands; ratchet lower |
| NAT-04 ONE-SELECTOR | `NationalSelection` replaces the pickers of `CallUps` + `WorldCupCallUps`: squad N and quotas from rows, XI from the squad, every club | 03 | same men picked for 1889 and 1966 on a fixed seed (re-pin on purpose) |
| NAT-05 AWAY-WINDOW (**Opus**: seeded schedule) | `assemble`/`release` window in Availability; `leagueStops` keeps league fixtures off stopping days | 02 | a man is away for the named days; a stopping league has no fixture that day |
| NAT-06 STAND-IN (**Opus**: engine) | national side → transient Club for `MatchFixture` on instant and ECS, with its tactics; never saved | 04 | unit: an international plays on both engines; save has no extra club |
| NAT-07 PLAY-INTL | daily step `internationals.play` (+ `day_order.txt`) plays today's internationals; result to `NationalRecord`; paper line | 06 | the Home Championship and friendlies have scores and scorers in the paper |
| NAT-08 TOURN-STATE (**Opus**: saves) | `TournamentState` saved; background matches by the instant result with chosen XIs; save v15 + migration (an edition under way keeps the seeded model) | 07, FIX-WC-DATA | a 1966 career plays the World Cup from real fixtures; old save loads |
| NAT-09 CAPS | caps, goals, first/last cap on Player; fame; player profile line | 07 | a profile shows "12 caps, 3 goals for Scotland" |
| NAT-10 RR-TABLE | round robin table with shared titles from `format` (any body) | 08 | Home Championship table on the Competitions screen |
| NAT-11 GEN-EDITIONS | editions beyond the packs from `format` + `entry` (confederation slots, seeded draw, qualifiers); Testland tournament test | 08 | a 1969 career gets 1970 qualifiers and finals |
| NAT-12 AI-WINDOWS | AI friendlies and tours inside dated windows | 07 | the paper reports friendlies and tours in their windows |
| NAT-13 AI-MANAGERS | a manager Person per side (rows or generated), AI squad by trait, AI tactics identity, appointment and dismissal by aims (`NationalFame`) | 04, 07 | the paper reports "X appointed manager of Wales"; the side's style follows him |
| NAT-14a NO-CLUB-CAREER (**Opus**: saves) | the player may hold a national post with or without a club; save v16; the national desk replaces the club menus when he has no club; Continue runs days the same | 08 | a career continues after leaving the club for the country; old saves load |
| NAT-14b JOB-OFFER | national posts on the job board, offers by reputation, applications, `dualRole` check from data | 13, 14a | the player gets "The Association invites you to manage …", with the why line |
| NAT-15 SQUAD-SCREEN | pool with filters, words + stars by perception, watch list, pick N then XI; headless layout test | 04, 14a | the player names his squad from every eligible man |
| NAT-16 NAT-STAFF | national posts on the staff screen (assistant, trainer, physio, doctor, scouts) via `StaffHire`; doctor effect; headless layout test | 02, 14a | the player hires a physio paid by the Association |
| NAT-17 NAT-BUDGET | body budget rows, ledger, overspend rule (Q-6) | 16 | the desk shows money left this year |
| NAT-18 NAT-FRIENDLIES | player arranges friendlies and tours within the body's rule | 12, 14b | the player books a friendly in a window; the reply follows the rule |
| NAT-19 NAT-MATCHDAY | the player's international on the full match day: sheet, tactics, watch, press before and after | 06, 15 | the player watches his country play on ECS |
| NAT-20 NAT-FAME | aims per edition, `NationalFame` → reputation, confidence, dismissal letter | 13, 19 | after a failed campaign the board writes; reputation moves |
| NAT-21 FULL-TOURN | the player's side plays every tournament match on match day; the rest in the background | 08, 19 | the player manages a nation through a whole finals tournament |
| NAT-22 CLUB-LEVERS | ask to spare, injury-with-country letter, fatigue; AI clubs ask too | 05 | the player can ask the selectors to spare his centre half for a cup tie |
| NAT-23 NAT-HISTORY | per side: results, caps leaders, honours; headless layout test | 08, 09 | a history page per nation |
| NAT-D-ENG / -SCO / -ARG | promote research: calendar, windows, selection and release rows, posts, budgets (data cards, `assign_ids.py`) | 02, research | each country's internationals follow sourced dates and rules |
| NAT-24 NAT-START (if Q-1 = B) | New Career: start as a national manager where the start date's row allows | 14b | pick "Scotland, 1965" on New Career |

Order: 02 → 03 → 04; then 05 and 06 in parallel; then 07 → 08; then 09-13; then 14a → 14b; then 15-18; then 19 →
20/21; 22, 23 and the data cards whenever their deps land.

## 9. Producer questions (recommended first)

**Round 1**
1. **Q-NAT-1: How is the job entered?** A: through the job board and offers inside a running career only. B: A plus a New
   Career start as national manager (card NAT-24). C: New Career only.
2. **Q-NAT-2: Committee eras (no manager post).** A: the game offers only what the era had: in a `committee-manager`
   era the player advises and sets tactics, and in a `committee` era no national job exists. B: A plus a seat on the
   selection committee (a vote among selectors). C: modern manager powers in any era, as a labelled anachronism setting,
   off at New Game.
3. **Q-NAT-3: Engine for background internationals.** A: the instant result with the AI-chosen XIs, so national matches
   take the same path as club background matches. B: keep the seeded strength model (H-14a) for background editions.
   C: unwatched ECS for every match.
4. **Q-NAT-4: Squad pool.** A: every eligible man at Squads detail or above, plus generated men (labelled) for sides
   short of men. B: Full-detail leagues only. C: A plus "unknown" men a scout may discover abroad.

**Round 2**
5. **Q-NAT-5: Perception for the national manager.** A: his own judgment plus his scouts' reports, with the spread
   following the observer (as at clubs). B: every man known exactly to the national manager.
6. **Q-NAT-6: Budget overspend. ANSWERED A (producer 9 Dec, D88).** A: a hard cap, with a "request more" letter that the body may grant. B: overspend is
   allowed and costs the body's confidence. C: no budget limit (wages only).
7. **Q-NAT-7: Aims and dismissal.** A: an aim per edition and per window, with confidence like a club board, so
   dismissal is possible mid-contract. B: judged only when the contract ends. C: never dismissed.
8. **Q-NAT-8: Old saves in the middle of a 1966 World Cup.** A: keep the seeded model for that edition, with state from
   the next edition on. B: rebuild the edition state on load from the seeded model.

**Round 3**
9. **Q-NAT-9: Calendars of unresearched countries.** A: confederation default windows marked `placeholder` (D30), so
   every side plays. B: no internationals until sourced (sides appear only in tournaments). C: tournaments only, no
   friendlies.
10. **Q-NAT-10: Following your country as a club manager.** A: optional watch of every match of your nation (CAL-WATCH
    byte-identical). B: finals matches only. C: results only.
11. **Q-NAT-11: The national desk without a club.** A: one desk (calendar, pool, watch list, staff, budget, press),
    with the club menus hidden and the club world still visible read-only. B: the full club menus stay with an "advisor"
    link to one club.
12. **Q-NAT-12: Playable sides.** A: any side whose body has a playable post on the date and some men in the game (T1-T3
    by default; T4 standing squads also playable). B: T1 only first (England, Scotland, Wales, Ireland, Argentina).
    C: every FIFA member.

## 10. Research asks (to RES-NAT-ENG / RES-NAT-SCO / RES-NAT-ARG; history decides, not the producer)

| Ask | Lane |
|---|---|
| Who picked the side, by date: committee, manager and their powers (Winterbottom 1946, Ramsey 1963 full power?; SFA selectors and the first Scotland manager 1954?, Stein 1965, Prentice 1966; AFA coaches 1958-70: Minella, Zubeldía, Lorenzo, Renato Cesarini, Pedernera?) | all three |
| Did the league stop on international days 1965-70 (Home Championship, qualifiers, friendlies)? Were clubs bound to release men? Was there a per-club limit? How many days in camp before a match, and when were men released? | all three |
| Did a club manager hold the national post at once (Stein at Celtic in 1965? Zubeldía at Atlanta?), and was it part-time? Gives `dualRole` per body and date | SCO, ARG |
| National staff by date (trainer, physio, doctor, scouts, assistant) and who paid them; the body's budget or international committee spend | all three |
| Friendly windows and tours 1965-70, and who arranged them (the FA International Committee; the AFA's tours); England's June-July 1966 tour | all three |
| Period names and dates: Jules Rimet Cup, Campeonato Sudamericano (extraordinary editions), Copa Lipton and Copa Newton, the Home Championship as Nations' Cup 1968 Group 8; the 1970 qualifying format and slots by confederation | ENG, ARG |
| Squad sizes and substitutes by competition (1966 finals 22; Home Championship reserves; friendlies by agreement) | ENG, SCO |
| Eligibility: birth, parentage, residence, one-country rule (FIFA 1960s); Argentina's men abroad (picked or not, 1966) | ARG |
| Caps and international goals of the men in the 1965 start packs (for `NationalRecord` and Player caps) | all three |
| Match fees per cap (FA, SFA, AFA) | all three |
