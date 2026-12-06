# The 1965-66 world as data: tiers, countries, states, bodies, AI leagues (DSN-1965-WORLD, D72)

Status: **design only, nothing built.** Written 2026-12-06 against develop `69227b26a` (D72 + amendment) and research
`a8d0f0781`; code and data named below were read, nothing was run. Gap analysis: `futtoboru-private/modern-era/1965-66.html`
(PM, 6 Dec). Read with: [GOVERNING_BODIES.md](GOVERNING_BODIES.md) (body model, this page extends it to FIFA and the
confederations), [ARGENTINA_PLAYABLE.md](ARGENTINA_PLAYABLE.md) (the 1891/1893 Argentine career), ROADMAP D56 (no jump),
D58 (multi-country, Option B), D65 (generated fill), D72 (this era).

Siblings, written in parallel; this page does not repeat them: **COMPETITIONS_V2** (data-driven pyramids, cup formats,
qualification graph, several calendars in one world), **CONTINENTAL_CUPS** (EC, CWC, Fairs, Mitropa, Libertadores,
Intercontinental), **TRANSFERS_ABROAD** (cross-border moves, foreign-player rules), **ERA_RULES_1946_1966**,
**MANAGER_CAREER**, **NATIONAL_SIDES** (T4 and every national team), **ECONOMY_1965** (currencies, dated rates),
**RESEARCH_PLAN_1965** (batches, sources, gates). Where this page names a currency or a calendar it is the *label*; the
money engine and the multi-calendar season loop live there.

Facts marked *(verify)* are from general reference and go to research (RESEARCH_PLAN_1965) before any core edit.

## 1. Findings (what exists today)

