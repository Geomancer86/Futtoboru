# Difficulty: Normal is the vision, Easy and Hard are named aids (CAREER-DIFF, D66 Q6)

Status: **design only, nothing built.** Written 2026-12-04 against develop `1c24ff12`; code read, nothing run. Every
number is `placeholder` (D30) until the calibration card and research card below. Read with: [../VISION.md](../VISION.md),
[SECRETARY_CAREER.md](SECRETARY_CAREER.md) §3.3 (skills by doing, CAREER-04), [WORLD_SETTINGS.md](WORLD_SETTINGS.md),
[SETTINGS_V2.md](SETTINGS_V2.md), [INBOX_DELEGATION.md](INBOX_DELEGATION.md), [TRAINING.md](TRAINING.md), [STARS.md](STARS.md).

Producer (D66 Q6): delegating a desk costs the secretary learning; difficulty options let a player soften that (Easy:
full growth from delegated desks; growth scaled by the club's staff; optional RPG picks). **Normal is always the vision:
accurate, sourced, historical, calibrated, and impossible to game.**

## 0. Audit: what exists that looks like difficulty

| Code | What it is | Difficulty? |
|---|---|---|
| `system/newgame/RealismPreset` (Historical, Balanced, Living, Sandbox, Custom) | sets inflation and `WorldMode` | no: **world** dial. Balanced (reduced inflation) is the only "ease" today, and it changes the whole world's money, not the player's lot |
| `system/newgame/WorldMode`, `WorldOptions` (`SaveGame.world` text map: `preset`, `worldMode`, `anachronism`, `inflation`, `seedTyped`, `matchEngine`; `nonDefault()` badges) | world options, fixed per save | no; the **save pattern** to copy (absent key = default, badge when not default) |
| `WorldOptions.ANACHRONISM` (TAC-13), Settings "Today's value (anachronism)" | labelled modern aids | no: anachronism flags (era truth), not ease |
| `engine/inbox/DeskPreset` (Secretary / Every letter / Football), `InboxDelegate`, `DelegateTrust` (outcomes judged per delegate) | who answers which desk; the judged outcomes we reuse as "learning realised" | no; it is the **lever** whose cost this page prices |
| `engine/committee/CommitteeManager` (`WARNING_BELOW 40`, `DISMISS_BELOW 25`, `DISMISS_AFTER_DAYS 14`, `NEW_MAN_DAYS 150`) | the same committee for every club (D31) | the natural home of "committee patience" |
| `data/StaffJudgement` (3..23), `PerceptionStars`, `GameOptions.showStars/showFigures`, Settings "Vices: softened" | information form | no: **preferences** (presentation), never difficulty |
| `engine/records/Career`, `RecordBook`; no achievement code | career record, club records | no tags yet; nothing reads difficulty |

**Nothing called difficulty exists**, and nothing secretly eases the game. Good: we start clean.

## 1. What difficulty is in Futtoboru

Four dials, each answering one question, kept apart:

| Dial | Question | Lifetime | Default |
|---|---|---|---|
| World setting (`WorldMode`) | when do laws and inventions arrive? | fixed per save | Historical |
| Realism preset (`RealismPreset`) | how deep is the period model (money, inflation...)? | fixed per save | Historical |
| Anachronism flags | may modern ideas appear (tactics, today's value)? | per flag | off |
| **Difficulty** (new) | **how forgiving is the game to the player's own man and his committee?** | see §5 | **Normal** |

**Rules of the dial.**
1. **Normal = the vision and carries no label**, like Historical. Every Normal number is sourced or a listed placeholder
   on the way to a source; Normal has no aid.
2. **A level is a named set of visible modifiers** (§3), each shown with its value on the New Career screen and in
   Settings › World. No hidden modifier, no rubber band, **no AI cheating at any level**.
3. **Difficulty touches only the human's man and the human's club's committee.** It never touches the match engine,
   the laws, the world's money, AI clubs or AI secretaries (§4). One living world: the same simulation for all.
4. **Difficulty changes outcomes; preferences change presentation.** "Show figures", "Vices softened", reminders and
   stop rules stay Preferences and are never part of a level.
5. **Combinations are free**: any level with any world setting and preset (Historical + Easy, Sandbox + Hard). Tags stack
   (§4): "Living History · Easy".

Levels: **Easy** ("A kindly committee"), **Normal** (no subtitle), **Hard** ("A hard club"), **Custom** (any row by
hand; any aid turns the badge to Custom). Labels on each modifier: **Game aid** (eases Normal), **Game burden** (harder
than Normal), never "Period".

## 2. The skill-growth model on Normal (feeds CAREER-04)

Skills as SECRETARY_CAREER §3.3: judging (the four `StaffJudgement` groups), negotiating, administration, press handling,
tactical familiarity per style; scale 3..23; shown as word + stars (D46). Words for skills: 1★ 3-6 *green*, 2★ 7-10
*learning*, 3★ 11-14 *able*, 4★ 15-18 *practised*, 5★ 19-23 *a master of it*.

### 2.1 Growth by doing

A **deed** is one piece of real work with a choice in it: a letter answered (with at least two live options), contract
talks concluded or broken off, a trial or a man's match watched, a press statement, a style played in a match. Each deed
adds **practice** to its skill; at the weekly day step practice turns into growth:

`growth = K x practice_week x headroom(level) x age(years) x staff_school(club) x level_mod`

| Term | Normal value (placeholder) | Why |
|---|---|---|
| deed weight | trivial letter 0.2, trial watched 0.6, statement 0.5, talks concluded 1.0, talks with a counter-offer 1.3 | harder work teaches more |
| stakes | x0.5 for a matter worth 1★, x1.5 for one worth 5★ (the man's or sum's own rating) | a big decision teaches more than a small one |
| `headroom` | (23 - level) / 15 | the last steps are slow |
| `age` | 1.0 to 35, falling evenly to 0.5 at 65 | SECRETARY_CAREER §3.3 soft cap |
| outcome | half the practice at the deed, half when its outcome is judged (`DelegateTrust` already judges outcomes: held / dropped / stayed / left...), good or bad alike | one learns from a mistake as from a success; a deed with no outcome yet teaches half |
| `K` | set by the calibration card (§2.4) | |

### 2.2 Delegation shares the learning

The man who **writes** the answer gets the deed's practice in his own judgement (AI and staff men grow by the same rule,
D31). The secretary gets a **share** for reading the reply over and signing it, as the honorary secretary signed the
club's letters and minutes:

| How the letter was answered | Secretary's share (Normal) | Delegate's share |
|---|---|---|
| by himself | 100% | 0 |
| handed over by hand ("Delegate this one": he chose the man and saw his stars) | 35% | 100% |
| by a standing policy (`DeskPreset` or "from now on") | 20% | 100% |

Built (CAREER-04a, `engine/career/CraftLearning`): the delegate learns the rest of the deed (65% / 80%, always at Normal
numbers); a delegated deed is counted only after its undo window closes; committee men (not persons) do not learn yet;
AI secretaries grow in an aggregate season-end form at their club's review.

Why line on the letter stamp and on the Responsibilities card: *"Mr Hall answered the trial letter. He learned most of
it; you learned about a fifth by reading his reply."* On the desk preset at New Career: *"Desks you hand over teach you
less: about a fifth of what you would learn by answering yourself."*

### 2.3 The club as a school: staff and facilities

Era truth (to verify, card CAREER-R2): a secretary learned the game from the men around him. The **trainer** (often an
old pedestrian or athlete) knew a man's body; **committee men** (mill owners, publicans, solicitors) knew money and
bargaining; the **captain and old professionals** knew play and players; a paid **assistant or clerk** at the larger
clubs kept the books with him; a friendly **local pressman** taught him the papers. So:

| Mentor (exists in `Club.staff`, `StaffRoles`, `Observers`, `PressBook`) | Teaches |
|---|---|
| trainer | judging (physical, keeper) |
| committee men (the best two count) | negotiating, administration |
| captain / senior professional | judging (technical, mental), style familiarity |
| assistant secretary or clerk (when the role exists; no 1888-1900 holder named in free sources, R-788) | administration |
| the club's friendliest paper (relation above +40) | press handling |

`staff_school = 1 + min(cap, sum of mentor bonuses + facility bonuses)`, where a mentor's bonus is
`0.5 x max(0, his level - your level) / 10`, ranked: best mentor full, second half, third a quarter, no more.
**Normal cap +50%.** Facilities (when grounds data has the fields, GROUNDS_DATA_PROPOSAL): an office at the ground
(administration +5%), a press box (press +5%), a training ground or gymnasium (judging physical +5%); facility cap +15%,
inside the +50%. A big club with good men grows its secretary faster, which is era-true (the paid secretaries were at
the big clubs) and costs real wages. **You learn only from a man who knows more than you**, so hiring cheap men buys
nothing.

### 2.4 Calibration targets (Normal)

Sources to anchor (CAREER-R2): Tom Watson (secretarial work at Newcastle from the late 1880s, Sunderland 1889, champions
1891-92: an "able" man within about three seasons); George Ramsay (Aston Villa secretary 1886-1926, appointed 26 Jun 1886 at £100 a year; R-788) and Harry Bradshaw for long
careers; Neil Carter, *The Football Manager: A History* (2006), Tony Mason, *Association Football and English Society
1863-1915* (1980), Wray Vamplew, *Pay Up and Play the Game* (1988) for what the job was. All to verify.

| Career pattern (bot, headless) | Target on Normal |
|---|---|
| a clerk (admin 8, others 6), middling club, answers his own desk | administration *able* (11) in **2 seasons**; judging *able* in **3-4**; *practised* (15) in **7-9**; *master* (19) in **15+**, only with good mentors |
| same man on the default `DeskPreset` (minor desks handed over) | those desks' skills about **25% slower**; the desks he keeps unchanged |
| same man at a leading club with strong staff | **30-40% faster** than the middling pattern |
| the **farm bot** (repeats trivial letters, opens and breaks talks, churns staff) | **never faster than the honest pattern** (a hard guard, not advisory) |
| an AI secretary (season-end step) | within one star of a player of the same club and seasons |

### 2.5 Anti-exploit rules (all on Normal; Easy relaxes only the caps)

1. **No choice, no learning:** a letter with one live answer, an auto-acknowledgement or a default reply counts 0.
2. **Diminishing in the week:** the k-th deed of the same kind in a week counts 1/k; at most 6 counted per kind.
3. **No repeats:** the same correspondent or the same man within 30 days counts 0; talks broken off within a day count 0.
4. **Season cap:** at most **+3 points per skill per season** (from 1 July), shown as "he has learned what a season can
   teach" when reached.
5. **Mentors must have stayed:** a mentor counts after 8 weeks at the club; a dismissed or departed man stops at once.
6. **Undo teaches nothing:** an answer taken back in the reply window removes its practice.
7. **No double count:** delegate, take back, answer yourself = one deed, the larger share.
8. **Draw-free:** growth is a pure function of the save (no random stream), so reloading or save-scumming changes nothing.
9. **Learning is realised by outcomes** (§2.1), so mass-producing deeds without results pays half at most.

## 3. Easy, Hard and the RPG picks

### 3.1 The modifiers (each a row on screen, with its label and its effect)

| Id | What it changes | Easy | Normal | Hard | Impact on play |
|---|---|---|---|---|---|
| `learn.delegated` | secretary's share of delegated deeds | **100%** | 35% / 20% | 20% / 10% | Easy: hand over every desk and still grow (producer's ask) |
| `learn.rate` | `level_mod` in §2.1 | x1.5 | x1 | x0.8 | years to *able* about 2 / 3-4 / 4-5 |
| `learn.seasonCap` | §2.5 rule 4 | +5 | +3 | +2 | |
| `learn.school` | staff_school cap | +75% | +50% | +30% | Hard: even a rich club teaches less |
| `committee.patience` | `DISMISS_BELOW` / `DISMISS_AFTER_DAYS`, player's club only | 18 / 28 days | 25 / 14 | 30 / 10 | Easy survives a poor season; Hard can be sacked by Christmas |
| `committee.target` | the season target the committee sets | one band kinder | as computed | one band sterner | |
| `committee.newMan` | `NEW_MAN_DAYS` (grace for a new secretary) | 240 | 150 | 90 | |
| `desk.slips` | administration slips (missed deadline, dearer travel) | x0.5 | x1 | x1.5 | |
| `eye.margin` | `PerceptionStars` spread of men **he** judges | half a star narrower | as judged | half a star wider | the only information row: labelled, D46 still holds (spread follows the observer, shifted) |
| `fame.threshold` | minimum standing clubs ask of him (`JobManager`) | -5 | as data | +5 | |
| `save.single` (optional row, off in every preset) | one save slot, autosave only | — | — | pickable | "Ironman" |

