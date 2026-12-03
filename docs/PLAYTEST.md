# Playtest script: 1888-89 in four sittings, seasons 2-4 in four more (PT-01, PT-02, D36)

A 0.x.0 release needs this script played by hand (D36-1): it is the third net, after the fast tier and the daily
verdict. Targets are in [VISION.md](VISION.md): first kick-off within 15 minutes of a new career, a game week in
2-5 minutes with 3-6 real decisions, a season in about four sittings of 30 minutes (this script allows 30-60 while
it still finds bugs). Play as a person would: read the letters, do not hurry. Steps say what to do (screen, then button), what you should see (**Pass**) and
when to tell us (**Report if**). Screen and button names are the English (UK) labels. The left menu has: Home,
Inbox, Squad, Schedule, Calendar, Match History, Competitions, History, Club Info, Finances, Committee, Training,
Candidates (a club secretary sees these; Job Board and the like only show with no club).

## Start the build
1. Build once: `./mvnw -B -DskipTests package` (PowerShell: `.\mvnw.cmd ...`). Or take the `playable-latest` jar from Jenkins.
2. Run: `java -Dfuttoboru.seed=1888 -jar futtoboru-desktop/target/futtoboru-desktop-<version>-jar-with-dependencies.jar`
   (for example `0.6.2-SNAPSHOT`; use the newest file in that folder).
3. The seed makes the draws, injuries and results repeat. Without it every New Game gets a fresh seed. Use 1888
   for sittings 1-4 so two people can compare; a second run without it is welcome too.
4. **Pass:** the main menu shows New Game, Load Game, Settings, Quit. **Report if:** the window does not open or the menu is wrong.
5. Save by hand at the end of each sitting (Save Game, name `sitting1`, `sitting2`, ...) and load it at the start of the next.

## What to time and note, every sitting
Keep a clock (phone is fine). Write down:
- **First kick-off** (sitting 1): minutes from pressing New Game to pressing Play match on your first match. Target 15.
- **Game-week minutes** (sittings 1-4): for three ordinary weeks in season (Monday to Sunday), minutes spent and the
  number of real decisions (a choice that could go two ways: sheet, wage, advert, friendly, training; not "read and close").
  Target 2-5 minutes and 3-6 decisions.
- **Longest run of Continue presses with nothing to decide** (count, then stop counting at 20).
- **Notes:** where you got stuck; what you wanted to do and could not; what bored you; whether you knew *why* a result,
  a refusal or the committee's mood happened.
LP-01's lines in `target/autotest/<scenario>.md` give the bot's numbers for the same weeks; compare them, they do not replace your clock.

## Sitting 1: new club, first day, first matches (1 Apr - mid Sep 1888)
**Goal:** reach a first kick-off inside 15 minutes and understand what the season asks. The game starts on 1 April 1888;
the first League Saturday is 8 Sep, so use Continue to event and the pre-season letters (FS-01).
| # | Do | Pass | Report if |
|---|---|---|---|
| 1.1 | Main menu > New Game. Pick a League club from the club list, then Start Game. | The club picker shows a ground picture per club; the game opens on Home. | The picker is empty, a picture is missing, or Start Game does nothing. |
| 1.2 | Home: read it. | Next fixture, league position, messages, balance, last result are shown; you are the club secretary. | A panel is blank or shows a wrong club. |
| 1.3 | Inbox: open the first-day letters (committee, League and fixture list). | The committee writes to you; letters name real dates. A letter with an action button opens its screen. | A letter has no text, repeats, or its button opens the wrong screen. |
| 1.4 | Committee. | Committee members with roles, "Confidence in the secretary", and "Expectations" (league place, balance, cup). | No expectations, or they do not match the club's size. |
| 1.5 | Squad: read the list, open one man (his page). | Name, age, position, attributes, wage and contract end; no empty or broken rows. | A man has no position, or the page is blank. |
| 1.6 | Squad > Team Sheet (or Schedule, then a match, then Team sheet). Pick Shape, Style, Captain; try Auto-pick; leave one place empty. | 11 places; a note "Only N of 11 places filled" when short; out-of-position men are flagged. | The sheet loses your choice, or a man plays twice. |
| 1.7 | Training: change a day, set the intensity, press Set this week. | Sunday is rest; match days have none; the choice is still there when you come back. | The plan resets, or Sunday can be set. |
| 1.8 | Schedule: pick a day at least two days ahead, Ground, Opponents, Send the Invitation. | "Invitation sent"; the other club answers by letter next day (accepted or a reason). | No answer ever comes, or the day is allowed too soon. |
| 1.9 | Calendar: look at the month grid. | League Saturdays, friendlies and the cup dates are marked. | A fixture shows on the wrong day. |
| 1.10 | Press Continue until a match day. Use Continue to event once. | The game stops on a match day, an action letter, or a draw; Stop works. | It runs past a match, or never stops. |
| 1.11 | Match Preview: check the sheet, press Play match. Read Match Result. | A score, scorers and a report headline; the result is in Inbox and Match History. | The two scores differ between screens, or the result is missing. |
| 1.12 | Play the first friendlies and the first 2-3 League matches. Then Competitions > League. | The table counts League matches only; played, points and goal figures add up. | A table total is wrong, or a friendly counts. |
| 1.13 | Save Game (`sitting1`), Quit to Menu, Load Game, pick it. | Same date, table, inbox, sheet, plan and balance as before. | Anything differs, or the load fails. |