| # | Finding | Where |
|---|---|---|
| F1 | The AI league abroad is **one league, hard-wired**: constants `ARGENTINA`, `ARGENTINA_COUNTRY`, `FIRST_YEAR = 1893`, one resource `/foreign/argentina.csv` | `engine/foreign/ForeignLeagues.java:40-48` |
| F2 | It is **scores only**: a `Season` is clubs (ids), results, play-offs, final rows; no squads, no people, so its clubs cannot play a cup tie or sell a man | `ForeignLeagues.java:79-80` |
| F3 | Generated seasons: closed membership (the clubs of the season before), strength = last season's points per game, double round robin every Sunday from 23 April, 2 points a win, goal average | `ForeignLeagues.java:328-375`, `:351`, `:391-392` |
| F4 | Nothing is saved: a season is a pure function of seed + year, RNG fork `foreign:argentine-primera-division:<year>`; keep this, it is why no save version moves | `ForeignLeagues.java:32-35`, `:331` |
| F5 | `runs(game)` = "no Argentine league in this career"; one foreign row on the Competitions screen, one paper block, one text key `foreign_argentina_name` | `ForeignLeagues.java:114-124`, `:245`; `tables/competitions/CompetitionsScreenTable.java:225-241`; `engine/messages/WeeklyPaper.java:1203-1207` |
| F6 | Real Argentine seasons: develop 1893-1950 (javadoc and CSV header), research 1893-1960 (68 tables incl. the split bodies FAF, AAm, AAAF, Copa de Honor); built by `tools/data/build_foreign.py` | `ForeignLeagues.java:27`, `foreign/argentina.csv:1`; `origin/research docs/data/league_table_19xx_argentina*.csv` |
| F7 | **No Argentine lower division anywhere** (no Primera B/C/D table, competition or club list) | `docs/data/staging/competitions.json` (Argentine ids: `argentine-first-league`, `argentine-primera-division`, `-faf-`, `-aam-`, `-aaaf-`, `argentine-copa-de-honor`) |
| F8 | Other LATAM tables already staged (research): Uruguay 1900-1960, Paraguay 1906-1955, Peru 1912-1955, Chile pro 1933-1955, Ecuador 1922-1950, Mexico 1902-1954, Bolivia 1914-1942, Venezuela 1921-1940, Colombia 1948-1950, Rio 1906-1960, São Paulo 1902-1958; competitions without `country` | `origin/research docs/data/league_table_*`; `docs/data/staging/competitions.json:355-563` |
| F9 | Britain: England First/Second to 1965-66, Third sparse, Fourth 1965-66 only; **Scotland ends 1938-39** | research `league_table_*_first/second/third/fourth`, `scottish_results_*` |
| F10 | The 1965-66 staging season lists `countries: ["england"]` only; the 1965 calendar-year squads hold Libertadores XIs (R-177, Independiente etc.) | `docs/data/staging/seasons/1965-66/season.json`, `seasons/1965/squads.json` |
| F11 | `countries.json` = **200 modern states**, no dates; schema allows only name, continent, hemisphere, friendlyReach, one currency | `gamedata/core/countries.json`; `system/data/GameData.java:278-283` |
| F12 | Historical states missing: `germany` (one record), `russia`, `serbia`, `czech-republic`, `slovakia`; no `soviet-union`, `east-germany`, `yugoslavia`, `czechoslovakia` | `countries.json:235`, `:338`, `:751`, `:807` |
| F13 | `ireland` is **the IFA's Ireland** (IFA and Irish League point at it, `friendlyReach: british-isles`); no Northern Ireland / Republic split; staging `league-of-ireland` has no country | `countries.json:418`; `authorities.json:62-65`; staging `competitions.json:281` |
| F14 | Only Argentina has a currency (m$n, 11.45 per £ fixed, gold 5.04); one currency per career | `countries.json:33-43`; `data/Currency.java:16`; `engine/finances/CareerCurrency.java:58` |
| F15 | FIFA exists as an **authority** (1904, no parent edges) but not as a **body**; no confederation anywhere; DFB stored dissolved 1940, no 1950 refounding; AAFL has no later names (AFA) | `authorities.json:265-277`, `:279-287`, `:450-462` |
| F16 | `era/bodies.json` = 8 bodies (ifab, fa, football-league, sfa, faw, ifa, scottish-league, aafl); GBH-02 schema (kind, parents, dated members, powers) is in and ready to take FIFA and confederations | `era/bodies.json:2`, `:591` |
| F17 | Founded leagues of a calendar-year country are built only in a career on that calendar; elsewhere the AI digest follows them. This is the switch Argentina's graduation must generalise | `system/DatabaseLoader.java:915-935` |
| F18 | Per-season calendars per country exist (`countryCalendars`, MC-03), read at load for the career; nothing runs several calendars as a world | `DatabaseLoader.java:833-849`; `engine/temporal/CalendarRules.java:273` |
| F19 | Football League hard-coded in the season engine (re-election, era places) | `engine/season/Leagues.java:27`; `engine/season/ReElectionManager.java:1198-1227` (COMPETITIONS_V2 owns it) |

## 2. The four tiers

| Tier | Countries | In the world | Clubs | People |
|---|---|---|---|---|
| **T1** playable, full pyramid | England, Scotland, **Argentina** (D72 amendment) | every division as researched, played by the full engine in every 1965 career; feeders (non-League, interior leagues) as names | full records, grounds, finances | sourced squads (D72 Q3), generated fill (D65) |
| **T2** playable top flight | Italy, Spain, West Germany, France, Netherlands, Portugal | top flight full engine; second tier AI (§5) | top flight full; second tier AI records | top flight sourced stars + fill; second tier generated around names |
| **T3** AI top flight | rest of UEFA (~24 + Wales and the two Irelands), the 9 other CONMEBOL members, Mexico | one AI league each (§5), real tables as history | AI records (L1, §5.2) | generated around sourced stars |
| **T4** national side | rest of FIFA | no league; see NATIONAL_SIDES | none | a national pool |

A country's tier is **data per world pack**, not code: the same Argentina is T1 in the 1965 pack and AI-only in the 1893
pack's English careers today. Promotion of a country between tiers is a pack change (§6 for Argentina).

## 3. Countries, 1965-66

Calendar codes: **AM** Aug-May, **SJ** Sep-Jun, **CY** calendar year (spring to late autumn north, Mar/Apr-Dec south).
Currency = the 1965 unit's code (rates: ECONOMY_1965). Data = what Futtoboru holds today (F6-F10).

