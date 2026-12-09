# The secretary's career (CAREER-D)

The producer's question (4 Dec 2026): does our man gain fame and become known, learn languages, learn tactics, have
RPG elements, get offers from other clubs? This page gives a verdict per idea, one model that joins what already
exists, and build cards. Plain design: every number is a `placeholder` (D30). Words and stars only on screen (D46).

## 0. What exists today (audit, `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/`)

| Area | What is there | Gap |
|---|---|---|
| The man | `data/Person.java`: name, birth, country/state/city, `reputation` (0-100, default 50), applications and offers, `languages` + `homeLanguage` + `birthArea` + `parentsOrigin` (R-11a), `judgement` (`data/StaffJudgement.java`: physical, technical, mental, keeper on 3..23, a bias, a network of regions). New Game form `system/newgame/NewManagerForm.java`: name, birth date, country, state, nothing else | no background, no skills beyond judging, nothing grows |
| Reputation | `Person.reputation` is read by `engine/jobs/JobManager.java` (`minStanding`: leading 60, middling 45, `calculateMatchPercentage`) and `engine/jobs/SecretaryMoves.java` (`weigh`). Shown on Personal details (`tables/person/ManagerDetailsData.java`, words `pd_reputation_1..5`, exact stars) | **nothing ever moves a secretary's reputation** (only `engine/internationals/CallUps.java` +3 for a capped *player*, and `ClubStaffManager` seeding a man found for a leading club). See the bug below |
| Committee | `engine/committee/CommitteeManager.java`: weekly confidence per club from results, place vs target, gates, balance, derbies, crowd; warning, final warning, dismissal; season review; AI clubs alike (D31). `Committee.hasDismissed` (never takes him back) | none for this page; it is the committee's view already |
| Job market | `engine/jobs/JobManager.java`: openings with deadlines, applications (3 a week), instant offer at 70% fit, counter-offers, one job at a time, refusal letters with a why (BUG-10, WHY-AUDIT). AI appointments at the deadline, AI staff leave now and then | the player only ever *applies*; no club approaches him; no offer while employed unless he applied |
| AI secretaries | `engine/recruitment/StaffRoles.java`: every AI club has a secretary with a judgement, replaced the day after a dismissal; `engine/jobs/SecretaryMoves.java` (JOB-02): AI secretaries apply to vacant posts of bigger clubs, at most 3 moves a week, printed in the paper (`data/jobs/SecretaryMove.java`); `CommitteeManager.dismissAtMeeting` (AGM-01a) | AI reputation is static too, so moves only follow the club's rank |
| Press | `engine/messages/PressRelations.java` + `data/PressBook.java` (PRESS-01, D60 P5): per club, per regional paper, relation -100..+100, a weekly statement lever, AI clubs too; `PaperReliability`, `WeeklyPaper` | the relation belongs to the *club*; the man takes nothing with him when he moves |
| Governing bodies | `engine/era/Delegate.java`: `SaveGame.delegateStanding` (0-100, W-13), vote book; GB ladder designed (GOVERNING_BODIES §4.3, one Standing, D64-6) | Standing is a second reputation number, unlinked to `Person.reputation` |
| Club standing | `engine/jobs/ClubHearsay.java` (STARS-03): how the secretary sees another club, spread narrows with meetings | the model to copy for "how others see him" |
| Tactics | D59 Tactics Core: familiarity and cohesion belong to the *side* (`engine/tactics/SideUnderstanding.java`, `ClubIdentities`, `CaptainsBooks`, `report/TacticLedger.java`) | nothing for the man: a secretary who drilled the passing game for years starts from zero at a new club |
| Career record | `data/CareerRecord.java` + `engine/records/Career.java` (AN-02): seasons, cups, men signed, clubs that dismissed him; player only | no list of clubs served, no honours by season, none for AI men |
| Languages | R-11a: generated from upbringing for every person (`system/generators/LanguageGenerator.java`, `CandidatePools.languages`, filled on load by `SaveCodec`/`SaveMigrations`); shown on Player detail only | read by no rule |
| Save | `system/save/SaveCodec.java` `SAVE_VERSION = 6`; optional fields read null-safe | |

**Bug found (D31): the player's reputation is frozen at 50.** No code moves `Person.reputation` for a secretary, and a
leading club asks 60 (`JobConstants.MIN_REPUTATION_LEADING`). A player who loses his post can never be taken by a
leading club however many titles he wins, and the "for want of standing" refusal can never change: a dead end of
the job market. The fix is card **CAREER-01** (start it at once; it also gives AI secretaries a moving reputation).

## 1. Who the real man was (era truth, 1888-1900)

