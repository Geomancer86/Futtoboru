# Authority politics: the road to the president's chair (POL-DSN, D89)

Status: **design only.** Written 2026-12-09 against develop `086129a09`; code and data named below were read, nothing was
run. Generic for every authority from dated data (D80); Argentina's research goes first. Read with
[GOVERNING_BODIES](GOVERNING_BODIES.md) (bodies, powers, the GB ladder), [WORLD_SETTINGS](WORLD_SETTINGS.md) §4 and §9
(meetings, the five judged values), [NATIONAL_SIDES](NATIONAL_SIDES.md) (the national job, on `ws/NAT-DSN`),
[MANAGER_CAREER](MANAGER_CAREER.md) §7 (club elections), [SUCCESSION_V2](SUCCESSION_V2.md) (D83),
[ARGENTINA_1967](ARGENTINA_1967.md) (dated `format`/`stages`). **No history on this page is a fact for the game**: every
date, electorate and event kind is "to be sourced" (§13).

Producer goal (D89, from the private Argentina timeline): a man who builds a career can be elected to run the authority,
govern it cleanly or not, and stop (or allow) a top-flight expansion, then live with the result.

## 0. Producer answers (D89, 9 Dec)

| Q | Answer |
|---|---|
| 1 | Club job and authority office at once where history shows it; **never national coach and president together** |
| 2 | Corrupt options yes, as risky fiction, with a clean path that also wins. Plus advisors (SimCity style) with a TTRPG alignment the player picks, and the job as a **vision** picked by a short questionnaire on taking office, five axes with measurable indicators |
| 3 | Historical formats change only from a real seat of power at that date. Plus **lobby** gameplay: learn what clubs, players' unions, fans, media, sponsors and government need, and win votes by meeting those needs |
| 4 | Starts: 1967 now, then 1978 and 1986; research goes chronologically |
| 5 | Office-holders from the 1990s on are generated, never real living officials; historical figures only in older eras, never tied to corruption |
| 6 | Generic for every authority from dated data (D80); Argentina's research first |

## 1. What exists (build on it, do not copy)

| Piece | What it does | What this page adds |
|---|---|---|
| `era/bodies.json` (schema v2: `kind`, `country`, `parents`, `powers`, `offices`, `memberClubs`, `seats`, `majority`, `nameHistory`) | every body by date, Argentina's `aafl` (the AFA, id kept) included | a dated `electorate` and `terms` per office (§3) |
| `Delegate` GB-1, `Committee` GB-2, `Council` GB-3, `Seat` | the elected seats, Standing, the two-office cap (D64-7), questions as letters | president (GB-4, was W-15b), executive committee, bloc-weighted votes |
| `Meetings`, `Stances`, `PressureLedger`, the five judged values | yearly meetings, AI stance by club, monthly pressure readers | the vision indicators read the same ledgers (§6) |
| `ComisionElections` (MGR-12) | socios elect a club's comisión directiva by country rows in `roles/ladder.json` | the player stands for the club board himself (§2) |
| `ExpansionCampaign` (ELECT-92) | the 1892 canvass: letters, visits, dinners, promises, a "why" line with likely votes | the general lobby model (§5) |
| `StaffPosts`/`StaffHire` | club staff with effects | advisors with alignment (§7) |
| dated `format`/`stages` (ARG67-01/02) | a competition's format per year as data | a format **proposal** voted on, written as the next season's row (§9) |

## 2. The ladder

Built per country and date from the bodies alive (GOVERNING_BODIES §4.2); a missing rung is skipped.

| Rung | Reached by | Gives |
|---|---|---|
| R0 club figure | reputation as manager or secretary, fan standing | a voice at the club's election |
| R1 club board member, then club president | stand at the club's election (`ComisionElections`): socios or shareholders vote on results, money, promises, rival slates | the club's delegate vote; the club's money and staff |
| R2 delegate to a league or association assembly | sent by the club, or elected by a regional league | votes on formats, budgets, statutes, elections |
| R3 committee / council / executive | elected by the assembly; blocs and alliances | fixtures, referees' body, TV terms, national-side budget |
| R4 president of the authority | election by the dated electorate every `term` years | proposes formats, signs deals, appoints the national coach, faces press and the world body |

- **Two offices at once (Q1):** a dated `mayHoldWith` per office in data (club president + executive seat where sourced).
  One generic rule in code by office **kind**, never by id: a `national-manager` post (NATIONAL_SIDES §4.1) and the
  `president` of the body that appoints it are never held together. Taking one with the other open asks which to leave.