### 3.1 T1

| Country | Pyramid 1965-66 | Cal. | Money | Body | Data |
|---|---|---|---|---|---|
| England | Div 1 22, Div 2 22, Div 3 24, Div 4 24 (92); 2 up/2 down, 4 between 3 and 4, bottom 4 of Div 4 seek re-election; goal average. Feeders as names: Southern League, Isthmian, Athenian, Midland, Cheshire County, Lancashire Combination *(verify list)* | AM | £sd (to 1971) | FA (1863), Football League (1888) | 4 tables, Div 1-2 results, 19 squads (partial) |
| Scotland | Division One 18, Division Two 19; 2 up/2 down. Feeders: Highland League, East of Scotland League *(verify)*; junior grade as a pool | AM | £sd | SFA (1873), Scottish League (1890) | tables end 1938-39 |
| Argentina | §3.2 | CY | peso m$n (to 1969 *(verify)*) | AFA | Primera 1893-1960 (research); AI league; no lower divisions |

Wales has no national league: Cardiff, Swansea, Newport and Wrexham are Football League clubs (T1 England); the Welsh
League as names; the **Welsh Cup** runs with English-pyramid entrants and its winner goes to the CWC (CONTINENTAL_CUPS).

### 3.2 Argentina at T1 depth

| Level | 1965 *(all sizes and names to verify, research batch in RESEARCH_PLAN_1965)* | Notes |
|---|---|---|
| Primera División | 18 clubs 1965, 20 in 1966; no relegation in those years per the gap page | Boca champions 1965, Racing 1966 |
| Primera B | second division, promotion to the Primera | the old Segunda División, renamed *(verify year)* |
| Primera C | third division | *(verify)* |
| Primera D | fourth, the amateur entry level | *(verify existence in 1965)* |
| Interior | affiliated provincial leagues: Liga Rosarina, Liga Cordobesa, Liga Tucumana, Liga Mendocina, Liga Santafesina... *(verify which, and how affiliated)* | names-only feeders (like English non-League), Q6; Rosario Central and Newell's already in the AFA's Primera (since 1939 *(verify)*) |

Body: the AAFL of 1893 is today's AFA; names by date (Argentine Football Association 1903, Asociación del Fútbol
Argentino from the 1934 merger *(verify)*) go on the authority as a `nameHistory`, id unchanged (F15). Professional
since 1931 (`amateurUntil`, `authorities.json:456`). **Structural change ahead:** the 1967 split into Metropolitano and
Nacional brought interior clubs into the top flight *(verify)*; a 1965 career runs into it in its third season, so it
must be a dated structural record (GOVERNING_BODIES D64: real-dated in Historical, rolled in Living History), owned by
COMPETITIONS_V2.

Press (data, `press/papers.json` `country`, ARG-PLAY-5 pattern): La Nación (1870), La Prensa (1869), La Razón (1905),
Clarín (1945), Crónica (1963), El Gráfico (weekly, 1919), Buenos Aires Herald (1876, already stored) *(verify dates)*.

### 3.3 T2 (top flight full, second tier AI)

| Country | Top flight | Second tier (AI) | Cal. | Money | Body |
|---|---|---|---|---|---|
| Italy | Serie A 18 | Serie B 20 (Serie C 3×20 names) | SJ | lira | FIGC (1898) |
| Spain | Primera 16 | Segunda 2×16, promoción play-offs | SJ (Sep-May) | peseta | RFEF (1913 *(verify)*) |
| West Germany | Bundesliga 18 (16 in 1964-65) | 5 Regionalligen (Nord, West, Südwest, Süd, Berlin) + promotion round | AM | Deutsche Mark | DFB (refounded 1950 *(verify)*) |
| France | Division 1 20 *(verify size)* | Division 2 | AM | new franc (1960) | FFF (1919) |
| Netherlands | Eredivisie 16 | Eerste Divisie (Tweede as names) | AM | guilder | KNVB (1889) |
| Portugal | Primeira 14 | Segunda (North/South zones) | SJ | escudo | FPF (1914 *(verify)*) |

