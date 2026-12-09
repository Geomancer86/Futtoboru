# Argentina 1893 as a playable start (ARG-PLAY)

D43 (1.1 Argentina 1893, calendar-year season), D58 (multi-country rails), D61 (pack gates, L2 = New Game start).
Producer, 5 Dec: "Argentina playable pack soon". Pack: `gamedata/season-1893/` (PACK-AR93); the same league runs
AI-only in other careers (ARG-AI, `engine/foreign/ForeignLeagues`, `foreign/argentina.csv`).

## 1. What a New Game "Argentina 1893" needs

| Part | Today (5 Dec, after ARG-PLAY-1) | Needed for L2 |
|---|---|---|
| Offered in New Game | Yes: `pack.json` `startSeasons: ["1893"]`, 9th card on the season step (`NewCareerScreenLayoutTest`, `StartSeason1893ArgentinaTests`) | the card's "why" line says "calendar year, January to December" |
| Calendar-year league | Yes (MC-03): `countryCalendars` `inverted: true`, `rollover: 01-01`, league opens on or after Sun 23 Apr, closes by 20 Aug; the 1894 edition is drawn at New Year | — |
| Calendar-year engagements | **ARG-PLAY-1**: `ContractCalendar` runs on the calendar year when the start season's first country is calendar-year (`DatabaseLoader.useContractYear`): season 1893 ends 31 Dec 1893, retained list 17 Dec, rollover 1 Jan, close season = months outside the league (Sep-Mar). England careers: unchanged (default) | the other date rules below |
| Authority | **ARG-PLAY-3**: `argentine-association-football-league` (21 Feb 1893, `amateurUntil` 1931) and the 1891 league in `authorities.json`, body `aafl` in `era/bodies.json`, the league's `authority` ref | Authority screen shows it (check in the playtest) |
| League | 5 clubs, plain double round robin (accepted simplification in `season.json` notes) | — (G3 accepts it with the note) |
| Clubs, squads | 5 clubs, 5 grounds, 67 people; squads filled to 11 by generated fill (D65) | squads ≥ 16 from research (R-16 lane), positions (F3) |
| Money | English 1892-93 bands and economies carried over as placeholder, in pounds (`contracts.json` note) | decision: pesos (m$n, paper peso) or pounds. Clubs were British-run and kept accounts in pesos; recommend pesos as display currency with a fixed era rate, same engine numbers (card ARG-PLAY-4) |
| The secretary's role | Same as England: club secretary of a British community club in Buenos Aires | Buenos Aires flavour: letters from the AAFL secretary, railway-company employers (BA & Rosario Railway), English High School masters; no gate money culture yet (amateur league) |
| Language | `text/es/history.json` exists; game text follows the player's language setting | D71 Q7 (ARG-PLAY-5, done): English by default (period-true British clubs and press), Spanish through the normal language setting; nothing switches the language for a country (guard in `ArgentinePressAndOfficialsTests`) |
| Rules | English laws by date (penalty 1891 etc.) | AAFL followed FA laws: inherit England's rules by date (written reason in the manifest, G3) |

## 2. Gap list against the D61 gates at L2 (start)

- **G0 scope**: manifest for `season-1893` (8 layers) not written. Gameplay item required: "calendar-year engagements" (ARG-PLAY-1) counts.
- **G1 completeness**: authority missing; squads below 16 real men; no cup (none existed in 1893, written reason); officials pool and press papers added by ARG-PLAY-5 (placeholder voices and names).
- **G2 accuracy & sources**: league, clubs and table sourced (RSSSF, Wikipedia); money is placeholder (D30); people mostly generated.
- **G3 rules & realism**: done by ARG-PLAY-3: strict amateurism is the body's rule (`engine/era/Amateurism`): no wages (band professional share 0), no fees, no retain and transfer, no paid terms for an AAFL club; England unchanged.
- **G4 build & stability**: engine still assumes Aug-May in places that do not read `ContractCalendar` (list below).
- **G5 fun & playtest**: no playtest of an Argentine career yet.
- **G6 release**: not started.

Engine places still on the English year (found by ARG-PLAY-1; card ARG-PLAY-2): season windows "from 1 August/July/September" in
`MidSeasonRelease`, `RetainedAdvice`, `DressingRoom`, `Spirits`, `MatchRatings`, `PlayerMatchStats`, `WeeklyPaper`,
`PressureLedger`, `Stances`, `TacticContext`, `TrainingTuning`, `VicesTuning`, `CraftLearning`, `Travel`, `Tours` (1 May),
`TrainerHiring` (1 May review), `GroundWorks` (May-Aug works), `CandidatePools.inSeason` (Sep-Apr), `CommitteeManager`
(month to wait), `BudgetManager`/`ClubBooks` season keys (`SeasonCalendar.startYearOf` England reckoning), and the load-time
keys of wage bands and economies (`DatabaseLoader.loadSeasons` keys Argentina 1893 as 1892, the same key as 1892-93).
A mixed career (an English club picked in an Argentine start, or a move abroad) follows the start season's calendar.

