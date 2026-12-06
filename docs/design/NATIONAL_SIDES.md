# National sides: every era, with 1965-66 as the target (DSN-1965-NAT, D44/D72)

Status: **design only, nothing built.** Written 2026-12-06 against develop `69227b26a`; the code and data named below
were read, nothing was run. Read with: ROADMAP D44 (call-ups before 1.0, a playable national side in 1.x) and D72
(the 1965-66 era, four tiers, Argentina in T1), the gap analysis `futtoboru-private/modern-era/1965-66.html` (§3 rows
"World Cup 1966", "British Home Championship", §5 row 8 "National teams: call-ups only"), and the sibling designs
written alongside this one: [COMPETITIONS_V2](COMPETITIONS_V2.md) (group and knockout formats, which this page uses
and does not redefine), [WORLD_1965](WORLD_1965.md) (the tiers and the ~70 countries), [CONTINENTAL_CUPS](CONTINENTAL_CUPS.md),
[TRANSFERS_ABROAD](TRANSFERS_ABROAD.md), [ERA_RULES_1946_1966](ERA_RULES_1946_1966.md) (substitutes),
[MANAGER_CAREER](MANAGER_CAREER.md) (the manager role and its dates), [ECONOMY_1965](ECONOMY_1965.md),
[RESEARCH_PLAN_1965](RESEARCH_PLAN_1965.md); for bodies see [GOVERNING_BODIES](GOVERNING_BODIES.md).

Producer's direction: national teams in every era; the national side is a 1.x feature (D44); 1965-66 is the first
season with every ingredient, and Argentina is played as deep as England (D72 amendment). Gameplay > research (D72):
where a sourced fact is missing, a `placeholder` (D30/D65) lets the feature land.

Facts marked *(verify)* are from general reference and go to the research batches of §8 before any core edit.

## 1. What exists today (the starting point)

| Piece (path:line) | What it does | Limit this page removes |
|---|---|---|
| `engine/internationals/CallUps.java:33-41` | on an international day the selectors pick the best men of a nationality among the game's clubs; a letter 7 days before (`NOTICE_DAYS`, :47), away on the day, +3 reputation (:62) | the side never plays: no result, no caps, no squad, no selector, no manager; only men at the game's clubs exist |
| `CallUps.java:176-219` (`choose`) | score = ability + reputation (:231-238), `SCORE_MIN` 0.55, 11 men, at most 3 per club (`PER_CLUB`, :60); English gentleman-amateur bonus (:56); SFA ban for Anglos (:194-197) | one hard-coded rule set for 1888-92; no squad size, no reserves, no foreign-based men, no era selection policy |
| `CallUps.java:221-225` (`nationality`) | the country a man can play for = his birth country | no parentage/residence rules, no "one country for life" (FIFA 1960s rules *(verify)*) |
| `CallUps.java:92-104` (`from`) | reads every `international_match` record (date, home, away, venue, competition) | no score, no stage, no group, no kick-off, no tournament record |
| `gamedata/core/internationals/home_championship.json:1-358` | 24 Home Championship fixtures, 23 Feb 1889 (:4) to 2 Apr 1892 (:345); all `confidence: placeholder`, no results kept (D17) | stops in 1892; no friendlies, no World Cup, no South America |
| `engine/injuries/Availability.java:37, 120-123, 140-145` | reason `CALLED_UP`, for the match day only | a tournament keeps a man away for weeks (England squad together from early June 1966 *(verify)*); travel days are not counted |
| `engine/team/TeamSheets.java:332-333` | a called-up man on the sheet shows `CALLED_UP` | fine as is; the length of absence comes from Availability |
| `engine/FuttoboruGameEngine.java:984` | the daily step `internationals.callups` | stays; a new step plays the internationals of the day |
| `engine/simulation/InstantMatchEngine.java:62, 106` and `MatchFixture.java:40` | the instant result plays a `MatchFixture(Club home, Club away, ...)` | a national side is not a `Club`: §5.5 adds a stand-in |
| `data/Player.java:276-300` | call-up date, match id, active flag (optional in saves) | no caps, no international goals, no "last capped" |

So today: a capped man is marked away and gains standing. Everything below is new.

## 2. Who selects: committee, selector, national manager (by date and country)

The side is picked by whoever held the power on that date. One record per country, dated rows, sourced
(`gamedata/core/internationals/selection.json`, schema in §6):

