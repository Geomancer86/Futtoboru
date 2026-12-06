# Transfers abroad: moves across borders and the post-1946 contract rules (DSN-1965-TRF, D72)

Status: **design only, nothing built.** Written 2026-12-06 against develop `69227b26a`; the code and data named below
were read, nothing was run. Read with: ROADMAP D72 (the 1965-66 era, T1 England + Scotland + Argentina), D31 (AI clubs
get every system), D46 (words + stars), D30/D65 (placeholders, generated fill), D71 (Argentina, strict amateurism);
[RECRUITMENT_AND_TRIALS.md](RECRUITMENT_AND_TRIALS.md) (signing, registration, poaching),
[RETAINED_LIST.md](RETAINED_LIST.md) (the April list), [GOVERNING_BODIES.md](GOVERNING_BODIES.md) (powers
`wages-transfers` and `eligibility`), the gap analysis `futtoboru-private/modern-era/1965-66.html` §4-§5 row 6.

Siblings written in parallel own their own ground; this page only points at them: **ECONOMY_1965** (exchange rates,
wage and fee levels, signing-on money as a cost), **ERA_RULES_1946_1966** (the era events list and their dates),
**WORLD_1965** (countries, historical states, FIFA and confederations, tiers), **NATIONAL_SIDES** (who may be capped,
call-ups of men abroad), **MANAGER_CAREER** (who negotiates in 1965: manager or secretary), **COMPETITIONS_V2**
(leagues per country), **RESEARCH_PLAN_1965** (batches and sources).

Facts marked *(verify)* are from general reference and go to research before any core edit. Facts without the mark
are either sourced in core already or were checked on 6 Dec for the gap analysis.

## 1. What exists today (the starting point)

| Piece | What it does | Limit this page removes |
|---|---|---|
| `TransferFees` (`futtoboru-core/src/main/java/com/rndmodgames/futtoboru/engine/recruitment/TransferFees.java:16-34`) | retain and transfer from 1 Sep 1893 (`league.retainAndTransfer`, `:37`), the £350 fee cap 1908-09 (`league.transferFeeCap`, `:38`, `:93-103`); opening fee = 20-30 weeks of the offered wage (`:41-42`, `:121-126`, placeholder) | reads the profile for `Leagues.FOOTBALL_LEAGUE` only (`:62`); fees in pence, pounds only (`:53`); no deadline, no loans, no Eastham |
| `WageCap` (`.../engine/contracts/WageCap.java:17-28`) | the League's maximum wage £4 (1901), £5 (1910), £9 (1920), £8 (1922); cap of a season = value on 1 Sep (`:50`); League clubs only (`:59-64`) | **no abolition event: £8 still binds every League club in 1965**; no other country's cap (West Germany) |
| era events (`.../resources/gamedata/core/era/events.json`) | `league-1893-retain-and-transfer` (`:645`), `league-1901-maximum-wage` (`:970`), `league-1908-transfer-fee-cap` (`:1218`), withdrawn 1909 (`:1249`), wage steps 1910/1920/1922 (`:1328`, `:1576`, `:1633`); baseline zeros in `era/baseline.json:73-75` | the event list ends with `league-1946-resumption` (plus one 1993 IFAB event): nothing from 1946 to 1966 |
| `Poaching` (`.../engine/recruitment/Poaching.java:36-52`) | close-season approaches before 1893 (`season()`, `:76-78`); from 1893 an approach carries a fee the club must accept (`:50-52`); AI clubs approach AI clubs' men on Mondays (D31, `:57-58`, `:94`) | domestic only; one market; no foreign buyer |
| `ContractManager` (`.../engine/contracts/ContractManager.java:49-66`) | 16 April retained list, 1 May rollover, every club alike; a retained man who refuses is held (`heldByRetain`, `:934-942`); League clubs only (`retainsAtRollover`, `:945-948`); strict amateur rollover (`:951-954`) | one-season engagements only; no multi-year contract, option year, tribunal or free transfer |
| retained list (`.../engine/contracts/RetainedListState.java:10-15`, RETAINED_LIST.md) | CLOSED / OPEN 16-30 April / SETTLED | the 1963 reform (terms no worse, appeal) not modelled |
| `NationalityModifier` (`.../data/NationalityModifier.java:4-21`) | attribute bonuses by nationality (England +2 strength...) | says nothing about eligibility or foreign status; nationality is `Person.country` (`.../data/Person.java:33-35`), parents' origin `Person.parentsOrigin` (`:85-92`) already exists (useful for oriundi) |
| SFA bar (`.../data/Player.java:736-745`, `Registrations.scottishBan`, `.../engine/recruitment/Registrations.java:82-85`) | a Scot who went south as a professional before 1893: no Scottish club, no cap | the only cross-border rule in the game today; the pattern (a dated bar on a man, kept on the man) is the one to generalise |
| Argentina (D71) | `Amateurism.strict` by the body's `amateurUntil` (`.../engine/era/Amateurism.java:13-24`, `:59-62`; AAFL to 1931 in `authorities.json:456`): no wages, fees or retain (`TransferFees.java:78-80`); the under-the-table lever `AmateurismoMarron` (`.../engine/recruitment/AmateurismoMarron.java:30-49`) | ends in 1931 with nothing after it: no Argentine professional system, no *pase*, no 1948 strike, no exports |

