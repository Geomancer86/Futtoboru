# UI/UX status + parity review (DESIGN-UIUX)

Producer's three questions: (1) where is the UI/UX upgrade & polish; (2) QoL links — "clicking any entity opens its
detail: people, clubs, countries, competitions, all such links should work"; (3) CM/FM parity 1:1 across the
researched eras, filtered to what fits a historical game. Docs-only review; no code or data changed. Paths are under
`futtoboru-core/src/main/java/com/rndmodgames/futtoboru/` unless written in full. Read against VISION (era truth; a
feature must give the secretary a visible choice or a "why") and PARITY_GAPS_PLAN gap 10 (baseline QoL).

As of 2026-12-03 the ECS match engine is the default (E-06 flipped, D53), so the **match watch screen**
(`match/watch/**`) is now the primary match UI, not the instant result's `MatchResultScreenTable`.

## 1. Status verdict

The front end is in good shape and recently reworked. The whole in-game shell was rebuilt in **U-20** (BOARD: "UI
rework, front end + every in-game screen", merged `fc4e31fa`) onto a token theme (`ui/UiTheme` + `resources/ui/theme.json`,
no colour/size literals, guarded by `UiThemeTest`), a card grammar (`tables/player/Cards.java`, `tables/club/Cards.java`),
a single scale path (`ui/UiScale`), accessibility (`ui/shell/AccessOptions`: text size, high contrast, colour-blind-safe),
a stars/words rating system wired game-wide (`tables/recruitment/PerceptionStars`, `StarRating`, `PerceptionCard`,
D46), £sd money (`GameFormat.money` / `engine/finances/Money`), a top-bar Find box (`tables/main/FindBox`, QOL-11),
player notes, hover tooltips (`ui/UiTooltips`, ~22 callers), Space=Continue (`screens/MainGameScreen.java:249`), a
back-history navigation model (`menu/NavigationHistory`) and an automated UX sweep that walks 84 views at three sizes
for clipping/overlap/dead buttons (`screens/UxWalkerTest`, UX-SWEEP). Every B3 screen this week also gained a headless
flow test (D46).