- **Routes:** the club route (R1 → R2) and the regional route (a regional league elects its delegate) meet at R3.
- Rungs carry one **Standing** (GOVERNING_BODIES §4.3). Losing an election drops one rung, never to zero.

## 3. Electorates, blocs and votes

**Electorate** (dated per body in `era/bodies.json`, new optional block): `{from, until, voters[{kind: club|league|region|
union|delegate, of, weight}], term, majority, quorum}`. One body can change electorates over time (a club assembly, then
a federal council with regional weights, then a fixed-size assembly): each is a dated row from research.

**Blocs** are computed, not listed: a `politics/blocs.json` per country and date gives bloc **kinds** and how a club
falls in one, read from the world (stature rank, division, region, regional league). Default kinds: `big` (a short, rich
league, money by audience), `small-top` (safety, more places, an even split), `lower` (promotion places, grants),
`regions` (access to the top flight and national cups). Non-voting **stakeholders**: players' union, fans, media,
sponsors, government. They cannot vote but move votes (strikes, crowds, editorials, money, law).

**A vote:** each voter's stance = needs met by the motion (§5) + trust in the proposer (promises kept or broken, years
long) + favours owed + its own vision weight. The forecast shows yes / no / undecided per bloc with a spread that
follows the player's knowledge of that bloc (`PerceptionStars`, D46). Reuses `Stances`/`Meetings`; seeded per meeting.

## 4. Settings

