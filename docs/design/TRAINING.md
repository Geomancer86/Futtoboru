# Training: design for the full system (BOOK3PRO, 2026-11-28)

Design only; build later in slices (§8). G-09 (develop 94a57b54) shipped the base: 5 activities, 3 intensities,
one era plan, 2 kinds of week away, condition 0-100, trainer scale, drift toward trained attributes
(`engine/training/`, `gamedata/core/training/`). This doc turns that into **player choices with trade-offs**,
all **data-driven** (nothing hard-coded, everything per era), historically grounded.
Facts cite `docs/data/history/RECRUITMENT_1888-1900.md` §6 (finding 6.3, 6.6, sources [1][34][38]);
anything else is marked **estimate** or **gap** and must be sourced or tuned before release.

## 1. Principles
1. **Every choice costs something:** money, condition, injury risk, morale, time, the trainer's attention or the
   committee's patience. No dominant option; the right plan depends on fixtures, squad, weather and money.
2. **Era first:** 1888 training is walking, sprinting, skipping, running, rub-downs, baths, little ball work,
   special weeks away before cup ties (6.3, 6.6). Ball practice and tactics grow later; options unlock by date
   (`EraProfile.at(date)`), never all at once.
3. **Data, not code:** activities, drills, intensities, venues, stays, diets and their effects are records in
   `gamedata/core/training/` with `from`/`until` dates and a source or `estimate` mark. New options = new data.
4. **Hidden but readable:** effects are not shown as numbers by default; the trainer reports in period words
   (R-04 perception: his skill sets how accurate the report is). A numeric toggle as elsewhere (D28 Q5).
5. **Deterministic:** every roll through `RandomSource.fork("training:<club>:<date>")`.

## 2. The choices (per club, per week; the player sets them, AI picks by profile)
| Choice | Options (data) | Gains | Costs / risks |
|---|---|---|---|
| **Weekly schedule** | per day: one or two sessions from the activity list, or rest | targeted attributes, condition | fatigue builds without rest days; Saturday match needs a light Friday |
| **Intensity** per session | light / normal / hard (+ later "severe" for cup weeks) | faster gains at hard | condition drop, injury risk ↑, morale ↓ if kept hard for weeks |
| **Activities** | walking (8-10 miles, 6.6), sprints, mile runs, skipping, clubs and dumb-bells (Needham 1901, 6.6), ball practice, practice match, rest | stamina / pace / strength / technique | ball practice little used in 1888 (era cap on its share); long walks cost a day |
| **Drills** (sub-choices of an activity) | sprint distance (60/100/150 yds), dribbling against a man, shooting at the posts, heading, keeper handling, throw-ins (later) | narrow, specific attribute | each drill has a fatigue cost and a small injury risk (heading, tackling practice higher) |
| **Group or individual** | whole squad / by line / named men | individual plans fix a weakness | trainer's attention is split: each extra group lowers his effect (trainer capacity, estimate) |
| **Practice matches** | first XI v reserves, weekday evening (Everton practice ground 1888, 6.6) | match sharpness, exposure for R-04 perception, trial for candidates (R-06) | real injury risk; public may watch (crowd, small gate from 1889, D28 Q7) |
| **Rub-down and baths** | rub-down after practice (6.3), baths "according to condition" (1899, 6.3); Turkish/brine baths = **gap** | recovery ↑, minor injuries heal faster | trainer time; baths cost money (estimate) |
| **Diet and rules** | plain diet, beer allowance or temperance, bed by 10 (Villa 1887, 6.6) | condition, discipline | morale ↓ with strict rules for some men; cost of club meals (estimate) |
| **Special week away** | venue (country inn, seaside, spa), length (3-7 days), when (before a cup tie or a hard run) | condition ↑, team spirit ↑, a "new" side for the tie | money (inn + travel + lost wages for working men), men away from jobs (amateurs may refuse), injury risk if hard, committee approval above a cost band (G-05) |
| **Pre-season** | start date and length (Needham: a month before, 6.6), content | season-start condition | wages from the start date; summer-pay contracts (G-04) |
| **Rest and leave** | rest days, a free week after a cup run | recovers condition and morale | fitness slips if overdone |

## 3. Venues and stays (data `training/venues.json`, `training/stays.json`)
- **Own ground** (free, available unless let), **practice ground** (Everton Belmont Road 1888, 6.6; rent estimate),
  **public roads and moors** (walks: free, weather-dependent), **hired field** (cost, distance).