| Mode | What happens in game | Typical holder |
|---|---|---|
| `committee` | a selection committee meets (the FA International Selection Committee; SFA selectors); picks by club-match form, standing and region; trainer only, no tactics | the British associations to the 1950s-60s; most early associations |
| `committee-manager` | a manager or coach advises, the committee still has the final say; tactics are the manager's | England 1946-62 (Walter Winterbottom with the committee *(verify)*); Scotland 1954-66 *(verify)* |
| `manager` | the national manager picks squad and side alone | England from Alf Ramsey (appointed Oct 1962, in post May 1963, full selection power *(verify)*); Argentina's AFA coach (Juan Carlos Lorenzo for 1966 *(verify)*) |
| `technical-commission` | a body appoints a coach per tournament, or a commission picks | South American associations at times, Brazil 1966 *(verify)*; Italy's joint commissioners *(verify)* |

The 1965-66 table to research (B-NAT-1, §8): England `manager` (Ramsey); Scotland part-time manager Jock Stein
1965, John Prentice 1966, SFA committee still choosing at times *(verify)*; Wales Dave Bowen part-time *(verify)*;
Northern Ireland Bertie Peacock *(verify)*; Argentina AFA coach, several changes 1964-66 (José María Minella,
Osvaldo Zubeldía, Lorenzo *(verify all)*). Countries without a row default to `manager` after 1950 and `committee`
before (placeholder, D30).

Link to [MANAGER_CAREER](MANAGER_CAREER.md): it owns the dated "first manager" fact per country for clubs (D72 Q2:
the role appears from the earliest date research sources it). This page owns the same fact for national sides; the
two tables share the person ids so a club manager who becomes national manager (Ramsey from Ipswich) is one Person.

In game the player sees the selecting body in the letter: "The FA selection committee has chosen..." before 1963,
"Mr Ramsey has named..." after. The why line (`CallUps.why`, :273) gains the selector's reason (form, a cup final, a
debut).

## 3. National squads for ~70 sides

### 3.1 Tiers (D72 Q1, see WORLD_1965 for the list)

| Tier | Where the men come from | Squad |
|---|---|---|
| T1 England, Scotland, (Wales, N. Ireland as Home nations inside the T1 world), Argentina | real men at the game's clubs (T1 pyramids) plus their men abroad (TRANSFERS_ABROAD: Italy-based Britons and Argentines) | chosen from the world each time; sourced 1965-66 pool of ~40 per country |
| T2 Italy, Spain, West Germany, France, Netherlands, Portugal | men at the T2 top flights (squads there) plus sourced stars abroad | chosen from the world; sourced pool for the six 1966 finalists among them |
| T3 rest of UEFA, CONMEBOL 9, Mexico | top-flight squads generated around sourced stars (WORLD_1965) | chosen from the world; sourced finalists' 22 (Brazil, Uruguay, USSR, Hungary, Bulgaria, Chile, Mexico, Switzerland) |
| T4 rest of FIFA (Africa, Asia, CONCACAF beyond Mexico, Oceania) | no clubs: a **standing squad** of 22-25 men owned by the national side | 1966 qualifiers (North Korea a finalist; Australia, the African entrants who withdrew *(verify)*); generated men where unsourced (D65) |

A T4 squad is a list of Persons with a `club` text only (a name, no Club object), ages, ratings and a strength. They
age and are renewed each season by the same rules as AI youth (new men from the generator, D65); sourced men when
research finds them.

### 3.2 Strength without clubs

Every side has `strength` (0..1) used by the instant result when no squad exists or for T4. Seeded from sourced
results (Elo-style rating from the 1946-65 results file, RESEARCH_PLAN_1965 B-NAT-3), then moved by results in game.
When a squad exists (T1-T3), strength = the chosen XI's ratings; the seed only covers missing men. Placeholder rule
(D30): a T4 side with no results gets 0.25-0.40 by confederation.

### 3.3 Squad size by competition and date

| Competition | Squad | Substitutes |
|---|---|---|
| World Cup 1966 | 22 named before the finals *(verify)* | none (ERA_RULES_1946_1966) |
| Home Championship 1965-66 | 11 + travelling reserves (12-16) | none in the championship *(verify)*; friendlies by agreement |
| Friendlies 1960s | 16-18 | by agreement of both associations (often 1-2, often the goalkeeper) *(verify)* |
| South American Championship | 22 *(verify)* | allowed from the 1950s *(verify)* |
| 1888-1939 internationals | 11 + 1-2 reserves | none |