## Sitting 2: autumn (Sep - Dec 1888)
**Goal:** a normal game week, day after day: letters, recruitment, money, the cup draw.
| # | Do | Pass | Report if |
|---|---|---|---|
| 2.1 | Load `sitting1`. Continue through October, reading each match report. | Matches have varied scores and reports; a knock shows in Squad as "Inj. Nd". | Many 0-0 or double-figure scores, or an injured man still plays. |
| 2.2 | Squad: an injured man; open Team Sheet. | He is flagged; the sheet cannot field a man who is out. | You can field him, or he is hidden without a note. |
| 2.3 | Candidates: pick a Region, read the list, press Add on two men. | Men with origin, position, "Plays for"; Add moves them to the Shortlist. | The list is empty for a region, or Add does nothing. |
| 2.4 | Candidates > Shortlist: place an advert if a paper is listed, then Remove one man. | "Place the advert" shows its price and later replies come by letter. | The advert costs nothing or never answers. |
| 2.5 | Inbox: answer any offer or trial letter; sign a man if one is offered. | He joins the Squad; unregistered men show "Reg. Nd" until they may play. | A signed man is missing, or plays before registration ends. |
| 2.6 | Finances: read Income, Expenditure, Wage Bill, friendly guarantees. | Gate income only for home matches; weekly expenses; balance matches Home. | The balance on Home and Finances differ, or a gate is booked twice. |
| 2.7 | Competitions > FA Cup. Watch for the qualifying rounds from 6 Oct. | The cup opens; ties and dates are listed. | Your club is missing from a draw it should be in. |
| 2.8 | Inbox: a cup draw letter (Make the Draw). Press its button, make the draw. | The draw screen shows the pairs; the Cup page lists the same ones. | The draw differs from the Cup page. |
| 2.9 | Committee: look at confidence after a run of wins or losses. | The word moves (Pleased, Uneasy ...) with results. | It never moves, or a warning appears with no cause. |
| 2.10 | Save Game (`sitting2`). | Saves and the save list shows it. | The save fails. |

