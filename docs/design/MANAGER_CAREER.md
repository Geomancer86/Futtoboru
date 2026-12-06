# The manager's career: a dated role, country by country (DSN-1965-MGR, D72 Q2)

Status: **design only, nothing built.** Written 2026-12-06 against develop `69227b26a`. The code below was read, but
nothing was run. Read with: [SECRETARY_CAREER.md](SECRETARY_CAREER.md) (fame, skills, approaches, succession),
[GOVERNING_BODIES.md](GOVERNING_BODIES.md) (dated bodies and powers), [WORLD_SETTINGS.md](WORLD_SETTINGS.md)
(Historical / Living / Sandbox), [ARGENTINA_PLAYABLE.md](ARGENTINA_PLAYABLE.md), and the 1965 siblings written in
parallel: NATIONAL_SIDES (national selectors and managers), TRANSFERS_ABROAD (foreign players and coaches),
ECONOMY_1965 (wages), ERA_RULES_1946_1966 (substitutes, licences), WORLD_1965 (countries and tiers),
RESEARCH_PLAN_1965 (where the research cards of §8 get folded). The gap analysis is
`futtoboru-private/modern-era/1965-66.html` (row 11: "Career role: secretary only; MANAGER kept for old saves").

The producer's direction (D72 Q2, 6 Dec): *"add the manager role, but we assume it was not invented in 1965; it should
be available as early as we can source it in research."* So the manager is not a 1965 switch. He is a **dated,
per-country, per-club step** on a ladder that starts with the 1888 secretary. The step comes when selection and
football control pass from a committee or board to one man. Futtoboru is a football manager that uses each period's
role (D44). This page gives that role its later rungs.

Facts marked *(verify)* come from general reference. They go to the research cards of §8 (staging only) before any
core data uses them. Every number here is a `placeholder` (D30). On screen: words + 1-5 stars only (D46).

## 1. What exists today

| Piece | Where | What it does | Limit this page removes |
|---|---|---|---|
| Two staff posts | `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/engine/recruitment/StaffRoles.java:23-37` | every club has a trainer and a secretary, AI clubs too (D31); the player **is** his club's secretary, so his post is never stored (`:89-97`) | no role above the secretary; the trainer is the only football staff |
| Secretary-manager fallback | `StaffRoles.ensure`, `StaffRoles.topPostOf` (was `secretaryOf`) | a `manager` the old job market appointed is treated as a secretary for old saves | "manager" is a legacy synonym, not a role with powers |
| Legacy posts | `engine/jobs/ClubStaffManager.java:31-39` | `STAFF_POSITIONS` = MANAGER, DIRECTOR, SCOUT kept for old saves; `BOARD_POSITIONS` = SECRETARY only (D36-9b) | the job board cannot advertise a manager's post |
| Profession ids | `data/Profession.java:41-50`; `gamedata/core/professions.json:12-16` | `manager` exists, with `playerSelectable: false`; only `secretary` can be picked | no dates and no per-country names |
| New Game | `system/newgame/NewCareerBuilder.java:404`, `:921` | MANAGER or DIRECTOR count as the player's post; the builder falls back to MANAGER if the secretary profession is missing | the role is not chosen by start date |
| Job market | `engine/jobs/JobManager.java:234` | there is still a MANAGER branch (old path) | it is not reachable from the board |
| Committee | `data/ClubCommittee.java:9-16`, `data/Club.java:108-113`, `engine/committee/Committee.java:64-121` (`approveWage`, `approveSigning`, `approveStaffWage`), `engine/committee/CommitteeManager.java:64` (warnings, dismissal) | one governing body per club: expectations, confidence in "the secretary(-manager)", wage votes, dismissal | always a members' committee: no board of directors, no chairman's casting voice, no *comisión directiva* |
| Selection | `data/SelectionMode.java:5-19`, `engine/team/SelectionModes.java:19-26`, `data/Club.java:79` (reserves: "null = the committee picks it") | the secretary "lets the committee fill" the eleven by a mode, then picks himself; the same code for every club | the player always has the last word on selection, even in eras when a committee picked the team |
| Trainer hiring | `engine/jobs/TrainerHiring.java:37-63` | the committee engages and dismisses the trainer; the secretary fills the post | no coach, physio, chief scout or assistant |
| Approaches, fame, succession | `engine/jobs/Approaches.java:25`, `SecretaryFame`, `SecretaryMoves`, `engine/jobs/Succession.java:31-41` | the CAREER-01..12 career is built and works for any man in the club's top post | it is keyed to the secretary profession |
| Save | `system/save/SaveCodec.java:86` | `SAVE_VERSION = 7` | §6 adds optional fields only |