Substitutes are read from ERA_RULES (country + competition), never hard-coded here.

## 4. Competitions and fixtures

All formats come from [COMPETITIONS_V2](COMPETITIONS_V2.md) (round robin, groups of four, knockout, replay, play-off
on neutral ground, drawing of lots). This page only lists which competitions national sides play and their data.

### 4.1 1965-66 and the summer after (the target)

| Competition | Dates | Format | Facts *(verify all)* |
|---|---|---|---|
| World Cup 1966 qualifying | 1964-65 to late 1965 | groups by confederation, play-offs on neutral ground | ~70 entries; the African entrants withdrew over the single place shared with Asia/Oceania; North Korea qualified after beating Australia twice in Phnom Penh; a few play-offs fall in autumn 1965 (Bulgaria v Belgium in Florence, Dec 1965) |
| World Cup 1966, England | 11-30 July 1966 | 16 finalists, 4 groups of 4 (two points a win, goal average), quarter-finals, semi-finals, third place, final; no substitutes; extra time then lots/replay in the knockout *(verify)* | Group 1 England, Uruguay, Mexico, France; Group 2 West Germany, Argentina, Spain, Switzerland; Group 3 Portugal, Hungary, Brazil, Bulgaria; Group 4 USSR, North Korea, Italy, Chile; grounds Wembley, White City, Villa Park, Hillsborough, Old Trafford, Goodison Park, Ayresome Park, Roker Park; final England 4-2 West Germany a.e.t. |
| British Home Championship 1965-66 | Oct 1965 - Apr 1966 | round robin, 4 sides, 2 points a win, shared title on level points | England v Scotland at Hampden, 2 Apr 1966, 4-3 to England; England champions |
| Friendlies | through the season and the 1966 pre-tournament tour | single matches | England's Scandinavia and Poland tour, June-July 1966 |
| European Nations' Cup 1968 qualifying | from autumn 1966 | 8 groups; the 1966-67 and 1967-68 Home Championships are Group 8; quarter-finals over two legs; finals in Italy, June 1968 | Scotland beat England 3-2 at Wembley, 15 Apr 1967 |
| South American Championship | none in 1965-66; 1967 in Montevideo (Jan-Feb 1967, round robin, Uruguay champions, Argentina second) | round robin | 1963 in Bolivia came before; extraordinary/irregular editions to be listed |
| Copa Lipton and Copa Newton (Argentina v Uruguay) | irregular dates in the 1960s | single match or two legs | dates and results in B-NAT-2 |
| Taça das Nações 1964 (Brazil) | June 1964 | round robin of 4 | Argentina won; history only |

### 4.2 Every era

| Era | National-side competitions | Data |
|---|---|---|
| 1872-1914 | England v Scotland from 1872; Home Championship from 1883-84; Copa Lipton from 1905, Copa Newton from 1906 (Argentina v Uruguay); first continental friendlies | `home_championship.json` grows past 1892 per pack; R-21 has the 15 Aug 1905 Copa Lipton 0-0 with XIs (`docs/data/staging/RESEARCH_R_21.md:21`) |
| 1916-1939 | South American Championship from 1916; Olympic tournaments 1920-28; World Cups 1930, 1934, 1938; Central European International Cup from 1927 *(verify)* | R-113 lists Copa Newton/Lipton finals 1926-29 (`RESEARCH_R_113.md:43`), R-135 the 1942 editions (`RESEARCH_R_135.md:37`) |
| 1946-1965 | Home Championships (1950 and 1954 doubling as WC qualifiers); World Cups 1950-62; European Nations' Cup 1960, 1964 | results only (D72 Q5: history, no full squads) |

Each pack (D56) carries the internationals of its season; the call-up feature works the same in every era.

## 5. Gameplay

### 5.1 Club and country clashes, call-up costs

- A call-up keeps a man away for the **days the association names** (`assemble`, `release` on the fixture), not
  only the match day: Home Championship 1-3 days (travel); a summer tournament for weeks; a South American trip
  longer. Availability adds a dated window (replaces the one-day `CALLED_UP` rule, `Availability.java:120`).