### 3.4 T3 (AI top flight)

UEFA (sizes and calendars all *(verify)*; the gap page counts 33 UEFA members):

| Country (1965 state) | League | Cal. | Money | Body |
|---|---|---|---|---|
| Northern Ireland | Irish League 12 | AM | £sd | IFA (1880) |
| Republic of Ireland | League of Ireland 12 | AM | Irish pound | FAI (1921) |
| Belgium | Division I 16 | AM | Belgian franc | KBVB/URBSFA (1895) |
| Austria | Nationalliga 14 | AM | schilling | ÖFB |
| Switzerland | Nationalliga A 14 | AM | Swiss franc | SFV/ASF (1895) |
| Sweden, Norway, Denmark, Finland, Iceland | Allsvenskan 12, 1. divisjon 10, 1. division 12, Mestaruussarja 10, 1. deild 6 | CY | krona, krone, krone, markka, króna | SvFF, NFF, DBU (1889), SPL, KSÍ |
| Soviet Union | Class A, first group | CY | rouble | USSR football federation |
| Poland, Czechoslovakia, Hungary, Romania, Bulgaria, East Germany, Albania | I liga, 1. liga, NB I, Divizia A, A Group, DDR-Oberliga, Kategoria e Parë | mixed: Hungary CY in the 1960s *(verify)*, others AM/SJ | złoty, koruna, forint, leu, lev, Mark (MDN), lek | PZPN, ČSFS, MLSZ, FRF, BFS, DFV, FSHF |
| Yugoslavia | Prva liga 16 | AM | dinar | FSJ |
| Greece, Turkey | Alpha Ethniki, 1. Lig | SJ | drachma, Turkish lira | EPO, TFF |
| Cyprus, Malta, Luxembourg | First Division, Premier, Nationaldivision | SJ | Cypriot pound, Maltese pound, Lux. franc | CFA, MFA, FLF |

Eastern bloc and Nordic leagues are amateur or state-amateur (TRANSFERS_ABROAD: no exits, no fees). Spain, Portugal,
Italy and West Germany carry dated foreign-player rules (TRANSFERS_ABROAD).

CONMEBOL + Mexico (all CY except Mexico):

| Country | League 1965 | Money | Body | Data (F8) |
|---|---|---|---|---|
| Brazil | **no national league**: state championships (Paulista, Carioca, Mineiro, Gaúcho...) + Taça Brasil (to the Libertadores) + Torneio Rio-São Paulo | cruzeiro (old) | CBD (1914) | Rio to 1960, SP to 1958 |
| Uruguay | Primera | peso uruguayo | AUF (1900) | to 1960 |
| Chile | Primera División | escudo (1960-75) | FFCh (1895) | pro to 1955 |
| Paraguay | Primera | guaraní | APF (1906) | to 1955 |
| Peru | Primera | sol de oro | FPF (1922) | to 1955 |
| Colombia | Primera (DIMAYOR) | peso colombiano | FCF | 1948-50 |
| Ecuador | Campeonato Nacional (from 1957 *(verify)*) | sucre | FEF | to 1950 |
| Bolivia | Liga de La Paz / national *(verify)* | peso boliviano | FBF | to 1942 |
| Venezuela | Primera | bolívar | FVF | to 1940 |
| Mexico (CONCACAF) | Primera 16, Segunda | peso mexicano | FMF (1927) | to 1954 |

Brazil is the one T3 country whose "top flight" is a set of state leagues: model each state championship as its own AI
league (Paulista and Carioca first), the Taça Brasil as a cup (COMPETITIONS_V2), so one manifest shape covers it.

### 3.5 T4

Every other FIFA member (about 120 in 1965 *(verify)*): Africa, Asia, CONCACAF beyond Mexico, Oceania, plus Japan
(Japan Soccer League founded 1965, Q4). National sides only (NATIONAL_SIDES). Flavour facts that touch this page: the
African associations withdrew from the 1966 qualifying over the single Africa/Asia/Oceania place, and North Korea
qualified *(verify)*.