## Sitting 3: winter and spring (Jan - Apr 1889)
**Goal:** the cup run, the committee's mood, the first look at the watched match, the end of the League.
| # | Do | Pass | Report if |
|---|---|---|---|
| 3.1 | Load `sitting2`. Continue to 7 Jan 1889: the first round is drawn. | Draw letter; a bye or a tie for your club. | No draw by mid-January. |
| 3.2 | Play your cup ties. If drawn level, check the replay. | Replays are fixed; semi-finals and the final are at neutral grounds (Bramall Lane, Alexandra Recreation Ground, Kennington Oval). | A semi or final is at a club's own ground. |
| 3.3 | Inbox: read era letters (laws, rules, a league or association notice). | Short, dated, in period language. | Modern wording, a wrong year, or a broken link. |
| 3.4 | Committee after the cup run and a bad month. | Confidence reflects both; a team sheet the committee overrules comes with a letter saying why. | A change with no letter. |
| 3.5 | Settings > Match engine: choose "New (beta)". Then Match Preview > Watch match. | The match plays with a chronicle view; Pause, Play, Skip to result work; the final score matches the Result screen. | A crash, a frozen view, or a score that changes after Skip. (Skip this step if the button is absent.) |
| 3.6 | Squad: look at the Fans column; open a long-serving man. | Fan tier (Unknown, Squad player, Local favourite, Crowd idol, Club hero, Legend) and a fan meter on his page. | Tiers jump up or down without a reason. |
| 3.7 | History: pick a finished earlier season (reference) and a View. | Final tables and winners; source marked Real or Played. | A table is empty, or today's season shows as reference. |
| 3.8 | April: Inbox letter "Retained list". Squad > Retained List: keep some men, drop others. | The list opens on its date; choices show Retained / Not retained. | A man cannot be changed, or the list never opens. |
| 3.9 | Play to the last League Saturday (about 20 Apr). Competitions: final table. | 12 clubs, each played 22; the champion and the bottom four are clear. | A club has played the wrong number of games. |
| 3.10 | Save Game (`sitting3`). | As before. | Save or load fails. |

## Sitting 4: close season and 1889-90 (late Apr - Sep 1889)
**Goal:** the end is told (review, re-election, contracts) and season two starts clean.
| # | Do | Pass | Report if |
|---|---|---|---|
| 4.1 | Load `sitting3`. Continue to the end of the League and the Cup final. | Prize letters (champion 500 pounds, runner-up 250); the final table is kept in History. | No prize letter, or the table is lost. |
| 4.2 | Inbox: committee season review. | Expectations are marked met or missed with the real figures. | A figure does not match the table or Finances. |
| 4.3 | Re-election: Inbox letters (call, notice, canvass report), then the vote a week or so later. | If your club is bottom four it must seek re-election; the canvass gives a hint; the vote fills the places; the result is named. | The vote has no letter, or a club vanishes. |
| 4.4 | Squad on 30 Apr and 1 May: contracts. | Men not retained leave; retained men have a new one-season engagement; summer wages are lower. | A retained man leaves, or one stays without a contract. |
| 4.5 | Finances: May to August. | Close-season weekly wage bill; balance still adds up. | The balance jumps without a cause. |
| 4.6 | History: the new entry for 1888-89. | Champions, cup winners, final table and your club's place. | The season is missing. |
| 4.7 | Continue into August and September 1889. | New fixtures, a new cup edition (opens in October), training and sheet still yours. | No fixtures, or the sheet or plan is lost. |
| 4.8 | Play the first 1889-90 League match. Save Game (`sitting4`), load it. | The season label, table (zeroed) and squads are right; the load matches. | A carry-over of last year's table, or a load failure. |

## Seasons 2-4: sittings 5-8 (1889-90 to 1 May 1892, PT-02)
Play these after sitting 4 on the same save (seed 1888, same club). Each sitting starts by loading the save from the one before
and ends with a save named after it (`sitting5`, ...). Use Continue to event freely in the dull weeks; the steps
below are the checks. Lines marked **(not yet built)** are listed so you know they are missing: do not report them, but
say in the notes if you missed them. Decisions behind these sittings (GAP_1.0 §4): **D-1 A** (on 1 May 1892 the season
page closes the 1.0 seasons; play may go on "beyond the packs") and **D-3 A** (the Football Alliance runs alongside the
League, its clubs seek re-election; the secretary cannot take an Alliance post).