- **Stays:** country inn (Villa at Holt Fleet 1887, 6.6), seaside hotel (Liverpool at St Anne's 1899, 6.6), spa town
  (**gap**). Each: cost per man per day, travel cost and days, quality (food, beds), distractions (seaside: morale ↑,
  discipline ↓), weather exposure by month, capacity. Booking ahead is cheaper; late booking may fail (full).
- **Hotel quality tiers** (plain / good / first-class; estimates): better = condition and spirit ↑, cost ↑, committee
  vote more likely.

## 4. Effects model (extends G-09)
- **Condition** (0-100, have): daily decay, match cost, recovery by rest/rub-down/baths; hard work lowers it short-term
  and raises the ceiling long-term (fitness, a hidden per-man value, new).
- **Fatigue** (new, hidden): accumulates with consecutive hard days; above a threshold injury risk and drift loss rise.
- **Attribute drift** (have): the trained share goes to targeted attributes, scaled by trainer skill, age (older men
  gain less, lose more when overtrained), and a per-man **trainability** (hidden, seeded).
- **Injury risk** (G-02): per session = activity base × intensity × fatigue × weather × ground; contact drills higher.
- **Morale and spirit** (new, small): variety, rest, a good stay ↑; endless hard walks, strict rules for some men ↓.
- **Sharpness** (new): practice matches raise it for the next match, decays in days.
- **Weather and ground** (D19 Q8 seeded weather): frost cancels ball work, mud raises injury and fatigue, heat raises
  fatigue; the trainer may switch to indoor work (clubs, dumb-bells) if the era allows.

## 5. People
- **Trainer** (R-09, have): skill (gains), capacity (how many groups), specialities (sprint, walking, rub-down, keeper,
  from his background: ex-sprinter/pedestrian, 6.3), reliability. Reports in period words with R-04 accuracy.
- **Captain** teaches on the field (Ramsay taught dribbling, 6.4): a captain-led ball session adds technique.
- **Committee men** went on the walks (6.1): they see the men there (R-04 exposure), and approve stay costs (G-05).
- **Players:** working men have jobs: weekday daytime sessions cost them wages or are impossible; evening practice
  only (era). Professionals train by day. This makes amateur/pro squads plan differently (key trade-off).

## 6. Era timeline (data `from`/`until`)
1888: walking, sprints, skipping, runs, little ball work, rub-downs, cup weeks away. 1890s: practice grounds spread,
more ball practice, baths, seaside weeks (1899). 1900s: clubs and dumb-bells (Needham 1901), gymnasiums (**gap**),
trainers as specialists. Later decades: tactics boards, coaching (future seasons as releases). Every option has
`from` and `until`; the Training screen shows only what exists on the date, with an inbox note when something new
appears (G-11 era events).

## 7. UI and AI
- **Training screen:** week grid (days × sessions) with drag-in activities; intensity per cell; groups; a "plan
  template" picker (era default, cup week, recovery week, pre-season) the player can save as his own; cost and risk
  summary in words ("a hard week; Saturday's side will feel it"); the trainer's weekly report.
- **Stay booking dialog:** venue, dates, men, quality tier, cost, committee vote if above band.
- **AI:** each club has a training profile (seeded from club size, money, trainer, results); adapts to fixtures
  (lighter before matches, cup week by money and chance). Same rules as the player (D31).
- **Bot:** PlayerBot gets strategy variants (light, balanced, hard) so autotests compare outcomes and catch
  dominant strategies.

## 8. Slices (later, one at a time)
| Slice | Content |
|---|---|
| TR-1 | Data model: drills, venues, stays, quality tiers, diet/rules, `from`/`until`; validator + pytest |
| TR-2 | Week grid with two sessions/day, groups, templates; trainer capacity |
| TR-3 | Fatigue, fitness ceiling, trainability, sharpness; weather and ground effects |
| TR-4 | Stays and booking (costs, travel, availability, committee vote), amateurs' work constraints |
| TR-5 | Morale/spirit hooks; captain-led sessions; committee on walks (R-04 exposure) |
| TR-6 | AI profiles + bot strategy variants; balance report (no dominant plan) |
| TR-7 | Era unlocks through the decades + inbox notes (G-11) |
| TR-8 | Research: sourced costs (inns, travel), baths, gymnasiums, trainer wages, weekday practice norms (gaps above) |

## 9. Open questions (to ask as pick-lists when TR-1 starts)
1. Two sessions a day in 1888 or one? 2. Do working-men squads lose weekday sessions entirely or pay wages?
3. Show fatigue/fitness as words only, or a numeric toggle? 4. Should stays need a committee vote always or only
above a band? 5. How strong may training be versus match results (cap the effect so selection still matters most)?
