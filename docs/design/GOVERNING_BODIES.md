# Governing bodies: the hierarchy, by country and by date (GB-HIER, D58/D60/D61/D63)

Status: **design only, nothing built.** Written 2026-12-04 against develop `3f062ead8`; the code and data named below
were read, nothing was run. Read with: [WORLD_SETTINGS.md](WORLD_SETTINGS.md) (§4.2 bodies, §9 GB career, §11 = D63),
[../DATA_MODEL.md](../DATA_MODEL.md), ROADMAP D58 (multi-country, Option B), D60 P2 (Scotland 1890 now), D61 Q-2/Q-3, D63.

Producer's direction: governing bodies differ by country, continent and federation; they sit in hierarchies; keep it as
historical as possible; the world setting decides how much leeway and alternate history is played.

Dates marked *(verify)* are from general reference and go to the staging research of §5.4 before any core edit.
Everything else is already sourced in core (`authorities.json`, `era/bodies.json`).

## 1. What exists today (the starting point)

| Piece | What it does | Limit this page removes |
|---|---|---|
| `authorities.json` (MC-01) | six `Authority` objects: IFAB, FA, Football League, SFA, FAW, IFA; one `parent`, a `level`, `founded` | no dissolution, one parent, no powers, no membership dates; the Scottish League has no record (its competition points at `scottish-fa`) |
| `era/bodies.json` (W-05) | three voting bodies: `ifab` (4 association seats), `fa` (`memberClubs: "*"`), `football-league` (its clubs) | different ids from `authorities.json` (`fa` vs `football-association`); no country, no powers; the body of a law is fixed by the event's `authority` |
| `Meetings` / `Stances` (W-05, W-07) | a body meets once a year, its seats vote on pending V events with `authority` = body id | cannot route a decision to whoever held the power on that date |
| `Delegate` (W-13, GB-1) | the player's club seat at any body whose voters include the club; Standing 0-100; vote book keyed `year/bodyId/eventId` | one rung only; body ids are now saved data and must never change |

**Bug found while reading (D31, card GBH-01 first):** `fa` uses `memberClubs: "*"`, i.e. every club in the world.
Since SCO-1890 the eleven Scottish League clubs exist from 30 April 1890, so they sit and vote at the FA meeting (and
weigh in the AI support and seconding). Fix: member clubs scoped by the body's country.

## 2. The hierarchy model

### 2.1 Kinds of body (top to bottom)

| Kind | Examples and dates | Normal parent(s) |
|---|---|---|
| `laws-board` | IFAB, first meeting 2 June 1886 | its member associations (and FIFA from 1913 *(verify)*) |
| `world` | FIFA, founded 21 May 1904 in Paris *(verify)* | none |
| `confederation` | CONMEBOL 9 Jul 1916, AFC 8 May 1954, UEFA 15 Jun 1954, CAF 8 Feb 1957, CONCACAF 18 Sep 1961, OFC 1966 *(verify all)* | FIFA (recognition) |
| `national` | FA 26 Oct 1863, SFA 13 Mar 1873, FAW 2 Feb 1876, IFA 18 Nov 1880; DBU 1889, KNVB 8 Dec 1889, Chile 1895, Belgium 1895, Switzerland 1895, Italy (FIF) 1898, DFB 1900, Uruguay 1900, Argentina 1893 *(verify all after IFA)* | IFAB (British four), FIFA, confederation |
| `regional` | Sheffield FA 1867, Birmingham FA 1875, Staffordshire 1877, Lancashire FA 1878, Cheshire 1878, London FA 1882 *(verify)*; Scottish and Welsh district associations (research) | its national association |
| `league` | Football League 17 Apr 1888, Football Combination 1888-1890, Football Alliance 1889-1892, Northern and Midland Leagues 1889, Irish League 1890, Scottish League 30 Apr 1890, Scottish Alliance 1891, Southern League 1894 *(verify after FL, SL)* | the association that sanctions it |
| `state` | a government that takes a power by law (ground safety, much later) | none; no seats for clubs |