The good news: `EraProfile.at(day, country, competition)` already resolves parameters by date, country and
competition, and the power `wages-transfers` / `eligibility` of GOVERNING_BODIES §2.3 already names who owns them.
Nothing here needs a new resolver; it needs new parameters, new events and a market that spans countries.

## 2. The model: one rulebook per body, three gates per move

### 2.1 Market parameters (era params, resolved per country and competition)

Every rule is an era parameter owned by a body (power in brackets), set by dated events (ERA_RULES_1946_1966 lists
them; this page defines what they mean). Absent = the open default shown.

| Param | Values | Default | Power | Meaning |
|---|---|---|---|---|
| `transfer.system` | `FREE` / `RETAIN_1893` / `RETAIN_1963` / `PASE` / `LIFE_CONTRACT` / `STATE` | FREE | wages-transfers | how a club holds a man at the end of his term (§4) |
| `transfer.feeCap` | money in the body's currency, 0 = none | 0 | wages-transfers | replaces `league.transferFeeCap`, which becomes England's row |
| `wage.max` | money a week (or month), 0 = none | 0 | wages-transfers | replaces `league.maxWagePerWeek`; West Germany's is monthly |
| `transfer.deadline` | MM-DD, none | none | competition | after it a man signed may not play in the league this season (§5.3) |
| `transfer.loans` | `{perSeason, fee}` | none | wages-transfers | temporary transfers (England from 1966-67: 2, no fee) |
| `transfer.signingOnMax` | money, 0 = none | 0 | wages-transfers | the most a club may pay a man to sign |
| `transfer.playerShare` | 0-1 | 0 | wages-transfers | share of the fee paid to the man *(verify any 1960s rule)* |
| `foreign.import` | `OPEN` / `RESIDENCY(years)` / `QUOTA(n)` / `CLOSED` | OPEN | eligibility | who may be registered from abroad |
| `foreign.counts` | list: `citizen`, `oriundo`, `colonial`, `home-nations` | `citizen` | eligibility | who counts as domestic for the quota |
| `foreign.onField` | n, none | none | eligibility | most foreigners in a team sheet (where the rule is on the field, not the books) |
| `exit.allowed` | `OPEN` / `AGE(n)` / `NONE` | OPEN | eligibility | may a man of this body sign abroad |
| `amateur.status` | `NONE` / `STRICT` / `STATE` | NONE | eligibility | generalises `amateurUntil`; `STATE` = paid by a ministry, works, army (East bloc) |
| `exile.selection` | `PICKED` / `NOT_PICKED` | PICKED | internationals | does the national side pick men playing abroad (NATIONAL_SIDES owns the effect) |

A body's currency comes from WORLD_1965; every money param is stored in it and converted by ECONOMY_1965's dated
rates. Scope: a param resolved for a club uses the club's league, then its country's association, then FIFA.

### 2.2 The three gates of a cross-border move

A move from club A (body X) to club B (body Y) on day *d* passes, in order:

1. **Exit (X):** `exit.allowed` at *d*, the man's own bars (an SFA-style ban, a strike blacklist, a defector's FIFA
   ban), and X's hold on him (`transfer.system`: a retained man needs A's consent and a fee).
