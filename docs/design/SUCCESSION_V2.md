# Succession v2: the man after you (SUCC-DSN)

Status: **decided (D83, producer 8 Dec night): see §11, which overrides the sections above where they differ.** Base lane merged. Written 2026-12-08 against develop `9cb8e30ef`. It builds on
[SECRETARY_CAREER.md](SECRETARY_CAREER.md) (fame, skills, languages, approaches, the frozen-reputation fix),
[MANAGER_CAREER.md](MANAGER_CAREER.md) (rungs, top post, coaching staff), [DIFFICULTY.md](DIFFICULTY.md) (growth
formula, age factor) and the CAREER-12 code. It also builds on the base lane **FIX-SUCCESSION-CHOICE**: a choice
screen (end the career, or continue as a committee man; never automatic; a dismissal leaves him unemployed) that is
an extensible entry point. This page adds the options behind that screen.

The producer's words (8 Dec): *"the game should ask if I want to end the career, have a successor, and I can choose
options like have a son, pick somebody from the pools, etc and such would yield rpg values, my xp should be kept and
the levels? maybe keep some, lose some? the analysis and gameplay here in the succession system should be great."*

Every number is a `placeholder` (D30). On screen: words + 1-5 stars only (D46). Country customs and dates are data (D80).

## 0. What exists today

| Piece | Where | What it does | Limit this page removes |
|---|---|---|---|
| Triggers | `engine/jobs/Succession.java` `monthly`/`player`: may retire at 60, asked at 70, forced at 73, death by a seeded monthly chance from 60, jobless 365 days after a dismissal | letters, then a `SuccessionOffer` (`data/jobs/SuccessionOffer.java`: reason, date, person, club, forced) | no voluntary hand-over before 60; a forced offer is auto-answered after 45 days (the base lane removes that) |
| Candidates | `Succession.candidates`: 3 strangers from a seeded stream, a drawn background (`system/newgame/Backgrounds`), fame = background + club rank | `SuccessionCard` shows them | all three are the same kind of man; nobody from the club, no family |
| Inheritance | `Succession.choose`, `legacyFame` (fame over 60 leaves up to +6), `legacyTrust` (half of that, on `Person.legacyTrust`, read by `CommitteeManager` at start confidence) | a why line `fame_why_predecessor` | **skills, styles, languages never pass**; a bad predecessor leaves nothing, never a stain |
| Record | `data/jobs/Predecessor.java` (person, name, reason, year, seasons, cups, men signed, dismissals, fame, club) in `SaveGame.predecessors`; `Person.predecessorId`/`successorId` | the list | no honours or spells copied, no end-of-career page |
| Skills | `data/SecretaryCraft.java`: negotiating, administration, press, tactics (3..23), `progress` (the part of the next point), `seasonGain`, style familiarity, language credit; judging on `StaffJudgement` | grow by doing (CAREER-04) | they die with the man |
| AI | `Succession.retireAi`: AI top-post men retire or die by age; the post goes to the normal vacancy flow (`StaffRoles`, `SecretaryMoves`) | parity of the trigger | AI clubs never name an heir or a protégé |
| Save | `system/save/SaveCodec.java` `SAVE_VERSION = 13` | | §8 adds one bump |

**The "XP and levels" of the producer's words, mapped to what exists:** a *level* is a skill point on the 3..23 scale
(shown as a word + stars); *XP* is the craft's `progress` toward the next point plus the man's **years in the game**
(a fame input, SECRETARY_CAREER §3.2). SECRETARY_CAREER §2 still bans XP bars and level-up pop-ups on screen. The
rules below speak of points kept and lost, but the player only ever sees words and stars move.

## 1. Triggers (a)