None of these touch a match, a law, the world's money, or any AI club. The rows read one record,
`DifficultyMods`, so a level is data (`gamedata/core/career/difficulty.json`, placeholders listed in PH-01).

### 3.2 RPG picks (Custom only, off on Normal, labelled "Game aid")

The five backgrounds of CAREER-07 are **Period** and part of Normal. Picks are something else: game aids, chosen at New
Game (one pick, optionally a second paid for by a **flaw**) and, if the row "Milestone picks" is on, one more at a title,
a Cup or every five seasons served. Each states what it does and what it costs:

| Pick | Does | Costs |
|---|---|---|
| Quick study | +25% growth in one chosen skill | -10% in another chosen skill |
| Old pro's eye | judging technical and mental start +3 | administration start -2 |
| Silver tongue | negotiating acceptance +3% (`ContractTerms`) | press relation of his club starts -10 |
| Patron's friend | committee confidence starts +10 | fame starts -5 ("the patron's man") |
| Born linguist | language learning x2 (CAREER-11) | judging physical start -2 |
| Thick skin | committee warnings 7 days later | `learn.rate` -10% |
| Flaw: short temper | (pays for a second pick) dressing-room swings x1.5 | |
| Flaw: poor hand | (pays for a second pick) `desk.slips` x1.5 | |