2. **Clearance (FIFA, from 1904 for members *(verify)*):** X releases his registration to Y. If X or Y is outside
   FIFA (Colombia's DiMayor 1949-54) there is no clearance: he may go, but he is an outlaw at home (§6.3).
3. **Entry (Y):** `foreign.import` and `foreign.counts` at *d* for Y's league; a quota counts the men already on B's
   books (or team sheet, `foreign.onField`); residency starts a clock (§5.4).

Each gate that refuses gives a **why line naming the rule and the body**, as `WageCap.line` and `TransferFees.capLine`
do today ("The Italian federation registers no new foreign players."). AI clubs never try a move a gate refuses.

### 2.3 Fees between currencies

The buyer offers in its own currency; the seller sees the fee converted at ECONOMY_1965's rate on the day, rounded to
the seller's habit (whole pounds, thousands of lire). Both books record their own currency; the conversion line is
kept on the transfer record so a later rate change never rewrites history. A fee cap is tested in the cap owner's
currency. Opening fees for a foreign target scale from the man's value in the buyer's market (ECONOMY_1965 owns the
level tables; `TransferFees.FEE_WEEKS` stays England's placeholder). Placeholder (D30) until ECONOMY_1965 lands.

## 3. Timeline 1888-1966 (what the game must know, by date)

Rows already in core are marked **core**. All others are new events for ERA_RULES_1946_1966 (or the 1888-1939 packs).

| Date | Body | Rule | Status |
|---|---|---|---|
| 1885-1893 | SFA | professionals barred; a Scot paid in England loses Scottish football | **core** (`Player.sfaBanned`) |
| 1 Sep 1893 | Football League | retain and transfer | **core** |
| 1901-1922 | FA / League | maximum wage £4, £5, £9, £8 | **core** |
| 1908-09 | FA | £350 fee cap, withdrawn | **core** |
| 1891/1893-1931 | AAFL / AFA | strict amateurism; *amateurismo marrón* | **core** (D71) |
| 1927 | FIGC | Carta di Viareggio: no foreigners, *oriundi* allowed (Monti, Orsi) | *(verify)* |
| 1931 | Argentina | players' strike; professional Liga Argentina de Football breaks away; *pase* system | *(verify, §6)* |
| 1931 | FA / League | foreign professionals need 2 years' residence | gap analysis (checked) |
| 1932 | France | professional championship; the *contrat à vie* (held to age 35) | *(verify)* |
| 1934 | Argentina | amateur and professional bodies merge (AFA) | *(verify)* |
| 1946-1958 | League | maximum wage raised in steps from £8 to £20 *(verify each: ~£10 1946, £12 1947, £14 1951, £15 1953, £17 1957, £20 1958)* | new |
| 1948-49 | Argentina, Uruguay | players' strikes; Argentines leave for Colombia | *(verify, §6)* |
| 1949-1954 | Colombia | DiMayor outside FIFA ("El Dorado"); Pact of Lima 1951 returns men by end 1954 | *(verify)* |
| 1950 | England | Franklin, Mountford, Mitten go to Santa Fe (Bogotá); suspended on return | *(verify)* |
| 1954 | Netherlands | professionalism | *(verify)* |
| 1956-57 | Hungary | defectors after 1956 (Puskás, Kocsis, Czibor) banned by FIFA ~18 months, then sign in Spain | *(verify)* |
| 1957 | Argentina | Sívori, Maschio, Angelillo to Italy; AFA stops picking exiles | *(verify)* |
| 18 Jan 1961 | League | maximum wage abolished under PFA strike threat (Haynes £100 a week) | gap analysis (checked month; day *(verify)*) |
| 1961-62 | England / Italy | Greaves, Law, Hitchens, Baker go to Italy; Greaves and Law return | *(verify fees)* |
| 1962 | RFEF | no new foreigners; *oriundos* allowed | gap analysis (checked) |
| 1963 | DFB | Bundesliga: salary cap ~1,200 DM a month, fee cap ~50,000 DM | **unverified** |
| 4 Jul 1963 | High Court | Eastham v Newcastle: retain and transfer an unlawful restraint of trade; new retain system | checked year; day *(verify)* |
| 1965-66 | DFB | 2 foreigners per club | **unverified** |
| summer 1966 | FIGC | no new foreigners (after the World Cup) to 1980 | gap analysis (checked) |
| 1966-67 | League | loans: 2 a season, no fee | gap analysis (checked) |
| later | | France *contrat à temps* 1969 *(verify)*; Bundesliga caps dropped 1972 *(verify)*; Spain reopens 1973; England freedom of contract 1978 and residency rule ends 1978; Italy reopens 1980; Bosman 1995 | notes for later packs |

## 4. Holding systems (`transfer.system`)

| System | Who | At the end of his term | In the game |
|---|---|---|---|
| `FREE` | before 1893 in England; most amateur bodies | free to sign anywhere | today's pre-1893 path (`Poaching`) |
| `RETAIN_1893` | Football League 1893-1963 | retained on terms the club names; a man who refuses is held, cannot play, cannot leave without a fee | today's `heldByRetain` |
| `RETAIN_1963` | Football League after Eastham | the club must offer terms **no worse** than his last; if it neither offers nor lists him he is free; a man retained or listed who disputes it appeals to an independent tribunal *(verify mechanism: League Management Committee then a joint tribunal)*; he is paid while the dispute runs | new: the April list gains the "no worse" check and an Appeal button |
| `PASE` | Argentina from 1931 *(verify)*, much of Latin America | the club owns his *pase* (registration) indefinitely; a sale needs the club; a free *pase* only by club grant or after a dispute | new; close to `RETAIN_1893` without the season wage obligation *(verify)* |
| `LIFE_CONTRACT` | France 1932-1969 *(verify)* | bound to his club to age 35 | new; T2 only, AI-run unless France becomes playable |
| `STATE` | USSR and East bloc | he belongs to a works, army or police club; no sale, transfers by ministry order | new; AI only, `exit.allowed = NONE` |

Contract length: engagements become **multi-season** from 1946 in every T1/T2 country (one to three years, option
year where sourced *(verify)*); the 16 April list and 1 May rollover stay England's dates, read from the club's
calendar (`ContractCalendar`) so Argentina keeps its December list (ARGENTINA_PLAYABLE §1).

## 5. England 1946-1966 in detail

### 5.1 Maximum wage, then none
New events lift `wage.max` in steps to £20 (1958) and set it to 0 on 18 Jan 1961 *(day verify)*. Engagements signed
under the cap keep their terms; from the abolition day a man may ask for new terms at once (the PFA's point), so the
day after it opens a **wage rush**: every first-team man asks within weeks (seeded, stream `wage:rush:<club>:<man>`),
stars first. AI clubs answer by their money and his value. `WageCap` keeps working unchanged: it reads 0 and binds
nobody. The 1961 event is the single most urgent row: without it a 1965 career pays £8 a week.

### 5.2 Eastham (1963)
From the judgment day, `transfer.system = RETAIN_1963`. Retained-list effects (RETAINED_LIST §3.2): terms below his
current ones are refused with the why line; a man neither retained on terms nor listed is free at the rollover; a man
put on the transfer list keeps his wage until sold; an Appeal button sends a dispute to the tribunal, which answers in
2-4 weeks (seeded; may set him free, fix terms, or uphold the club). AI clubs obey the same checks (D31).

### 5.3 Transfer deadline
A man signed after the League's deadline (a date in March *(verify the day and the year it began)*) may not play in
the League this season without the Management Committee's consent; cup and friendly use follows the cup's rules.
The Transfers screen shows the deadline in the calendar strip; AI clubs stop buying for the run-in after it. No
transfer windows anywhere in 1965 (windows came in 2002): moves are open all year outside the deadline rule.

### 5.4 Foreign players
`foreign.import = RESIDENCY(2)` from 1931 to 1978 for the FA. Home-nations men (Scotland, Wales, Ireland north and
south) are not foreign (`foreign.counts` includes `home-nations`) *(verify the Republic of Ireland's status)*. A
foreign man may sign as an amateur and turn professional once his two years have run (the Trautmann path). A UK
work permit for a non-Commonwealth man is not modelled until research shows it bit *(verify)*.

### 5.5 Loans (1966-67)
From 1966-67 a club may loan out and take in up to 2 men a season, no fee; the borrower pays his wage *(verify who
paid)*; length to the end of the season or a set date; the parent may not recall *(verify)*. Loans are domestic only.

### 5.6 Signing-on fees, the player's share, agents
- Signing-on fee: capped at £10 for most of the maximum-wage era *(verify)*; free from 1961 *(verify)*. ECONOMY_1965
  owns the level; here it is a term of the offer and a refusal reason ("He wants £1,000 to sign.").
- Player's share of a fee: a man not asking to move received a share *(verify the 5% rule and its date)*.
- Agents: no licensed agents (FIFA licensing 1994 *(verify)*); in the 1960s a star might have a business manager
  (Bagenal Harvey, Jimmy Hill's era *(verify)*). Modelled as an optional **adviser** on a star's card who raises his
  asking terms and speeds a foreign approach; never a separate actor with its own books.

### 5.7 Scotland
Scotland has no maximum wage in the League sense *(verify)*, retain and transfer as England's *(verify)*, no foreign
rule found *(verify)*. Scots moving south are ordinary domestic moves inside the UK market (one currency, no gates).

## 6. Argentina at England depth (D72 amendment)

Argentina is T1: every division as researched, so its market must be as complete as England's, not a foreign AI
league. What follows is a research brief; every row is *(verify)* until R-batch rows land (RESEARCH_PLAN_1965).

### 6.1 Timeline

| Date | Rule |
|---|---|
| 1893-1931 | strict amateurism, under-the-table pay (core, D71): `amateur.status = STRICT` replaces `amateurUntil` |
| 1931 | players strike for freedom of contract (*libertad de contratación*); the big clubs found the professional Liga Argentina de Football; professionalism legal; the club keeps the man's *pase* |
| 1931-1934 | two bodies: professional league and the amateur association; merged in 1934 into the AFA |
| 1930s | exports to Italy as *oriundi* (Orsi, Monti, Guaita, after the 1927 Viareggio rule and 1930 World Cup) |
| 1944 | players' union Futbolistas Argentinos Agremiados founded |
| 1948 | union strike (minimum wage, freedom of contract, recognition); clubs finish the season with juniors |
| 1949-1954 | stars go to Colombia's El Dorado outside FIFA: Pedernera, Di Stéfano, Rossi (Millonarios) and many more |
| 1953 | Di Stéfano to Real Madrid after the Millonarios/River/Barcelona dispute |
| 1950s | exports to Italy, Spain, Mexico, Colombia after El Dorado |
| 1957 | Sívori (River to Juventus, a record fee), Maschio, Angelillo to Italy; AFA stops picking exiles; 1958 World Cup |
| 1960s | foreign players in the Primera: a quota of foreigners per club *(numbers unknown)*; Uruguayans and Paraguayans common |
| 1965-66 | Primera 18 (1965) / 20 (1966), Primera B, Primera C, the Aficionados division; interior leagues affiliated (Rosario in AFA since 1939) |
| 1973 | *Estatuto del Futbolista Profesional* (law 20.160): contracts, end of the perpetual *pase* (later pack) |

### 6.2 The Argentine market in the game
- **Money:** pesos m$n (D71), inflationary; ECONOMY_1965 owns the rate. Domestic fees in pesos; exports priced in
  the buyer's currency and converted, so a sale to Italy is a windfall in pesos (the real driver of the exports).
- **Holding:** `PASE`; the club decides; a player's refusal to play (`strike`) is a personal lever with spirits cost.
- **1948 strike as an event:** in a career that crosses 1948, the union strike is a dated event: senior men refuse
  to play, the secretary or manager fields juniors and amateurs (generated fill, D65), results count; foreign
  approaches (Colombia) spike, and El Dorado clubs pay without fees (no FIFA clearance, gate 2). Men who go are
  outlaws: suspended at home until the Pact of Lima (1951) amnesty brings them back by the end of 1954 *(verify)*.
- **Exiles and the national side:** `exile.selection = NOT_PICKED` after 1957 *(verify the span)*; NATIONAL_SIDES
  owns the effect, this page only sets the flag on the man's move.
- **Foreign men in Argentina:** `foreign.import = QUOTA(n)` per club from the date research finds; `foreign.counts`
  for naturalised and South American neighbours to research.
- **AI Argentine clubs** buy and sell across every division, export to Italy/Spain/Mexico/Colombia by the buyer's
  rules, and import Uruguayans and Paraguayans (D31). Their under-the-table lever ends in 1931; nothing replaces it
  but the *pase*.

## 7. The 1965-66 snapshot by country (T1/T2 playable rules, T3 AI rules)

| Country | Holding | Wage / fee cap | Foreign import | Exit | Notes |
|---|---|---|---|---|---|
| England | `RETAIN_1963` | none / none | residency 2 years | open | deadline March; loans from 1966-67 |
| Scotland | as England *(verify)* | none *(verify)* | open *(verify)* | open | southward drain to England |
| Argentina | `PASE` | none *(verify)* | quota *(verify)* | open | exports to Italy, Spain, Mexico, Colombia |
| Italy | retain *(verify form)* | none | quota (2 a club *(verify)*), **closed from summer 1966** | open | *oriundi* treated as Italian until the ban covers them too *(verify)*; men already registered stay |
| Spain | retain *(verify form)* | none | **closed 1962-73**, *oriundos* allowed | open | naturalised stars (Di Stéfano 1956, Puskás 1961 *(verify)*); *falsos oriundos* scandal 1972 *(verify)* |
| West Germany | retain *(verify)* | ~1,200 DM a month / ~50,000 DM **(unverified)** | 2 a club **(unverified)** | open | stars leave for Italy (Haller, Schnellinger *(verify)*) |
| France | `LIFE_CONTRACT` *(verify)* | *(verify)* | **unverified** | open | |
| Netherlands | retain *(verify)* | *(verify)* | *(verify)* | open | professional since 1954 *(verify)* |
| Portugal | retain *(verify)* | *(verify)* | league-wide rule **unverified**; colonial men (Angola, Mozambique) count as Portuguese | open | Eusébio, Coluna |
| USSR, Poland, Czechoslovakia, Hungary, Romania, Bulgaria, East Germany, Albania | `STATE` | n/a | none | **none** | defectors only, with a FIFA ban *(verify)* |
| Yugoslavia | `STATE`-like *(verify)* | n/a | none | `AGE(28)` *(verify)* | the one East exit route |
| Sweden, Norway, Denmark, Finland, Iceland | `FREE` | amateur | open | open | `amateur.status = STRICT`; a man turning pro abroad is lost to the national side *(verify per country and date)* |
| Colombia, Mexico, Brazil, Uruguay... (T3) | `PASE` *(verify)* | *(verify)* | quota *(verify)* | open | AI buyers and sellers |

## 8. Cross-border moves in play

- **Who approaches whom:** a foreign club's approach is the same approach as `Poaching` (a letter, 7 days, accept /
  ask more / refuse), with the buyer's country and currency on it and the three gates checked before it is sent.
  The player's club can make one too, from the Transfers screen's **Abroad** filter (T1/T2 leagues, T3 stars only).
- **The man's answer:** wage (converted), the club's standing (stars), language (R-11 `Person.languages`), distance
  from home, his age; Italian money is the big pull in 1957-66. A man may refuse to go abroad at any price.
- **Scouting abroad:** foreign men are seen through the same perception (`Perception`, stars spread by knowledge):
  a man in a league the club has never watched is a word and one star; a scout trip abroad (WatchTrips, a cost and
  days) narrows it. The papers' "continental star" stories seed awareness.
- **Registration day:** the move completes when gate 2 clears (a few days to weeks, seeded). His new club records
  the fee in its currency; both clubs' books get a line; the national side flag (`exile.selection`) is noted.
- **Words + stars (D46):** a foreign man's card shows "Foreign player: may be registered" / "Not eligible: Italy
  registers no new foreign players", the fee in our money with the original on hover, and his **willingness to move**
  as a word plus stars ("Keen", "Unsettled", "Will not leave home"); figures only behind "Show figures".

## 9. AI clubs (D31)

AI clubs use every rule above, no shortcuts: they approach across borders only where the three gates pass, respect
quotas and deadlines, pay in their own currency, appeal to the tribunal, take loans from 1966-67, and run the 1961
wage rush and the 1948 strike on their own squads. Streams are keyed `trf:<kind>:<buyer>:<man>:<day>` so a new rule
never moves another stream. Historical setting: dated real moves (Law to Torino 1961, Greaves to Milan 1961, Sívori
1957...) are **anchors**: the AI buyer makes the approach on the date if both clubs and the man exist, and the man
accepts unless the player's own club refuses (the player always may). Living setting: anchors are dropped; AI clubs
buy by need and money only.

## 10. Data, saves, tests

- **Data:** new era params (§2.1) in `era/baseline.json` with open defaults; new events per body in the era events
  (ERA_RULES_1946_1966 owns the list); the existing `league.maxWagePerWeek` / `league.transferFeeCap` /
  `league.retainAndTransfer` keep their ids and are read as England's values of the new params (no save change).
  Historical moves as anchors in a pack file `transfers/anchors.json` (sourced, `placeholder` allowed, D30).
- **Saves:** a transfer record gains `fromCountry`, `toCountry`, `feeCurrency`, `feeOriginal`, `rate`; a man gains an
  optional `bars` list (generalising `sfaBanned`, which migrates to one entry) and `residentSince`. Optional fields,
  old saves load unchanged.
- **Tests per card:** unit tests on the gates and params by date; a headless screen test for each screen touched
  (D46); the Historical identity test keeps 1888-1939 England byte-identical (every new param is open by default).

## 11. Build cards (~45 minutes each, dependency order)

Sizes: S one lane, M a long one. Each card's own tests plus the four guards (CLAUDE.md D40); placeholders labelled.

| # | Card | Size | Depends | Content |
|---|---|---|---|---|
| TRF-01 | 1961: maximum wage abolished | S | none | event `league-1961-maximum-wage-abolished` (`maxWagePerWeek` 0) + the 1946-58 steps as `placeholder` until verified; test: 1965 League club uncapped; 1922-60 unchanged |
| TRF-02 | Market params at load | S | none | §2.1 params in `baseline.json` with open defaults; `TransferFees`/`WageCap` read by the club's country and league, not `FOOTBALL_LEAGUE` (identity test) |
| TRF-03 | Bars on a man | S | TRF-02 | `Person.bars` (dated, kind, body); `sfaBanned` migrates; why line from the bar |
| TRF-04 | Multi-season engagements | M | none | 1-3 year terms from 1946 (data), rollover keeps unexpired men; AI the same; retained list shows years left |
| TRF-05 | Eastham 1963 | M | TRF-04 | `RETAIN_1963`: "no worse" check, free if neither retained nor listed, Appeal + tribunal letter (seeded); AI alike |
| TRF-06 | Transfer deadline | S | TRF-02 | `transfer.deadline`; signing after it cannot play in the league; calendar strip; AI stops |
| TRF-07 | Loans 1966-67 | M | TRF-04 | loan out/in, 2 a season, no fee, wage by borrower (placeholder); Transfers screen tab; AI loans |
| TRF-08 | Signing-on fee and player's share | S | TRF-02 | offer term + refusal reason; `transfer.signingOnMax`, `transfer.playerShare` (placeholder) |
| TRF-09 | Fees between currencies | S | TRF-02, ECONOMY_1965 rates | transfer record with original + rate; seller sees converted; cap tested in owner's currency |
| TRF-10 | The three gates | M | TRF-03, TRF-09 | exit / clearance / entry with why lines; `foreign.*`, `exit.allowed`; unit tests per country row of §7 |
| TRF-11 | Foreign approaches | M | TRF-10 | foreign AI buyers through `Poaching`'s approach; Abroad filter; the man's answer (wage, language, distance) |
| TRF-12 | Residency and quotas | S | TRF-10 | `RESIDENCY(n)` clock (`residentSince`), quotas on books / team sheet; England 1931-78, Italy 1966, Spain 1962-73 |
| TRF-13 | Argentina professional era | M | TRF-04, TRF-10 | 1931 event (`amateur.status` off, `PASE`), 1934 merger, quota; `amateurUntil` read as `amateur.status` |
| TRF-14 | Strikes and outlaw leagues | M | TRF-13 | 1948 Argentine strike event, Colombia outside FIFA 1949-54, outlaw bars, Pact of Lima amnesty; AI alike |
| TRF-15 | State football and amateurs abroad | S | TRF-10 | `STATE` and `STRICT` countries: no exits, defector bar; amateur loss to the national side flag |
| TRF-16 | Historical anchors | S | TRF-11 | `transfers/anchors.json`, dated real moves made by AI buyers in Historical; Living drops them |
| TRF-17 | 1961 wage rush | S | TRF-01, TRF-04 | the weeks after abolition: men ask for new terms; seeded, AI alike |
| TRF-18 | Words + stars on the market | S | TRF-11 | eligibility words, willingness word + stars, converted fee with original on hover; headless screen tests |

Order: TRF-01 now (it fixes the £8-in-1965 bug for any 1965 start and is independent), TRF-02 and TRF-04 in
parallel, then TRF-03/05/06/08/09, then TRF-10, then TRF-11/12/13/15 in parallel, TRF-14/16/17/18 last. TRF-13
before any Argentine start later than 1931; TRF-10 before any T2 league goes live.

## 12. Open questions for the producer (recommended answer first)

**Decided (D73, producer 2026-12-06):** all as recommended except **Q3: all three holding systems now** (PASE, STATE and LIFE_CONTRACT fully modelled).


1. **1961 now.** Ship the maximum-wage abolition event (TRF-01) before the rest, even with 1946-58 steps as labelled
   placeholders? *Recommended: yes* (a 1965 career is wrong without it). Alternative: wait for the full 1946-66 list.
2. **Contract length.** Multi-season engagements from 1946 for every country? *Recommended: yes, 1-3 years from data*.
   Alternative: keep one-season terms and model only the retain rules.
3. **Holding systems.** Model `PASE`, `LIFE_CONTRACT` and `STATE` as distinct systems? *Recommended: yes for `PASE`
   (Argentina is T1) and `STATE` (no exits matter to the market); `LIFE_CONTRACT` as AI-only until France is
   playable.* Alternative: one generic "retain" for all.
4. **Historical anchors.** Make real moves (Law, Greaves, Sívori) happen on their dates in Historical? *Recommended:
   yes, as AI offers the player's club may always refuse.* Alternative: no anchors, the market is free in every
   setting.
5. **The 1948 strike.** Play it as a dated event in Argentine careers, juniors on the pitch? *Recommended: yes.*
   Alternative: a news item only.
6. **Agents.** Add an "adviser" on star cards in the 1960s, not a full agent actor? *Recommended: yes.* Alternative:
   no agents before the later packs.
7. **Unverified caps.** Run West Germany's salary and fee caps and its 2-foreigner rule as `placeholder` until
   research confirms? *Recommended: yes, labelled.* Alternative: leave West Germany uncapped until sourced.
8. **Exiles and the national side.** Who owns `exile.selection`: here (set at the move) and NATIONAL_SIDES reads it?
   *Recommended: yes.* Alternative: NATIONAL_SIDES owns it entirely.
9. **Abroad filter scope.** The player's club may approach T1/T2 men freely and T3 stars only? *Recommended: yes.*
   Alternative: every T3 man too (much bigger pools).

## 13. Research rows (to RESEARCH_PLAN_1965, ids from the research loop)

- England 1946-1966: each maximum-wage step and its date; the exact abolition day; the Eastham judgment day and the
  League's new retain rules (tribunal, transfer list wage); the transfer deadline's date and origin; the 1966-67 loan
  rule text; signing-on caps and the player's share; the FA residency rule's wording and the Irish status.
- Argentina 1931-1966: the *pase* rules, the 1931 and 1948 strikes (dates, demands, outcomes), the foreign quota,
  any wage cap, the exports by year (to Italy, Spain, Colombia, Mexico) with fees, the exile-selection span.
- Europe 1946-1966: Italy's quotas by season and the 1966 rule text; Spain 1962 rule and the *oriundo* test; West
  Germany 1963 caps and foreign limit; France's contract and foreign rules; Netherlands and Portugal foreign rules;
  Yugoslavia's exit age; Scandinavian amateur rules and national-side bars; East bloc defector bans.
- FIFA: clearance (international transfer certificate) rules and dates; outlaw-league sanctions (Colombia 1949-54).
