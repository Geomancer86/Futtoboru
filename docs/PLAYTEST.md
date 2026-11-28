# Playtest script: 1888-89 in four sittings (PT-01, D36)

A 0.x.0 release needs this script played by hand (D36-1). Each sitting is 30-60 minutes. Play as a person would:
read the letters, do not hurry. Steps say what to do (screen, then button), what you should see (**Pass**) and
when to tell us (**Report if**). Screen and button names are the English (UK) labels. The left menu has: Home,
Inbox, Squad, Schedule, Calendar, Match History, Competitions, History, Club Info, Finances, Committee, Training,
Candidates (a club secretary sees these; Job Board and the like only show with no club).

## Start the build
1. Build once: `./mvnw -B -DskipTests package` (PowerShell: `.\mvnw.cmd ...`). Or take the `playable-latest` jar from Jenkins.
2. Run: `java -Dfuttoboru.seed=1888 -jar futtoboru-desktop/target/futtoboru-desktop-<version>-jar-with-dependencies.jar`
   (for example `0.6.0-SNAPSHOT`; use the newest file in that folder).
3. The seed makes the draws, injuries and results repeat. Without it every New Game gets a fresh seed. Use 1888
   for sittings 1-4 so two people can compare; a second run without it is welcome too.
4. **Pass:** the main menu shows New Game, Load Game, Settings, Quit. **Report if:** the window does not open or the menu is wrong.
5. Save by hand at the end of each sitting (Save Game, name `sitting1`, `sitting2`, ...) and load it at the start of the next.

## Sitting 1: new club, first day, first matches (1 Aug - mid Sep 1888)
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

## How to report
For every "Report if", write one line: **date in game**, **screen and button**, **what you saw**, **what you
expected**. Always add the **seed** (1888, or the number in the save), the **jar name**, and the **save file**
(copy it from the saves folder; the sitting save just before the problem is best). A screenshot of the screen helps.
Also note anything slow, confusing or dull, even if it passed. Send notes to the BOOK3PRO inbox of `docs/HANDOFF.md`.

## Checklist (tick when the sitting passed; list the failing steps)
| Sitting | Date played | Build / seed | Passed | Failing steps |
|---|---|---|---|---|
| 1 New club and first matches | | | [ ] | |
| 2 Autumn | | | [ ] | |
| 3 Winter and spring | | | [ ] | |
| 4 Close season and 1889-90 | | | [ ] | |