- Most clubs had an **honorary secretary** (unpaid, a clerk, schoolmaster, mill manager or tradesman doing the books
  in the evenings) or, at the bigger professional clubs, a **paid secretary** who ran registrations, fixtures,
  correspondence, gate money and the signing of men. The trainer did fitness; the captain led on the pitch; the
  committee picked or approved the team at many clubs. The **secretary-manager** grows in the 1890s.
- Men did move for money and prospects. **Tom Watson**: Newcastle West End and East End (secretarial work),
  Sunderland 1889-1896 (League champions 1891-92, 1892-93, 1894-95), then Liverpool 1896-1915 (champions 1900-01,
  1905-06). Source: Wikipedia "Tom Watson (football manager)" (checked 4 Dec; the page gives no reason or salary for
  the 1896 move, so the often-quoted salary stays **to verify**; its infobox and body disagree on 1888/1889).
- To verify in a research batch (R-709 or later, staging only): Harry Bradshaw (Burnley, then Woolwich Arsenal 1899,
  then Fulham 1904), William Sudell (Preston's committee man and secretary, convicted of embezzlement 1895: conduct
  matters), and whether any League rule of the 1890s forbade approaching another club's officials (we know of none;
  until research says so, an approach to a secretary is legal and only a matter of manners).
- Englishmen abroad (Europe after 1900: Hogan, Garbutt, Madden; to verify) often worked through interpreters and
  picked up the language over years. Languages matter only once the world has foreign leagues (D58/D60).
- Fame came through the papers: the Athletic News and local papers named secretaries in transfer and meeting news.

## 2. Verdict per idea