Any pick makes the badge **Custom** and is printed in the career record.

## 4. Records, achievements and fairness

- **Tags.** The save keeps `difficulty` and, for the record, the **easiest level ever played** in it. Career lists
  (Hall of fame, achievements when they exist) use two shelves: **Normal and Hard** share the main list (Hard shown with a
  mark); **Easy and Custom** are kept in a separate list, as Sandbox is (D63 Q7). Tags stack with the world tag.
- **Club records** (`RecordBook`: biggest win, record gate) are world facts made by the simulation, which difficulty never
  touches, so they are not tagged inside a save.
- **AI never gets the player's ease (D31).** AI clubs and AI secretaries always run the Normal numbers: same growth, same
  staff school, same committee thresholds. On Easy the player's man grows faster than his rivals: that is the aid, and
  the badge says so.
- **There is no "AI difficulty".** AI strength is the world's (sourced men, the AI's own staff judgement), never a level.
  Hard is harder for **you**, not smarter for them. A future "shrewd rivals" idea would be a world option, not difficulty.

## 5. Save field and settings UI

| Key (`SaveGame.world`, text, optional) | Value | Absent |
|---|---|---|
| `difficulty` | `easy`, `hard`, `custom` | Normal (old saves are Normal, leave no mark) |
| `difficultyMods` | Custom only: `id=value;...` | the level's values |
| `difficultyFloor` | the easiest level ever played (for the tag) | the current level |
| `rpgPicks` | pick ids, comma separated | none |

