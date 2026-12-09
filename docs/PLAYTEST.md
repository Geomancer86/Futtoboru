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
| 3.5 | (New engine is the default since D53.) Match Preview > Watch match. | The match plays with a chronicle view; Pause, Play, Skip to result work; the final score matches the Result screen. | A crash, a frozen view, or a score that changes after Skip. (Skip this step if the button is absent.) |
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

## Seasons 2-5: sittings 5-8 and two variants (PT-02, updated 3 Dec for LG-14, ALL-01a-f, CUP-02, POST-01, RES-01, FIX-DISMISS, FIX-AIMONEY, LG-1892b/d)
Play these after sitting 4 on the same save (seed 1888, same club). Each sitting loads the save of the one before and ends
with a save named after it (`sitting5`, ...). Use Continue to event in the dull weeks; the steps are the checks. Decisions
(D50): **D-1 A'** (the 1892 meeting runs the sourced rule; 1892-93 is played in two divisions, then "beyond the packs") and
**D-3 C** (the Football Alliance is a second league the secretary may play in). Steps marked **(from 16 Dec)** need the era
data of LG-1892a/f and the packs: before then do not report them as bugs, only note what you saw. Letter names are the
headings in Inbox. Play 5-8 as a League club; the Alliance path is variant B.

## Sitting 5: the 1889 rollover (late Apr - Dec 1889)
**Goal:** the first 1 May leaves a sound save; men come and go and the books stay honest.
| # | Do | Pass | Report if |
|---|---|---|---|
| 5.1 | Load `sitting4`. Inbox on 1 May 1889: letter "Engagements for 1889-90". | Lists Re-engaged / Left the club / Retired / Signed by the committee / Not retained elsewhere. Retired men are 30+ and show "Retired" on their page. | A man under 30 retires, a list is empty with no cause, or the label stays 1888-89. |
| 5.2 | Squad and Candidates after 1 May. | Men who left are in Candidates (free to sign); the committee's signings are in the Squad; a man who refused re-engagement has a reason. | A retained man is gone, a man has no contract, or a refusal has no why. |
| 5.3 | Registrations (left menu), May-Aug: sign one free man. | A line "Sent to the Association: may play from ..." or "Taking up residence ..."; he cannot be fielded before that date and can after. Last season's men need no new registration. | A man plays before his date, or a re-engaged man is stuck "pending". |
| 5.4 | Sign a man at a wage the club cannot pay in hand (low balance, wage inside the band). | Letter "Committee vote: the terms for ..." saying the club "has not his season's wage in hand"; For/Against named; a No means no new man. | He joins at once with no vote, or the vote has no why line. |
| 5.5 | Save Game (`rollover1889`), Quit to Menu, Load. | Same date, squad, balance, inbox, sheet and zeroed table. | The load fails or anything differs. |
| 5.6 | Aug-Oct: letter "Cup entry: FA Cup"; Competitions > FA Cup. | Says exempt (last season's last sixteen go straight to round one) or qualifying with the number of rounds; the Cup page shows "N exempt · M qualifying rounds"; your club is in the draw or the letter says why not. | No entry letter, your club missing with no why, or a qualifying round on a non-midweek date. |
| 5.7 | A hard-frost week (Dec-Jan; Continue until a letter "Match postponed: A v B"). | The letter says frost or flood, who called it off (club or referee) and "rearranged for <date>" (League), "next day both clubs are free" (cup) or "cancelled" (friendly); Calendar shows "Rearranged (put off ...)" on the new date; no gate that day. | A League match is lost or played twice, or the new date is not on the Calendar. |
| 5.8 | Squad > Team Sheet: section "Second eleven (Saturdays)"; Match Preview shows it too. | "Picked by the committee" and "Who needs minutes" (Back from injury / Out of sorts / A young man, a word and stars); "Pick it myself" lets you name men; no man on both sheets. | A man is on both sheets, or the section is missing. |
| 5.9 | After a Saturday, Inbox "Also this week". | A digest line "Second eleven, <date>: N-N at home to <club>" (or away). | One letter per second-eleven match, or an injury from one. |
| 5.10 | Settings > Gameplay: money as £sd, then decimal. Finances. | Every amount flips; wage boxes accept £sd. | One screen keeps the other format. |
| 5.11 | Save Game (`sitting5`). | As before. | Save fails. |

## Sitting 6: 1889-90 and the 1890 meeting (Jan - Sep 1890)
**Goal:** the League's re-election with an Alliance beside it; the delegation desk.
| # | Do | Pass | Report if |
|---|---|---|---|
| 6.1 | Load `sitting5`. Competitions. | Both the Football League and the Football Alliance are listed, yours named; the league page switches between them with their own tables, results and fixtures; Club Info names each club's league. | The Alliance is missing, or a club is in both. |
| 6.2 | The weekly paper (Home or Inbox). | A top three for the other league; Alliance results appear from Sep 1889. | No Alliance news by October 1889. |
| 6.3 | Inbox: open a recruitment or friendly letter, Hand to; then the filter "Desk". | Answered by him next day; the Desk shows his stars, policy, this month; Answer myself sticks. | A letter stays unanswered, or Answer myself does not stick. |
| 6.4 | April 1890: letters "Re-election: <League>", "<club> must seek re-election" (if bottom four), "Canvass report", "Annual meeting: <League>". | Bottom four named; the canvass says good, close or poor; the vote names the elected clubs and "Votes received". The Alliance's meeting follows the League's ("held after the League meeting"). | A vote before its letter, a club in both leagues, or no Alliance meeting. |
| 6.5 | If your club is voted out: "Re-election result", then the offer "Seek a place" / "Not this year" for the Alliance. | The offer names the Alliance meeting date and says the committee puts the name forward if you do not answer. | Voted out and no Alliance offer comes. |
| 6.6 | Annual meeting screen (button on the letter): "Annual meeting, <club>". | Accounts, three questions with three answers each, the League result line, next season's target, Accept the terms / Look elsewhere. | Accept works before all three are answered. |
| 6.7 | 1 May 1890: Save Game (`rollover1890`), Quit, Load; repeat 5.1-5.2. | Both leagues roll over; the Alliance meets after the League; few secretaries are sacked (2-3 a year, not a dozen). | Load differs, a dozen sackings, or a club in two leagues. |
| 6.8 | Finances "Prices since 1888". | A small rise (about 2% a year). | A jump of more than a few per cent. |
| 6.9 | Save Game (`sitting6`). | As before. | Save fails. |

## Sitting 7: 1891, a League of fourteen and the new laws (Sep 1890 - Dec 1891)
**Goal:** the 1891 meeting grows the League; penalty kicks, nets and the referee come from 1 Sep 1891.
| # | Do | Pass | Report if |
|---|---|---|---|
| 7.1 | Load `sitting6`; play to April 1891. Letter "Re-election: <League>" and the meeting. | "The League is to have 14 clubs next season ... also elect clubs to 6 new places" (4 retiring + 2); after the vote "The League grows to 14 clubs"; the Annual meeting screen says the same. | Twelve clubs again, or the new places are not named. |
| 7.2 | 1 May 1891: Save Game (`rollover1891`), Quit, Load; Schedule for 1891-92. | As 5.5; 14 clubs, 26 League rounds, every pair meets twice, no two matches on one day. | A pair meets once, or a club plays twice a day. |
| 7.3 | Competitions, spring 1891: the Alliance table and its meeting letter. | Its bottom four seek re-election and may not vote; League losers can apply; the champion gets a flag, no money. | Champion paid money, or too few clubs with no "not founded / lapsed" letter. |
| 7.4 | Team Sheet in Aug 1891, then after 1 Sep 1891. | No "Penalty kicks" picker before 1 Sep 1891; after it a picker (default "- (the best on the day)"), your choice kept. | Picker earlier, or it forgets the man. |
| 7.5 | League matches on the instant result, Sep-Dec 1891; Match Result reports. | Now and then "<club> were given a penalty kick under the new law ..." scored, saved or wide; about one match in four, rarely two. | Penalties before Sep 1891, or several in most matches. |
| 7.6 | (New engine, the default.) Match Preview "The officials" card, Watch match. | The referee is on the pitch, umpires flag, goals have nets, your taker takes the penalty and the others stand back. | No referee, no nets, or another man takes your kick. |
| 7.7 | Alliance club only (variant B): arrange a Saturday friendly on an Alliance date. | Schedule warns "Your Alliance match against ... is that day"; if sent, letter "The Alliance fines the club" (£10) and the match is put back. | A fine with no letter, or an AI club books over a fixture. |
| 7.8 | Save Game (`sitting7`). | As before. | Save fails. |

## Sitting 8: the end of 1891-92 and the 1892 meeting (Jan - Sep 1892)
**Goal:** the 1892 vote shapes two divisions. Steps 8.2-8.4 **(from 16 Dec)**: until LG-1892a/f the meeting runs on the 1891 rule with no Second
Division; play it and report only a crash, a club in no league or a missing 1892-93 fixture list.
| # | Do | Pass | Report if |
|---|---|---|---|
| 8.1 | Load `sitting7`; play to the last League Saturday of 1891-92. | Final table of 14, each club 26 games; prize and review letters as in 4.1-4.2. | A club played other than 26. |
| 8.2 | If your club is outside the League: Inbox "Apply to the <League>?" before the meeting. | Our chances as a word with stars, "Why: X speaks for us; Y against us", what the committee does if you do not answer; Apply / Not this year. With a Second Division: "First, else Second" and "First only" with the Liverpool why line. | No letter, no stars, or Apply does nothing. |
| 8.3 | April 1892 meeting letters. | First Division of 16 by ballot one (the Cup holder "excused"), Second Division of 12 by ballot two ("Second Division ballot"); then "The League forms its Second Division". | A club in both divisions, or under 8 for the Second with no "No Second Division" letter. |
| 8.4 | Competitions, May-Sep 1892. | Two divisions with their own tables and fixtures; the Alliance lapses ("The Alliance lapses") or goes on a level lower. | A club in no division with no letter. |
| 8.5 | 1 May 1892 and Sep 1892: Save Game (`rollover1892`), Quit, Load. | As 5.5; no crash. | Crash, freeze or load failure. |
| 8.6 | Closing line: would you play on to 1893? | | |

## Variant A: a Second Division club (1892-93, from 16 Dec)
From `rollover1892` if your club is in the Second Division. Check on Competitions its own table and fixtures; the Committee's target for it; its
re-election meeting after the First's (bottom four); the April 1893 test matches **(LG-1892f, if built)**; gates and wages lower than the First's.

## Variant B: start as a non-League club (the Alliance path)
New Game, seed 1888, a club outside the League (for example Nottingham Forest or Sheffield Wednesday; the picker offers every club). Play 1888-89 on friendlies and the cup, then:
| # | Do | Pass | Report if |
|---|---|---|---|
| B.1 | April 1889: Inbox "Apply to the <League>?". | Chances as word + stars with reasons; Apply / Not this year; no answer: the committee decides, and the letter says how. | No letter, or the default is not stated. |
| B.2 | Early May 1889: letter "An invitation: the Football Alliance" ("A new league: stand for a place?" if not on the founders' list). | Names the meeting date and the clubs asked; buttons Join the Alliance / Stand for a place / Decline; with no answer the committee accepts. | A League club is invited, or the club gets no letter. |
| B.3 | Letter "The Football Alliance is founded". | Founders, ballot winners and decliners; the first season's date; "plays in the Football Alliance" or "is not among them: friendlies and the cup". Under 6 clubs: "not founded", tried next spring. | A club is in two leagues, or founders are missing. |
| B.4 | 1889-90: Competitions, Committee, Finances. | The Alliance table with your club named; target top half and "finish high enough in the Alliance to apply for a place in the Football League"; gates about 0.7 of a League gate; rent at most 40% of the takings. | The balance falls without a cause. |
| B.5 | A Saturday friendly on an Alliance date. | Warning on the Schedule; if sent, the £10 fine letter. | No warning, or an AI club clashes. |
| B.6 | April 1890: Alliance meeting letters. | Bottom four may not vote; a League club voted out is offered the Alliance; an Alliance club elected to the League leaves the Alliance at once. | An elected club still on the Alliance table. |
| B.7 | Alliance champion (if you win). | A flag letter, no money; History has the Alliance's own entry. | Prize money paid, or History shows only the League. |
| B.8 | Save Game (`variantB`) each 1 May, Quit, Load. | As 5.5. | Load differs. |

## Variant E: the default game on the new engine (playtest Fri 4 Dec 2026)
Since D53 (3 Dec) the physics engine (ECS) is the **default** for every match and every career; the classic instant
result is still pickable as **Classic** on the New Game World step (it cannot be changed once the career begins).
**The run (FUT-04 Gameplay M6, producer Q-G4):** New Game, seed 1888, a **mid-table League club** (e.g. Bolton,
Notts County or Stoke), leave the engine on **New**, play to **mid-October 1888**. Time **three League weeks** (Monday to
Monday) and count the decisions and the stops in each. Save as `ecsworld` at each stop. On the match day hub pick
**Watch** to watch. Tick each line; note the fixture next to any that fails.

**The five questions (answer on one page at the end)**
1. Decisions: how many real choices did each timed week give (target 3-6), and how many letters only needed reading?
2. The why: after a watched match, did the result's why line agree with what you saw on the pitch?
3. Reading: what could you not read or understand (Candidates, contract terms, a greyed control, a star rating)?
4. Too much: which prompt or letter would you rather hand to a committee man?
5. Football: did the watched match read as 1888 football? Where (if anywhere) did you miss sound?

**Old saves:** load a save from before 3 Dec once: one letter says the club now plays on the new engine; played results unchanged.

**Watched matches** (watch at least three, one wet or windy if the calendar gives one)
- [ ] AI: men keep a shape, pass into space and to feet, play one-twos and cut-backs, two men jump for high balls. Good: it reads as football, not a swarm round the ball.
- [ ] Light and dusk: late kick-offs darken with a light map. Settings, Match tab, Lighting: if the machine cannot make it, a **Reduced** mark with a why tooltip and a flat dusk wash instead, never a crash or a black pitch.
- [ ] Pitch patches: worn and muddy patches tint the pitch and the ball behaves on them (slows in mud). Good: visible, not noisy.
- [ ] Speech lines: shouts and captain's calls appear now and then. Good: a few a minute, not a wall of text.
- [ ] Orders (O): at half time every order is open; at a dead ball only the era's ones (1888: shape and style at the break only). Each shows words + stars and a why tooltip. Good: the side visibly changes after the order.
- [ ] Next incident (N): jumps to the next goal, disputed goal, injury, sending-off or penalty in the same match. Good: the score and clock agree with the ticker afterwards.
- [ ] Each man (M): the stats panel switches to each man's shots, saves, fouls and offsides. Good: the men add up to the side's totals.
- [ ] Space pause, 1 2 4 speed, S stats, Esc menu all work; the match engine note is shown.

**Around the match**
- [ ] Trial day (R-06): Candidates or Shortlist, Trial day on a man (not on a match day). Good: the trainer's letter comes, Watch the trial day plays the drills, and the letter's words match what you saw.
- [ ] Injuries: a man hurt in play is in the match stats and on the injury list, once, with the same name; nobody is listed hurt who was not hurt in the match.
- [ ] 1891 officials and nets (only with a save from Sep 1891 on): the referee on the pitch and two linesmen, no umpires drawn on the touchline; goal nets; report lines say linesmen.

**Result, saves, speed**
- [ ] Result screen: the ticker tells this match's own events (shots, saves, near misses, fouls, corners); the report names the referee; each man's counts with stars and a word. Good: nothing in the lines that did not happen on the pitch.
- [ ] Save and load: Save Game `ecsworld`, Quit, Load. Good: same date, table and results; Watch again on an old match still plays.
- [ ] Match-day speed: time Continue on a Saturday without watching. Good: a few seconds per match day; note the seconds if over 10.

## How to report
For an ECS world also note: **season**, **date in game**, **fixture** (home v away), **watched or not**, and a
**screenshot** of the moment (viewer or result screen); copy the `ecsworld` save next to the report.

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
| 5 1889 rollover | | | [ ] | |
| 6 1889-90 and the 1890 meeting | | | [ ] | |
| 7 1891 laws, League of 14 | | | [ ] | |
| 8 End of 1891-92 and the 1892 meeting | | | [ ] | |
| A Second Division club (from 16 Dec) | | | [ ] | |
| B Non-League start, the Alliance | | | [ ] | |
| E ECS world (Fri 4 Dec) | | | [ ] | |