Club histories already in data show the early rungs. Wolverhampton has Jack Addenbrooke as paid secretary-manager from
August 1885 (`docs/data/history/clubs/wolverhampton-wanderers.md:11`). Stoke has Harry Lockett from 1884 (`stoke.md:11`).
Blackburn has Thomas Mitchell from 1887 to 1896 (`blackburn-rovers.md:11`). West Bromwich had no secretary-manager until
1890 (`west-bromwich-albion.md:11`). So the ladder below is already historical at 1888; it is not something new for 1965.

## 2. The role ladder (era truth, to be sourced)

### 2.1 Rungs

| Rung | Who picks the eleven | Who signs men | Who trains them | Typical era (England, *verify*) |
|---|---|---|---|---|
| `hon-secretary` | committee (often with the captain) | committee, secretary does the paperwork | trainer (fitness), captain (play) | 1860s-1890s, amateur and small clubs long after |
| `secretary` (paid) | committee | secretary proposes, committee votes | trainer | 1885 onwards at professional clubs |
| `secretary-manager` | committee **or** him, club by club | him, inside the committee's/board's band | trainer | 1890s-1930s (Watson, Addenbrooke, Mitchell) |
| `manager` (secretary separate) | him, sometimes with directors who still interfere | him, the board approves the fee | trainer/coach under him | Chapman (1920s), widespread after 1945 *(verify)* |
| `manager` + coaching staff | him | him, the board approves the fee | coach, trainer, physio under him | 1950s-60s: the 1965 norm |

The **coach** as a role separate from the trainer is a continental and South American word earlier than a British one.
British "coaches" worked abroad from about 1905 (Madden at Slavia, Hogan in the Netherlands and Austria, Garbutt at Genoa,
all *verify*), while at home the "trainer" stayed the man with the sponge. One ladder covers all countries. Only the
**labels** and the **dates** differ (§2.3).

### 2.2 The club's governing body (who the manager answers to)

| Body kind | Where and when | Who leads it | What it keeps |
|---|---|---|---|
| `members-committee` | 1860s onward; English clubs before incorporation; amateur clubs everywhere | president / chairman of committee | everything; the secretary executes |
| `board` (limited company) | English clubs incorporate from the late 1880s-1890s (Small Heath 1888 is often called the first, *verify*); the norm by 1900 in the League | chairman of directors, with a casting vote | money, fees, ground, appointing and dismissing the manager; selection until the manager takes it |
| `comision-directiva` | Argentine (and Uruguayan) member clubs: an elected *comisión directiva* led by the *presidente*, with a *subcomisión de fútbol* for football matters *(verify the dates and the powers)* | presidente; the subcomisión's head for football | elections every year or two (a change of board can change the manager); selection by the subcomisión or the captain before paid coaches |
| continental clubs | *Vorstand* (Germany), *consiglio* / *presidente* (Italy), *junta directiva* (Spain) *(verify)* | president | as research finds them |

The engine keeps **one** `ClubCommittee` per club, as today. It gains a `kind` and dated labels, so the same code can be
a committee, a board or a *comisión directiva*. Under a board the chairman is the member with the strongest voice: his
vote counts double, and his confidence is what the paper reports. No new body class.

### 2.3 Labels by country (words only, no new mechanics)