## 4. Historical states and the bodies above them

### 4.1 States of 1965 against `countries.json` (F11-F13)

| 1965 state | Today's record | Proposal |
|---|---|---|
| West Germany (FRG, 1949-1990) | `germany` | keep `germany`, add `nameHistory` "West Germany" 1949-05-23..1990-10-02 (FIFA and DFB continuity; saves keep the id) (Q1) |
| East Germany (GDR, 1949-1990) | none | new `east-germany`, `from`/`until`, `successors: ["germany"]` |
| Soviet Union (1922-1991) | `russia` and 14 others | new `soviet-union`, `from`/`until`, `successors` = the 15 modern ids; a club's 1965 country is the USSR, its place keeps the modern country (Q2) |
| Yugoslavia (1918/1945-1992) | `serbia`, `croatia`, ... | new `yugoslavia`, successors the seven modern ids |
| Czechoslovakia (1918-1992) | `czech-republic`, `slovakia` | new `czechoslovakia` |
| Northern Ireland / Republic of Ireland | `ireland` (= the IFA's Ireland) | keep `ireland` for the IFA side with `nameHistory` "Northern Ireland" from 1921; new `republic-of-ireland` from 1921 for the FAI and the League of Ireland (Q3) |
| Colonies and renamed states (Angola and Mozambique Portuguese, Congo-Léopoldville, Ceylon, Burma, Rhodesia, UAR for Egypt...) | modern ids | T4 only: `nameHistory` on the modern id is enough; no new ids unless a national side needs one (NATIONAL_SIDES) |

Rules: `from`/`until` absent = always existed (today's 200 records parse unchanged); a record outside its dates is not
offered in New Game and fields no national side; people born in a dissolved state keep their birth record and gain the
successor only for display ("born Kyiv, USSR"). `continent` stays geography; confederation is a dated membership on the
body (§4.2), because they differ (Israel in the AFC to 1974, Turkey in UEFA, Australia OFC 1966 *(verify)*).

### 4.2 FIFA and the confederations in `era/bodies.json`

GOVERNING_BODIES §2.1 already defines the kinds `world` and `confederation`; this page fills them. Today FIFA is only an
authority (F15).

| Body id | Kind | Founded | Members in 1965-66 | Powers held (GOVERNING_BODIES §2.3) |
|---|---|---|---|---|
| `fifa` | world | 1904-05-21 *(verify)* | ~120 associations, dated joins and leaves (British in 1946, *(verify)*) | `internationals` (World Cup), a seat on the IFAB (from 1913) |
| `uefa` | confederation | 1954-06-15 *(verify)* | 33 *(verify)* | `competition` for EC, CWC (1960-61 first *(verify)*); not the Fairs Cup (its own committee to 1971 *(verify)*) |
| `conmebol` | confederation | 1916-07-09 | 10 | `competition` Libertadores, Copa América |
| `concacaf` | confederation | 1961-09-18 | Mexico + the rest | Champions' Cup (1965 void) |
| `afc`, `caf` | confederation | 1954-05-08, 1957-02-08 | T4 | African Champions Cup (news only) |
| `ofc` | confederation | 1966 *(verify date)* | founded during the era: a dated record that opens mid-career | none at start |

Each national association of T1-T3 becomes a body with a `parents` edge to `fifa` and its confederation, dated. Bodies
of T1 and T2 get `powers` (eligibility, wages-transfers, competition); T3 associations get only identity and parents
(no player seat reaches them). No new body has a `meets` (so no meeting fires, as GBH-03); a GB-5 seat (FIFA/UEFA
delegate) is a later card in MANAGER_CAREER / GOVERNING_BODIES §4.1.

## 5. AI leagues: from one Argentine CSV to ~40 leagues

### 5.1 What generalises and what stays

Stays (F4): a season is a pure function of seed + league + year; no save version moves for scores; real seasons play
back on their dates; generated seasons are labelled (D65). Argentina's RNG fork key stays byte-identical, so
`ForeignLeaguesTests` and the card test pass unchanged.

Changes:

| Today (F1-F5) | Generalised |
|---|---|
| one league, constants | a **manifest** of leagues (`foreign/leagues.json`), one CSV each (`foreign/<league-id>.csv`, today's row format) |
| `runs(game)` | `runs(game, leagueId)`: the league is foreign in this world when its country's tier is T3, or it is a T2 second tier, or (until §6) Argentina outside an Argentine career |
| one opening rule (Sun on/after 23 Apr) | opening, closing, round day and calendar from the manifest (country default: AM/SJ/CY) |
| 2 points, goal average | points and tie-break from the manifest (the `CompetitionRules` keys COMPETITIONS_V2 defines) |
| closed membership | relegation by `swap`: bottom N leave for a named pool of second-tier clubs, top of the pool enters (seeded), Q9 |
| strength from last ppg | strength from the club's AI squad when it has one (L1), else last ppg (L0) |
| one Competitions row, one paper block | one row per league grouped by confederation; the paper prints at most `PAPER_LINES` across leagues, picking those of interest (a continental opponent, an ex-player's club, the champions) |

### 5.2 Detail levels

| Level | What exists | Used by |
|---|---|---|
| L0 scores | today's `Season` | history before the pack, minor T3 leagues until research |
| L1 AI club | a club record (`aiOnly: true`), ground name and capacity, a squad generated deterministically from seed + club + season around sourced stars (D65 `placeholder`), ageing and retiring; no finances beyond a wealth band | every T3 top flight and T2 second tier; needed because continental ties need line-ups and TRANSFERS_ABROAD needs men to buy |
| L2 full | the full engine | T1 and T2 top flights |

An L1 squad is created when the league first runs in the career and then saved (men move, age and transfer), so from
L1 up the league is no longer a pure function: its scores stay seeded and unsaved, its people are saved. A match
between an L1 club and the player's club uses the real match engine (CONTINENTAL_CUPS).

### 5.3 Data shape: the manifest

```json
{
  "id": "uruguayan-primera-division",
  "country": "uruguay",
  "tier": "T3",
  "level": 1,
  "calendar": "CY",
  "opening": {"month": 4, "day": 15, "weekday": "SUNDAY"},
  "rounds": "double-round-robin",
  "points": {"win": 2, "draw": 1}, "tieBreak": "goal-average",
  "detail": "squads",
  "relegation": {"mode": "swap", "count": 1, "pool": ["...second-tier club ids"]},
  "resource": "foreign/uruguayan-primera-division.csv",
  "firstYear": 1900,
  "textKey": "foreign_uruguayan-primera-division_name",
  "confidence": "unverified", "sources": ["https://www.rsssf.org/..."],
  "notes": "real tables 1900-1960 (research); generated after, labelled (D65)"
}
```

Rules: `opening` is used for generated seasons only; `relegation` absent = closed membership (today's rule, kept for
Argentina until §6); `detail` takes the LEAGUE_DETAIL words (old `L0`/`L1`/`L2` read as aliases, `Detail.parse`); `squads` needs club records in `clubs.json`; Brazil's state leagues are entries with
`country: brazil` and `region`; a T2 second tier is an entry with `level: 2` and `promotesTo` the T2 top flight
(the link itself is a COMPETITIONS_V2 qualification edge). `build_foreign.py` reads the manifest and writes every CSV
from `docs/data/league_table_*` and `results_*`.

### 5.4 Countries v2 shape (`countries.json`, all fields optional)

```json
{
  "id": "soviet-union", "name": "Soviet Union", "continent": "europe",
  "from": "1922-12-30", "until": "1991-12-26",
  "successors": ["russia", "ukraine", "georgia", "...the other twelve"],
  "nameHistory": [{"from": "1922-12-30", "name": "Soviet Union"}],
  "calendar": "CY",
  "tierByPack": {"1965-66": "T3"},
  "confidence": "unverified", "sources": ["..."]
}
```

`calendar` is the default for its AI leagues (a pack's `countryCalendars` overrides it per season); `tierByPack` may
instead live in the pack's `season.json` (Q8); currency stays where ECONOMY_1965 puts it (it replaces the single
`currencyPerPound` of F14 with dated rates).

## 6. Argentina: from AI-only to full T1

| Stage | Argentina in an Argentine career | Argentina in any other career |
|---|---|---|
| today | 1891/1893 starts: the Primera, played (ARG-PLAY) | AI digest, scores only (F5) |
| S1 manifest | unchanged | the same digest through the manifest, byte-identical |
| S2 L1 | unchanged | Primera at L1: AFA clubs with squads (Boca, River, Racing, Independiente, San Lorenzo... as sourced stars + fill), so Libertadores ties and sales to Europe work |
| S3 pyramid data | Primera, B, C, D as COMPETITIONS_V2 data with promotion; AFA authority/body with names by date; press; interior leagues as names | same data |
| S4 T1 in the world | a 1965 start ("1965", CY) plays any AFA division | **all three T1 pyramids run in the full engine in every 1965 career**, each on its own calendar (COMPETITIONS_V2 world calendar); the digest is retired for Argentina in packs where it is T1 |

The switch is `DatabaseLoader.foundsInThisCareer` (F17): today "a calendar-year country founds only in a career on its
calendar"; generalised to "a league founds in the world when its country's tier in this pack is T1 or T2 (L2), else the
foreign manifest follows it". Prerequisites: ARG-PLAY-2/2b (the English-year windows), the multi-calendar world loop
(COMPETITIONS_V2), the L1 club records (§5.2). The chronological path (D56) stays: a career begun in 1893 reaches 1965
with Argentina's pyramid grown by its founded divisions (Segunda División and lower, dated records from research);
1939-65 history is tables, champions and cup winners only (D72 Q5).

## 7. Build cards (45-minute lanes, dependency order)

S one session, M a long one. Every card keeps Historical identity and today's ForeignLeagues tests green; new numbers
`placeholder` (D30); unit + headless screen tests (D46).

| # | Card | Size | Depends | Content |
|---|---|---|---|---|
| W65-01 | Countries v2 schema | S | none | optional `from`, `until`, `successors`, `nameHistory`, `calendar` in `GameData` spec and `validate.py`; display name by date; 200 records parse identical |
| W65-02 | Historical states | S | W65-01, Q1-Q3 | `soviet-union`, `east-germany`, `yugoslavia`, `czechoslovakia`, `republic-of-ireland`; `germany` and `ireland` names by date; New Game hides out-of-date states; test per state |
| W65-03 | FIFA + confederations as bodies | S | GBH-02 (done) | `fifa`, `uefa`, `conmebol`, `concacaf`, `afc`, `caf`, `ofc` in `era/bodies.json` linked to authorities; no `meets`; validator: parents founded first |
| W65-04 | National associations T1-T3 | M | W65-03, research | authorities + bodies for ~45 associations, dated FIFA/confederation edges; AFA `nameHistory`; DFB refounded 1950; powers on T1/T2 only |
| W65-05 | Foreign manifest, Argentina migrated | S | none | `foreign/leagues.json`, loader; Argentina as the only entry; byte-identical (existing tests unchanged) |
| W65-06 | Multi-league ForeignLeagues API | M | W65-05 | `runs/season/yearsOn` by league id, cache and fork keys by id; Competitions rows per league, paper cap across leagues; card and paper tests |
| W65-07 | build_foreign.py for many leagues | S | W65-05 | CSV per manifest entry from staged tables: Uruguay, Paraguay, Peru, Chile, Ecuador, Mexico, Bolivia, Venezuela, Colombia, Paulista, Carioca (F8); `test_build_foreign.py` |
| W65-08 | Generated seasons by manifest | M | W65-06 | calendar, opening, points and tie-break from the manifest; northern AM/SJ seasons keyed by start year; tests per calendar |
| W65-09 | Swap relegation for AI leagues | S | W65-08 | `relegation.mode swap` with a named pool; seeded; closed membership stays the default |
| W65-10 | L1 AI clubs and squads | M | W65-06, TRANSFERS_ABROAD design | `aiOnly` club records; seeded squads around sourced stars, saved once created; strength from squad; test: same seed, same squad |
| W65-11 | 1965 world pack shell | S | W65-02, W65-04, W65-05 | staging `seasons/1965-66` countries T1-T3 with tiers; `seasons/1965` for the CY countries; manifest entries for every T3 league (L0 until research) |
| W65-12 | Argentina pyramid data | M | research batch (RESEARCH_PLAN_1965), COMPETITIONS_V2 pyramid schema | Primera B/C/D competitions and 1965 clubs; interior leagues as names; press papers; staging only |
| W65-13 | Tier switch (Argentina graduates) | M | W65-12, COMPETITIONS_V2 world calendar, ARG-PLAY-2/2b | `foundsInThisCareer` by tier; Argentina T1 in the 1965 pack; digest retired there; England 1888 careers unchanged |
| W65-14 | Competitions screen by tier | S | W65-06 | countries grouped by confederation with tier badge; headless layout test |

Order: W65-01, W65-03 and W65-05 in parallel now; then W65-02, W65-06, W65-07; then W65-08, W65-04 (with research),
W65-09, W65-14; W65-10 after the TRANSFERS_ABROAD design; W65-11; W65-12 and W65-13 after COMPETITIONS_V2's pyramid and
calendar cards.

## 8. Open questions for the producer (recommended answer first)

**Decided (D73, producer 2026-12-06):** all as recommended except **Q1 B**: a new `west-germany` id 1949-1990, merged back into `germany` in 1990; and **Q5 replaced** by a new direction: the detail each league level runs at, per country, is a New Game parameter (later changeable in a running game), so a player can run e.g. the Primera at full detail and the Primera B as AI-only/low detail; tiers become default presets (Q7 L1 default, Q8 pack defaults overridable in New Game). Design in LEAGUE_DETAIL.md.


1. **West Germany.** Keep the id `germany` with the dated name "West Germany" 1949-1990? *Recommended: yes* (FIFA and
   DFB continuity, no save change). Alternative: a new `west-germany` id, merged back in 1990.
2. **USSR, Yugoslavia, Czechoslovakia.** New historical ids with `successors`, clubs belonging to the 1965 state and
   places to the modern one? *Recommended: yes.* Alternative: clubs under the modern state (Dynamo Kyiv = Ukraine), the
   state shown only in text.
3. **The Irelands.** `ireland` stays the IFA's side (named Northern Ireland from 1921), new `republic-of-ireland` for the
   FAI? *Recommended: yes* (IFA and Irish League already point at `ireland`). Alternative: rename `ireland` to the
   Republic and add `northern-ireland`, migrating the IFA records.
4. **Japan.** T4 as D72 says (JSL 1965 as a history line)? *Recommended: yes.* Alternative: T3 AI league (the gap page
   counted it in its ~45).
5. **Argentina in other careers.** As T1, does Argentina's full pyramid run in the full engine in every 1965 career (an
   English one too)? *Recommended: yes, T1 means the same everywhere.* Alternative: full only in an Argentine career,
   Primera at L1 elsewhere.
6. **Interior leagues.** Names-only feeders as English non-League? *Recommended: yes*, the 1967 Nacional brings their
   clubs in as dated records. Alternative: playable interior leagues (much more research).
7. **T3 detail.** L1 (AI clubs with saved squads) for every T3 top flight? *Recommended: yes* (continental ties and
   transfers need men). Alternative: L0 scores, men only for clubs drawn in a cup.
8. **Where the tier lives.** In the pack (`season.json` per country)? *Recommended: yes*, a world pack decides tiers.
   Alternative: `tierByPack` on the country record.
9. **AI relegation.** Swap with a named second-tier pool in generated seasons? *Recommended: yes.* Alternative:
   today's closed membership for all AI leagues.
10. **Wales.** Welsh clubs in the English T1 pyramid, the Welsh Cup a T3-style cup feeding the CWC? *Recommended: yes.*
    Alternative: treat Wales as T4 with the Welsh Cup as news.
