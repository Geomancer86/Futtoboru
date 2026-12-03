# Inbox delegation & auto-reply: letting a trusted man answer the post (DELEG-DESIGN)

Design only — no code. How the secretary hands an inbox item (or a whole category of them) to the staff member whose
judgement he rates, and that man answers it automatically, choosing with the **same word + 1-5 stars** the player sees.
It follows `docs/VISION.md` (the D41 "secretary's desk" theme and the three pillars), D31 (AI clubs get every system),
D30 (unresearched numbers are `placeholder`) and D46 (words + 1-5 stars rate everything; `PerceptionStars`). Its house
style is that of [SETTINGS_V2.md](SETTINGS_V2.md) and [FOUNDER_INSTITUTION_CLUBS.md](FOUNDER_INSTITUTION_CLUBS.md).

**Checked against develop** (nothing was run):
- Inbox: `tables/inbox/InboxScreenTable.java` (letter list, the `InboxData.Tab` tabs incl. `TO_ANSWER`, the Filed view,
  search, "Mark all read"), `data/Message.java` (fields `needsReply`, `replyBy`, `isFiled`, `category`, `messageType`,
  `remitent`, `actionData`), `data/MessageCategory.java` (LEAGUE, CUP, AUTHORITY, MATCH, JOB, SYSTEM, RECRUITMENT).
