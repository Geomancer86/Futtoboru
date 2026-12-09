# The retained list, designed (RET-02)

Design for PT1-09 and PT1-10 ([sitting 1](../playtest/PLAYTEST_2026-12-01_sitting1.md)): "needs a recommendation with
reasons" and "offer, retain, release, summer pay: nothing works". Docs only; the lane cards at the end are the code.
Serves pillar 1 (era truth: engagements by the season, summer pay) and pillar 3 (AI clubs use the same list, D31), and
"playable 2 and 3" of [VISION.md](../VISION.md): no button that does nothing, and a "why" for every refusal.
Every new number here is `placeholder` (D30). No match-engine change (D40-2).

## 1. Why the buttons "do nothing" today

Read in `tables/contracts/RetainedListScreenTable`, `engine/contracts/ContractManager`, `ContractTerms`,
`ContractCalendar`, `engine/preseason/Preseason`.

**The engine works. The screen is shown in a state where every control is switched off, and it does not say so.**

1. **The list is open 14 days a year.** `ContractManager.isRetainedListOpen()` is true only from 16 April
   (`ContractCalendar.retainedListOpens`) to 30 April. Outside it the screen sets every control disabled
   (`editable = open && !accepted && !waiting`; Send is `setDisabled(!open)`), and every mutator in `ContractManager`
   returns early as well.