A body can have **several dated parents** (the FA's parent in the IFAB and, from 1905, in FIFA; a league sanctioned by a
county FA then the national one). Membership is a dated edge in both directions: the British associations joined FIFA
in 1905 (FA) and 1910-1911 (the other three), left in 1920, returned in 1924, left in 1928 and returned in 1946
*(verify)*. A body leaving its parent keeps its own powers; only what the parent owned stops applying to it.

### 2.2 What every body carries

| Field | Meaning |
|---|---|
| `id`, `name`, `kind`, `country` (or `continent`, or none for world bodies) | stable string id (never renamed, D-data rules) |
| `founded`, `dissolved` | dates; `dissolved` absent = still alive; `mergedInto` when it ends by merger (Alliance into the League's Second Division, 1892) |
| `parents` | `[{id, from, until}]` |
| `members` | dated seats: `[{id, weight, from, until}]` for bodies of bodies; `memberClubs: {country, competition}` for club bodies; `seats` fallback (today's rule) |
| `majority` | default, plus per power where it differs (`{"default": 0.5, "laws": 0.667}`) |
| `meets` | the AGM day (MM-DD, the country's calendar, inverted south of the equator); optional `council` cadence (monthly in season) |
| `offices` | the seats a person can hold: committee, council, president, secretary (§4) |
| `powers` | dated list from the fixed vocabulary below |
| `sources`, `confidence` | every record sourced; `placeholder` allowed (D30) and listed |

### 2.3 Powers: the fixed list

A body decides only what it holds a power over, on that date. Powers move (§2.4), so each is dated.

| Power | Covers | Event params it governs |
|---|---|---|
| `laws` | the Laws of the Game | `rules.*`, `pitch.*`, `ball.*` (IFAB only, from 1886) |
| `eligibility` | professionalism, amateur status, registration, residence qualification, birth qualification for internationals | `eligibility.*`, `registration.*` |
| `wages-transfers` | maximum wage, retain and transfer, transfer fees, bonuses | `league.maxWage`, `league.retain*`, `transfer.*` |
| `competition` | a competition's format, size, points, election and promotion, cup rules | `league.*` (size, divisions, promotion), `cup.*` |
| `internationals` | matches between nations, selection, tours abroad and foreign visits, affiliation of foreign bodies | `international.*`, `tour.*` |
| `discipline` | suspensions, fines, protests, appeals | `discipline.*` |
| `grounds` | ground approval and safety | `ground.*` |

Membership (admitting a club or an association) is not a power: it is how `members` changes, voted by the body itself.

### 2.4 Powers move over time (examples, all to verify in R-730)

| Power | Before | After | Turn |
|---|---|---|---|
| `laws` | each association its own code (Sheffield Rules until 1877) | IFAB | 1886 |
| `laws` seats | the four British associations | the four plus FIFA | 1913 |
| `eligibility` (professionalism) | banned | legal and registered with the FA | FA 20 Jul 1885; SFA 1893; IFA 1894; FAW (research) |
| `wages-transfers` (maximum wage) | none | an FA rule, then the League's scale | FA 1901, League from the 1920s |
| `competition` (League) | the League's AGM | the same, with the FA's sanction | 1888 onward |
| `grounds` | the club and local magistrates | the state (inquiry after 1923, safety act 1975) | far later packs |

### 2.5 Who owns each era event today

The 42 non-press events of `era/events.json` name `authority` = `ifab` (24), `football-league` (17)
or `fa` (1). The router of card GBH-04 resolves the owner as **the body holding the event's power in the event's
country on the meeting date**; the `authority` field stays as the sourced owner and the fallback.

| Events | Power | Owner (Historical, 1888-1939 Britain) | Note |
|---|---|---|---|
| all `ifab-*` (ball, free kicks, goal kick, penalty 1891, linesmen, keeper rules, offside 1907/1925, ten yards...) | `laws` | IFAB | penalty kick proposed by the IFA, passed 2 Jun 1891 |
| `league-1888-points-system`, `-1891-fourteen-clubs`, `-1892-second-division`, `-1898-automatic-promotion`, `-1905-twenty-clubs`, `-1920-third-division` | `competition` | Football League AGM | promotion 1898 replaced test matches |
| `league-1891-goal-nets`, `league-1939-numbered-shirts` (T) | `competition` | Football League | technology floor first |
| `league-1893-retain-and-transfer` | `wages-transfers` | Football League | |
| `league-1901-maximum-wage` | `wages-transfers` | **FA** *(verify)* | sources point to an FA rule at the League's request; re-attribute after R-730 |
| `league-1908-transfer-fee-cap`, `-1909-...-withdrawn` | `wages-transfers` | **FA** *(verify)* | the £350 limit was an FA rule of 1908 |
| `league-1910/1920/1922-maximum-wage-*` | `wages-transfers` | Football League (with FA consent) *(verify)* | |
| `fa-1904-knees-uncovered` (T) | `eligibility`/kit | FA | |
| `league-1915-war-suspension`, `-1919-resumption` (E) | `competition` | Football League and FA together | war events are dated in every setting (WORLD_SETTINGS §4.6) |

A re-attribution changes **who votes** in Living History only; in Historical the sourced date still holds, and the
Historical identity test stays green.

## 3. Historical, Living History, Sandbox

### 3.1 Historical (default)

Bodies are founded, dissolved, join, leave, gain and lose powers **only on sourced dates**. A body without a sourced
founding date in the pack does not exist in that pack. Votes are ceremonial (D63 Q1): the player's seat votes, the
minutes show it, the sourced outcome holds. Real splits (the Amateur Football Association left the FA in 1907 and
returned in 1914 *(verify)*) happen on their dates, as structural records, not as disasters.

### 3.2 Living History ("The game's own history")

The structure itself becomes an outcome, under the same rules as laws (WORLD_SETTINGS §4.4, D63 Q3):

| Change | Who decides | Pressure (reader) | Bounds |
|---|---|---|---|
| a **body is founded** (FIFA, a new league) | its future members: a founding motion among the associations or clubs that would join | `internationals` (cross-border matches and tours; new reader) for FIFA; `league-size` (clubs outside a league, applicants per place) for a league | anchor ±8 seasons; never before its parents exist; a body alive at the career start is never un-founded |
| a **power passes up or down** (the FA hands wage rules to the League, FIFA joins the IFAB) | the body that gives the power (its majority) | the power's own pressure (`wages`, `solvency`, `internationals`) | anchor ±8; counts in the 3 laws per body per year cap |
| a **member joins or leaves** a parent (the British associations and FIFA) | the member, with a stance from its outlook | `internationals` | anchor ±8 for joins; leaves only from a stance below the line two meetings running |
| a **split** (amateurs against professionals; two federations in one country) | nobody: a hazard (WORLD_SETTINGS §5) | `eligibility` tension: professional share of a body's clubs versus its amateur members | rare, base `placeholder`; real splits are not replayed (as D63 Q5 for disasters) |

A pressure with no reader yet is neutral and the change follows its anchor date (D63 Q9), so Living History grows
reader by reader. Long stop: a founding or power move still pending at anchor +8 happens "by custom".

### 3.3 Sandbox ("Anachronism")

The Rule book panel (W-11) gains a **Bodies** tab: which bodies exist and from when (FIFA in 1890, no Football League),
who holds each power (FA laws worldwide, a League that sets its own laws), and which federations are split. Defaults =
Historical. Labelled in the save and history screens (D63 Q7). No meetings, so no seat (Sandbox has no letter today).

### 3.4 Countries differ (data, not code)

| Pattern | Example | How the model holds it |
|---|---|---|
| a seat on the laws board | the four British associations each hold an IFAB seat; nobody else until FIFA (1913) | `ifab.members` dated; foreign associations get `laws` only through FIFA's seat |
| professionalism at different dates | FA 1885, SFA 1893 (Renton expelled 1890 for it) | `eligibility` power with a dated stance per association |
| amateur-only federations abroad | KNVB, USFSA, DFB ban professionals for decades | `eligibility` stance `amateur`; Living: `wages` pressure may turn it within bounds |
| split federations | France (USFSA, FGSPF and others, CFI 1907, FFF 1919); Argentina 1912-1914 and 1919-1926; Italy 1921-1922; Brazil 1933-1937 *(verify)* | two `national` bodies in one country with dated life; a club's affiliation picks its side; FIFA admits one |
| a league older than the association | Argentina 1891 league before the 1893 association *(verify)* | a `league` with no parent until the association exists |
| inverted seasons | South America | `meets` read on the country's calendar (MC-03 `countryCalendars`) |
| a missing level | no county FA in Wales in 1888 *(verify)*; no confederation before 1916 | the ladder skips it (§4.2) |

## 4. The governing-body career ladder

### 4.1 The rungs

| Rung | Seat | Reached by | Holds | Card |
|---|---|---|---|---|
| GB-1 | **club delegate** to every body where the club votes (League AGM, FA meeting) | being the secretary (built, W-13) | the club's vote, one motion a year | W-13 |
| GB-1b | **county or district FA council** (Lancashire FA...) | Standing ≥ a threshold, an invitation at its AGM | local cup and discipline votes | GBH-09 |
| GB-2 | **League management committee** or the **national association council** | Standing, the club's league status | committee vote, appeals, agenda drafting; chair breaks ties | W-14 |
| GB-3 | **national council** (FA council) if GB-2 was the league's committee, or the other route | Standing + years on GB-2 | council vote, admits clubs, names selection committees | W-15a |
| GB-4 | **president** of the league or the association | elected at the AGM | the casting vote, the agenda | W-15b |
| GB-5 | **FIFA / confederation** delegate or executive | only after the body exists in the world (FIFA from 1904; the British in FIFA only while members) | the association's vote abroad | later pack |

Two routes meet at the top, as in the record: the League route (McGregor, Bentley) and the association route
(Marindin, Kinnaird: FA presidents 1874-1890 and 1890-1923 *(verify)*). A man may hold **two offices at once**, one per
route (Bentley was League president and an FA vice-president *(verify)*).

### 4.2 Adapting to a country and a date

- **The ladder is built from the bodies alive in the club's country on that date**, ordered by kind (regional, league,
  national, world). A missing kind is skipped: in Scotland 1890 the rungs are delegate, district association (if the
  pack has one), Scottish League committee, SFA council, SFA president.
- **A body founded later opens a new rung** with a letter ("The associations meet in Paris; the FA is asked to name a
  delegate"). A body that dissolves closes its rung; the man keeps his Standing and his other seats.
- **Split federation:** the ladder follows the side the club is affiliated to; changing sides costs Standing.
- **The top** is the highest body alive; in 1888 Britain that is the FA presidency or the IFAB seat (an FA man at the
  IFAB is an office of the FA, not a separate rung).

### 4.3 Standing carries across

One **Standing** per career (today's `delegateStanding`, 0-100, words + stars, D46). It does not reset on promotion:
each rung has an entry threshold and an annual re-election at its body's AGM, where the AI members vote by their stance
toward him (his votes on matters that hit their clubs). Three seasons with all five indices low lose the highest seat
(WORLD_SETTINGS §9); he drops one rung, not to zero. Thresholds are `placeholder` (D30). In Historical all rungs are
ceremonial; in Sandbox there are no seats.

**AI side (D31):** every office is held by a person. AI officers (named from staging people where sourced: the League's
committee, the FA's officers) are elected, re-elected and retire by the same rules; their stance comes from their club.

## 5. Data shape

### 5.1 `era/bodies.json` grows (all new fields optional; today's file parses unchanged)

```json
{
  "id": "fa",
  "authority": "football-association",
  "kind": "national", "country": "england",
  "name": "The Football Association", "from": "1863-10-26", "dissolved": null,
  "parents": [{"id": "ifab", "from": "1886-06-02"}, {"id": "fifa", "from": "1905-04-14", "until": "1920-01-01"}],
  "meets": "06-01", "council": "monthly",
  "memberClubs": {"country": "england"},
  "members": [{"id": "lancashire-fa", "weight": 1, "from": "1878-09-28"}],
  "majority": {"default": 0.5, "laws": 0.667},
  "powers": [
    {"power": "eligibility", "from": "1885-07-20"},
    {"power": "wages-transfers", "from": "1901-05-01", "note": "maximum wage rule"},
    {"power": "internationals", "from": "1872-11-30"},
    {"power": "discipline", "from": "1863-10-26"}
  ],
  "offices": [{"id": "council", "seats": 0}, {"id": "president", "seats": 1}],
  "founding": {"anchor": "1863-10-26", "by": "clubs", "pressure": null},
  "confidence": "placeholder", "sources": ["..."]
}
```

Rules: `members` and `memberClubs` may both be present (clubs vote, plus association seats); `memberClubs` keeps
accepting today's string (competition prefix or `*`); `founding` is read only in Living History; a body with no
`powers` keeps today's rule (it owns the events whose `authority` is its id).

### 5.2 Two files, one id each

`authorities.json` stays the runtime list of `Authority` objects (screens, competitions, saves); `bodies.json` is the
hierarchy and decision file. A body links to its authority with `authority`. **Body ids never change** (`fa`, `sfa`,
`faw`, `ifa` are in saved vote books and `livinghistory.json` outlooks). The validator checks: every `authority` link
resolves; founding dates agree within a day; parents exist and are founded first; every power is from the fixed list;
every V event's power has an owner on its anchor date in its country.

### 5.3 Migration from the three bodies, without changing W-05/W-13

| Step | Change | Behaviour |
|---|---|---|
| 1 (GBH-01) | `fa.memberClubs` = `{"country": "england"}` | bug fix: Scottish clubs leave the FA vote; English meetings otherwise identical |
| 2 (GBH-02) | loader reads the new optional fields; absent = today | W-05 seeded meeting test and W-13 tests pass unchanged |
| 3 (GBH-03) | add `sfa`, `faw`, `ifa` as full bodies (today they are only IFAB seats) and `scottish-league`; `authority` links; powers on the existing three | no V event names them yet, so no new meeting fires in England; the Scottish League's competition gets its own authority record |
| 4 (GBH-04) | router: owner by power, fallback `authority` | a test resolves every core event to today's body for 1888-1939 until R-730 re-attributes |

### 5.4 Research for the staging pack (R-730 is queued for Britain 1888-1900 as one batch, `docs/data/staging/proposed/bodies_R-730.json`; later rows get ids from the research loop)

| Row | Pack | Bodies and facts |
|---|---|---|
| R-730 (a) | 1888-1900 Britain (first) | IFAB annual meetings 1886-1900, its voting rule; FA, SFA, FAW, IFA: AGM dates, council make-up (divisional and county seats), officers by year, professionalism dates and registration rules, who made the 1901 wage and 1908 fee rules |
| R-730 (b) | 1888-1900 Britain | county and district associations with founding dates and powers: Sheffield, Birmingham, Staffordshire, Lancashire, Cheshire, Liverpool, Manchester, London, Northumberland, Durham, Notts, Derbyshire; Glasgow, Renfrewshire, Ayrshire, East of Scotland, Forfarshire; North and South Wales; County Antrim |
| R-730 (c) | 1888-1900 Britain | leagues: Football League (committee members, AGM and re-election votes by year), Combination, Alliance, Northern, Midland, Lancashire League, Birmingham and District, Scottish League (committee, re-election), Scottish Alliance, Irish League, Southern League 1894, Scottish Second Division 1893 |
| later (1) | 1898-99 and 1905-06 packs | FIFA 1904 founders and joins, FA 1905, the Amateur FA split 1907-1914, Southern League powers, players' union (a pressure source, not a body) |
| later (2) | Europe and South America packs | DBU, KNVB, Belgium, Switzerland, Italy, DFB, Chile, Uruguay, Argentina (1891 league, 1893 association, splits), USFSA and the French federations to FFF 1919, Spain 1913, Brazil |
| later (3) | 1919-20 and 1925-26 packs | British withdrawals from FIFA 1920/1928, Third Division 1920, CONMEBOL 1916 and its members, FIFA's IFAB seats |

## 6. Build cards (45-minute lanes, dependency order)

Sizes: S one session, M a long one, L must be split. Every card keeps the Historical identity test and the W-05/W-13
tests green; new numbers are `placeholder` (D30).

| # | Card | Size | Depends | Content |
|---|---|---|---|---|
| GBH-01 | FA member clubs by country (bug) | S | none | country scope on `memberClubs`; `fa` = England; test: a Scottish League club is not an FA voter in 1890-91 |
| GBH-02 | Body schema v2 at load | S | GBH-01 | optional `kind`, `country`, `authority`, `parents`, dated `members`, `powers`, `offices`, `dissolved`, `founding`, majority per power; `tools/data/validate.py` checks of §5.2; old file parses identical |
| GBH-03 | Core bodies for 1888-1893 Britain | S | GBH-02, R-730 | `sfa`, `faw`, `ifa`, `scottish-league` bodies; powers on the existing three; `scottish-league` authority record (core edits allowed now, D68; Scotland rows under the D60 P2 exception); DONE in ws/GBH-0203 (no `meets` on the new four: no meeting fires) |
| GBH-04 | Power router | M | GBH-02 | `Bodies.owner(power, country, date)`; events gain optional `power`; Meetings picks the owner; identity test over all core events; re-attribution rows from R-730 |
| GBH-05 | Authorities screen: the tree | S | GBH-02 | the Authorities page shows parents, members, powers by date and next meeting; headless layout test (D46) |
| GBH-06 | Living: foundings and power moves | M | GBH-04, W-04 | founding motions and power-transfer motions with anchor ±8, the 3-a-year cap, long stop; `internationals` reader; seeded determinism test |
| GBH-07 | Ladder data and invitations | M | GBH-02, W-13 | `offices`, thresholds, re-election at the AGM, skip missing levels, two-route rule, AI officers; GB-1b county seat; W-14/W-15 build on it |
| GBH-08 | Sandbox Bodies tab | S | GBH-04, W-11 | pick bodies, dates and power owners; labelled |
| GBH-09 | County FA meeting | S | GBH-07, a county cup | the county FA votes its cup and local discipline; the GB-1b seat votes there |
| GBH-10 | Splits | M | GBH-06, W-10 | Historical dated splits (AFA 1907-1914); Living schism hazard; affiliation of clubs; FIFA admits one side |

Order: GBH-01 now (bug), GBH-02, then GBH-03, GBH-04 and GBH-05 in parallel, GBH-07 before W-14, GBH-06 after W-04,
GBH-08 after W-11, GBH-09 and GBH-10 with the packs that need them. Research batch R-730 runs beside GBH-01..02.

## 7. Open questions for the producer (recommended answer first)

**Answered (D64, producer 2026-12-04):** all as recommended; Q5 widened: splits, mergers and new higher leagues or bodies are all real-dated in Historical and rolled in Living History (GBH-10 covers all three).

1. **Ids.** Keep the short body ids (`fa`, `sfa`...) forever and link to `authorities.json` with `authority`?
   *Recommended: yes* (they are in saved vote books). Alternative: rename to the long ids with aliases and a save step.
2. **Files.** Keep `authorities.json` (runtime objects) and `bodies.json` (hierarchy, powers, meetings) apart, with a
   validator cross-check? *Recommended: yes.* Alternative: fold authorities into bodies.json now (touches saves and MC-01).
3. **Re-attribution.** When research shows a rule was an FA rule (1901 maximum wage, 1908 fee cap), move the vote to
   the FA? *Recommended: yes, through the router, dates unchanged in Historical.* Alternative: keep the event's authority.
4. **Living structure.** May bodies be founded earlier or later and powers move, within ±8 and the 3-a-year cap?
   *Recommended: yes; a body alive at the career start is never un-founded.* Alternative: structure stays Historical,
   only laws vote.
5. **Splits.** Real splits on their dates in Historical, a rolled schism hazard in Living (real ones not replayed)?
   *Recommended: yes.* Alternative: real splits on their dates in every setting.
6. **Standing.** One Standing across all rungs? *Recommended: yes, no reset on promotion, drop one rung on failure.*
   Alternative: a separate standing per body.
7. **Two offices.** May the player hold one league office and one association office at once?
   *Recommended: yes, at most two, as in the record.* Alternative: one office at a time.
8. **County FAs.** Build the county rung now as a ceremonial step, its meeting only when a county cup ships?
   *Recommended: yes.* Alternative: skip county FAs until county cups exist.
9. **The state.** Add a `state` kind that takes `grounds` in later packs (no seats for the player)?
   *Recommended: yes, from the pack that needs it.* Alternative: keep ground safety with the football bodies.