- Reply options are per-type action tables built in the letter: `tables/discipline/DisciplineLetterActions`
  (Accept apology / Fine / Leave out), `tables/morale/UnrestLetterActions` (Release / Better terms / Promise a place /
  List / Refuse), `tables/recruitment/RecruitmentLetterActions` (Add to shortlist / Ignore; an agent's Pay / Ignore),
  `tables/schedule/FixtureLetterActions` + `FriendlyArranger` invitation (Accept / Decline), `CanvassActions` (RE-01),
  `engine/jobs/TrainerHiring` applicants (engage a man). The "needs an answer" state is `engine/messages/ReplyMarks`
  (`mark`, `awaiting`, `answered` — with per-type logic already), the `TO_ANSWER` tab, and the "Continue to next event"
  stop (`FuttoboruGameEngine.autoAdvanceStopReason`).
- Scoring: `tables/recruitment/PerceptionStars` (a `Perception.Range` or any value-on-a-scale → a `Rating` of words +
  half-stars 1..5, `text()`/`withText()` for letters, gated by `system/GameOptions.showStars()`),
  `tables/recruitment/PerceptionCard.verdict(word, stars, figure, …)`, `engine/recruitment/ClubJudges` (how a club's own
  observers judge a man through the same ranges → `quality(player)`, `ability(player)`), `engine/recruitment/Observers`
  (roles SECRETARY, TRAINER, COMMITTEE, CAPTAIN; each with a `data/StaffJudgement`).
- Staff/roles: `engine/recruitment/StaffRoles` (every club, player and AI, has a trainer and a secretary with a
  `StaffJudgement`; the player **is** his club's secretary, never stored — D36-9b), `engine/jobs/ClubStaffManager`
  (posts in `Club.staff`, profession id → person id), `data/Profession` (MANAGER, DIRECTOR, SCOUT, TRAINER, SECRETARY,
  COMMITTEE_MEMBER — **there is no `negotiator` or `physio` on develop**), `engine/committee/CommitteeManager`.
- Where it is managed: `tables/person/PersonDetailsScreenTable` (the staff/person page, `GameScreenId.PERSON_DETAILS`),
  the `COMMITTEE` and `TRAINING` screens, and the `INBOX` screen itself.
- The player already "picks the best option by stars": the Candidates/shortlist flow reads men through `ClubJudges`
  (`PerceptionCard`), and `TrainerHiring.aiChoose` already has an AI club take "the best applicant it will pay for" —
  the human reads the same applicants in words. This design generalises that one pattern to the whole inbox.

## 1. The idea in one paragraph

The secretary's desk fills with post he could answer himself, but a club has men for that. For any letter he can
**read it, answer it himself, or hand it to the man whose judgement he rates** — the trainer for a player's worth, a
committee man for a club matter — and that man writes the reply. He can also set a **standing instruction**: "let the
trainer deal with trial requests from now on", and those letters are answered the moment they arrive without troubling
him. The delegate does not roll dice: he weighs the same options the player would, scoring each with the **same words
and 1-5 stars** the player reads everywhere, and takes the best — but through **his own** eyes, so a shrewd trainer
picks well and surely while a poor one is vague and sometimes wrong. The thread then shows **what he chose, that he
chose it, and his stars**, so delegating is never a black box: it is "I let a man I trust make the call, and here is the
call he made." AI clubs have run their inboxes this way all along (their trainer already picks their trainer, their
committee already answers their approaches); this unifies the human path onto the very same chooser.

## 2. Principles (from VISION + D46)

1. **A visible choice and a "why" line, never a black box** (VISION "see why … happened"). Every delegated reply names
   its author and shows his stars on the option he took, and a one-line reason ("Chosen by Tom Watson, your trainer — he
   rates the man four stars"). Nothing is hidden behind an auto-reply.
2. **The delegate judges with the player's own instrument** (D46). The score of each option is a `PerceptionStars.Rating`
   — the identical words + stars the player sees on the Candidates list, the committee's confidence, a side's strength.
   No parallel hidden number; `ClubJudges` and `PerceptionStars` are reused, not re-implemented.
3. **Judgement belongs to the man, not the game** (D46 "spread follows the observer"). The delegate scores through his
   own `StaffJudgement`: a skilled man's stars are exact and his pick strong; a weak man's stars are a wide, doubtful
   range and his pick can be wrong. Delegating is a bet on a man, with the odds shown.
4. **One living world** (pillar 3, D31). The same chooser runs for AI clubs. The human "delegate" path and the AI
   "committee decides" path are one code path with one set of policies.
5. **Era truth** (pillar 1). The period frame is a secretary handing correspondence to the trainer, a committee man or
   the honorary secretary's deputy — not a modern "director of football". No role is invented that the club does not
   already have (§4). Delegation itself is Period (always available); it is how a real secretary's desk worked.
6. **The player can always take it back.** A standing policy is a convenience, never a surrender: the `TO_ANSWER` tab,
   an "undo last auto-reply within the reply window" where the engine allows it (§6), and read-only visibility of every
   delegated answer keep him in charge.

## 3. The three actions on a letter

Today a letter that wants an answer shows its per-type action table (§ "checked against develop"). This design adds a
**second row of controls** under those buttons, built once for any letter that `ReplyMarks.awaiting(...)` reports and
that has a registered chooser (§5). It never changes a letter that has no answer to give (a league draw, a result, the
paper).

| Action | What it does | Surfaced where |
|---|---|---|
| **Read / answer yourself** | the existing per-type buttons, unchanged | the open letter (as now) |
| **Delegate this one** | a small picker: "Hand to …" lists the eligible staff for this category (§4) with each man's **word + stars** for *this* decision; choosing one runs his chooser now, applies his answer, and marks the letter answered | a button under the per-type actions |
| **Let … handle … from now on** | sets a **standing policy** for this letter's category (or `messageType`): a role or a named person answers every future letter of that kind the day it arrives | a check/line in the same picker ("and do this for all trial requests"), and on the desk overview (§7) |

The delegate picker is itself a **pick-the-best-by-stars** surface (§ "checked against develop": the Candidates list
pattern): each eligible man is a row with his name, role, and the stars he gives the leading option, so the player
chooses the delegate the same way he chooses anything the game judges — by word and stars.

## 4. Who may be delegated what

Delegates are the club's existing observers (`Observers`: SECRETARY, TRAINER, COMMITTEE; the CAPTAIN judges players but
is not an office and is out of scope). The eligible set per category is **data** (`inbox/delegation.json`, §8), so it is
tunable and modders can change it; the defaults below encode "who, in a real committee-run club, would answer this".

| Category / kind | Natural delegate(s) | Why (period + whose judgement fits) |
|---|---|---|
| **RECRUITMENT** — trial requests, replies to adverts, tips, agents' names, "not retained" lists | **Trainer** (first), then a committee man | the trainer and committee already *are* the men who judge footballers (`ClubJudges` observers); their stars on a man are exactly what the player would read |
| **Trainer applicants** (`TRAINER_APPLICANTS`) | **Committee** (it engages the trainer) | `TrainerHiring` already has the committee vote the wage and an AI committee pick the best man — the same path |
| **Friendly invitations** (G-13) | **Secretary's deputy** (a committee man) | fixture-making is clerical; the judgement is the opponent's strength and the calendar, both already star-scorable |
| **Discipline cases** (DIS-01) | **Committee** (a senior member) | discipline was the committee's province in 1888; the choice weighs the man's worth against his conduct |
| **Unrest / a man's request** (MOR-02) | **Trainer** or **Committee** | keeping or releasing a man is a worth-vs-cost judgement the trainer and committee make |
| LEAGUE / CUP / MATCH / AUTHORITY / SYSTEM | — (no reply to give) | information, not correspondence; no chooser |
| Re-election canvass (RE-01), job offers to the player (JOB) | — (the player only) | the club's standing and the player's own career are his to decide; **never delegable** |

**The player is the secretary**, so he cannot delegate to "the secretary" (himself). "Let the secretary's office
handle it" therefore means **a committee man acting as his deputy**, drawn as the lowest-id committee observer with a
judgement. There is **no `negotiator` role on develop**; contract/approach haggling stays with the player (or a future
`negotiator`/committee delegate, §9). AI clubs delegate to their own `secretary` holder where the human delegates to a
deputy — one policy table, resolved per club (§6).

## 5. The chooser: how a delegate picks, in stars

One interface, one method, reused for the picker, the standing policy and the AI path:

```
InboxDelegate.choose(game, club, delegate /*Observer*/, letter) -> Choice
Choice = { optionId, PerceptionStars.Rating score, String whyKey, args… }
```

For each category a small **`OptionScorer`** enumerates the same options the letter's action table offers and returns,
**per option, a `PerceptionStars.Rating` from this delegate's viewpoint**. The delegate takes the option whose rating is
highest (ties broken by stable id, as `aiChoose` and `appointCandidate` already do — determinism, CODE_GUIDE
randomness). The scorers reuse what exists; **no new hidden number, no new draw** (D46):

| Scorer | Options | Each option's Rating | Reuses |
|---|---|---|---|
| **Recruitment (a man)** | Add to shortlist / Ignore | the delegate's **quality stars** for the man: `PerceptionStars` over `ClubJudges.quality(player)` for *that* observer; "Add" wins when the stars clear the club's standing band, "Ignore" otherwise | `ClubJudges`, `PerceptionStars.of(Range)` — **already exists** |
| **Trainer applicants** | engage man A / B / … / none | each applicant's skill as stars (`PerceptionStars.onScale(skillShare, cuts)`), filtered by what the committee will pay (`Committee.approveStaffWage`) | `TrainerHiring.skillShare`, `aiChoose` logic |
| **Friendly invitation** | Accept / Decline | the opponent's strength as a star **range** (`PerceptionStars.onScale(Range, cuts)`) weighed against calendar room; Accept when a useful, uncongested fixture | `PerceptionStars.onScale`, `FriendlyArranger` |
| **Discipline** | Accept / Fine / Leave out | the man's worth in stars vs. the offence's gravity; a star-scored "leniency" the committee man's bias colours | `ClubJudges` worth, `DisciplineCase` gravity |
| **Unrest** | Release / Better terms / Promise / List / Refuse | the man's worth in stars vs. the cost of each remedy | `ClubJudges`, `UnrestRequest` |

**Confidence = the delegate's own precision.** `PerceptionStars.Rating` already carries the `lo..hi` doubt band that
`StaffJudgement` width produces: a poor judge's rating is wide, so his best option may be the wrong one and his thread
line says so ("he is not sure — somewhere between two and four stars"). This is the single mechanism that makes "a man
whose judgement you rate" mean something: you are buying his **narrow, accurate** stars, or risking his wide ones.

**Applying the answer.** The chooser does not duplicate the engine. It calls the **same engine method the human button
calls** (`DisciplineCases.answer`, `Shortlists.add`, `FriendlyArranger.answerInvitation`, `TrainerHiring.engage`, …),
then stamps the letter (§6) and marks it read. So a delegated reply and a hand reply are identical to the rest of the
game; `ReplyMarks.answered(...)` already returns true once the engine state reflects the choice.

## 6. The model & save

### 6.1 Standing policy (persists)
A small list on `SaveGame`, one row per rule, **owned by a club** so AI clubs carry theirs too (D31):

```
DelegationPolicy { clubId, scope (CATEGORY|MESSAGE_TYPE), key ("RECRUITMENT" | "TRAINER_APPLICANTS" | …),
                   delegate (ROLE "trainer"/"committee" | PERSON personId), enabled, since (date) }
```
Resolution per letter: the most specific enabled policy for the club (message-type over category) names a role or a
person; the role resolves to a live `Observer` of the club at answer time (the lowest-id committee man, the current
trainer…). If the named person has left, the policy falls back to the role or lapses with a one-line notice to the
player. A club (AI or player) with no policy for a kind simply gets the letter in its inbox / its AI default as today.

### 6.2 Per-letter stamp (persists, optional `Message` fields — no save bump)
So the thread can always show who answered and how, three **optional** fields on `Message` (old saves read null; per
CODE_GUIDE "a new optional field needs no bump", `SAVE_VERSION` stays 3):

```
handledByPersonId : Long     // the delegate who answered (null = the player answered, or unanswered)
handledByRole     : String   // "trainer"/"committee" when the delegate was a role, for the label
handledChoiceKey  : String   // the chosen option's bundle key, e.g. "inbox_deleg_choice_add" (for the "why" line)
```
The **reply itself does not need to persist** separately: it is already applied to engine state (the man is on the
shortlist, the case is answered), and `ReplyMarks.answered` reads that. The stamp is only for display.

### 6.3 Determinism & timing
- Standing-policy letters are answered in `finishDay`, in one new `step("inbox.delegation", …)` after
  `deliverScheduledMessages(newDate)` and after `markRecruitmentLetters` (so recruitment letters are markable first),
  for **every club in `ContractManager.uniqueClubs` order** — player's and AI's alike (one path, D31). Scorers that draw
  use the existing perception forks (`perceive:<observer>:<man>:<attr>`), so **no new seed stream** and no change to
  seeded results (D46 "reads the range only, no new draw").
- A "delegate this one" click answers immediately, on the UI thread, by the same calls — no day step.
- An **undo window**: while a delegated letter is still within its `replyBy` and the engine lets the answer be reversed
  (e.g. a shortlist add before an offer), the thread offers "Answer it myself instead". Where the engine cannot reverse
  (an accepted friendly already on the calendar), the thread says so instead of offering undo.

### 6.4 Guards & tests (D46: unit + a headless screen/flow test per screen touched)
- Unit: each `OptionScorer` picks the higher-starred option for a clear case; a wide-judgement delegate yields a doubtful
  rating; policy resolution (specific-over-general, role→person, lapsed person) ; a delegated answer leaves engine state
  byte-identical to the equivalent hand answer (`SaveCodec.encode`).
- Determinism: two careers from one seed, one answering a category by hand and one by a committee policy whose picks
  match, produce identical saves (proves the chooser adds no draw).
- Headless layout/flow: the delegate picker on the open letter, the stamp line in an answered thread, the desk overview
  panel (§7), the per-person delegation card (§7). Guards: `LanguageBundleKeysTest`, `UiThemeTest`, `GameFormatGuardTest`.

## 7. Screens (words + stars; figures only behind "Show figures")

| Where | What it shows | Notes |
|---|---|---|
| **Open letter** (`InboxScreenTable.displayMessageDetail`) | under the per-type actions: **"Hand to …"** picker (each eligible man + his stars for the leading option) and **"… for all of these from now on"** | reuses `PerceptionCard.verdict`; the picker is a pick-by-stars list like Candidates |
| **Answered thread** | a stamped line: *"Answered by Tom Watson, your trainer — Added to the shortlist. He rates the man four stars."* word+stars via `PerceptionStars.withText`; figure only with Show figures | read from the §6.2 stamp; shown whether the answer was auto or hand-delegated |
| **Person / staff page** (`PersonDetailsScreenTable`) | a new **"Responsibilities" card**: what this man handles for the club now (his standing policies), with **assign / revoke** controls, and his **judging stars** (from `StaffJudgement` → `PerceptionStars`) so the player picks the responsible man by the same rating form | the brief's "managed on the person/staff detail screen"; revoke returns the category to the player |
| **Secretary's-desk overview** | a compact table **Category → who handles it → their stars → letters handled this season**, with "change" per row opening the same picker; a header line "You answer the rest yourself." | a new panel on the Inbox (a "Desk" view beside Filed) or a card on the Committee screen; the single place to see and set every delegation |
| **Committee screen** | committee men show the categories they deputise, to tie delegation to the body that really did it | small, read-only link to the overview |
| **Rival clubs** (future) | the same desk, star spread wider (the observer knows less) | `PerceptionStars` spread follows knowledge, as elsewhere |

The desk overview is the "secretary's-desk" expression of the D41 theme: the whole correspondence load on one page, each
pile either in the secretary's own hand or in a trusted man's, with the stars that justify the trust.

## 8. Data

`inbox/delegation.json` (kind `delegation_rule`, loaded via `GameData`, ids by `assign_ids.py`), all values
`placeholder` (D30) and listed in the register (PH-01):

| Field | Type | Meaning |
|---|---|---|
| `id` | id | `recruitment-trial`, `trainer-applicants`, `friendly-invitation`, `discipline`, `unrest` |
| `scope` | enum | `category` or `messageType` |
| `key` | str | the `MessageCategory` name or the `messageType` |
| `eligible` | strs | roles that may be delegated: subset of `trainer`, `committee` (never `secretary` = the player) |
| `default` | str | the AI clubs' default delegate role (so AI runs with no player setup) |
| `delegable` | bool | false for the never-delegable kinds (JOB offers, RE-01) |
| `confidence`, `sources`, `notes` | | D14; here mostly `placeholder` (a design choice, not a fact) |

Scorer band cuts (the four cuts that turn a strength/skill into five words+stars) live beside the scorer as
`placeholder` `rules.json` values, in the same shape as `committee/rules.json`.

## 9. Bundle keys (list only; all four bundles en_us/en_uk/sp_sp/sp_la)
```
inbox_deleg_hand_to            inbox_deleg_handle_all        inbox_deleg_for_category
inbox_deleg_answered_by        inbox_deleg_answered_by_role  inbox_deleg_why_line
inbox_deleg_take_back          inbox_deleg_answer_myself     inbox_deleg_cannot_undo
inbox_deleg_not_delegable      inbox_deleg_policy_lapsed
inbox_deleg_choice_add         inbox_deleg_choice_ignore     inbox_deleg_choice_pay
inbox_deleg_choice_accept      inbox_deleg_choice_decline    inbox_deleg_choice_engage
inbox_deleg_choice_fine        inbox_deleg_choice_leave_out  inbox_deleg_choice_release
inbox_deleg_choice_terms       inbox_deleg_choice_promise    inbox_deleg_choice_list
inbox_deleg_role_trainer       inbox_deleg_role_committee    inbox_deleg_role_deputy
pd_responsibilities_title      pd_responsibilities_none      pd_responsibilities_assign
pd_responsibilities_revoke     pd_responsibilities_judging
desk_overview_title           desk_overview_category        desk_overview_handled_by
desk_overview_stars           desk_overview_count_season    desk_overview_you_rest
desk_overview_change          desk_view_tab
```
All words via `LanguageModLoader`, stars via `PerceptionStars`, money/dates via `GameFormat`, colours/sizes from the
theme (guards enforce).

## 10. Phased plan

### December slice (buildable before the tags; safe, high-value, reuses existing scorers)
The slice is deliberately the **two categories whose star-scorer already exists**, so the engine work is plumbing, not
new judgement models:

1. **Model + save**: `DelegationPolicy` list on `SaveGame`; the three optional `Message` stamp fields; `inbox/delegation.json`
   with the two December rules; no `SAVE_VERSION` bump.
2. **Chooser + two scorers**: `InboxDelegate.choose` with **Recruitment (a man)** (reusing `ClubJudges.quality` →
   `PerceptionStars`) and **Friendly invitation** (`PerceptionStars.onScale` on opponent strength). The day `step`
   applies standing policies for every club; "delegate this one" applies on click.
3. **Minimum UI**: on the open letter, "Hand to …" + "for all of these from now on" for those two categories; the
   answered-thread stamp line; the **Responsibilities card** on the person page (assign/revoke for those categories).
   The full **desk overview** can be a simple list first (category · who · stars) and grow later.
4. **AI**: the recruitment/friendly defaults drive AI clubs through the same chooser (friendlies today use
   `FriendlyArranger` AI; recruitment uses existing AI — unify onto the one path where cheap, else leave AI as-is and
   only route the **player's** delegation through the chooser this month, noting the gap).
5. **Tests**: the §6.4 unit + determinism + headless tests for the two scorers and the three new UI surfaces.

Recommended because: the scoring is free (it is the Candidates/perception code the player already trusts), the two
categories are the ones that actually pile up on the desk, the save change is additive, and it demonstrates the whole
idea end-to-end (read / answer / delegate / standing policy / "who chose + stars") on a small surface for the Fri 4 Dec
playtest — without needing a new judgement model for discipline or unrest.

### After 1.0 / later
6. The **discipline, unrest and trainer-applicant** scorers (they need a star-scored "which answer is best" model, more
   design than plumbing). **DEL-01a built** discipline (DIS-01 letters, gravity + an FA commission pending, vs. the man's
   worth through the delegate's own eyes) and **supporters' petitions** (a new FAN-01 letter: hear / promise / stand, vs.
   the eleven's standing as he sees it), with the stamp's one-line "why"; AI clubs get neither letter (answered at once).
   **DEL-01b built** the last two: **MOR-02 a man's unrest** (`UnrestScorer`: mend his complaint / refuse / list / release
   by his worth as the delegate sees him, only answers that can be done today, falling back as `UnrestRequests.settle`
   does) and **trainer applicants** (`TrainerApplicantScorer`: each man's craft through the delegate's own eye,
   `DelegateEyes.trainerSkill`, less his wage; engage the best via `TrainerHiring.engage` or decline them all). A
   category standing policy no longer sweeps up a letter that has its own message-type rule (the trainer letter sits in
   RECRUITMENT). AI clubs get neither letter (`UnrestRequests.settle`, `TrainerHiring.aiChoose` answer at once).
7. The full **secretary's-desk overview** page, the undo window everywhere the engine allows, and per-letter "why he
   chose" expandable reasoning. **DEL-01c built** all three: the Inbox **Desk** view (`DeskRows` → `DeskOverview`: per
   category who answers, his judging stars for that kind as the secretary sees them, the standing order, this month's
   letters by him / by you, Hand to / Answer them myself); **"Answer it myself instead"** (`DelegateUndo`) until the
   next day step (placeholder) where the engine can truly undo it (recruitment while the men are to be had; trainer
   applicants declined while a man is free), else the reason (friendly answered, discipline entered, petition read,
   unrest answered, trainer engaged); and **"Why he chose"** (the options he weighed in words + stars, stored on the
   letter as optional `handledWeighed`/`handledOn`/`delegationTakenBack`, no save bump). AI clubs keep no desk.
8. A **`negotiator` role / committee delegate** for contract and approach haggling (needs the role to exist first).
9. **Rival-club desks** as a scouting surface (who runs a rival's recruitment, how good his eye is) — `PerceptionStars`
   spread already widens with distance.
   **DEL-RIV built** it: a club page's "Their desk" card (`RivalDesk` → `RivalDeskCard`) names who answers a rival's
   recruitment letters and friendly invitations (its policy, else the data default role; its secretary when the office
   is empty), with his office and his eye in words + stars through a range wider the less the secretary knows the club
   (meetings on the field, the same district; `placeholder`), and a "lately" line from its registrations and the men its
   desk listed (optional `ShortlistEntry.region`/`listedBy`, no save bump). The player's own page links to the Desk.
10. Delegation **trust drift**: a delegate who picks well narrows the player's view of his judging stars over a season
    (he reads his own man closely), and a run of poor picks widens it — ties into `Perception` exposure.
    **DEL-01d built** it: the day step `inbox.trust` (`DelegateTrust.daily`) judges each delegated letter once when its
    outcome is plain (a signing who holds a place / is released or never plays; a repeat offence or a clean spell; the
    supporters' mood after a petition answer; an unhappy man staying or leaving; the engaged trainer's points share).
    Outcomes go to a per-club, per-delegate, per-kind `DelegateRecord` (optional save list, newest six kept); good ones
    narrow his judging range on the Desk, the Responsibilities card and the "Hand to" picker, poor ones widen it and pull
    it down (`placeholder`, D30); the Desk row adds the one-line why. The undo now puts back only the men he settled.

## 11. Decisions for the producer (recommended defaults)

1. **December slice = Recruitment + Friendlies only?** *Recommended yes.* Their star-scorer already exists
   (`ClubJudges`/`PerceptionStars`), so the month's work is plumbing and UI, and both are high-volume desk piles.
2. **"Delegate to the secretary" wording.** The player *is* the secretary, so the deputy is a committee man. *Recommended:*
   call the role **"the committee"** / "a committee man" in the UI, not "secretary", to avoid "I delegated to myself".
3. **Standing policy: answer silently, or still show in TO_ANSWER for a day?** *Recommended:* answer silently but keep
   every auto-reply in the thread with its stamp, and offer **undo within the reply window** where reversible — the
   player stays in charge without a daily interruption (honours the pace target: fewer letters, more real decisions).
4. **Never-delegable set.** *Recommended:* the re-election canvass (RE-01) and job offers to the player (JOB) are the
   player's alone; everything else may be delegated by data. Confirm.
5. **AI unification this month or later?** *Recommended:* route the **player's** delegation through the new chooser in
   December and leave existing AI paths (FriendlyArranger, recruitment AI) as they are, converging them onto
   `InboxDelegate` after 1.0 — avoids destabilising AI behaviour before the playtest while still honouring D31 (AI
   already auto-handles these; it just does not yet share the exact code).
6. **Confidence display.** *Recommended:* show the delegate's doubt as a star **range** in the thread when his judgement
   is wide ("two to four stars, not sure"), reusing `PerceptionStars` range text — this is the feature's whole point and
   costs nothing new.