- Clubs had no right to refuse in Britain by the 1960s, but League matches were played on international Saturdays
  (only the Home Championship v Scotland sometimes moved fixtures) *(verify)*. Rule data: per association and date,
  `clubMustRelease` and `leagueStops` (true/false).
- `PER_CLUB` (:60) becomes a per-era value; the 3-man limit stays for 1888-92.
- Cost to the club: the lost man on match day, an injury risk with his country (injury comes back to the club with
  a letter), fatigue for the next Saturday. Compensation: none in Britain then *(verify)*; an insurance/fee line goes
  into ECONOMY_1965 only if research finds one.
- The player's lever: as secretary/manager he may **ask the selectors to spare a man** (a cup tie, a relegation
  fight). The request costs standing with the association (GOVERNING_BODIES §4 offices) and works more often with a
  committee than with Ramsey-era managers. Placeholder chances (D30).
- Foreign-based men (Italy's oriundi rules, Britons at Italian clubs, Argentines abroad): the selecting body decides
  if they are eligible; Argentina used home-based men in 1966 *(verify)*; data field `picksAbroad` by date.

### 5.2 Capped men: fame and value

- New on Player (optional in saves): `caps`, `intGoals`, `firstCap`, `lastCap`, by country. Sourced caps before the
  start are part of the start pack (RESEARCH_PLAN_1965).
- Each appearance: reputation as today (+3), plus a first-cap bonus; a World Cup winner's medal is a fame event (news,
  standing for life).
- Value: the transfer AI (TRANSFERS_ABROAD) reads caps as a fame factor in asking price and in foreign clubs'
  interest (World Cup stars sought by Italian and Spanish clubs after July). Wages ask more after a call-up (ECONOMY_1965,
  contracts).
- Match fees for internationals (paid by the association, not the club; FA paid £60 a cap in 1966 *(verify)*) go to
  the man, a news line only.

### 5.3 Results via the instant result

Every international is played by the instant result (`InstantMatchEngine.play`, :106), never the full match engine in
1.0. Inputs: the chosen XI's ratings (or strength for T4), home advantage, tournament neutral grounds, substitutes
from ERA_RULES. The result goes to the history store (§5.6) and the news. The match engine (ECS) is reserved for the
national-manager career (§5.4).

### 5.4 Optional national-manager career (later, 1.x)

From D44 (2): a separate mode or a job offer inside the club career (MANAGER_CAREER owns the job market). The player
picks the squad, the side and the tactics; the board is the association; aims per tournament (qualify, reach the
quarter-final); in `committee` eras the player is the trainer and can only advise. No club to run: the calendar is
fixtures plus scouting club matches. Not in the first cards.

### 5.5 Engine stand-in: a national side as a team

`MatchFixture` takes two `Club`s (`MatchFixture.java:40`). Recommended: a `NationalSide` that builds a transient
`Club` (id `nat-<country>`, the chosen XI as players, no finances, never saved as a club) so the instant result,
team sheets and news work unchanged. The men stay members of their real clubs; the stand-in only references them.

### 5.6 History records

Kept as data, saved per world: every international (date, sides, venue, score, scorers, competition, stage), caps by
man, the honours of each side (World Cup, Home Championship shared titles, Copa América, Copa Lipton/Newton), records
(most caps, top scorer, biggest win). The 1872-1965 sourced results seed it (results only, D72 Q5); a diverged world
(WORLD_DIVERGENCE) writes its own after the start.

## 6. Data shape (proposal)

- `internationals/<competition>.json`: the `international_match` record keeps today's five fields (`CallUps.from`,
  :92) and adds `kickOff`, `stage`, `group`, `assemble`, `release`, `neutral`, `score` (history only, D17: no result
  for future fixtures of the start season), `sources`, `confidence`.
- `internationals/competitions.json`: tournaments as COMPETITIONS_V2 records (format, groups, tie-breaks).
- `internationals/selection.json`: `{country, from, until, mode, person, clubMustRelease, leagueStops, picksAbroad,
  sources, confidence}`.
- `internationals/sides.json`: `{country, tier, strength, colours, home grounds, standingSquad[] for T4}`.
- Ids: `wc-1966-g1-england-v-uruguay` style, no placeholder years (STAGING_SCHEMA_PROPOSALS).

## 7. Build cards (~45 min each, dependency order)