2. **The game sends the player there in August.** The first pre-season letter, day 1 of a new career ("The men on our
   books", `Preseason.ITEMS` item `register`), has the button "The retained men", which opens `RETAINED_LIST`. The
   Squad screen's "Retained List" button is also there all year. So the first thing a new secretary is asked to do
   is open a screen whose eleven-plus rows of Retain / Release / -1s / +1s / Summer pay and "Send the terms" are all
   dead until 16 April 1889. The pre-season item is ticked "done" by the visit alone.
3. **The closed state is one grey line.** "The retained list opens on 16 April 1889" is drawn in the secondary text
   colour above a hint that still says "Retain a man and set the weekly wage...". The controls keep their place and
   their labels; nothing on a row says why it will not press.
4. **Inside the window the feedback is thin too** (the second half of PT1-10, seen once April comes):
   - -1s / +1s and Summer pay stay disabled until Retain is pressed for that man; nothing says so.
   - Retain changes one word ("Undecided" to "Retained") and silently copies his current wage as the offer.
   - Nothing reaches the man until "Send the terms"; then the row is locked until the next day's letter. The only
     trace is "Awaiting reply" in the last column.
   - No line says what an offer costs the club over the year, or whether he is likely to take it.

So: not a broken handler. **A state that never shows as a state** (closed), entered from a letter that points at the
wrong screen, plus missing feedback when open. `PlayerBot.retainedList` calls the manager directly inside the window,
which is why the bot seasons never saw it (the VISION's "a bot cannot see a dead button").

Also wrong in the letter: it speaks of "the men retained from last year" and registration, but the screen it opens is
about **next** season's engagements. The August job is "look over the men on the books", which is the Squad.

## 2. Era truth the screen must keep

| Fact | In the game today | Confidence |
|---|---|---|
| Engagements run for one season; a man not re-engaged is free to join any club. Retain-and-transfer comes in 1893-94 | `ContractCalendar.RETAIN_AND_TRANSFER_FROM = 1893`; the April letter says so | sourced (letter text, `era/`) |
| Season pay and summer pay are separate terms: 35 playing weeks and 17 close-season weeks (May to August) | `SEASON_WEEKS`, `SUMMER_WEEKS`, `ContractTerms.weeklyPay` | summer pay sourced (Everton's 45s in the season and 20s in the summer, Aug 1888, noted in `seasons/1888-89/contracts.json`); the bands are placeholder |
| The list is settled between 16 and 30 April; new engagements start 1 May | `RETAINED_LIST_DAYS = 14`, `SEASON_END` | the dates are the game's calendar rule: **placeholder**, to be checked by the D42 research track |
| Amateurs are asked to stay on expenses; no wage to bargain | `PlayerContract.isAmateur`, `AMATEUR_ACCEPTS` | placeholder |
| The committee, not the secretary, has the last word on the men left undecided | `ContractManager.committeeDecides` at the 1 May rollover | design rule (D36-8) |

"Retained list" stays as the game's name for the April business (it already has a QOL-06 hover). The hover text adds
one sentence: in 1888 a club keeps a man only by agreeing new terms with him; the binding retained list is 1893-94.
The screen never offers a transfer fee, a multi-year term or a "retain without terms" before that season.

## 3. The screen, by state

One screen, three states. A state shows only the controls that work in it (INV-01: no disabled control without its
reason beside it).

### 3.1 Closed (1 May to 15 April): "The men on our books"
- Title: "The men on our books, 1888-89". A banner card, not a grey line: "Engagements end on 30 April 1889. Terms
  for next season are settled from 16 April (in 243 days)."
- A read-only register: name, position, age, type, terms now, yearly cost, engaged until. **No** Retain, Release,
  stepper, checkbox or Send.
- Each row carries the trainer's running word ("the trainer would keep him", section 4), so the secretary sees April
  coming all season.
- One real action per row, which already exists: "Release him now" (SQD-01, `MidSeasonRelease`, with its cost and
  confirmation).
- The pre-season letter is reworded ("look over the men on the books") and its button opens the Squad.
  The Squad button reads "Engagements" while closed and "Retained list (9 to decide)" while open.

### 3.2 Open (16 to 30 April): the April business
Header: the deadline ("Send the terms by 30 April: 11 days"), a count ("9 to decide, 3 with terms sent, 2 settled")
and the money line: wage bill now, wage bill as the list stands, and the committee's means for next season
(`StartingTerms.meansOf`), red when the list is over them.

Each man is a card row in four parts:

| Part | Shows |
|---|---|
| The man | Name (link), position, age, type, terms now, spirits and condition in words, the fans' word for him |
| The advice | Trainer: Keep / Keep if cheap / Let go, with one or two reasons. Committee: the same three, with reasons. A mark when they disagree |
| What he asks | His asking wage and summer pay (RET-01), and the year it costs: 35 weeks + 17 weeks |
| Your decision | The state in words, and the buttons that apply in that state (below) |

Decision states and their buttons:

| State | Row says | Buttons |
|---|---|---|
| Undecided | "Undecided: the committee would keep him at about 30s" (or "would let him go") | **Offer what he asks**, **Offer other terms...**, **Let him go** |
| Terms drafted | "Offer ready: 28s a week, 14s in summer. He would likely refuse." | **Change terms...**, **Withdraw**, **Let him go** |
| Terms sent | "Terms with him since 17 April: he answers tomorrow." | none (a line, not a greyed button) |
| Accepted | "Re-engaged for 1889-90: 30s a week, 15s in summer." | none |
| Declined | "Declined: wants 5s more a week." | **Meet his terms** (one press: +5s), **Offer other terms...**, **Let him go** |
| Not retained | "Leaves on 30 April, free to join any club." | **Keep him after all** |

- **Offer other terms...** opens a small panel on the row: the wage stepper in shillings with the band's floor and
  ceiling drawn as a bar and his ask marked on it, the summer-pay switch with its amount, the year's cost, the change
  to the wage bill, and his likely answer in a word (certain / likely / doubtful / will refuse), read from
  `ContractTerms.acceptChance` by the same word bands as the signing form (R-07f). The figure shows only with
  "Show figures" on.
- **Every press writes a line** in the status strip at the bottom ("Holmes: offer ready, 28s. Wage bill for
  1889-90 now £14 2s a week.") and moves the header counts. The Send button carries its count: "Send terms to 4 men".
- **Bulk:** "Do as the trainer advises" and "Do as the committee advises" fill every undecided row (drafts only;
  nothing is sent), so a secretary in a hurry settles April in three presses and can still read why.
- **After Send:** a confirmation line ("Terms sent to 4 men. They answer tomorrow.") and the main button offers
  Continue. The Home desk item "Retained list" counts the men still to decide and the days left.

### 3.3 Settled (1 May, until the next list): read-only summary
The close-season letter links here: who was re-engaged and on what, who left and why (declined, not retained, the
committee's decision), who the committee signed. Then the screen is the closed register for the new season.

## 4. The advice: trainer and committee

A new pure class, `engine/contracts/RetainedAdvice` (no draws of its own, no UI): for one man it gives two verdicts
and the reason codes behind them. The screen turns codes into words; the AI uses the same verdicts (section 6).

**The trainer speaks of the man.** What he sees is what the club already knows of its own player (R-04 `Perception`,
through the trainer as observer: a poor trainer gives vaguer words, never wrong numbers).

| Reason code | From | Example line |
|---|---|---|
| `form_good` / `form_poor` | his marks in his last five matches (`MatchRatings`, F-06) | "among our best since Christmas" |
| `first_eleven` / `seldom_picked` | times on the frozen sheets this season | "played 19 of 22" |
| `age_rising` / `age_prime` / `age_veteran` | `ContractTerms.age`, `ageFactor` | "34 in June: his pace is going" |
| `condition_poor`, `long_injury` | G-09 condition, `InjuryManager` | "has not been fit since the Cup tie" |
| `spirits_low` | `Spirits`, `SpiritsWords` | "out of sorts; a rise would mend it" |
| `no_cover` | nobody else on the books for his line (`ContractManager.shortLine`) | "we have no other back" |

**The committee speaks of the money and the town.**

| Reason code | From | Example line |
|---|---|---|
| `wage_low` / `wage_fair` / `wage_high` | his ask against the band (`ContractBand`), as `CandidateOpinions.wage` does | "asks 45s: the top of what we pay" |
| `over_means` | wage bill as the list stands against `StartingTerms.meansOf` | "the list is 12s a week over our means" |
| `summer_pay` | summer pay asked: 17 weeks with no gate | "17 weeks of summer pay: £12 15s" |
| `crowd_favourite` / `crowd_cold` | `FanMeter.tierOf` | "a favourite with the crowd: letting him go will be noticed" |
| `squad_full` / `squad_short` | men kept against the band's squad size | "we keep 16; he is the 19th man" |
| `local_man`, `amateur` | his record | "an amateur: he costs us his expenses only" |

**Verdict:** each voice scores its codes to Keep / Keep if cheap / Let go (weights in a new
`gamedata/core/contracts/advice.json`, all placeholder). "Keep if cheap" names the wage: "keep at 25s or under".

**The committee's verdict is a promise.** It is computed by the same rule that decides an undecided man on 1 May:
`committeeDecides` is split into a pure `committeeView` (rank, veteran rule, the seeded whim, the offer it would
make) that both the rollover and the advice call. So "the committee would let him go" on 20 April is exactly what
happens on 1 May if the secretary leaves him undecided. This split must not change any outcome (no re-pin).

**Going against the advice has a visible price.** Keeping a man the committee would release, or releasing one the
trainer rates or the crowd loves, is recorded as a mover in the committee's memory (WHY-01a), so the Committee screen
later says "they did not like Holmes being let go" or "they were proved wrong about Holmes". Sizes are placeholder.

## 5. His answer, and why

Today: one seeded draw per man per season (`contracts:answer:<season>:<player>`), so the same terms always get the
same answer, and a refusal is "wants Ns more" or "has terms elsewhere" (RET-01). Kept. Added:

- **Before sending:** the likely-answer word on the panel (section 3.2). Honest by construction: it is the chance
  the draw will use.
- **The reply letter and the row give the same sentence**, with the reason first: "Holmes declines: he wants 5s more
  a week." / "Ross declines though the terms are fair: he has terms from another club." / "Brown accepts: 30s a week,
  15s in summer."
- **More reasons, each a small term in `acceptChance`** (placeholder; changes seeded answers, re-pin on purpose):
  low spirits ("he has not been happy here"), seldom picked ("he wants his place"), a crowd favourite ("the town is
  his home": a little more willing), summer pay cut ("he cannot live through the summer on that").
  The refusal names the largest term, and "Meet his terms" does what the sentence says when it is about money.
- **"Has terms elsewhere" names the club** when `Poaching` holds an approach for him; otherwise it stays unnamed.
- A man who declines twice says so plainly ("he will not stay on any terms we can pay") once the offer is at the
  band's ceiling, so the secretary stops pressing +1s against a wall.

## 6. The AI side (D31)

- AI clubs already run the same list at the rollover (`committeeDecides`, `answer`, `cutOffersToMeans`, `fillSquads`).
  With RET-02 they go through `RetainedAdvice` too: an AI secretary follows the trainer where the committee's
  confidence in him is high and the committee where it is low, by the same function the player's bulk buttons call.
- AI men answer by the same `acceptChance`, with the same new terms (spirits, place, crowd).
- The player sees the rest of the world's April: the close-season letter gains "Not retained elsewhere" (the best
  free men, already listed by `CandidateSources` for the candidates pool) with a link to Candidates.
- An AI club approaching one of the player's unsigned men in April is the existing `Poaching` path; the row shows
  "Another club has asked after him" so the "terms elsewhere" refusal is not a surprise.

## 7. Saves, data, tests
- **Save (additive, `SAVE_VERSION` 3):** nothing required. Optional: the advice the secretary overrode, per
  engagement (for the committee's memory).
- **Data:** `gamedata/core/contracts/advice.json` (weights and word bands, `placeholder`, listed for PH-01);
  `python tools/data/validate.py` and `pytest tools/data` on that card.
- **Keys (4 bundles):** `retained_state_*`, `retained_advice_*`, `retained_reason_*`, `retained_answer_*`, about 45.
- **Tests:** `RetainedAdviceTests` (pure), `RetainedListStateTests` (headless: which controls each state offers, so
  a closed list has none), `ContractsTests` re-pinned only by RET-02f. `PlayerBot.retainedList` uses the same calls
  as the new buttons.

## 8. Lane cards

Order: a, b, then c and d in either order, e, f, g. Each is one branch from `origin/develop`, at most 45 minutes.

| Id | Goal for the player | Scope | Done when | Size |
|---|---|---|---|---|
| **RET-02a** | No dead buttons outside April | `RetainedListScreenTable` (closed state: banner, read-only register, no controls), `Preseason` letter text and button to the Squad, `SquadScreenTable` button label by state; new `RetainedListState` (headless) | In August the screen is "The men on our books" with a countdown and no Retain / Release / Send; `RetainedListStateTests` proves a closed list offers no action control | 40 min |
| **RET-02b** | The advice exists and the committee keeps its word | new `engine/contracts/RetainedAdvice`, `committeeView` split out of `ContractManager.committeeDecides` (same outcomes, no re-pin), `gamedata/core/contracts/advice.json` | `RetainedAdviceTests`: verdict and reason codes for a veteran, a favourite, a man over the means; the committee's verdict equals the 1 May decision for an undecided man | 45 min |
| **RET-02c** | Each man shows what the trainer and the committee think, and why | `RetainedListScreenTable` (advice part of the row, disagreement mark, both bulk buttons), bundle keys | Each row reads "Trainer: keep, among our best. Committee: let go, asks the top of the band"; the bulk buttons draft every undecided row | 45 min |
| **RET-02d** | Every press visibly does something | `RetainedListScreenTable` (state table of 3.2, terms panel with band bar, year cost, bill change, likely answer; status strip; Send with its count), `ContractManager` (`offerAsking`, `withdraw`, `meetHisTerms`) | No disabled control on an open list without its reason; each press changes the row sentence, the header counts and the status strip | 45 min |
| **RET-02e** | His answer and why, in the row and the letter | `ContractManager.replyLine` and the replies letter (same sentence as the row), "answers tomorrow" state, the settled summary of 3.3, Home desk count | The day after Send the letter and the row give the same sentence with the reason; after 1 May the screen shows who stayed, who left and why | 40 min |
| **RET-02f** | A man's answer follows how he was treated | `ContractTerms.acceptChance` (spirits, place, crowd, summer cut: placeholder), refusal reason codes, `Poaching` club named, the "will not stay" line; re-pin `ContractsTests` on purpose | A refusal names its largest cause; "Meet his terms" turns a money refusal into the terms he named | 45 min |
| **RET-02g** | The world's April, and a price for ignoring advice | AI clubs decide through `RetainedAdvice` (trainer or committee by confidence), "Not retained elsewhere" in the close-season letter, committee memory movers (WHY-01a) for a decision against advice; `PlayerBot` on the new calls | An AI club's list can be explained by the same reason codes; the Committee screen later names a retained-list decision it disliked | 45 min |

**7 cards, about 5 hours.** RET-02a alone answers PT1-10 as the producer met it; a to e answer PT1-09 and PT1-10 in
full; f and g are the depth (and the only cards that move seeded numbers).