| Trigger | When | Forced? | Who may succeed |
|---|---|---|---|
| **Retire, chosen** | any month from `MAY_RETIRE_AT` (60), from the career menu | no | all kinds (§3) |
| **Retire, asked** | the committee's letter at `ASKED_AT` (70) | no, but each season he stays costs confidence (placeholder −5 a season) | all kinds |
| **Retire, forced** | `FORCED_AT` (73), or a committee vote after a bad season at 65+ | yes | all kinds; the committee's favourite is marked |
| **Death** | the seeded monthly chance from 60; a "doctor's letter" one season ahead when the chance passes a line (Q10) | yes | all kinds; the heir gets a sympathy line (fans +, committee +) |
| **Long unemployment** | 365 days without a post after a dismissal (exists) | yes | heir, local man (of his last club's town), stranger; no protégé (he has no staff) |
| **Hand over, voluntary** | **any time**, any age, from the career menu (new) | no | all kinds; under 60 the old man stays in the world (committee man, AI secretary elsewhere, or retired: his pick) |
| **Dismissal** | the committee sacks him | not a trigger: he is unemployed (base lane); the jobless clock starts | — |

Every trigger opens the same choice screen (the base lane's entry point). Nothing is ever automatic: a forced offer
waits on the inbox as an urgent letter that blocks Continue, like other blocking decisions.

## 2. The choice (b)

The screen gives three doors. The base lane builds the first two; this page adds the third and the summary page.

1. **End the career.** Opens the **career summary**: his spells (club, seasons, honours, how it ended), fame as a word
   with its why lines, skills as words + stars, the best men he signed, his record against rivals, and the
   **line of predecessors** (the dynasty: every man of this save, kind, years, honours, how he went). The save is
   closed as *finished* and listed as such on the Load screen. A per-profile **Hall of the game** (all finished careers
   across saves) is Q7.
2. **Continue as a committee man** (base lane). He stays at the club on its committee. With §3 he can also pick his
   successor first; as a committee member he then backs that man (§4.5).
3. **Name a successor.** Opens the candidate cards (§5), three to five men of different kinds. The career goes on as
   the man picked, in the same save.

## 3. Successor kinds (c)

Each kind is a **source** of men (real people in the world first, generated fill second) and a **profile** (what he
brings of his own, what he takes from the old man). A man has one kind; a son who played for the club is an `heir`
with the ex-player's fan line added (§4.4).

| Kind | Where he comes from | Age (placeholder) | Brings of his own | Takes from the old man | Typical trade |
|---|---|---|---|---|---|
| `heir` (son, daughter, nephew, son-in-law; Q1) | the old man's family (§3.1) | heir min age (data, 21) to ~45 | schooling seeds (§3.1), "grew up in the club" | name and fame legacy, man-management, some of the desk | young and long-serving, lower craft, the name cuts both ways |
| `protege` (assistant, trainer, coach, captain) | the club's staff posts today (`StaffRoles`, MGR-09 posts) and the captain | his own age | his `StaffJudgement` and post skill (a trainer: physical judging; a captain: dressing room) | most of the tactics, styles and training know-how | best craft, older, shorter career, little fame |
| `ex-player` | men who played for the club and have retired, alive and in the world (`Person` without a current club, career at the club) | 30-50 | his playing fame and his **fan standing** at the club (G-10 `FanStanding`), judging from the pitch | a little tactics (he played in the side) | loved by the crowd, raw at the desk |
| `local` (pools, committee, press) | a committee member (`CommitteeMember`), the local paper's football writer (`PressBook` paper), or a man from the recruitment `CandidatePools` of the club's town | 30-60 | committee man: committee trust and administration; press man: press skill and paper relation; pools man: his background | almost nothing | safe at the desk, weak on the football |
| `stranger` | the job market: real AI secretaries/managers out of work first (they have careers and fame), then generated men (today's code) | 28-46 | his whole career: fame, skills, languages, network | nothing; no legacy, no stain | can be the strongest man; starts fresh with the committee |

### 3.1 Family: a life event during the career

Family is tracked for the **player's man only**, as letters with small choices; AI men get a family drawn when needed (§6).

| Event | When (data per country and decade, §7) | Choice | Effect |
|---|---|---|---|
| **Marriage** | from the era's usual age (England 1880s *verify* ~26-28 for men); one letter a year until he marries or says "not for me" | Marry / Not yet / Not for me | a spouse (name only); children become possible |
| **A child** | seeded, by the era's spacing (placeholder 1 every ~2-3 years, up to a cap) | none (a letter: "Mrs Watson was delivered of a son") | a child on the family list, with a name from the pools of his birth decade |
| **Nephews** | at New Game, the man gets 0-3 siblings (seeded); their sons come by the same table | none | heirs exist even for a bachelor |
| **Schooling** | at 12-14 (the era's leaving age, data) | per era (data): board school then the club's ground staff; grammar school; a clerk's stool in your office; apprentice to a trade; school abroad (from the first foreign pack) | seeds the heir's start profile (below) |
| **Coming of age** | heir min age | none | he appears as a candidate; under it he shows greyed with his age (Q6) |

Schooling seeds (placeholder, added to the heir's start profile):

| Schooling | Seeds | Why line |
|---|---|---|
| ground-staff boy at the club | judging +2, dressing room +10, **grew up in the club** (fans +1 tier, committee +3) | "He swept the terraces here as a boy" |
| clerk in your office | administration +3, negotiating +1 | "He kept your books for six years" |
| grammar school | press +2, administration +1 | "A grammar-school boy with a good hand" |
| apprentice to a trade | negotiating +2 | "He learned to bargain in the trade" |
| school abroad | one language +2 levels | "Schooled in Buenos Aires" |

A son who joins the club as a player (youth intake, `data/Boy.java`, REGENS) is a real `Player`; at succession he is
an `heir` and also takes the ex-player's fan line. The heir's surname follows the country's naming custom (data):
same surname in England, both *apellidos* in Argentina, "Jr." on screen only when the first name repeats.

## 4. Inheritance rules (d)

One pure function `Inheritance.apply(old, man, kind)`, draw-free, used by the player and AI alike.

### 4.1 Skills: keep a share, relearn the rest

For each skill: `start = his own value` (background, schooling, post); `kept = start + share(kind, skill) ×
max(0, old − start)`, rounded down. The points lost go to a **relearn pool**: for the heir and the protégé they grow back
at ×2 the DIFFICULTY rate (the club's ways are "in the books") until the pool is spent. The stranger and the local man
have no pool. The old man's `progress` (the part of a point) passes in the same share. That is the producer's "keep
some, lose some": points kept now, some won back faster, the rest lost.

| Skill | heir | protégé | ex-player | local | stranger |
|---|---|---|---|---|---|
| judging (4 groups) | 0.25 | 0.50 | 0.20 | 0.10 | 0 |
| negotiating | 0.30 | 0.30 | 0 | 0.10 | 0 |
| administration | 0.50 | 0.40 | 0 | 0.20 | 0 |
| press | 0.30 | 0.20 | 0 | 0.10 | 0 |
| tactics + style familiarity | 0.20 | **0.70** | 0.30 | 0 | 0 |
| man-management (`dressingRoom`) | 0.40 | 0.50 | (his own, from the pitch) | 0 | 0 |
| scouting network (`StaffJudgement` regions) | 0.50 | 0.50 | 0 | 0.25 | 0 |
| relearn pool | ×2 | ×2 | ×1.5 | none | none |

Shares come from `gamedata/core/career/succession.json`; a Custom difficulty row may scale them (DIFFICULTY §3), never
per man.

### 4.2 XP and years

- **Years in the game** (fame input): heir and protégé carry the years they spent beside him (a protégé's years on
  the staff; an heir's years at the club from schooling at the ground or the office), capped at half the old man's.
- **Age learning factor** (DIFFICULTY §2.1) applies to the new man's age: a 24-year-old heir learns fast, a 55-year-old
  trainer slowly. So the real trade is **a long career that starts low, or a short one that starts high**.

### 4.3 Languages: per person

Never inherited as a share. Each man has his own `languages` (R-11a, `LanguageGenerator`). The heir gets the
household's home language and any language the old man held at level 3+ **if** the family lived in that country while
he grew up (−1 level); school abroad adds as in §3.1. The protégé has his own, plus +1 level in the club's language
if he served there 5+ years. The rest bring their own.

### 4.4 Legacy: name, committee and fans

The old man leaves a **legacy score** from his record: fame above or below 50, honours at this club, years served,
how it ended (death in office +, forced retirement 0, dismissal −, scandal −−). The score splits by kind:

| Legacy part | heir | protégé | ex-player | local | stranger |
|---|---|---|---|---|---|
| fame (name) | 0.5 of the score, **negative too** | 0.25 | 0 | 0 | 0 |
| committee trust (start confidence) | 0.5 | 0.4 | 0.2 | committee man: own seat +5 | 0 |
| fans (the man's new fan standing at the club, a `FanStanding` per club on the top-post man, tiers like G-10) | 0.5 + grew-up bonus | 0.25 | his own player standing | 0 | 0 |
| press relation of the club | stays with the club (exists) | | | press man: +20 with his own paper | |

A well-loved old man makes the heir's start easy and his failures loud ("Not the man his father was", fame step −).
A dismissed or disgraced old man leaves the heir a stain the stranger does not carry. Both are why lines.

### 4.5 The predecessor's reputation as a why line

Every legacy effect writes a line on the new man's profile and the committee screen, keyed to the old man's record:
"Son of the man who won the League in 1892" (fame +), "Trained under Watson for nine seasons" (tactics kept),
"The name is still mud at Stoke after 1890" (stain). If the old man stays as a committee man (base lane), he **backs**
his successor: a vote for him in confidence (placeholder +1 a month for two seasons) unless the new man is a
stranger the old man did not choose.

## 5. The choice UI (e)

The base lane's choice screen gets a "Name a successor" button that opens **three to five candidate cards** side by
side (the existing `tables/person/SuccessionCard` grows into this).

- **Which cards:** one per kind that has a man, in the order heir, protégé, ex-player, local, stranger; at least three
  (stranger fill); at most five. Under-age heirs show as a greyed card with his age and "of age in 1897".
- **Each card:** name, kind word ("Your son", "Your trainer", "Old Villa half-back", "Committee man", "From Darwen"),
  age and "could serve about N years", background, then rows in words + stars for fame, judging, negotiating,
  administration, press, tactics, man-management, languages, committee trust, the crowd.
- **Keeps and loses:** each row shows his start and what he takes from the old man, e.g. "Tactics: Able ★★★☆ (keeps
  70% of your ★★★★★)", and a "Loses" line for the points that go to the relearn pool or are lost.
- **Spread follows the observer** (`PerceptionStars`): the old man knows his son and his staff well (narrow), a
  committee man fairly, a stranger by hearsay (wide stars, "(★ doubtful)").
- **Legacy line** at the foot of each card: the §4.5 line that kind would get.
- **The committee's view:** a small marker on the card the committee prefers (weigh as `SecretaryMoves.weigh`, plus a
  per-country nepotism weight from data). Picking against it costs a little start confidence: a visible choice.
- Confirm shows one summary dialog ("Your career passes to Tom Watson Jr., 24") with the same rows. Headless layout test.

## 6. AI parity (f, D31)

- AI top-post men retire or die by the same `Succession` age rule (exists). New: instead of always opening a vacancy,
  the club names a successor from **the same kinds and sources**: its own staff, its ex-players, its committee, its
  town's pools, the job market. The pick is the same weigh the player's committee uses, with the country/date kind
  weights from data (some clubs and eras favour the family, others the staff).
- **Families for AI men are drawn on demand**, seeded (`fork("succ-family:<person>")`), from the same family table,
  only when an AI succession needs an heir. No daily family tracking for AI men.
- The same `Inheritance.apply` runs, so an AI protégé inherits tactics and an AI heir carries the stain.
- The weekly paper prints AI successions with the kind ("Aston Villa name their trainer secretary-manager").
- The AI path keeps the vacancy flow as the stranger route, so `SecretaryMoves` still moves men between clubs.

## 7. Era and country by data (g, D80)

No country id, date or custom in Java. Two data files, read through `CountryContext`, dated rows per country:

| File | Rows | Example fields |
|---|---|---|
| `gamedata/core/career/succession.json` | kinds, keep shares (§4.1), legacy split (§4.4), relearn rates, candidate ages, triggers' ages, kind weights per country and `from` date | `kinds.protege.shares.tactics = 0.70` |
| `gamedata/core/people/family.json` | per country and `from`: marriage age band, child spacing and cap, school leaving age, schooling options, heir min age, **women in the post from** (Q1), son-in-law route, naming custom (`same-surname`, `two-apellidos`) | `england/1880: marryAge 26-30, leaveSchool 12` |
| `gamedata/core/names/<country>.json` | first names by decade already; **female first names are missing** (data card SUCC-12) | |

Historical uses the sourced rows; Living blurs dates a little (seeded); Sandbox frees the "women in the post" and
heir-age gates. Unsourced rows are `placeholder` and listed for review.

## 8. Save fields and migration (h)

| Field | Where | Notes |
|---|---|---|
| `family` (list of `Kin`: relation, name, birth, sex, schooling id, alive, `personId` once he is in the world) | `Person`, optional | player's man only; AI drawn on demand, not stored until used |
| `spouse` name, `marriageAnswer` | `Person`, optional | |
| `siblings` (count + seeds) | `Person`, optional | nephews come from these |
| `kind`, `fromPersonId` (the real candidate picked) | `SuccessionOffer`, optional | `HANDOVER` joins RETIRED/DIED/JOBLESS as a reason |
| `relearn` (skill id → points left) | `SecretaryCraft`, optional | |
| `fanStanding` (club id → `FanStanding`) | `Person`, optional | the top-post man's crowd standing |
| `kind`, `honours`, `spells`, `endedBy`, `legacy` (score) | `Predecessor`, optional | the dynasty page |
| `careerEnded` (date) | `SaveGame`, optional | Load screen shows *finished* |

**One bump 13 → 14 with SUCC-05.** Migration: a loaded owner of marriage age or older gets a seeded family backfill
(married at the era's age, children by the spacing), so a 61-year-old career's first retirement letter has heirs to
show; existing `Predecessor` rows get `kind = stranger`. Candidates stay deterministic: real people are already in the
save; generated ones are drawn from the offer's seeded stream as today and only registered when picked.

## 9. Build cards (i), each under 45 minutes, in order

Sonnet lanes; none touches the match engine. "Lever" = a new player choice (D57).

| Card | What | Size | Needs | Lever |
|---|---|---|---|---|
| **SUCC-01** | data: `succession.json` + `family.json`, loader, validator, England/Scotland/Argentina `placeholder` rows; unit tests | S | base lane | no |
| **SUCC-02** | `Inheritance.apply` (§4.1-4.4): shares, relearn pool, progress, legacy split incl. negative, languages; `choose` takes a candidate with a kind; unit tests per kind | M | 01 | no |
| **SUCC-03** | candidate sources (§3): protégé from staff + captain, ex-player from the club's retired men, local from committee/press/pools, stranger from out-of-work real men then generated; 3-5, seeded; unit tests | M | 01 | no |
| **SUCC-04** | candidate cards (§5) behind the base lane's "Name a successor": rows, keeps/loses, spread, legacy line, committee marker; headless layout test | M | 02, 03 | **yes** |
| **SUCC-05** | family events (§3.1): marriage letter, children, siblings at New Game; `Person.family`; SAVE 14 + backfill migration; old-save test | M | 01 | **yes** (marry) |
| **SUCC-06** | schooling letter at the leaving age and its seeds; the `heir` source from the family; greyed under-age card | S | 04, 05 | **yes** (schooling) |
| **SUCC-07** | voluntary hand-over from the career menu at any age; `HANDOVER` reason; the old man's fate (committee man / elsewhere / retired) | S | base lane | **yes** |
| **SUCC-08** | the top-post man's `FanStanding` per club (honours, derbies, years), its legacy, ex-player carry-over; why lines | S | 02 | no |
| **SUCC-09** | career summary + dynasty page (§2.1), *finished* saves on Load; headless layout test | M | 02 | no |
| **SUCC-10** | AI parity (§6): AI clubs name successors from the same sources and weights; drawn families; paper lines; guard test "AI and player share `Inheritance.apply`" | M | 02, 03 | no |
| **SUCC-11** | the old man on the committee backs his successor (§4.5); death letter a season ahead (Q10) | S | base lane, 02 | no |
| **SUCC-12** | data: female first names per country and decade in the name pools; `family.json` sourced rows (research, staging first, then promote) | S | 01 | no |
| **SUCC-R** | research (staging only): marriage ages and school leaving ages 1880-1965 for England, Scotland, Argentina; real successions as models (Liverpool's boot room: Shankly → Paisley 1974 → Fagan 1983; Celtic's Maley; family successions at clubs), all *verify* | S | — | no |

Order: 01 → 02 and 03 (parallel) → 04 → 05 → 06, 07, 08 (parallel) → 09, 10 → 11; 12 and R in the research lane.

## 10. Producer questions (j), recommended first

1. **Daughters as heirs?** (A) by dated data: a daughter may take the post where the country's row allows it; before
   that her husband (a son-in-law) is the heir route; (B) always allowed, labelled in Historical; (C) sons and nephews only.
2. **Keep shares:** (A) by kind, as §4.1 (each kind is a different game); (B) one flat share for all kinds; (C) by kind,
   and the difficulty level scales them too.
3. **Lost points:** (A) a relearn pool at ×2 for heir and protégé; (B) lost for good; (C) all kept (Sandbox only).
4. **Voluntary hand-over:** (A) any time, any age; (B) only from 60; (C) any time, but under 60 it costs the legacy a share.
5. **How much family life?** (A) letters with two choices (marry, schooling), names on the profile; (B) a full family
   screen (spouse, children's lives, events); (C) no family: heirs are drawn at succession.
6. **The heir is too young:** (A) greyed card, pick another man; (B) a caretaker: a committee man holds the post and the
   game skips ahead until the heir comes of age; (C) allow a young heir with a confidence penalty.
7. **End of career page:** (A) a per-save summary + dynasty, and a per-profile Hall of the game across saves; (B) the
   per-save page only; (C) a short letter and the Load screen tag.
8. **Strangers:** (A) real men out of work first, generated fill; (B) generated only (as today).
9. **AI succession customs:** (A) kind weights by country and date (data); (B) the same weights everywhere.
10. **Death:** (A) the seeded chance as now, with a doctor's letter a season ahead when the risk is high; (B) as now,
    sudden; (C) a world option to turn death off.

## 11. Decided (D83, producer 2026-12-08 night)

| Q | Answer | Effect on the cards |
|---|---|---|
| Q-1 daughters | always allowed; labelled non-historical in Historical mode | SUCC-06 offers daughters; SUCC-12 female names |
| Q-2 keep shares | by successor kind (§4.1) | SUCC-02 as written |
| Q-3 lost points | relearn pool at x2 for heir and protégé | SUCC-02 as written |
| Q-4 hand-over | any time; under 60 it costs the legacy a share (placeholder) | SUCC-07 adds the early-hand-over legacy cost + why line |
| Q-5 family | a **full family screen** (spouse, children's lives, events), not only letters | SUCC-05 data + events; new SUCC-13 screen, SUCC-14 children's lives and ageing, SUCC-15 AI families |
| Q-6 young heir | allowed, with a confidence penalty (committee trust, fan standing; placeholder; why line) | SUCC-06 replaces the greyed card with the penalty |
| Q-7 career end | per-save summary + dynasty, plus a per-profile **Hall of the game** across saves | SUCC-09 as written; new SUCC-16 Hall |
| Q-8 strangers | real men out of work first, generated fill | SUCC-03 as written |
| Q-9 AI customs | kind weights by country and date (data) | SUCC-01 / SUCC-10 |
| Q-10 death | seeded chance as now; a doctor's letter a season ahead when the risk is high | SUCC-11 as written |
| Q-11 XP and levels | **visible** for the player's own man: an XP bar, a level per skill on the profile, a short level-up line in the inbox. Words + stars stay for judging other people (D46). Succession shows exactly which levels and XP pass and which are lost. Overrides SECRETARY_CAREER's no-XP-bar rule for the player's man only. | new SUCC-17 XP/level model (maps the five skills' points to levels, XP = progress), SUCC-18 profile XP bar + levels + level-up line; SUCC-04 shows levels kept/lost |

New cards (each under 45 minutes):

| Card | What | Size | Needs |
|---|---|---|---|
| **SUCC-13** | family screen: spouse, children (age, schooling, path), siblings, the event list; headless layout test | M | 05 |
| **SUCC-14** | children's lives and ageing: each child ages, schools, may play, marry, leave; events into the family screen and inbox | M | 05 |
| **SUCC-15** | AI families: AI managers draw families by the same data, used by SUCC-10's heir source | S | 05, 10 |
| **SUCC-16** | Hall of the game: per-profile record of every ended career across saves (dynasty, honours, fame), on the main menu | M | 09 |
| **SUCC-17** | XP + levels model for the player's man: level per skill from points, XP as progress, level-up events; save field | M | 02 |
| **SUCC-18** | profile UI: XP bar + levels per skill, level-up inbox line; headless layout test | S | 17 |

Build order: 01, 12, 02 (Opus), 03, 17 (Opus), 05 (Opus, save 14), then 04, 06, 07, 08, 18, 13, 14, 09, 10, 11, 15, 16; SUCC-R alongside in the research lane.