No `SAVE_VERSION` bump (text keys in the world map, as CRAM-WORLD). `WorldOptions.nonDefault` badges a non-Normal level.

**New Career, World step:** a "Difficulty" row (Easy / Normal / Hard / Custom, Normal selected) under the world setting,
with the modifier table of §3.1 shown live for the chosen level, each row with its label; Custom opens the rows and the
picks. **Settings › World mirror:** the level and its rows, read-only, plus one button **"Make it easier"**.

**Recommended lifetime:** chosen at New Game; **may be lowered mid-save, never raised for the record** (a struggling player
need not abandon a career; the tag keeps the easiest level ever played). RPG picks are fixed once chosen.

## 6. Build cards (45-minute lanes) and open questions

**Answered (D67, producer 2026-12-04):** all nine open questions as recommended.

| Card | What | Size | Needs |
|---|---|---|---|
| DIFF-01 | `system/newgame/Difficulty` + `DifficultyMods` (data file, placeholders), save keys, `nonDefault` badge, New Career row, World mirror; inert. Tests: round-trip, Normal leaves no mark, headless layout | S | — |
| CAREER-04a | Normal growth core (§2.1, 2.2, 2.5): deeds ledger, weights, diminishing, caps, delegation share, why lines; draw-free | M | DIFF-01 |
| CAREER-04b | readers: R-04 spread, `ContractTerms`, `PressRelations`; skills on the profile | M | 04a |
| CAREER-04c | staff school (§2.3): mentors, ranks, 8-week rule; AI season-end step (D31); facilities behind grounds fields | S | 04a |
| CAL-CAREER | headless career-pattern bots (§2.4); farm-bot guard **hard**, year bands advisory (no early calibration) | S | 04a-c |
| DIFF-02 | Easy/Hard rows for growth and committee (§3.1), player's club only; guard test "AI identical at every level" | M | DIFF-01, 04a |
| DIFF-03 | Custom rows panel; "Make it easier"; `difficultyFloor`; tags on career lists | S | DIFF-02 |
| DIFF-04 | RPG picks + milestone picks (Custom only), printed in the career record | M | DIFF-03, CAREER-07 |
| CAREER-R2 | research (staging only): who taught 1888-1900 secretaries, assistants and clerks at clubs, offices and press boxes at grounds, career lengths (sources §2.4) | S | — |