| Idea | Pillar | Visible choice it gives | Era truth | Verdict |
|---|---|---|---|---|
| **Fame / reputation** | 3 One living world (others judge him the way he judges them); 2 (comes from the simulation, never scripted) | which posts are open to him; whether to stay or move; how bold to be with the press and the committee | papers named and judged secretaries; clubs sought known men | **In now** (CAREER-01, -02). It already gates the job market; it must move |
| **Skills learned by doing (RPG)** | 1 Era truth (a clerk got better at the books by keeping them); 4 (tactics) | where to spend his week: watching men, talks, the desk, the press; delegating a desk means he learns less of it | true and plain: experience, no schooling for the trade | **In, small** (CAREER-04): five skills, no XP bars, no points to spend |
| **Languages** | 3 One living world (multi-country) | sign a foreign man, take a post abroad, tour; pay for classes | relevant only abroad; British clubs of 1888-1900 deal in English (Welsh and Gaelic speakers spoke English to clubs) | **Later**: with the first non-English-speaking pack (D58: Argentina 1891, Belgium 1895). Data exists (R-11a) |
| **Tactics learning** | 4 Tactics are the manager's craft | keep to a way he knows (faster to teach) or change to a new one (slower) | thin for 1888 secretaries (captain and committee led play); strong for the 1890s secretary-manager | **In, small** (CAREER-05): his familiarity per style carries between clubs and speeds the side's learning a little; nothing on the pitch directly |
| **Offers and moves** | 3 One living world; 2 (moves come from the world, Watson is not scripted) | answer an approach, use it with his committee, or say no; apply while employed | real (Watson 1896) | **In now** (CAREER-03, -06) |
| **Background at New Game** | 1 Era truth | pick what he was before: clerk, schoolmaster, old player, tradesman, gentleman amateur | the real backgrounds of honorary secretaries | **In** (CAREER-07), a New Game lever (D57, see cards) |
| **Ageing and health of the secretary** | 1 | small: retire, or hand over | men served into their 60s; illness ended careers | **Partly**: his age is shown and drives a retirement letter at 65+ (CAREER-09, later); no vices or illness for him (VICES_AND_HEALTH stays the players') |
| **Legacy** | 3 | none directly; it is the record the player reads | clubs remembered their founders and long servants | **Later** (CAREER-10): honours list, "longest serving", a testimonial letter; playing on as a successor waits for 1.x |

(D83, 8 Dec: the player's own man now shows an XP bar, levels per skill and a short level-up line; see SUCCESSION_V2.md §11. Words + stars stay for everyone else.)
Out entirely: XP bars, skill trees, perks to buy, "level up" pop-ups, fame from anything but results, money, conduct and
office. Any of those would be a labelled anachronism (VISION Never list) and none is proposed.

## 3. The model

### 3.1 Reputation: one man, five audiences

Reputation is **how an audience sees him**, never a hidden number on screen. Each audience reads one stored value; two
of them are new, three already exist and are only **shown together**, never copied.

| Audience | Stored as | Moved by | Read by (what it changes) | How well the player knows it (spread) |
|---|---|---|---|---|
| **His committee** | `ClubCommittee.confidence` (exists) | results, place vs target, gates, balance, derbies, crowd, press statements (exists) | warnings, dismissal, wage votes (exists) | exact: they tell him in so many words (STARS-01) |
| **The press** | `PressBook` relation of the club he serves (exists) + his **name in print** (new, part of fame below) | statements (exists), his fame | paper stance (exists); fame | close: he reads the papers (spread of one star) |
| **The football world** (other clubs) | `Person.reputation` (exists, starts moving) | see 3.2 | job fit and minimum standing (exists), approaches (new), AI moves (exists) | by hearsay: wide spread, narrowed by letters, approaches and applications answered |
| **His players** | new `Person.dressingRoom` (-100..+100, his men's view of him) | promises kept or broken in contract talks, fair dealing at the retained list, results, captain's word | contract willingness (`ContractTerms`), spirits after a defeat, captain adherence to the book (small) | the captain's word: one star spread with a trusted captain, wider without |
| **Governing bodies** | `SaveGame.delegateStanding` (W-13, exists) | votes won, seconders, invitations (exists) | the GB ladder (GOVERNING_BODIES §4.3) | exact: votes are counted in public |

**Unification rule:** `Person.reputation` (fame) and Standing stay two values because they answer different questions
(who wants him as secretary; who wants him on a council), but each feeds the other a little, once a season: fame
above "Well known" adds to Standing's invitations input; Standing above "Respected" adds a fame line. One "why" list
explains both. Committee confidence is per club and ends when he leaves; fame, dressing-room memory of *him* (as
hearsay among players) and Standing go with him.

### 3.2 Fame (the football world's view)

Draw-free (a pure function, like `PressRelations`, so no random stream changes), computed for **every secretary**
(player and AI) at season end, plus a few event steps during the season.

| Source | Direction | Example line on the profile |
|---|---|---|
| finish against the committee's target (the season review delta, exists) | ± | "Finished 3rd, asked for top 6" |
| a League title, a Cup, a test-match survival or promotion | + (big) | "Champions of the League, 1891-92" |
| balance kept in credit, debt cut | + small | "Left the books in credit" |
| dismissed | − | "Dismissed by Stoke's committee, March 1890" |
| his men capped (D44 call-ups) | + small | "Two of his men played for England" |
| a scandal (illegal payment found, broken registration) | − (big) | when DISC rules exist |
| years in the game | + slow, capped | "Twelve seasons a secretary" |
| out of work | drifts down toward the middle | "Out of football since May" |
| the club's stature (D50/D60 P6) | weight: a step at a big club counts more | |

Stars: the five words `pd_reputation_1..5` (exist: unknown .. famous). The player sees it with a spread (other clubs
judge by hearsay), so "Well known ★★★☆ (★ doubtful)"; the figure only with Show figures.

### 3.3 Skills grow only by doing

Five skills, each tied to a system that already exists. Stored on the 3..23 scale like `StaffJudgement`; shown as a
word + stars on the profile; grown by **use counted in days or deeds**, slowly, with a soft cap by age (a man of 60
learns slower). No bar, no points.

| Skill | Grows when he... | Improves (existing system) | Delegating that desk |
|---|---|---|---|
| **Judging a man** (the four `StaffJudgement` groups) | watches a trial, a match of the man, a scouting trip | the `PerceptionStars` spread of men he judges narrows (R-04) | the committee man judges; he learns nothing |
| **Negotiating** | concludes or breaks off contract talks, counter-offers | acceptance chance in `ContractTerms` (a few %), his own job offers' counter rounds | as above |
| **Administration** | answers the desk (registrations, fixtures, travel, money letters) | fewer slips: missed deadlines, a cheaper travel plan, a small cut of match-day costs | the deputy grows trust (`DelegateTrust`), he does not |
| **Press handling** | gives statements (PRESS-01) | a statement moves the relation a little more and sours less | — |
| **Tactical familiarity per style** | his side plays a style a match, a practice match, a "practice the combination" session (D59 C15) | at a new club, a side learning a style he knows learns it faster (a fraction of the D59 C7 rate, e.g. 5-6 matches becomes 4-5) | — |

The choice this gives: the D57 desk preset already decides which desks he hands to a committee man; now the cost of
delegating is visible ("You learn little of contracts while Mr Hall answers them"). That is a why line, not a new lever.

### 3.4 Languages (later, with foreign packs)

| Use | Rule |
|---|---|
| signing a man whose home language he does not speak | talks harder (negotiating counts less), an interpreter fee, or the man's club secretary as go-between |
| a post abroad | a club abroad weighs his language level in fit; a man with none may still be taken (the English "Mister") with a confidence handicap in the first season |
| a tour abroad | arranging it costs more without the language |
| learning | +1 level per N months living in the country, or evening classes (a weekly fee, a lever) |

All on the existing `LanguageSkill` levels 0-4. Nothing in British-only seasons. Card CAREER-11 waits for the first
non-English pack (D58).

### 3.5 Offers and moves

- **Approach:** when a post falls vacant (exists) the club weighs the candidates the way `SecretaryMoves.weigh` does,
  and **the player is a candidate whether he applied or not**. If he outweighs the club's pick and his fame clears its
  minimum, the club writes to him: an **offer letter** (`JobOffer` with `approach = true`), wage and length, a deadline.
  The same for AI men already (JOB-02), so the rule is one rule.
- **Era manners:** an approach is legal (no rule known, §1). His committee hears of it if the paper does (chance from
  the paper's reliability, draw on the jobs stream) and reacts by their temper: match the wage (a vote), grumble
  (confidence −), or wish him well. He may show the letter to the committee himself (a choice: "Ask for a rise").
- **Applying while employed:** allowed (exists), but a paper that prints it costs confidence.
- **Moving keeps the save:** `acceptOffer` already moves him (exists). New: the career record gets a club spell; skills,
  fame, Standing and languages go with him; committee confidence and the old club's paper relations stay behind.
  At the new club the side's familiarity is the club's, helped by his style familiarity (3.3).
- **Offers in the close season** mostly (April-August), a few mid-season after a dismissal: as the calendar of
  vacancies already falls.

## 4. AI parity (D31)

| Rule | Player | AI secretary |
|---|---|---|
| fame recompute at season end | yes | yes (same function, all clubs, draw-free) |
| skills grow by doing | yes | yes, cheaply: a season-end step from what his club did (matches, signings, statements), no per-day tracking |
| approached for a vacant post | yes (letter) | yes (exists, JOB-02, now with moving fame) |
| poached from a post he holds | yes | yes: same weigh, limited by `MOVES_PER_WEEK` |
| dismissed | exists | exists |
| retires | when he chooses, or a letter at 65+ | at 60-70 by age (later card), his post advertised |
| who fills a vacancy | the club weighs applicants and approached men; else its own pick (a stranger at 50, `STRANGER_STANDING`) | same |

## 5. QoL and screens

- **Secretary profile** (grows Personal details, `PersonDetailsScreenTable` / `ManagerDetailsData`): the five audiences
  as word + stars with their spread; under each, the last three why lines; the five skills as word + stars; languages
  (later); the career history table (club, seasons, honours, how it ended); offers received.
- **Offer letter:** club, post, wage, length, why they want him ("Your name came up after Sunderland's title"),
  buttons Consider / Show the committee / Decline; reaches the inbox and the jobs screen.
- **The press notices him:** the weekly paper prints approaches and moves (exists for AI moves), his fame steps
  ("The Athletic News calls him the shrewdest secretary in Lancashire"): words only, never a number.
- **Committee screen:** a line when the committee knows of an approach.
- Headless layout test for each screen touched (D46).

## 6. Save fields and SAVE_VERSION

| Field | Where | Notes |
|---|---|---|
| `reputation` moves | `Person` (exists) | no new field |
| `fameLog` (last 12 lines: date, key, delta) | `Person`, optional | why lines; AI men keep it too (small) |
| `dressingRoom` (-100..+100) | `Person`, optional | null = neutral |
| `craft` (negotiating, administration, press 3..23; `styles` map styleId → weeks) | new `data/SecretaryCraft`, on `Person`, optional | judging stays in `StaffJudgement` (its numbers start to move) |
| `background` id | `Person`, optional | null = "clerk" for old saves |
| `approach` flag | `JobOffer`, optional | |
| `spells` (club, from, until, how it ended, honours) | `CareerRecord`, optional | AI men: optional later |

All optional and null-safe, so no bump is strictly needed. **Recommended: one bump 6 → 7 with CAREER-02**, whose
migration backfills fame from the career record and the club's seasons so a loaded career is not stuck at 50.
Plugs into: `CommitteeManager` season review, `Career` (AN-02), `CallUps`, `PressRelations`, `Delegate`, `JobManager`
(`processApplication`, a new `approach` step in the deadline pass), `SecretaryMoves.weigh`, `ContractTerms`,
R-04 perception (`StaffJudgement`), D59 familiarity (`engine/team/Understanding`). Determinism: every new step is
draw-free or on the jobs stream (no JDK randomness, guard tests).

## 7. Build cards (45-minute lanes, in order)

Sizes: S one short lane, M one full lane, L split before building. "Lever" = a new player choice (D57; the producer
has pulled levers forward for playtest QoL before, so each is marked for his call, not blocked).

| Card | What | Size | Needs | Lever |
|---|---|---|---|---|
| **CAREER-01** (bug, D31) | fame moves at season end for every secretary: target delta, honours, dismissal, balance, years; draw-free; unit tests incl. "a champion reaches a leading club's minimum" | M | — | no |
| CAREER-02 | fame log + why lines on Personal details; fame shown with hearsay spread; SAVE 7 backfill | S | 01 | no |
| CAREER-03 | approaches: the player is weighed for vacancies he did not apply to; offer letter; AI poaching from posts held | M | 01 | **yes** (answer an approach) |
| CAREER-04 | skills by doing: judging groups grow; negotiating, administration, press on `SecretaryCraft`; read by R-04 spread, `ContractTerms`, `PressRelations`; delegation why line; AI season-end step | M | — | no |
| CAREER-05 | style familiarity per man carried between clubs, speeds the side's familiarity at a new club | S | 04, TAC familiarity | no |
| CAREER-06 | committee reacts to an approach (match, grumble, wish well); "Show the committee" button; paper prints approaches | S | 03 | **yes** |
| CAREER-07 | background at New Game (clerk, schoolmaster, old player, tradesman, gentleman amateur): starting skills, fame, network | S | 04 | **yes** (New Game) |
| CAREER-08 | Secretary profile page: five audiences, skills, career spells table; dressing-room view (`Person.dressingRoom`) from contract promises and the retained list | M | 02, 04 | no |
| CAREER-09 | AI secretaries retire by age; player's retirement letter at 65+ | S | 01 | small (retire or stay) |
| CAREER-10 | legacy: honours list, longest-serving, testimonial letter | S | 08 | no |
| CAREER-11 | languages in play (signing, posts abroad, tours, classes) | M | first non-English pack (D58) | **yes** (classes) |
| CAREER-R | research batch (staging only): secretaries' backgrounds and moves 1888-1900, any rule on approaching officials, typical secretary wages | S | — | no |

Order: CAREER-01 now (it is a bug), then 02, 04, 03, 06, 05, 08, 07, 09, 10; 11 with its pack; CAREER-R in the
research loop beside them.

## 8. Questions, answered (D66, producer 2026-12-04)

**Answers:** 1 yes (CAREER-01 merged); 2 two values; 3 yes, before the freeze; **4 full** dressing room (promises, retained list, selection, discipline, training load, results); 5 five fixed choices; **6 yes on Normal, plus difficulty options (card CAREER-DIFF)**; **7 languages now** (CAREER-11 no longer waits for a pack); **8 succession in 1.0** (card CAREER-12).

New cards: **CAREER-DIFF** (design, M): difficulty levels for the whole game, Normal = the vision; what Easy/Hard change (delegated-desk learning, growth scaled by club staff, optional labelled RPG picks), sourced and calibrated so Normal cannot be gamed. Must land before CAREER-04. **CAREER-12** (M): succession: on retirement the player continues as the club's next secretary (new man, same save), legacy carried.

### Original questions

1. **Start CAREER-01 now as a bug fix?** *Recommended: yes* (frozen reputation is a job-market dead end, D31).
   Alternative: wait for the whole career set.
2. **Two values or one for fame and Standing?** *Recommended: two, linked once a season* (they answer different
   questions; Standing stays the GB ladder's one Standing, D64-6). Alternative: fold Standing into fame.
3. **Approaches to the player (CAREER-03): build now as a lever pulled forward?** *Recommended: yes, before the
   12 Dec WS freeze*, since an offer letter is the visible face of fame. Alternative: after sitting 2 (9 Dec, D57).
4. **The players' view of him (`dressingRoom`): in 1.0?** *Recommended: yes, small, only from contract promises and
   the retained list.* Alternative: later with a dressing-room design.
5. **Background at New Game: five fixed backgrounds?** *Recommended: yes, default "clerk", each sourced or labelled
   placeholder.* Alternative: free sliders (rejected: points to spend are an RPG anachronism).
6. **Skills: may delegating a desk cost learning?** *Recommended: yes, shown as a why line on the desk preset.*
   Alternative: skills grow whoever answers.
7. **Languages: wait for the first non-English pack?** *Recommended: yes* (Scotland 1890 needs none).
   Alternative: build the rules now behind data with no British use.
8. **Retirement and succession: playing on as the next secretary after retirement?** *Recommended: later (1.x);
   1.0 gives a retirement letter and the legacy page only.*