- **Historical:** offices are contested (the player's career is his own story, as at clubs), the sourced holder is the AI
  incumbent or candidate (§10). Formats and statutes change on their sourced dates **unless** the player holds, on that
  date, a seat that could block them (president, an executive majority, or a blocking minority of the electorate): then
  the proposal comes to a vote he can win or lose (Q3). Otherwise history plays out and his vote is ceremonial (D63-1
  stays for everyone else).
- **Living History:** AI presidents propose formats by their needs (a president short of votes proposes expansion); the
  player campaigns from any seat.
- **Sandbox:** no seats (as today).

## 5. Lobby

Every voter and stakeholder has **needs**: a small vector over the policy dimensions (places, money split, grants,
calendar, referees, wages and contracts, ticket prices, TV exposure, national side) computed from its situation (a
club near relegation needs safety; a union with unpaid men needs wage guarantees). The player sees them with a spread.

| Action | Cost | Reveals or does |
|---|---|---|
| meeting | days, one per week | one voter's needs, spread narrows; a promise may be made |
| letter / circular | small money | a bloc's mood, wide spread; states a position (binding in the press) |
| poll | money | a stakeholder's needs (fans, members) with a margin |
| leak | none | moves the press and a rival's support; risk of being traced (Standing) |
| promise | trust | votes now; kept or broken is judged on its due date, years of trust |
| coalition deal | a seat or a policy | a bloc votes as one on named motions |

Meeting a need with **policy** (formats, splits, grants, calendar) is the clean way to win; **favours** (§8) are faster.
The same actions serve the player's own election and any rule change. AI candidates lobby with the same table (D31).
`ExpansionCampaign` becomes the first user of the general model.

## 6. The vision: questionnaire and indicators

On taking an R3/R4 office (and optionally on becoming club president) the player answers a **short questionnaire**
(5 questions, each a trade-off between two axes, e.g. "A small club cannot pay wages: grant from the TV pool, or let it
fall?"). The answers give weights over five **vision axes**; the top one or two become his stated vision, printed in
the press and the minutes.

| Axis | Indicators (computed from the world, each words + stars, trend, a "why" line) |
|---|---|
| A fairer game | spread of titles and top places over ten years; points spread; refereeing disputes; relegation by table, not by protection |
| A more competitive game | clubs' results abroad; the national side's results and standing; share of the country's best men playing at home |
| Clubs earning more | median club income; clubs in deficit; debts; wages paid on time |
| Fans enjoying it more | crowds; share of matches that still decide something; derbies per season; ticket prices against wages |
| Room for lower levels | clubs and leagues below the top; promotion places; regional access; amateur and youth leagues alive; grants |

- Indicators read `PressureLedger` and the club ledgers; they overlap the five judged values (Fairness, Solvency,
  Spectacle) and reuse their readers. Measured each season end with the previous for trend.
- **Decisions** carry expected effects on the axes, shown before the vote (advisors comment, §7). Keeping to the vision
  builds a **mandate** (board, assembly, press trust); straying costs it ("the president who promised the small clubs
  ...") unless explained by a crisis. The vision can be restated once a term, at a cost.
- Where history gives a measure (crowds, titles, results abroad), the indicator's baseline is sourced; otherwise
  `placeholder` (D30). An indicator never feeds a match (D17).

## 7. Advisors with alignment

At R1 (club directors) and R3/R4 (authority directors) the player has advisors by portfolio: treasurer, legal and
statutes, competitions, referees, press, development (lower levels), international. Each is a Person with a skill
(words + stars) and a **TTRPG alignment** on two axes, lawful / neutral / chaotic and good / neutral / selfish, which the
**player picks** when hiring (candidates are offered per cell; a lawful-good treasurer is scarcer and dearer).

- **SimCity-style panel:** before each decision every advisor says one line in his voice: a recommendation, a warning
  (an indicator falling, a promise falling due, an audit risk) and the why. Lines come from language keys per portfolio
  × alignment.
- Lawful advisors keep to statutes; chaotic ones suggest shortcuts; good ones weigh fairness and the lower levels;
  selfish ones bring **temptations** (§8) and hide their risks. Skill sets how true the forecast is (spread).
- Advisors can resign in protest, leak, or be dismissed; AI presidents have advisors by the same rules.

## 8. Temptations and consequences

Every temptation is offered, priced and risky; the player may refuse them all and still win, slower (Q2). A clean path
that wins is a design constraint: a seeded test plays a clean strategy to re-election; a corrupt strategy that cannot
lose is a balance bug (D31).

- **Data:** `politics/temptations.json`, one row per **documented event kind** with `from`/`until`, optional country,
  gain, risk channels, and sources. Kinds to source (§13): vote buying through grants, loans or debt forgiveness;
  expanding the top flight to win votes; kickbacks on TV, marketing and tournament rights; referee appointments for
  allies; ties with hooligan groups; political patrons and state money. Only kinds research documents ship.
- **Exposure ledger** (hidden, saved): each act adds exposure per channel; a seeded monthly check per channel; most risk
  lands late (an audit next year, a court case years later).
- **Consequences** (each with a why line): press investigation, audit, delegates who want more, a referees' or players'
  strike, the world body's normalisation committee removing the board, suspension from international play, clubs going
  bankrupt, criminal case and the end of the man's career in office.
- **Clean tools:** open accounts, an independent referees' body, a fair TV tender, club licensing. They cost votes early
  and pay back in mandate, sponsors and standing abroad.
- **Content rules:** no real person is named in temptation or consequence data or text; documented cases appear only as
  dated **event kinds** in neutral words, never as an accusation. The player's wrongdoing is fiction. AI acts of
  temptation are made only by generated office-holders (Q5); a historical figure's temptation weight is zero.

## 9. Formats as votes

A **format proposal** is an object `{competition, fromSeason, size, stages (the dated `format`/`stages` schema),
promotion/relegation rule, money split}`. Passed, it is written as the competition's next dated row; the format engine
already plays dated stage lists, so no new match code. The proposal screen shows a **forecast** computed from data,
never a flat penalty: quality of a match (talent per club), money per club, meaning of the season (share of live
matches), derbies, crowds, and the votes it buys or costs, each words + stars with why lines. A season later the
indicators show the real effect. Any country uses it (a breakaway league is the same kind of event).

## 10. AI presidents and office-holders

- Every office is held by a Person. **Before a dated threshold** (per country in data, default 1990) the holder is the
  sourced historical figure where research has him, else generated; **from it** every holder and candidate is generated
  (Q5). Historical figures are never tied to temptations.
- AI candidates stand by the same electorate, lobby with the same actions, keep or break promises by trait. An AI
  president takes a vision by trait, proposes formats by his blocs' needs (Living), appoints the national coach
  (NATIONAL_SIDES §5) and faces the same consequences.
- AI clubs vote, take grants and lobby (D31). In Historical, sourced outcomes hold until the player's seat touches them.

## 11. Save, randomness, guards

- `PoliticsState` per world: offices and holders, electorates' next dates, promises ledger, favours, exposure ledger,
  bloc trust, the player's vision and mandate, advisors, lobby knowledge, pending proposals. One `SAVE_VERSION` bump
  (the next free number at merge; NATIONAL_SIDES takes 15 and 16) with a `SaveMigrations` entry and a fixture save; a
  save without it builds the state from data (holders from the dated rows).
- Seeded streams `pol:<body>:<date>` (votes), `exp:<channel>:<month>` (exposure), `cand:<office>:<date>` (generated
  holders). Same seed, same history.
- **D80:** no body, country, competition id or year in Java; electorates, blocs, thresholds, temptation windows and the
  generated-holder date are data. A Testland authority holds an election and votes a format in the Testland season.
- **D46:** Standing, trust, needs, advisors, indicators, mandate, the forecast and every candidate in words + 1-5 stars.
- **D17:** sourced election results and format dates are reference; they never decide a vote the player's seat touches.

## 12. Cards (each under 45 minutes; Sonnet unless marked)

| Card | Goal | Deps | Done for the player |
|---|---|---|---|
| ASM-01 ELECTORATE-DATA | `electorate`, `terms`, `mayHoldWith`, generated-holder date in the body loader + validate.py; no behaviour | - | validate passes sample rows (AFA 1967 placeholder) |
| ASM-02 OFFICE-HOLDERS | a holder Person per office from rows or generated; AI terms and elections by the electorate | 01 | the Authorities page shows "President: X (since 1965)" |
| ASM-03 BLOCS | `politics/blocs.json` kinds; clubs fall in blocs from the world; stakeholder records | 01 | the Authorities page lists blocs and their clubs |
| ASM-04 NEEDS | needs vectors per voter/stakeholder from their situation; perception spread | 03 | a club's card shows "needs: safety" with stars |
| ASM-05 BLOC-VOTE (**Opus**: seeded) | stance = needs + trust + favours; weighted electorate vote through `Meetings`; forecast | 02, 04 | a vote shows the forecast per bloc and the result |
| ASM-06 LOBBY-ACTIONS | meeting, letter, poll, leak, promise, coalition (§5); `ExpansionCampaign` ported to it | 05 | the player meets a delegate and the forecast moves |
| ASM-07 PROMISES | promise ledger, due dates, trust over years, press on broken promises | 06 | a broken promise costs that bloc's trust, with the why |
| ASM-08 CLUB-BOARD | the player stands at the club's election (R1), board seat then president; AI slates | 02 | "Elected to the board of X" after a campaign |
| ASM-09 EXEC-SEAT | R3 executive seat on the bloc vote; `mayHoldWith` check; questions as letters (via `Seat`) | 05, 08 | the player sits on the executive beside his club job |
| ASM-10 PRESIDENCY (**Opus**: saves) | R4 election, casting vote, agenda; `PoliticsState` + save bump + migration | 09 | the player is elected president; old saves load |
| ASM-11 OFFICE-CONFLICT | kind rule: national manager vs president of the appointing body; the choice letter | 10, NAT-14b | taking the coach job as president asks which to leave |
| ASM-12 VISION-QUIZ | the 5-question questionnaire; weights; stated vision in press/minutes; headless layout test | 10 | the player picks "room for lower levels" on taking office |
| ASM-13 INDICATORS | five axes' indicators from ledgers, trend, why lines; screen; headless layout test | 12 | the desk shows five axes in words + stars, each with why |
| ASM-14 MANDATE | decisions tagged with axis effects; mandate up/down; board/assembly/press reactions | 13 | straying from the vision draws an editorial |
| ASM-15 ADVISORS | portfolios, alignment grid picked at hire, skill; hire screen; headless layout test | 10 | the player hires a chaotic-neutral treasurer |
| ASM-16 ADVISOR-PANEL | one line per advisor before decisions, keys per portfolio × alignment, warnings | 15, 13 | each advisor speaks before a vote in his voice |
| ASM-17 FORMAT-PROPOSAL | proposal object → next season's dated `format`/`stages` row; vote via 05 | 05, ARG67-02 | a passed proposal changes next season's league |
| ASM-18 FORMAT-FORECAST | forecast of §9 from data, words + stars; actual vs forecast a season later | 17, 13 | the screen shows what 30 clubs would do to money per club |
| ASM-19 HIST-BLOCK (**Opus**: seeded schedule) | Historical: a sourced format/statute change comes to a vote only if the player holds a blocking seat that date | 17, 10 | stop a real expansion as president; without a seat it happens |
| ASM-20 AI-PRESIDENTS | AI vision by trait, proposals by needs (Living), AI lobby and promises | 14, 17 | the paper reports "the president proposes 24 clubs" |
| ASM-21 TEMPT-DATA | `politics/temptations.json` loader + validate (event kinds, windows, sources, no person field) | 01 | validate rejects a row with a person |
| ASM-22 EXPOSURE (**Opus**: saves, seeded) | exposure ledger, monthly checks, delayed consequences; offered by selfish advisors | 21, 16, 10 | an accepted favour returns as an audit next year |
| ASM-23 CONSEQUENCES | normalisation committee, suspension, strikes, bankruptcies, court case end of career; letters and press | 22 | the world body removes a corrupt board, with the why |
| ASM-24 CLEAN-TOOLS | open accounts, independent referees, fair tender, licensing; costs and paybacks; clean-wins seeded test | 14, 22 | a clean president wins re-election in the test world |
| ASM-25 TESTLAND | Testland authority: election + format vote in the Testland season (nightly) | 10, 17 | the allowlist does not grow |
| ASM-D-ARG67 / -ARG78 / -ARG86 | promote research: AFA electorates, terms, holders (historical only), blocs, format dates per start | 01, research | the 1967 start has the sourced office-holders and electorate |

Order: 01 → 02/03 → 04 → 05 → 06/08 → 07, 09 → 10 → 11-16 in two pairs (12 → 13 → 14; 15 → 16) → 17 → 18/19 → 20;
21 any time after 01, then 22 → 23 → 24; 25 and the data cards when deps land. Below D85 and D88 (NAT) in lane order.

## 13. Producer questions (recommended first)

**Round 1**
1. **Q-POL-1: Who is contested in Historical?** A: offices are contested, the sourced holder is the AI incumbent; once
   the player wins, that office's history diverges (labelled). B: offices ceremonial in Historical, contested only in
   Living History. C: the player may only reach offices left vacant in the record.
2. **Q-POL-2: Vision questionnaire scope.** A: on taking an executive seat or the presidency, plus optional at club
   presidency. B: presidency only. C: every elected office.
3. **Q-POL-3: Alignment grid.** A: the nine cells (lawful/neutral/chaotic × good/neutral/selfish), with "selfish" in
   place of "evil" in the UI. B: the nine cells with the TTRPG words as they are. C: one axis only (lawful … chaotic).
4. **Q-POL-4: The generated-holder threshold.** A: one dated row per country, default 1990. B: fixed 1990 everywhere.
   C: per office (presidents generated from 1990, minor offices always generated).

**Round 2**
5. **Q-POL-5: How visible is the exposure risk?** A: a selfish advisor hides it; a lawful one estimates it in words +
   stars. B: always shown as a number. C: never shown.
6. **Q-POL-6: AI corruption.** A: generated AI office-holders may take temptations by trait, and consequences hit them
   too (living world, D31). B: AI never takes temptations; only the player can. C: A, but off in Historical before the
   threshold year.
7. **Q-POL-7: The end of a corrupt career.** A: removal, a ban from office for years, the club career continues. B:
   removal ends the career (succession, D83). C: removal only; he may stand again at the next election.
8. **Q-POL-8: Lobby time cost.** A: meetings cost days on the calendar (one a week), letters and polls cost money. B:
   lobby actions are free, limited per month. C: everything costs money only.

**Round 3**
9. **Q-POL-9: Stakeholders in the vote.** A: unions, fans, media, sponsors and government move votes but never vote,
   unless a dated electorate row gives them seats. B: they never move votes, only indicators. C: a union seat in every
   electorate from a placeholder date.
10. **Q-POL-10: Format forecast honesty.** A: the forecast's spread follows the competitions advisor's skill. B: always
    exact. C: no forecast, only the actual effect a season later.
11. **Q-POL-11: Club board in countries with owner clubs** (limited companies, England). A: shareholders vote by data
    rows; the player buys shares or is co-opted as the record shows. B: owner clubs have no board rung.
12. **Q-POL-12: World body and confederations.** A: a later rung (delegate to the confederation, the world body's
    executive) after R4, same model. B: never playable; the world body is AI only.

## 14. Research asks (history decides; RES-*-GOV first, then RES-*-CORR, chronological from 1967)

| Ask | Lane |
|---|---|
| The authority's electorate by date: who voted for the president and the executive, with what weights, terms and quorum; the dated changes (club assembly, regional or federal council, fixed-size assembly, normalised statutes); 1965-70 first, then 1975-80, 1983-88 | RES-ARG-GOV |
| Office-holders by date to the threshold year: presidents, executive members, their clubs; interventions and normalisation committees (dated, neutral) | RES-ARG-GOV |
| Which club officials sat on the executive at once (Q1 dual offices per date); whether a national coach ever held an office | RES-ARG-GOV |
| Format changes and how they passed: who proposed, the vote, the dates (1967 split, 1985-86 season change, later expansions) | RES-ARG-FMT |
| Club elections: socios' voting, terms, slates, by decade | RES-ARG-CLUBGOV |
| Documented event kinds only (court records, major press, books): vote buying, rights deals and the cases they led to, referee scandals, hooligan ties, state money, strikes, bankruptcies; dated, sourced, **no person in game data** (Opus, careful) | RES-ARG-CORR |
| Indicator baselines: crowds, titles spread, results abroad, club incomes per decade (for §6) | RES-ARG-MONEY, RES-ARG-FMT |
| The same rows for England and Scotland (the FA, the League, the SFA) after Argentina, chronologically | RES-ENG-GOV, RES-SCO-GOV |