Order: DIFF-01, CAREER-04a, 04b, 04c, CAL-CAREER, DIFF-02, DIFF-03, DIFF-04; CAREER-R2 in the research loop now.
DIFF-04 and the Easy rows are new levers (D57): marked for the producer's call.

**Open questions for the producer (recommended answer first):**
1. **Levels:** Easy / Normal / Hard / Custom. *Alt:* Normal and Custom only.
2. **Delegation split on Normal:** 35% by hand, 20% by standing policy. *Alt:* one flat 25%.
3. **Lifetime:** lowerable mid-save, tag keeps the easiest ever. *Alt:* fixed for the save, like the world setting.
4. **Records:** Normal and Hard on one list, Easy and Custom on a separate list. *Alt:* a list per level.
5. **RPG picks:** Custom only (no level includes them). *Alt:* Easy includes one free pick.
6. **`eye.margin` on Easy/Hard:** yes, labelled. *Alt:* never touch information; drop the row.
7. **Ironman (`save.single`):** an optional row, off in Hard. *Alt:* part of Hard.
8. **Names:** Easy / Normal / Hard with the subtitles "A kindly committee" / "A hard club". *Alt:* period names only.
9. **Facilities:** mentors now, facilities when the grounds data has office / press box fields. *Alt:* placeholder
   facility flags per club now.