| Country | Rungs as named on screen (*verify all*) |
|---|---|
| England, Scotland, Wales, Ireland | secretary → secretary-manager → manager; "trainer", later "coach"; "physio" |
| Argentina | *secretario* → *capitán* / *subcomisión* picks → *entrenador* / *director técnico* (the DT title, date *verify*); *preparador físico*; *kinesiólogo*. English UI by default (D71 Q7), Spanish terms in italics |
| Italy | *segretario* → *allenatore* (Garbutt's "mister" lineage, *verify*), *direttore tecnico* in some clubs; the national side has a *commissario tecnico* (Pozzo, *verify*) |
| Spain | *entrenador* (Pentland at Athletic, *verify*) |
| Germany | *Trainer*; national *Reichstrainer* Otto Nerz 1926 then Herberger *(verify)* |

### 2.4 Earliest dates: what research must give per country

For each country the data gives: (a) the date the `secretary-manager` rung is first sourced at any club; (b) the date
the `manager` rung is first sourced, meaning selection held by one man; (c) when a separate coach or physio first
appears; (d) per club, sourced appointment dates where known. Before (a) or (b) at a club, that club cannot have that
rung (Historical). After the country's first date, other clubs reach it by their own sourced date, or by a seeded
hazard where nothing is sourced (§5). The first candidates, all *(verify)*, are in §8.

## 3. Powers: what the manager decides vs the board

The ladder becomes a **dated table of powers**, the club-level twin of GOVERNING_BODIES §2.3. Each power has a holder on
a date: `committee` (board / comisión), `chairman`, `top-post` (the career man, whatever his rung), `captain`,
`trainer`/`coach`.

| Power | `hon-secretary` / `secretary` | `secretary-manager` | `manager` (1965) |
|---|---|---|---|
| `select` (the eleven, the reserves) | committee; the player **proposes**, the committee may change men (§3.1) | per club: committee or top-post | top-post |
| `tactics` (shape, style, the talk) | captain + committee | top-post, captain on the pitch | top-post |
| `sign` (wages inside the band) | top-post proposes, committee votes above band (today) | top-post alone inside band | top-post alone inside band |
| `fee` (transfer fees in or out) | committee | committee/board votes | board votes; the chairman can block a fee over a limit |
| `staff` (trainer, coach, physio, scouts) | committee engages (today, TRN-01) | top-post proposes, committee votes the wage | top-post appoints inside a staff budget |
| `retained-list` | committee | top-post proposes | top-post |
| `ground`, prices, travel | committee | committee | board (a manager can only ask) |
| `appoint-top-post` / dismiss | committee | committee/board | board (chairman) |

Today's code already contains most of this. `Committee.approveWage/approveSigning/approveStaffWage` are the `sign` and
`staff` votes. The `select` power is the only one the player has never shared.

### 3.1 Selection by committee (the one new rule with teeth)

Where `select` = committee, the player's eleven is a **proposal**. On the eve of the match the committee checks it with
its members' judgements (`StaffRoles.committeeJudgements`, the COMMITTEE_MEANS profile and its local-lad bias). It can
swap up to N men (placeholder: 0-2, falling as confidence in him rises). The inbox gives the why line ("The committee
preferred Smith, a local man, to Jones"). With high confidence he gets his eleven unchanged. No dice beyond the seeded
judgements, and the same code runs for AI clubs, where the committee fills by the existing `SelectionModes`.
**Lever (D57):** a "Stand firm" button that spends confidence to keep one man.

### 3.2 Words + stars (D46)

Board confidence keeps the committee's five confidence words (`committee_confidence_*`) and shows the chairman's on top
under a board. Coaching staff are rated as a quality word + 1-5 stars, with a spread from how well the top-post knows
them. That is the existing `StaffJudgement` perception, so a coach he engaged last week reads as wide stars. Powers are
shown on one "Who decides" panel as words ("The committee picks the side; you propose"). No hidden rules.

## 4. Coaching staff

| Post | First dated (*verify*) | Does | Built on |
|---|---|---|---|
| `trainer` | 1880s | fitness, condition, injuries (sponge) | exists (TRN-01/02) |
| `coach` | continental 1900s; British clubs 1930s-50s (FA coaching scheme, *verify*) | technique, tactics familiarity; speeds TACTICS learning | new post, judgement profile technical/mental |
| `assistant-manager` | 1950s-60s *(verify)* | runs the reserves, deputises; successor candidate | new post |
| `physio` | qualified physiotherapists at clubs 1950s-60s; before that the trainer *(verify)* | injury recovery speed; before its date the trainer does it, worse | new post; reads injury code |
| `scout` / `chief-scout` | part-time scouts earlier; chief scouts and networks after 1945 *(verify)* | extends the recruitment pools and the hearsay spread (R-04) | the legacy SCOUT profession, now dated |
| `youth-coach` | ground-staff boys, then junior sides (1950s *verify*) | youth intake | later card, with youth design |

Each post has a `from` date per country in the ladder data. Before that date it is not offered, and the trainer covers
it at a penalty (one shared rule). Hiring copies TrainerHiring's path (notice, advert, applicants, a wage vote or
budget). The holder of `staff` makes the choice: the committee in 1888, the manager in 1965. AI clubs use the same path (D31).

## 5. AI clubs and the world settings (D31, WORLD_SETTINGS)

- Every club has a `rung` on each date, from the data: a sourced club date if there is one, otherwise the country's
  first date plus a seeded per-club delay (`fork("mgr:rung:<club>")`; placeholder: bigger grounds earlier (FIX-STARTPOST: the ground, which the New Game card can read, not the stature), mean lag
  ~10 years, *placeholder*). Historical: sourced dates are exact; Living: they are pulled forward or back a little
  (seeded); Sandbox: free.
- When an AI club reaches the `manager` rung, its secretary may take the title (the secretary-manager lineage) or the
  club appoints a manager from the market and keeps a secretary as staff. These are the same calls the player goes
  through (§6).
- AI managers use the existing career: fame (`SecretaryFame`), approaches, `SecretaryMoves` poaching, retirement and
  successors (`Succession`). Those are generalised from "secretary" to "top-post", not copied.
- The national side's selectors and manager are NATIONAL_SIDES' work. This page provides only the ladder data shape,
  so England's selection committee until Ramsey's 1963 terms *(verify)* uses the same `select` power.

## 6. How a secretary career hands over (by date, not by switch)

1. **The step arrives at his club** (a sourced date, or the seeded date of §5). The board writes: "The directors wish
   you to take charge of the team as secretary-manager" (or manager). The letter shows the new powers in words and
   changes his contract title. **Default: accept.** If he refuses, he stays the secretary and the club appoints a manager
   above him, which changes the career into administration. This is allowed but not recommended (Q2).
2. **On accepting the `manager` rung** the club appoints a secretary (an AI man, `StaffRoles` as today) who keeps the
   paperwork desks: registrations, fixtures, travel. Those desks leave the player's inbox (INBOX_DELEGATION presets). His
   fame, skills, languages and career record carry on unchanged. The man is the same; only the title changes.
3. **Moving clubs across the step:** a secretary-manager can apply for a manager's post at a club that has reached it,
   and a manager can take a post at a club still on a lower rung (he then shares selection). The job board lists posts
   by the club's rung: `BOARD_POSITIONS` gains `manager` from that country's date.
4. **A New Game at a later start** (1925, 1946, 1965) puts the player directly into the rung his club holds on that date.
   The New Game card says which rung it is ("Manager: you pick the side; the board holds the purse").
5. **Old saves:** a stored `manager` (`StaffRoles.java:112-116`) becomes a `secretary-manager` on load. Nothing is lost.

## 7. Job market and moving clubs across countries

- **One market, filtered by rung and country.** A post carries its title, powers, wage and the club's language. The
  existing applications, offers, approaches (CAREER-03) and refusal reasons apply unchanged.
- **Moving abroad:** language (CAREER-11) affects the dressing room and the press in his early months; the hearsay
  spread on players widens in an unknown league (R-04). Era rules decide whether a country takes foreign coaches.
  Italy and Spain did in the 1920s-60s, and Herrera, an Argentine-born Frenchman, coached in Spain and Italy (*verify*).
  Licences or work rules go to TRANSFERS_ABROAD and ERA_RULES_1946_1966 (Coverciano coaching licence, *verify*).
- **Reputation abroad:** fame is world-wide but discounted by distance (placeholder ×0.5 in another confederation)
  until he has a spell or a cup tie there. Continental cups (CONTINENTAL_CUPS) are the main way to become known abroad.
- **Money:** wages are paid in the club's currency (D72 Q4, ECONOMY_1965). Each club's currency is shown, no conversion
  drama.
- **Argentina (D72 amendment):** amateur before 1931 *(verify)*, so a paid coach is hidden or not allowed by the
  strict-amateur rule. The D71 under-the-table lever covers coaches as well as players. With professionalism, the
  *comisión directiva* hires the *entrenador*. Foreign coaches (Hungarian, Italian and English names in the 1930s, e.g.
  Emérico Hirschl, *verify*) arrive through the same market. A board election (§2.2) can dismiss him whatever the
  results: a seeded vote on the club's AGM date, tied to the board's confidence.

## 8. Build cards (45-minute lanes, in dependency order)

Sizes: S short lane, M full lane. "Lever" = a new player choice (D57, marked for the producer's call). Lanes are
Sonnet by default (lean lanes); none touch the match engine.

| Card | What | Size | Needs | Lever |
|---|---|---|---|---|
| **MGR-01** | ladder data: `gamedata/core/roles/ladder.json` (rungs, powers per rung, posts with `from` per country, labels per country) + loader + validator; England, Scotland, Argentina rows as `placeholder` dates until research lands; unit tests | M | — | no |
| **MGR-02** | `ClubRoles.rungOf(club, date)` and `holderOf(club, power, date)`: sourced club date → country date + seeded delay; Historical/Living/Sandbox; draw-free apart from `fork("mgr:rung:<club>")`; unit tests | M | 01 | no |
| **MGR-03** | top-post generalisation: `secretaryOf` → `topPostOf`; `SecretaryFame`, `Approaches`, `SecretaryMoves`, `Succession` read the top post; legacy `manager` loads as secretary-manager; SAVE_VERSION 11 (optional latched `rung` on Club, `contractTitle` on the top post's Person, `TopPost`); old-save test (MGR-03 labels + MGR-03b) | M | 02 | no |
| **MGR-04** | `ClubCommittee.kind` (members-committee, board, comision-directiva) + chairman casting vote in `Committee` votes; labels and confidence words per kind; AI identical | S | 01 | no |
| **MGR-05** | powers wired: `fee`, `staff`, `retained-list` holders read from MGR-02 (the existing votes are skipped when the top post holds the power); "Who decides" panel in words | M | 02, 04 | no |
| **MGR-06** | committee selection (§3.1): eve-of-match changes from committee judgements, why lines, the same code for AI; headless screen test | M | 05 | **yes** ("Stand firm") |
| **MGR-07** | the handover letter (§6.1-2): accept/refuse, the AI secretary appointed, desks move to him; AI clubs step the same way | M | 03, 05 | **yes** (refuse) |
| **MGR-08** | job board: `manager` and `secretary-manager` posts from the country's date, titles and powers on the advert; applications across rungs | S | 03 | no |
| **MGR-09** | coaching staff posts: coach, physio, chief scout, assistant, dated, using TrainerHiring's path; one effect each (familiarity speed, injury recovery, pool reach, reserves); stars with spread | M | 01, 05 | small (whom to hire) |
| **MGR-10** | New Game at a later start chooses the rung by date; card line; New Game layout test | S | 02, 03 | no |
| **MGR-11** | cross-country moves: fame discounted by distance, language months, foreign-coach era rule hook (data from TRANSFERS_ABROAD/ERA_RULES) | S | 08, CAREER-11 | no |
| **MGR-12** | Argentina: comisión directiva elections that can dismiss the coach; amateur-era hidden coach under the D71 lever | S | 04, 07 | **yes** (under-table) |

Order: 01 → 02 → 03 and 04 (parallel) → 05 → 06, 07, 08 (parallel) → 09, 10 → 11, 12. MGR-01..05 are engine
generalisation (D72 Q6) and also serve the 1888-1939 packs: Wolves' 1885 secretary-manager becomes data, not prose.

### Research cards (staging only, folded by RESEARCH_PLAN_1965)

| Card | Question | First names to verify |
|---|---|---|
| **R-MGR-1 England** | the first sourced secretary-manager and the first one-man selection; when boards gave up selection, club by club | Tom Watson (Sunderland 1889-96, Liverpool 1896-1915; infobox/body disagree 1888/89, see SECRETARY_CAREER §1); John Nicholson (Sheffield United secretary c.1899-1932); Herbert Chapman (Northampton 1907, Leeds City, Huddersfield 1921, Arsenal 1925: did he take selection from the directors?); Major Frank Buckley (Norwich, Blackpool, Wolves 1927-44); Addenbrooke, Lockett, Mitchell (already in club histories) |
| **R-MGR-2 Scotland** | the same for Scotland | Willie Maley (Celtic secretary-manager 1897-1940), Bill Struth (Rangers 1920-54) |
| **R-MGR-3 national selection** | England and Scotland selection committees; Winterbottom 1946 (the committee still picked?), Ramsey's sole selection 1963; Scotland's first manager (Andy Beattie 1954?) | hand to NATIONAL_SIDES |
| **R-MGR-4 continental coaches** | the first paid coaches per T2 country and their titles | Jimmy Hogan (Netherlands 1910, Austria 1912, MTK Budapest), John Madden (Slavia Prague 1905-30), William Garbutt (Genoa 1912), Fred Pentland (Athletic 1922), Vittorio Pozzo, Otto Nerz, Sepp Herberger |
| **R-MGR-5 Argentina (England depth)** | the *comisión directiva* and *subcomisión de fútbol*: who picked the side, and from when; the captain's role in the amateur era; the first paid coaches and the "director técnico" title; foreign coaches; amateur rules on paid coaches before 1931; the national side (AFA selection committee, Guillermo Stábile 1939-58?) | Emérico Hirschl (Gimnasia 1932? River 1935?), Renato Cesarini, River/Boca/Racing/Independiente/San Lorenzo first coaches; Spanish-language club histories and *El Gráfico* |
| **R-MGR-6 staff** | first physios, coaches and chief scouts at English clubs; the FA coaching scheme's date; Coverciano licence | — |

Each research card ends with dated rows in `docs/data/staging/` (roles), sourced, then the research merge checklist.

## 9. Open questions (recommended answer first)

**Decided (D73, producer 2026-12-06):** all as recommended except **Q6: all five staff posts at once** (coach, assistant, physio, scouts, youth coach) and **Q7: both**: seeded Argentine board elections and confidence-only, as a selectable setting.


1. **When the step arrives, is the handover a letter he can refuse?** *Recommended: yes, a letter with accept as the
   default* (a career man chooses). Alternative: automatic, no choice.
2. **May a refused secretary carry on as an administrator under a manager?** *Recommended: no for 1.x; refusing means
   he looks for a secretary-manager post elsewhere* (Futtoboru is a football manager, D44). Alternative: a full
   secretary-only career with no selection.
3. **Committee selection (§3.1) in eras before the manager: on by default?** *Recommended: yes on Normal, scaled by
   confidence, with the "Stand firm" lever; an option to turn it off (CAREER-DIFF)*. Alternative: the player always
   picks, as today.
4. **Where nothing is sourced for a club: a seeded delay after the country's first date, or the country's date for
   every club?** *Recommended: seeded delay, bigger clubs earlier*. Alternative: one date per country (simpler, flatter).
5. **Under a board, does the chairman get his own confidence meter?** *Recommended: no, he is the strongest voice
   inside the one confidence (casting vote, the paper quotes him)*. Alternative: a separate chairman meter.
6. **Coaching staff in the first build: all five posts, or coach + physio only?** *Recommended: coach, physio and chief
   scout (MGR-09); assistant and youth coach later*. Alternative: all at once.
7. **Argentine board elections can sack the coach regardless of results: in?** *Recommended: yes, rare and seeded,
   shown in the paper beforehand* (it is the Argentine texture). Alternative: board confidence only, as in England.