| # | Card | Needs | What |
|---|---|---|---|
| NAT-01 | data shape | - | the four files of §6 with a loader; `home_championship.json` unchanged and still read; schema test |
| NAT-02 | multi-day call-up | NAT-01 | `assemble`/`release` window in Availability and CallUps; the day rule kept as the default |
| NAT-03 | selection by era | NAT-01 | `selection.json` drives committee/manager mode; letter text per mode; `PER_CLUB`, amateur bonus, SFA ban move to data |
| NAT-04 | squad then XI | NAT-03 | squad of N (§3.3), XI from it; reserves stay with the squad |
| NAT-05 | NationalSide stand-in | NAT-04 | transient Club for the instant result (§5.5); test that no club is saved |
| NAT-06 | play internationals | NAT-05 | daily step after `internationals.callups` plays today's fixtures by the instant result; news line |
| NAT-07 | caps and fame | NAT-06 | Player caps fields (optional in saves), reputation, first-cap bonus |
| NAT-08 | T4 standing squads and strength | NAT-01 | `sides.json` standing squads, strength seed; instant result with strength for missing men |
| NAT-09 | history store | NAT-06 | results, caps, honours; history screen (one table per side) |
| NAT-10 | Home Championship as a table | NAT-06 | round robin standings with shared titles; works for 1888-92 data too |
| NAT-11 | World Cup 1966 qualifying (history) + finals | NAT-10, COMPETITIONS_V2 groups | the 16 finalists, groups, knockout, no substitutes; summer break in the club calendar |
| NAT-12 | Argentina at England depth | NAT-03, NAT-06 | AFA selection rows, Copa Lipton/Newton, the 1967 South American Championship, the 1966 quarter-final as history and as a fixture of the start world |
| NAT-13 | ENC 1968 qualifying | NAT-10 | Home Championships 1966-67/1967-68 as Group 8; other groups AI |
| NAT-14 | club/country levers | NAT-02 | "ask to spare a man", injury-with-country letter, fatigue |
| NAT-15 | value from caps | NAT-07, TRANSFERS_ABROAD | caps in asking price and foreign interest |
| NAT-16 | national-manager career | NAT-11, MANAGER_CAREER | later 1.x, own design pass first |

## 8. Research batches (to RESEARCH_PLAN_1965, not done here)

- B-NAT-1: who selected, by country and date (England, Scotland, Wales, N. Ireland, Argentina first; then the 16
  finalists of 1966).
- B-NAT-2: Argentina's internationals 1946-67 with XIs where albicelestes prints them, Copa Lipton/Newton dates,
  the 1966 squad and the quarter-final (23 July 1966, Wembley, 1-0 to England, Rattín sent off *(verify)*).
- B-NAT-3: results 1946-65 for every side of the ~70 (strength seed); RSSSF.
- B-NAT-4: 1966 squads of the 16 finalists (22 each) and the Home nations' 1965-66 caps.
- B-NAT-5: release rules and match fees (FA, SFA, AFA) in the 1960s.

## 9. Open questions (recommended answer first)

**Decided (D73, producer 2026-12-06):** all seven as recommended.


1. **When is NAT-06 (internationals played) in the build?** Recommended: with the 1965 engine generalisation (D72
   Q6), before the national-manager career; call-ups alone stay for 1.0 (D44).
2. **Does a T4 side need named men?** Recommended: yes, generated names (D65) for a 22-man standing squad, sourced
   where research finds them; otherwise the World Cup news has no scorers.
3. **Can the player refuse a call-up?** Recommended: no flat refusal in Britain 1965 (historical), only "ask to spare"
   (§5.1); a world setting (WORLD_SETTINGS) may allow it.
4. **Do the 1965-66 qualifiers already played before the start count as history?** Recommended: yes, the start pack
   holds them with scores; only the late play-offs after the start date are played.
5. **Does the World Cup run in the summer break with the player watching only?** Recommended: yes in the club career
   (results by day, news, his men away), with an option to follow England's matches by the instant result screen.
6. **Wales and Northern Ireland: Home nations inside T1 or T3?** Recommended: T1 for selection (their men are in the
   English and Scottish pyramids), no national league of their own (WORLD_1965).
7. **Eligibility rules (birth vs parentage vs residence, one country for life):** Recommended: birth country as
   today, plus a sourced exceptions list (oriundi, Anglo-Argentines); full FIFA rules later.