## Sitting 5: the 1889 rollover and the Alliance (May 1889 - Dec 1889)
**Goal:** the first 1 May rollover leaves a sound save and a second league appears beside the League.
| # | Do | Pass | Report if |
|---|---|---|---|
| 5.1 | Load `sitting4` (or `sitting3` and play to 1 May 1889). Look at 30 Apr then 1 May 1889. | Season label turns to 1889-90; contracts settle as in 4.4; men past 30 may retire ("Retired" in the close-season letter and on the man's page). | A man under 30 retires, or the label stays 1888-89. |
| 5.2 | On 1 May 1889 Save Game (`rollover1889`), Quit to Menu, Load it. | Same date, squad, balance, inbox, sheet and table (zeroed) as before the save. | The load fails or anything differs. |
| 5.3 | Early May 1889: Inbox and the paper. | Alliance invitations go out (voted-out League clubs first); if your club is invited, a Join / Decline letter (the committee accepts if you say nothing). | Your club is invited while still in the League, or a club ends up in two leagues. |
| 5.4 | Mid May: Competitions (or Authorities). | The Football Alliance is listed beside the Football League with its members (founded with fewer than 12 is fine; it lapses below 6 and tries again next spring). | The Alliance never appears, or it shows League clubs. |
| 5.5 | Squad: open a man who played last season; then a man of an AI club; then a free agent. | Each man's page has a Career card: a row per season and club, apps, goals, average mark as a word and stars, a "(now)" row; figures only with Show figures on. | A row is missing, a man's 1888-89 games vanished at the rollover, or an AI man's card shows exact figures. |
| 5.6 | Settings > Gameplay: money as £sd, then decimal, then back. Open Finances. | Every amount flips (for example "£3 7s 6d"); wage boxes accept £sd input. | One screen keeps the other format. |
| 5.7 | Play into autumn 1889; read a few Alliance results in the paper. | Alliance fixtures are played every Saturday like the League's. | No Alliance results by October. |
| 5.8 | Save Game (`sitting5`). | As before. | Save fails. |

## Sitting 6: the delegation desk and the 1890 rollover (Jan 1890 - Sep 1890)
**Goal:** hand letters to your staff, take one back, and see whether they earned your trust; a second clean rollover.
| # | Do | Pass | Report if |
|---|---|---|---|
| 6.1 | Load `sitting5`. Inbox: open a recruitment or friendly letter, press Hand to and pick a man. | The letter is answered by him at the next day step; the thread is stamped with his name. | The letter stays unanswered, or he answers a letter of another kind. |
| 6.2 | Inbox filter "Desk". | Per category: who handles it, his stars (a range, narrower for men you know), the standing policy, this month by him vs by you; Hand to and Answer myself work. | A category shows no one after you handed it, or Answer myself does not stick. |
| 6.3 | On a letter he answered, open "why he chose". Then undo it the same day. | The reasons he weighed; undo takes the answer back where it can (recruited men go back while still in the pools; others say why not). | Undo works after the next day, or takes back more than he did. |
| 6.4 | Play two or three months. Desk again. | Trust drifts with his results (a signing that played 4 games counts good, one released or never picked poor); a line says why. | His stars never move, or move with no line. |
| 6.5 | Read the paper's "Elsewhere" lines and AI clubs' squads (Club Info). | AI clubs sign men and their secretaries warn poor or unruly men on Mondays (seen in those men's spirits). AI clubs signing at a believable rate **(not yet built: AIP-02 in progress)**. | An AI club plays a match short of 11, or its squad never changes across a season. |
| 6.6 | 1 May 1890: Save Game (`rollover1890`), Quit, Load. | As 5.2. Both leagues roll over; the Alliance holds its own annual meeting after the League's. | Load differs, or a club is in both leagues. |
| 6.7 | Finances: "Prices since 1888"; the season's-end letter. | Inflation (World option, default Historical, about 2% a year) shows a small rise in wages, rent and gates; the letter names prices. | Prices jump by more than a few per cent in a year. |
| 6.8 | Save Game (`sitting6`). | As before. | Save fails. |

## Sitting 7: the 1891 laws and a League of fourteen (May 1891 - Dec 1891)
**Goal:** the 1891 meeting grows the League and the new laws show on the sheet and the pitch from 1 Sep 1891.
| # | Do | Pass | Report if |
|---|---|---|---|
| 7.1 | Load `sitting6`; play 1890-91 to May 1891. Annual meeting letters and screen. | The meeting names the extra places: the League grows to 14; 1891-92 has 26 League rounds. | Twelve clubs again, or a club meets another only once. |
| 7.2 | 1 May 1891: Save Game (`rollover1891`), Quit, Load. | As 5.2. | Load differs. |
| 7.3 | Team Sheet before a match in August 1891, then one after 1 Sep 1891. | No "Penalty kicks" picker before 1 Sep 1891; from then a picker for the taker; your choice is kept. | The picker shows in 1888-91, or forgets the man. |
| 7.4 | Play League matches on the instant result; read reports. | Now and then a penalty kick: scored, saved or wide, named in the feed and report (about one match in four). | Penalties before Sep 1891, or several in most matches. |
| 7.5 | Settings > Match engine: New (beta). Match Preview: "The officials" card. Watch match. | The referee is on the pitch (umpires flag, the referee signals); the goals have nets; a penalty goes to your chosen taker and the others stand back. | Referee still off the pitch, no nets, or another man takes the kick while yours is on the field. |
| 7.6 | Save Game (`sitting7`). | As before. | Save fails. |

## Sitting 8: 1 May 1892, the end of the 1.0 seasons
**Goal:** reach the 1892 rollover without a break and learn what comes next.
| # | Do | Pass | Report if |
|---|---|---|---|
| 8.1 | Load `sitting7`; play to the end of 1891-92. | Final table of 14; prize and season-review letters as in 4.1-4.2. | A club played other than 26. |
| 8.2 | 1 May 1892: Save Game (`rollover1892`), Quit, Load. | As 5.2; the game does not crash or freeze on the rollover. | Crash, freeze or load failure. |
| 8.3 | The season page on 1 May 1892. | It says the 1.0 seasons are over and play goes on "beyond the packs" **(not yet built: END-92)**. | Until built, only report a crash or a missing 1892-93 fixture list. |
| 8.4 | 1892 change: Competitions and the paper in May-Sep 1892. | A Second Division of 12 (most Alliance clubs) and the League of 16 **(not yet built: LG-1892, not in 1.0 under D-1 A)**; until then one division goes on. | Until built, report only a club with no league or no fixtures. |
| 8.5 | Last line of the report: would you play on beyond 1892? | | |

## How to report
Copy the template below to `docs/playtest/YYYY-MM-DD_<sitting>.md` (for example `2026-12-02_sitting1.md`), fill it
in the same day and commit it with the fixes it started. Each "Report if" is one line: **date in game**, **screen and
button**, **what you saw**, **what you expected**. Add the **seed** (1888, or the number in the save), the **jar name**
and the **save file** (the sitting save just before the problem; copy it next to the report if it is small). A
screenshot helps. Note anything slow, confusing or dull, even if the step passed.

```
# Playtest <sitting> - <YYYY-MM-DD>
Build: <jar name / playable-latest build> · Seed: <1888 or other> · Player: <name> · Club: <club> · Language: <en_uk>
Played: <game dates from - to> · Real time: <minutes>

## Timings
- First kick-off (sitting 1): <min> (target 15)
- Game week A / B / C: <min> and <decisions> each (target 2-5 min, 3-6 decisions)
- Longest run of Continue with nothing to decide: <n>

## Steps
Passed: <step numbers> · Failed: <step numbers, one line each as above>

## Four lines
1. Where did you get stuck?
2. What did you want to do and could not?
3. What bored you?
4. How many times did you press Continue with nothing to decide?

## Why? check
Three outcomes you did not understand (result, refusal, committee mood): <what, and whether the game told you why>

## Items
<each failure becomes a fix item the same day (D31); list ids once the PM has them>

## Verdict
<Sitting passed / not passed.> Last sitting only: would you start season two? <yes / no, and why>
```

**The closing question.** After sitting 4 (and after any later full run) the report ends with: *"Would you start season
two?"* A "no" is a release blocker as much as a crash is; the reason becomes the next item.

Reports go in `docs/playtest/`. The bot's season (A-01) and the playthrough
(Q-01) are separate nets; this script is the only one that counts as "played by hand".

## Checklist (tick when the sitting passed; list the failing steps)
| Sitting | Date played | Build / seed | Passed | Failing steps |
|---|---|---|---|---|
| 1 New club and first matches | | | [ ] | |
| 2 Autumn | | | [ ] | |
| 3 Winter and spring | | | [ ] | |
| 4 Close season and 1889-90 | | | [ ] | |
| 5 1889 rollover and the Alliance | | | [ ] | |
| 6 Delegation desk and 1890 rollover | | | [ ] | |
| 7 1891 laws, League of 14 | | | [ ] | |
| 8 1 May 1892 | | | [ ] | |