The rough edges are three. First, **QoL links are incomplete**: player and club and competition links work in many
places, but **people have no link at all and no generic page** (there is no `setSelectedPerson`; `PERSON_DETAILS`
renders only the player's own manager page — `tables/person/PersonDetailsScreenTable.java:28` "the manager's own
page"), **countries have neither link nor detail screen**, and the opposition XI on the match preview is plain text
(`tables/match/preview/OppositionData.java` returns word records; `MatchPreviewScreenTable` renders them as
`VisLabel`, not `PlayerLink`). Second, **UI debt**: ~21 `tables/**` classes still carry `Log.info(Log.UI_*)` debug
spam — `ClubDetailScreenTable` is the worst, dozens of duplicated log lines around one Apply button
(`tables/club/ClubDetailScreenTable.java:56-391`). Known layout leftovers logged by B3: MainGameScreen root sideways
overflow, the Inbox's two side-by-side panes, cup-bracket horizontal scroll (intended). Third, the **UX substrate is
back-only**: `NavigationHistory` has Back/Esc but no Forward and no breadcrumb; right-click context menus exist in
exactly one screen (`tables/jobs/ClubBrowserScreenTable`); sortable/filterable tables exist on the squad and
candidates lists but not elsewhere (job board, match history, gate book — PARITY_GAPS_PLAN QOL-13). None of this
blocks play; it is polish and reach, and the producer's "all links work" is the single biggest visible gap.

## 2. Screen inventory (`screens/**`, `tables/**`, `match/watch/**`)

Top-level screens (`screens/`): `SplashScreen`, `MenuScreen` (main menu), `NewCareerScreen` (New Game), `SettingsScreen`
(scale, language, `ui/shell/*Options`, accessibility), `SoundTestPanel` (CRAM sound panel), `MainGameScreen` (the shell:
top bar + Find box + menu + content), `CreditsScreen`, `ErrorScreen`. All feel complete.

In-game tables (`tables/<area>/`), with a one-word read:
- **main**: `HomeScreenTable`/`HomeDashboard`/`DeskData` (home), `FindBox`/`FindData` (search). Complete.
- **inbox**: `InboxScreenTable` (+ `MessageView`, `NewspaperView`, `BackNumbersView`, `DeskOverview`, per-letter
  `*Actions`). Working; two-pane layout flagged as a layout leftover; letter body text has no entity links.
- **squad**: `SquadScreenTable`, `PlayersListTable` (sortable), `TeamSheetEditor`, `SecondElevenCard`. Complete; links good.
- **player**: `PlayerDetailScreenTable` (+ `Cards`, `PlayerDetailData`). Rich; match links work; the player's own
  **club/league are plain text, not links** (no `setSelectedClubForDetail` call there).
- **person**: `PersonDetailsScreenTable` (the player's own manager page only), `PersonDisplay`, `ResponsibilitiesCard`.
  No generic person page.
- **club**: `ClubDetailScreenTable` (any club; log-spammed), `ClubInfoScreenTable`, `ClubFrontPage`, `ClubFacts`,
  `ClubHistoryPanel`, `CommitteeScreenTable`/`CommitteeReadout`, `TrainingScreenTable`, `RivalDeskCard`, `GroundRating`.
  Complete; committee men are not clickable.
- **competitions**: `CompetitionsScreenTable`, `LeagueDetailScreenTable` (clubs clickable), `CupDetailScreenTable`,
  `CupPlayoffsTable`, `TestMatchCard`, `LeagueTableData`/`LeagueZones`. Complete.
- **recruitment**: `CandidatesScreenTable`, `ShortlistScreenTable`, `CompareCard`, `PerceptionCard`/`PerceptionStars`/
  `StarRating`, `SigningForm`/`SigningForecast`, `TrialControl`, `ListControls` (sort/filter). Complete; the model page
  of parity.
- **contracts / recruitment / jobs / schedule / finances / season / history / draw / authority / discipline / morale /
  injuries**: all present and working; `jobs/*` and `schedule/*` carry sort/filter only partly.
- **match/preview**: `MatchHub`, `MatchPreviewScreenTable`, `OppositionData`, `CaptainOrders`, `OfficialsCard`. Working;
  **opposition XI and officials are not links**.
- **match/result**: `MatchResultScreenTable`, `MinuteTicker`/`TickerFeed`/`TickerFlow`, `MenCountTable`. Player names
  are `PlayerLink`. This is now the legacy/instant path (E-06).
- **match/watch** (now primary): `MatchWatchView`, `SceneWatchView`, `StatPanels`/`MatchStatsTable`, `OrderMenu`/
  `OrdersGrid`/`OrderAdvice`, `Commentary`/`LiveVoices`/`MatchTickerText`, `PreMatchCard`, `PauseMenu`, `WatchMenTable`,
  `MatchTimeline`, `ClipPlayback`. Freshly polished (ANIM-01/05, CROWD-D, TOP-3 all merged 2-3 Dec); not yet seen by a
  human — the 4 Dec playtest is its first eyes. Watch-screen men are not yet cross-linked to player pages.

## 3. The QoL link coverage matrix (the producer's explicit ask)

"Link widget" = a clickable widget exists and is wired somewhere. "Detail screen" = a target page exists.

| Entity | Link widget today | Detail screen | Wired where (today) | Gap |
|---|---|---|---|---|
| **Player** | yes — `tables/widgets/PlayerLink` → `PLAYER_DETAIL` | yes — `PlayerDetailScreenTable` | squad, team sheet, candidates, shortlist, retained list, registrations, match result, men-count, Find, club front page | opposition XI (preview), watch screen, inbox letter body, player's own club/league field |
| **Club** | yes — `menu.setSelectedClubForDetail` → `CLUB_DETAIL` | yes — `ClubDetailScreenTable` | league table rows, club history panel, club browser, Find | opposition club name (preview/result), person "current/previous club", player page club, committee, inbox body |
| **Competition** | yes — `setSelectedLeague/Cup` → `LEAGUE_DETAIL`/`CUP_DETAIL` | yes — `League/CupDetailScreenTable` | competitions screen, main menu, inbox, draws | club "current league" field, person page league field |
| **Person** (staff, committee, candidate-as-person, opposition staff, officials, free agents) | **no** — there is no `setSelectedPerson`; no person link widget | **self only** — `PERSON_DETAILS` renders the player's own page (`PersonDetailsScreenTable.java:28`) | nowhere | **everything** — needs a generic person page + a link widget |
| **Country / Nation** | **no** | **no** — no `COUNTRY` `GameScreenId`, shown as text via `PersonDisplay.country` | nowhere | **everything** — needs both a screen and a link |

Takeaway: clubs and competitions have a page and need wider wiring; **people need a generic page before any link can
exist**; **countries need both**. The generic widget the producer wants is an `EntityLink` that resolves player /
person / club / competition / country to a selected target + a `GameScreenId`, mirroring `PlayerLink.to(...)`.

## 4. The substrate already there (theme / accessibility / stars / £sd / find / nav)

- **Theme**: `ui/UiTheme` reads tokens from `resources/ui/theme.json`; `UiThemeTest` fails any colour/size literal in UI
  code. Shell themes/skins in `ui/shell/` (`ShellTheme`, `ShellSkin`, `ThemeTokens`, `GameDress`, `Motion` for reduced
  motion). Solid foundation.
- **Accessibility** (`ui/shell/AccessOptions`, CRAM-ACC): text size small/normal/large (`textFactor`), high contrast
  (WCAG AAA target 7:1, `HIGH_CONTRAST`), colour-blind-safe (blue↔orange instead of green↔red, `colourBlind()`),
  large match ball. Applied by `adjust(token, base)`. Mature.
- **Stars / words** (D46): `tables/recruitment/PerceptionStars` turns any perceived range or scale value into 1-5 stars
  in half-steps, with "sure vs doubtful" halves and a words form for letters (`text`, `withText`); `StarRating` draws
  them; `PerceptionCard.verdict` pairs word + stars + optional figure behind the "Show figures" dial
  (`system/GameOptions.showStars`). Used for player ability, manager reputation, committee confidence, crowd tiers,
  match marks. The rating form of everything judged.
- **£sd money**: `engine/finances/Money` + `GameFormat.money` render pounds/shillings/pence with period inflation.
- **Find box** (`tables/main/FindBox`, QOL-11): `/` focuses, Esc clears, Enter opens the first hit. Finds **men (known
  only), clubs, letters, notes** — **not people, not competitions**.
- **Navigation** (`menu/NavigationHistory`, `ScreenNavigation`, `BackInput`): Back/Esc through a per-entry history,
  mouse back-button, `resetKeeping`/`push` for match-day. **No Forward, no breadcrumb trail.**

## 5. CM/FM parity — the top gaps (era-filtered)

Scope filter (VISION "no anachronisms by default"): a modern tactics board, player instructions, press conferences and
scout networks are post-1.0/anachronistic and excluded or opt-in; the UX *mechanics* behind them (cross-links,
sortable tables, comparison, tooltips, context menus) are era-neutral desk tools and in scope now.

| # | Gap (CM/FM feature) | Category | Era-fit | Have/partial/missing | Effort | Priority |
|---|---|---|---|---|---|---|
| 1 | Clickable cross-links to every entity (people, clubs, countries, competitions) | navigation | 1888-ok | partial | M | P0 |
| 2 | A person/staff page for anyone (not just self) | player/club info | 1888-ok | missing | M | P0 |
| 3 | A country/nation page | player/club info | 1888-ok | missing | S | P1 |
| 4 | Opposition XI (and officials) clickable on the match preview | navigation | 1888-ok | missing | S | P1 |
| 5 | Forward navigation + breadcrumb trail | navigation | 1888-ok | partial (back only) | M | P2 |
| 6 | Sortable + filterable tables everywhere (job board, match history, gate book, authority) | tables | 1888-ok | partial | M | P2 |
| 7 | Right-click context menu (watch/shortlist/go-to-page) as a pattern | tables/keyboard | 1888-ok | missing (1 screen) | M | P3 |
| 8 | Player/staff comparison beyond recruitment (squad, two men head-to-head) | comparison | 1888-ok | partial (`CompareCard`) | S | P2 |
| 9 | Hover tooltips on every stat/abbreviation/icon | tooltips | 1888-ok | partial (~22 callers) | S | P2 |
| 10 | Find box covers people and competitions (and officials) | search | 1888-ok | partial | S | P1 |
| 11 | Squad depth / positional (by-the-line) view | tactics/team-sheet | 1888-ok | missing | M | P3 |
| 12 | Threaded news/inbox with entity links in the letter body | comms/inbox | 1888-ok | partial | M | P3 |
| — | Team-sheet / formation editor | tactics | 1888-ok | have (`TeamSheetEditor`) | — | done |
| — | Player instructions / tactics-instructions board / press conferences | tactics/comms | anachronistic-skip | n/a | — | out |
| — | 2D/3D match view, match stats, speed controls | match presentation | later (E-06-gated) | partial (watch) | L | engine lane |

## 6. The proposal — prioritised lanes

Each lane is UI-only (respects the 15 Dec data freeze, D42; any new gameplay number is `placeholder`, D30), carries a
headless layout/flow test (D46), and names a VISION "why". Sizes S/M per PARITY_GAPS_PLAN. These extend QOL-13/14 and
gap 10; they are a *proposal* until the producer answers section 8.

### A. QoL links completion (the producer's explicit ask)

- **LINK-01 — `EntityLink` widget (S).** Generalise `PlayerLink` into one `tables/widgets/EntityLink` that opens player,
  person, club, competition or country through `MainMenuManager` (hover/focus/Enter/Space, Back returns). Files:
  `tables/widgets/EntityLink`, `menu/MainMenuManager` (add `setSelectedPerson`/`setSelectedCountry` + screen routing).
  Why: one living world — the secretary can follow any name he reads.
- **LINK-02 — generic Person page (M).** Split `PersonDetailsScreenTable` so it renders *any* `Person` (committee men,
  trainer, candidates-as-people, opposition staff, officials, free agents), keeping the self page as one case. Add
  `GameScreenId.PERSON_DETAIL_ANY` or reuse `PERSON_DETAILS` with a selected person. Files: `tables/person/**`,
  `MenuEntries`, `MenuEntriesTests`. Why: era truth — people are the club.
- **LINK-03 — Country page (S).** New `GameScreenId.COUNTRY` + `tables/country/CountryScreenTable` (name, clubs of that
  country the player knows, players by nationality). Wire `PersonDisplay.country` through `EntityLink`. Why: era truth.
- **LINK-04 — wire the known gaps (S).** Make links of: opposition XI + officials on the preview
  (`MatchPreviewScreenTable`/`OppositionData` render path), the watch-screen men (`match/watch/WatchMenTable`), a
  person's current/previous club and league, a player's club/league, committee men (`CommitteeReadout`), club names in
  match results, and entity mentions in inbox letter bodies. Why: "all such links should work."
- **LINK-05 — Find covers people + competitions (S).** Extend `FindData`/`FindBox` kinds to people and competitions
  (known-only rule still applies, PARITY risk note). Why: the finder reaches everything on the desk.

### B. Cross-cutting UX substrate

- **UX-01 — Forward nav + breadcrumb (M).** Add forward to `NavigationHistory` and a breadcrumb strip in the top bar.
  Files: `menu/NavigationHistory`, `screens/MainGameScreen`, `menu/topmenu/MainGameMenuTable`. Why: CM/FM reach parity.
- **UX-02 — Sortable/filterable table helper (M).** Extract the squad/candidates sort+filter (`ListControls`) into a
  reusable `tables/widgets` helper; apply to job board, match history, gate book, authority (QOL-13). Why: QoL baseline.
- **UX-03 — Tooltip pass (S).** Add `UiTooltips` to every stat abbreviation, status chip and icon that lacks one.
- **UX-04 — Context-menu pattern (M).** A small right-click `PopupMenu` helper (go to page, watch, shortlist, note),
  applied to squad/candidates/league rows. Why: keyboard/mouse reach parity.

### C. Period-appropriate CM/FM parity screens

- **CMP-UI-01 — Two-man comparison anywhere (S).** Promote `CompareCard` to a general "compare these two" that works on
  squad and person pages, not only recruitment.
- **CMP-UI-02 — Squad depth / by-the-line view (M).** A positional read of the squad (keeper / backs / half-backs /
  forwards depth), era-correct 2-3-5 lines. Why: team-sheet parity in 1888 dress.
- **CMP-UI-03 — Threaded inbox (M, post-short).** Group related letters (a negotiation, a committee thread) and link
  entities in the body. Overlaps PARITY QOL-14.

### D. Polish / known-bug cleanup

- **POLISH-01 — Strip UI debug logging (S).** Remove the `Log.info(Log.UI_*)` spam from ~21 `tables/**` classes,
  worst in `ClubDetailScreenTable`. Mechanical; guarded by `LoggingStyleGuardTest`. Why: readable code, no log noise.
- **POLISH-02 — Layout leftovers (S).** MainGameScreen root sideways overflow; Inbox two-pane fit at 1280x720. Verify
  with `UxWalkerTest`.
- **POLISH-03 — Watch-screen first-eyes triage (S, after 4 Dec playtest).** Fold the playtest's watch-screen findings
  into a cleanup lane (ECS is now default, so this is the primary surface).

## 7. Sequencing note

A (links) is the producer's ask and should go first; LINK-01 (the `EntityLink` widget) + LINK-02 (generic person page)
unblock LINK-03/04/05. B (substrate) is a foundation that pays back across every screen but is not urgent for 1.0. C is
reach. D-POLISH-01 is cheap and can ride any lane that touches those files. Nothing here needs the match engine or new
data; all of it is UI and respects the 15 Dec freeze.

## 8. Decisions to answer (recommended default first)

> **Resolved (producer, 2026-12-03, ROADMAP D54).** UX-D1=A, UX-D2=A, UX-D3=A, UX-D4=B, UX-D5=A, UX-D6=B,
> **UX-D7=A (against the rec: the squad-depth view is in before 1.0)**, UX-D8=A,
> **UX-D9=both the watch screen and the legacy instant-result screen (against the rec)**, UX-D10=A.
> Order: Lane A (LINK-01..05) first, then B (substrate), C (incl. the pre-1.0 squad-depth view), D (POLISH).

- **UX-D1 — How far do entity links go before 1.0?** Recommended **A**: ship the full `EntityLink` (player/person/club/
  competition/country) and wire every known mention now — it is the producer's explicit ask and all targets are cheap.
  B: links only to pages that already exist (player/club/competition), defer person+country pages to post-1.0.
- **UX-D2 — Build the generic Person page now?** Recommended **A**: yes (LINK-02) — committee men, trainer, candidates
  and opposition staff all become clickable, and the self page stays a special case. B: keep `PERSON_DETAILS` self-only
  and link people to a lightweight popover card instead of a full page.
- **UX-D3 — A Country/Nation page before 1.0?** Recommended **A**: a small read-only page (LINK-03), since nationality
  already shows everywhere and a dead-end link is worse than none. B: post-1.0 (countries are thin in 1888 data).
- **UX-D4 — Build the UX substrate (forward-nav + breadcrumb + sortable-table helper) as a foundation first?**
  Recommended **B**: do links first, then substrate (UX-01/02) as a mid-horizon foundation — the substrate is high
  value but not what the producer asked for this round. A: substrate first so links land on a richer nav.
- **UX-D5 — Extend Find to people and competitions now?** Recommended **A**: yes (LINK-05), small and completes the
  "find anything on the desk" promise; keep the known-only rule so it never leaks what the club has not seen.
- **UX-D6 — Right-click context menus as a general pattern?** Recommended **B**: later (UX-04) — nice reach but
  mouse-only and not period-load-bearing; one pattern after links and sortable tables land.
- **UX-D7 — Squad depth / by-the-line positional view before 1.0?** Recommended **B**: post-short — useful team-sheet
  parity but not a gap a playtester will hit in 1888; schedule with v0.8 tactics work.
- **UX-D8 — Strip the UI debug logging now?** Recommended **A**: yes (POLISH-01), cheap, and it rides any lane touching
  those files; it removes real noise around the one Apply button in `ClubDetailScreenTable`.
- **UX-D9 — Which surface owns match-UI polish, instant-result or watch?** Recommended **A**: the **watch screen**
  (`match/watch/**`) is the default after E-06/D53, so cross-links and polish target it; the instant-result
  `MatchResultScreenTable` is maintained but not extended.
- **UX-D10 — Re-score the CM/FM parity ledger per release and print it?** Recommended **A** (mirrors PARITY R-FUT-D31):
  add a UI/UX parity line to release notes so the links/substrate progress is visible, with no figure as a target.