## 3. Cards

- **ARG-PLAY-1** (done): this note; calendar-year engagements; tests `CalendarYearContractsTests`, `ArgentinaCalendarYearCareerTests`.
- **ARG-PLAY-2**: the season windows above read one helper (`ContractCalendar.seasonOf` / a `SeasonWindow`), England byte-identical.
- **ARG-PLAY-2b**: `SeasonCalendar.startYearOf`/`playedSeasonOf`/`forDate` without a country follow the career's calendar
  (`ContractCalendar.country()`); cups and data keys keep England's reckoning (`forCupDate`, `defaultStartYearOf`).
  Calendar-year seasons key their wage bands/economies by their own year ("1893") in a separate map, so they no
  longer overwrite England's 1892-93 bands. Climate (`engine/temporal/Climate`, `countries.json` `southernHemisphere`):
  weather, frost, turf upkeep and winter wording follow the hemisphere (Argentina's winter Jun-Aug). Kit labels "1893".
- **ARG-PLAY-3** (done): AAFL authority + body + league ref; strict amateurism by authority (`Amateurism`); the "amateurismo marrón" lever (`AmateurismoMarron`, Candidates screen block + warning letter, seeded AAFL inquiry: fine, points, ban; paper hints; AI both sides). Tests `AmateurismTests`, `AmateurismoMarronTests`, `MarronPaperTests`, `MarronCardTest`.
- **ARG-PLAY-4**: money: pesos display decision (producer question), Argentine bands/economy (placeholder until research).
- **ARG-PLAY-5** (done): New Game card line (`newcareer_season_desc_1893`: the AAFL, British clubs, amateur); English by default (D71 Q7); the press of a country is data (`press/papers.json` `country`: The Standard 1861 and the Buenos Aires Herald 1876, sourced names, placeholder voices); AAFL officials from `officials/argentina.json` (British community names, placeholder), AI fixtures alike. Tests `ArgentinePressAndOfficialsTests`, `CommitteeScreenPressTest`, `NewCareerScreenLayoutTest`.
- **ARG-PLAY-6**: pack manifest + `--pack-ready 1893` to L2; research lane for squads ≥ 16 and press/officials.
- **ARG-PLAY-7** (D71 Q1): New Game offers Argentina 1891 (`gamedata/season-1891`, built by `build_start_pack.py --season 1891` from staging `seasons/1891`): competition `argentine-first-league` under the 1891 body, its five clubs (R-16 men + generated fill to 16, D65), amateur band. The body is dissolved (authorities.json), so on 1 Jan 1892 the league lapses (`AuthorityManager`, letter `league_dissolved_*`) and 1892 is friendlies only; `argentine-primera-division` gains `founded` 21 Feb 1893 + `founders`, so `LeagueFoundingDay` founds it in an Argentine career, its founders entering with their 1893 pack squads (`DatabaseLoader.loadFoundersFromFirstSeason`). A founded league of a calendar-year country is founded only in a career on that calendar (England careers never build it). Test `StartSeason1891ArgentinaTests`.
- **ARG-PLAY-8** (ARG-PRE part 1, D71 Q1/Q2/Q5): New Game offers Argentina 1890, before any league (`gamedata/season-1890`, built by `build_start_pack.py --season 1890` from staging `seasons/1890`): the two clubs R-16 stages as founded in 1890 (St. Andrew's, Old Caledonians; their 1891 men stand for 1890, placeholder D30) play friendlies, strictly amateur (no league yet: the country's amateur body governs, `Amateurism.bodyOf`), the under-the-table lever open to every club. `argentine-first-league` gains `founded` 7 March 1891 (R-16 staged 1891 history) + its five `founders`, so `LeagueFoundingDay` founds it on its day; the three members whose founding is unsourced enter with it from their 1891 squads; a league whose body is dissolved by the day is never founded (`LeagueFoundingDay.dissolvedBy`: an 1893 start skips it). Jump ahead (`engine/holiday/Milestones`, `CommitteeHoliday.Until.MILESTONE`): the holiday dialog offers "Jump ahead to the next milestone" (a league of the club's country founded by its data, else the club's next League match), ticked first, the committee running the club. Tests `StartSeason1890ArgentinaTests`, `CommitteeHolidayDialogLayoutTest`, `NewCareerScreenLayoutTest`.
- **ARG-PLAY-8b** (ARG-PRE part 2, waits on research of 1867-90): earlier starts (Buenos Aires F.C. of the Hogg brothers 1867, Rosario Athletic 1867, the English High School 1884) once staged with sourced line-ups; found or join a club (D71 Q2) rather than pick one; challenge matches, signings from schools/railways/British firms and tours to Rosario/Montevideo as pre-league events; a digest letter shaped for the jump (milestone named in "While you were away"); English-pool names for the 1890 fillers (the builder drew the Argentine pool for 4 men); pack manifest + `pack_gate.py 1890 --level L2`.
