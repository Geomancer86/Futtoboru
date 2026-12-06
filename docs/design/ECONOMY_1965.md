# Economy 1965: club money in 1965-66 and the multi-currency engine (DSN-1965-ECO, D72 Q4)

Status: **design only, nothing built.** Written 2026-12-06 against develop `69227b26a`. The code and data named below
were read; nothing was run. Read with: [ERA_ECONOMY_MONEY.md](ERA_ECONOMY_MONEY.md) (the £sd format, the three
indices, standards by date; this page extends it and does not repeat it), [CLUB_GROWTH_1888_2025.md](CLUB_GROWTH_1888_2025.md)
(era ceilings, ownership rungs), [ARGENTINA_PLAYABLE.md](ARGENTINA_PLAYABLE.md) (D71 m$n), ROADMAP D72 (Q4 and the
Argentina T1 amendment), D30 (placeholders), D31 (AI clubs share every rule), D65 (generated fill), gap analysis
`futtoboru-private/modern-era/1965-66.html` §4 "Money", §5 row 10 "Economy", §6 "Era tables".

Siblings written in parallel (referenced, not duplicated): COMPETITIONS_V2 (prize money per competition format),
WORLD_1965 (the country list, historical states and **which currency each country uses**: this page owns the money
mechanics, WORLD_1965 owns the country rows), CONTINENTAL_CUPS (cup gate shares), TRANSFERS_ABROAD (who may move; this
page only converts the fee), ERA_RULES_1946_1966 (the rule events; the wage-cap abolition is listed there, its money
effect here), MANAGER_CAREER (the board and its budget screen), NATIONAL_SIDES, RESEARCH_PLAN_1965 (batches that fill
the tables of §7).

Producer's direction: D72 Q4 A, "real multi-currency accounts with dated exchange rates". Gameplay > research:
everything below that is not sourced ships as `placeholder` (D30) so no card waits on a source.

Facts marked *(verify)* are written from general reference without opening the source in this lane; they go to the
research batches of RESEARCH_PLAN_1965 before any number leaves `placeholder`.

## 0. Findings first

1. **The engine counts every club in pounds.** `Currency` is display only: "units of this money per engine pound
   (display only, placeholder D30)" (`futtoboru-core/src/main/java/com/rndmodgames/futtoboru/data/Currency.java:12`);
   `CareerCurrency` multiplies at display (`engine/finances/CareerCurrency.java:19-22`, `:64-67`). Only the **career
   club's** country decides the money shown (`CareerCurrency.java:41-55`), so an AI club in Italy would show its lire
   in pesos to an Argentine player. Q4 A replaces this with books kept in each club's own money.
2. **A 1965 start would pay 1888 prices.** `Inflation.costFactor` compounds a flat 2% placeholder from the **save's
   start season** (`system/newgame/Inflation.java:28`, `:86-88`, `:102`), and `FinanceRules` holds the 1888 running
   costs (`engine/finances/FinanceRules.java:13-16`, defaults `:63-94`, e.g. secretary £1 10s a week). A career
   started in 1965 gets factor 1.0, i.e. a 1965 secretary on 30s a week. The factor must be measured from the year the
   figure belongs to (1888), not from the start season.
3. **Two price series already disagree.** `TodayValue` has rounded UK anchors 1888 = 100 ... 1970 = 740
   (`engine/finances/TodayValue.java:17-19`); `Inflation` ignores them. One per-country index table should feed both.
4. **Every dated money table ends far before 1965**: Bank Rate ends 7 Apr 1892
   (`gamedata/core/finances/bank_rate.json:20`), Argentina's gold premium ends 25 Aug 1927
   (`gamedata/core/finances/gold_premium.json:13`; "to 1929" in its notes, `:1`), the last wage band is the 1901 cap
   (`gamedata/core/recruitment/wages.json:114-124`). `WageCap` and `TransferFees` read Football League parameters only
   (`engine/contracts/WageCap.java:29-41`, `engine/recruitment/TransferFees.java:35-37`).
5. **The D71 peso work is the right seed.** `countries.json` already carries `currencySymbol "$"`, `currencyCode
   "m$n"`, `currencyPerPound 11.45`, `goldPerPound 5.04` (`gamedata/core/countries.json:38-41`), and `GoldPremium`
   is a dated per-country series with an import factor (`engine/finances/GoldPremium.java:20-28`;
   `ExpenseCalculator.java:130`). Generalised, "gold premium" becomes one case of a dated exchange rate.
6. **Money in 1965 is a different game from 1888, not a bigger one**: no maximum wage (Jan 1961), fees of six
   figures, pools copyright money (1959), a first TV fee (1964), floodlit football, and two ownership worlds
   (English limited companies with unpaid directors; member-owned clubs with elected presidents in Argentina, Spain,
   Portugal, West Germany). §3 lists the levers; most are new ledger lines on existing managers.

## 1. What exists today (cite path:line; Java paths under `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/`)

| Piece | What it does | Limit for 1965 |
|---|---|---|
| `data/Currency.java:16` | record `symbol, code, perPound, goldPerPound` | one fixed rate per country, display only, no dates |
| `engine/finances/CareerCurrency.java:58-67, 93-99` | career country's money; `toLocal` = pounds x perPound; £ comparison line via gold premium | AI clubs abroad shown in the career's money; no conversion between two foreign moneys |
| `engine/finances/Money.java:29-31, 37` | one formatter: £sd by default, decimal when chosen (`GameFormat.money`) | £ only; Decimal Day (15 Feb 1971) not an event |
| `data/ClubEconomy.java:19`, `data/Club.java:144` | balance and ledgers as `BigDecimal` pounds; pence 240 to the £ | no currency on the books |
| `system/newgame/Inflation.java:28, 94-104` | Off / Reduced / Historical; 2% a year from the start season | not history; rebases at the start season (finding 2) |
| `engine/finances/TodayValue.java:17-19` | UK index anchors 1888-2025, hover only | not used by the books |
| `engine/finances/FinanceRules.java:63-94` | 1888 running costs, data file `finances/rules.json` | no base year, no currency |
| `engine/finances/ExpenseCalculator.java:115-116` | costs x `Inflation.costFactor` | see finding 2 |
| `engine/temporal/MatchScheduler.java:55-56` | admission x the same factor | admission is rule/market money, not a price index (ERA_ECONOMY 3.2) |
| `engine/finances/BankRate.java`, `bank_rate.json` | overdraft interest = Bank Rate + margin | ends 1892; UK only |
| `engine/finances/GoldPremium.java`, `gold_premium.json` | Argentina paper/gold, 1890-1929 | ends 1927 record; one country |
| `engine/contracts/WageCap.java`, `engine/recruitment/TransferFees.java` | Football League max wage and fee rules | League only; fee in pounds (`PENCE_A_POUND`) |

## 2. The multi-currency engine

### 2.1 Principle: each club keeps its books in its own money
- Every club has a **book currency**, resolved from its country on the day (dated mapping, §2.2). All its ledgers
  (balance, gates, wages, costs, prize money, fees) are amounts in that currency. AI clubs the same (D31).
- An **amount** is a value plus a currency id: `Amount(BigDecimal value, String currency)`. Arithmetic between two
  currencies without a conversion is a programming error (fail fast in tests, as the money tests do for scale today).
- **Minor units per currency** set the rounding: £sd pence (240 to the £, kept as today), DM/Pf 100, franc/centimes
  100, lira 1 (centesimi not used in 1965 ledgers *(verify)*), peseta 100, m$n centavos 100 (shown whole pesos in
  1965 text). Rounding once, at the ledger entry, to the minor unit (ERA_ECONOMY 1.2 rule kept).
- **Display**: the club's own money by default; optional comparison line in a chosen reference money (the D71 "£ line"
  generalised: £ for British players, US$ or £ by setting). `Money.format` stays the one place; it takes an `Amount`.
- **Long term** (ERA_ECONOMY 1.4): whole minor units in a `long`. Not needed for this design; BigDecimal stays.

### 2.2 Currencies and the dated country mapping (data)
`gamedata/core/finances/currencies.json`, kind `currency`: `id`, `symbol`, `code`, `minorUnits`, `from`, `until`,
`replacedBy`, `ratio` (old units per new unit), `display` (`sd` / `decimal`), sources, confidence. Country rows
(WORLD_1965) gain dated `currencies: [{id, from, until}]` in place of the static `currencyPerPound`.

| Currency (1965) | Countries (T1-T2 first) | Redenominations and notes, 1888-1971 | Conf. |
|---|---|---|---|
| pound sterling £sd | England, Scotland, Wales, N. Ireland | decimal 15 Feb 1971 (same pound, display switch, ERA_ECONOMY 1.1) | high |
| peso moneda nacional m$n | Argentina | gold/paper regime to 1929 (D71); exchange control 1931; peso ley 18.188 = 100 m$n on 1 Jan 1970 | medium *(verify 1970 date)* |
| lira | Italy | no redenomination | high |
| peseta | Spain | no redenomination | high |
| Deutsche Mark | West Germany | from 21 Jun 1948 (Reichsmark before; Mark/Rentenmark/Reichsmark 1873-1948) | high |
| new franc (NF) | France | 1 NF = 100 old francs, 1 Jan 1960 | high |
| guilder | Netherlands | - | high |
| escudo | Portugal | from 1911 (real before, 1000 réis = 1 escudo) | high |
| Belgian franc | Belgium | - | high |
| cruzeiro | Brazil | réis to 1942 (1000:1); cruzeiro novo 13 Feb 1967 (1000:1) | medium *(verify dates)* |
| Uruguayan peso, Mexican peso, Scandinavian kronor, Swiss franc, ... | T3 | one record each, `placeholder` until RESEARCH_PLAN_1965 stages them | placeholder |
| Irish pound | Ireland | at par with sterling (1928-1979) | high |

A **redenomination** is an era event that converts every club balance and open contract in that country by `ratio`
on its day, with a news line ("From today the books are kept in new francs"). Decimal Day converts nothing (same
pound): it only switches the display style.

### 2.3 Dated exchange rates (data)
`gamedata/core/finances/exchange_rates.json`, kind `exchange_rate`: `currency`, `date` (holds until the next record,
as `bank_rate.json` and `gold_premium.json` do), `perPivot`, `regime` (`gold`, `paper`, `peg`, `float`, `controlled`),
`market` (`official` default; `free` optional for dual markets), sources, confidence.

- **Pivot by era**: gold before 1914 (ERA_ECONOMY 1.3 parities: $4.866, francs/lira 25.22, mark 20.43 to the £);
  **the US dollar for 1946-1971** (IMF par values were declared in dollars); sterling as reported for 1919-39.
  `FxRates.rate(from, to, day)` = `perPivot(to) / perPivot(from)` on the day, crossing pivots at the regime seams.
- `GoldPremium` is a view on this table (ECO-03: Argentina's paper per gold peso, market `gold-premium`, pivot `gold-coin`,
  `paper` regime); `gold_premium.json` is retired, its records moved with the same ids and values, so D71 saves keep their numbers (§2.5).

**Bretton Woods parities that cover 1965-66** (placeholder until staged; the shape is high confidence, exact values
and dates *(verify all)*):

| Currency | per US$ in 1965 | per £ (£1 = $2.80) | Changes to watch 1946-71 |
|---|---|---|---|
| £ | 0.357 | 1 | $4.03 to $2.80 on 18 Sep 1949; $2.40 on 18 Nov 1967; float Jun 1972 |
| DM | 4.00 | 11.20 | 4.20 to 4.00 Mar 1961; 3.66 Oct 1969; float May 1971 |
| lira | 625 | 1,750 | 625 from 1949 to 1971 |
| peseta | 60 | 168 | 60 from Jul 1959 (Stabilisation Plan); 70 Nov 1967 |
| new franc | 4.937 | 13.82 | old francs 350 (1949), 493.7 (1958); NF 1960; 5.55 Aug 1969 |
| guilder | 3.62 | 10.14 | 3.80 to 3.62 Mar 1961 |
| escudo | 28.75 | 80.5 | stable |
| Belgian franc | 50 | 140 | stable |
| Mexican peso | 12.50 | 35 | 12.50 from 1954 to 1976 |
| m$n | ~150-190 official, moving | ~420-530 | not a peg: see §2.4 |
| cruzeiro | ~1,850-2,220, moving | ~5,200-6,200 | not a peg; monthly steps; cruzeiro novo 1967 |

### 2.4 Argentina in money (T1, England-level depth, D72 amendment)
Argentina is played as deep as England, so its money gets the same detail: a monthly rate where the source has one,
not a yearly guess. All figures *(verify)*, placeholder until R-ARG batches stage them.

| Period | Rate and regime (m$n per US$) | Prices | Game meaning |
|---|---|---|---|
| 1890-1929 | gold premium series (D71, `gold_premium.json`) | Baring crisis, Conversion 1899 | already built |
| Dec 1929 - 1931 | convertibility suspended; exchange control from Oct 1931 | depression | rates by date; import goods dearer |
| 1931-1958 | multiple official rates and a free market (~4 then 18-30 by the 1950s) | Perón years, ~20-30% in bad years | `controlled` regime, `official` and `free` records |
| Dec 1958 - 1962 | unified float, ~68 to ~83 | 1959 inflation over 100% | the year the m$n "loses a zero" in daily feeling |
| 1962 - 1966 | ~135 (1962) to ~150-190 (1965) | 20-30% a year | a 1965-66 season loses a fifth of its value in-season |
| 13 Mar 1967 | Krieger Vasena devaluation to 350, then held | inflation brought down | one-day event with news |
| 1 Jan 1970 | peso ley 18.188 (100 m$n = 1 peso ley) | - | redenomination event |

Consequences the design must honour: (a) in-season inflation of 20-30% means **monthly** price and gate steps in
Argentina (the UK changes once a season); (b) wages are renegotiated mid-contract in practice (premios, bonus
clauses) *(verify)*; (c) a fee received in lire or pesetas is a **windfall** after a peso devaluation, which is the
real logic of Argentine clubs selling to Europe (Sivori to Juventus 1957, ~£91,000 *(verify)*), so the fee must be
held in the currency it was paid in until converted (§2.6).

### 2.5 Save migration
- New field per club: `bookCurrency` (string id). Saves are additive only (ERA_ECONOMY 1.4 rule).
- **Old English/Scottish saves**: every club gets `gbp`; amounts unchanged byte for byte; nothing else moves.
- **Old Argentine saves (D71)**: today an Argentine club's books are engine pounds shown at 11.45 m$n
  (`countries.json:40`). On load (save version bump), each Argentine club's balance, ledgers and contracts are
  multiplied once by its `currencyPerPound` and tagged `ars-mn`; the player sees the same figures as before. One
  migration test with a fixed D71 save fixture.
- **AI foreign leagues** (`ForeignLeagues`, scores only today): no books to migrate; their clubs gain books when
  COMPETITIONS_V2 gives them squads.
- A save loaded in a newer build that has added rate records keeps the past (rates already applied) and uses the new
  records from its current day on (D17: history is the start).

### 2.6 Cross-border money
- **Fees**: agreed and recorded in the **seller's** currency (as the press quoted them: "a fee of 25 million
  pesetas"), converted on the day of the move at the `official` rate; the buyer's ledger shows its own amount plus a
  memo of the original. Instalments convert on their own days (rate risk is real).
- **Wages** of a player abroad are paid in the employing club's money. Signing-on fees likewise.
- **Exchange control** (UK Exchange Control Act 1947; Argentina, Spain, Brazil controls) *(verify)*: a flavour step,
  "Treasury/central bank permission", that delays payment by days, never blocks (placeholder rule, D72 gameplay >
  research). Who may move at all is TRANSFERS_ABROAD's.
- **Tours and continental ties**: gate shares and guarantees converted on the match day; travel cost in the travelling
  club's money at the day's rate (CONTINENTAL_CUPS defines the shares).

## 3. Football money in 1965-66 (what the model must reproduce)

### 3.1 England and Scotland
| Fact | Figure | Conf. |
|---|---|---|
| Maximum wage abolished | £20 a week max (1958) ended Jan 1961 after the PFA strike threat; Johnny Haynes £100 a week at Fulham | high (*repo* CLUB_GROWTH 2.2) |
| Wages 1965-66 | First Division stars ~£80-£150 a week, ordinary First Division ~£35-£60, lower divisions £15-£30, plus bonuses (win/draw), many on part-time contracts in Div 4 | low *(verify)* |
| Retain and transfer | Eastham v Newcastle (1963) ruled the old retain system an unreasonable restraint; replaced by the option-to-renew contract | high (*repo* CLUB_GROWTH) |
| Signing-on fee | League-regulated signing-on and loyalty sums; player's share of a fee on request; amounts *(verify)* | low |
| Fees | British record ~£115,000 (Law, Torino to Manchester United 1962); Ball £110,000 Aug 1966 *(verify)*; world record Suárez to Inter 1961 ~£152,000 *(verify)* | medium |
| Gates | League crowds 41.3m (1948-49 peak) falling to ~27m by 1965-66 *(verify)*; World Cup 1966 summer lift | medium |
| Admission | adult terrace ~3s-5s, seats 7s 6d-15s in 1965 *(verify)*; Entertainments Tax on sport abolished 1957 *(verify)* | low |
| Gate sharing | League levy on gates into the pool and a visitors' share until 1983 *(verify both shares)* | low |
| Pools money | Football League v Littlewoods (1959): fixture lists are copyright; pools promoters pay the League a yearly sum (~£245,000 at first) shared among the clubs, and the Scottish League likewise *(verify sum and split)* | medium |
| Television | 1960 ITV deal for live League football abandoned after one match (Blackpool v Bolton, 10 Sep 1960); BBC *Match of the Day* from 22 Aug 1964 for a small rights fee *(verify fee)*; regional ITV highlights from 1965-68 | medium |
| Floodlights | FA Cup ties from 1955, League matches from Feb 1956 (Portsmouth v Newcastle); floodlit friendlies and midweek fixtures a 1950s income; lights cost tens of thousands of pounds *(verify)* | medium |
| Ownership | limited companies; unpaid directors; FA dividend cap (5% 1896, 7.5% from 1920, *repo* ERA_ECONOMY 2.4); chairman-owners (local businessmen); supporters' clubs raise money for stands and lights | medium |
| Bank Rate | 7% Nov 1964, 6% Jun 1965, 7% Jul 1966 *(verify)* | low |

### 3.2 Argentina (T1)
| Fact | Figure | Conf. |
|---|---|---|
| Professional since 1931; players' union strike 1948 and the El Dorado exodus to Colombia (1949-54) | dates | high |
| Clubs are civil associations (asociaciones civiles) owned by **socios**; presidents and committees elected | - | high |
| Socio dues are a main income beside gates; big clubs (Boca, River, Racing, Independiente, San Lorenzo) count tens of thousands of socios; social and sports facilities (pools, gyms, other sports) are part of the offer | counts and dues *(verify)* | low |
| Gates: popular terrace and platea prices in m$n; AFA levy on gates | *(verify)* | low |
| Wages in m$n with large premios (bonuses); contracts renegotiated against inflation | *(verify)* | low |
| Transfers: the club owns the registration (the "pase"); sales to Italy/Spain the big money; the player's statutory share comes later (1973 *(verify)*) | - | medium |
| State pools (Prode) start 1972 *(verify)*: **not** a 1965 income | - | low |
| Television and radio rights: small sums in 1965 *(verify)* | - | low |

### 3.3 T2 clubs (top flight full, AI second tier)
| Country | Money facts for the model | Conf. |
|---|---|---|
| West Germany | Bundesliga from 1963; licensed players with a salary cap (~1,200 DM a month basic) and a 50,000 DM fee cap; clubs are registered member associations (e.V.) | low *(verify, gap analysis §4)* |
| Italy | richest league; lira wages and bonuses far above England; foreign-player ban from 1966; clubs turned into companies (SpA) by FIGC rule in 1966-67; Totocalcio (1946) funds CONI, not clubs directly | low *(verify)* |
| Spain | member clubs (socios); foreigners closed 1962-73 (oriundos aside); Quiniela (1946) part-funds football *(verify share)* | low |
| Portugal, Netherlands, France | member associations; Dutch professionalism from 1954; French "statut" professional clubs as associations | low |

### 3.4 How it lands in the books (new ledger lines on the existing managers)
| Line | Mechanism | Owner class (proposed) |
|---|---|---|
| Pools / fixture-copyright share | yearly league distribution, equal per member club, from 1959-60 in England and Scotland | `LeagueDistributions` (new; `PrizeIncome` pattern) |
| TV rights | per-season league fee shared equally (England from 1964-65), plus a small per-match fee for a featured match | same |
| Floodlit income | a ground improvement (`Ground.floodlights`, from 1950s era event) that enables midweek fixtures, floodlit friendlies, higher midweek gates | `GroundRent`/ground upgrades + `FriendlyGuarantee` |
| Wages without a cap | `WageCap` returns null from 18 Jan 1961 (rule event from ERA_RULES_1946_1966); wage bands from `wages.json` 1961-66 | existing |
| Signing-on fee | paid at signing, in book currency; capped by rule where a cap exists | `ContractManager` |
| Socio dues | monthly income from `members x dues`, members driven by success, stature and facilities; dues rise with the price index (monthly in Argentina) | `ClubEconomy.subscriptions` already exists (generalise) |
| Directors' loans / share issue | limited-company rung of CLUB_GROWTH 2.3; FA dividend cap | `Guarantors` successor |
| Elections (member clubs) | a bad treasury or results risk a new president; the manager's patron may lose | MANAGER_CAREER board |

## 4. Inflation anchors 1888 to 1965 (and on) so long careers stay sane

### 4.1 Rule: every figure carries its year and currency
- Each money figure in data (`finances/rules.json`, wage bands, admission tables) gets `baseYear` and `currency`
  (today's records implicitly `1888`, `gbp`). The cost on a day = figure x `index(country, day) / index(country,
  baseYear)`, converted if the figure's currency is not the club's. This fixes finding 2: a 1965 start pays 1965
  prices because the ratio is measured from 1888, not from the start season.
- The three classes of ERA_ECONOMY 3.2 stay: **price index** (rent, kit, travel, staff), **earnings drift** (wages
  of non-players), **football rule/market money** (player wages, admission, prize money, fees: sourced tables and
  rule events, never the index). A 1965 player wage comes from the 1965 wage band, not from 1888 x 6.
- **Modes** (`Inflation.java:19-25` kept): Historical = the index; Reduced = half the log-growth; Off = the price level
  frozen **at the start date's index**, not at 1888 (an Off 1965 game still pays 1965 prices).

### 4.2 UK price-level anchors (1888 = 100; placeholder, from TodayValue/ERA_ECONOMY 3.1)
| Year | Index | Note |
|---|---|---|
| 1888 | 100 | start |
| 1914 | ~112 | flat era |
| 1920 | ~280 | war inflation |
| 1938 | ~175 | deflation then recovery |
| 1950 | ~340 | war and post-war |
| 1965 | ~600-640 | interpolated; 3-5% a year in the 1960s |
| 1970 | ~740 | before decimalisation |

A 1965 club pays its secretary-equivalent and running costs about 6x the 1888 figures; the yearly series replaces
these anchors in one research card (ERA_ECONOMY 7.4).

### 4.3 Other countries
- One `price_index.json` record set per country (kind `index`, ERA_ECONOMY 5.2 shape plus `country`), **in its own
  currency**, rebased across redenominations by `ratio` (new franc, cruzeiro, peso ley), so the series is continuous.
- Argentina: monthly from 1945 where staged; yearly before; 1888-1929 consistent with the gold premium (paper prices).
  The cumulative rise to 1965 is in the thousands (x); BigDecimal holds it, and redenominations keep displayed
  numbers readable (D71 already shows m$n).
- Placeholder rule for unstaged countries: their price index = the UK index converted through the dated exchange rate
  (purchasing-power stand-in), so nothing is ever missing (D30). Labelled `placeholder` on the "Show figures" line.

## 5. Placeholders and the gameplay gate (D30, D72)
- Every table in §2-§4 loads with `confidence: placeholder` and `sources: []` until staged; the validator accepts it,
  PLACEHOLDERS lists it (research merge checklist).
- Missing record fallbacks: no rate on a day = the last record before it; no record at all = the pivot parity of the
  era (gold or dollar) with a placeholder flag; no price index = §4.3 stand-in; no wage band = the nearest earlier
  band times the earnings drift.
- No card below waits on research. Research cards (RESEARCH_PLAN_1965) replace values without code change.

## 6. Build cards (about 45 min each, dependency order)

| Card | Scope | Depends on | Tests (own + D40 guards) |
|---|---|---|---|
| ECO-01 | `currencies.json` + loader + validator spec; dated `currencies` on country rows (keeps `currencyPerPound` read for old data) | WORLD_1965 country rows (can stub) | load, dated lookup, redenomination ratio |
| ECO-02 | `exchange_rates.json` + `FxRates.rate(from,to,day)`; pivots gold/US$; Bretton Woods placeholder table 1946-71; Argentina 1930-70 placeholders | ECO-01 | cross rates, seams, last-record rule |
| ECO-03 | `GoldPremium` as a view on `FxRates`; `gold_premium.json` migrated into `exchange_rates.json`; D71 numbers byte-identical | ECO-02 | D71 golden values unchanged |
| ECO-04 | `Amount` value type and `Money.format(Amount)`; `CareerCurrency` generalised to "club's money + reference line"; £sd output byte for byte | ECO-01 | formatter goldens (gbp, m$n, lira, DM) |
| ECO-05 | `Club.bookCurrency` + save migration (old gbp unchanged, D71 Argentine books x11.45 once) | ECO-04 | migration test with a fixed D71 save |
| ECO-06 | ledgers in book currency end to end (gates, wages, costs, prize money) for one non-£ club; AI clubs same | ECO-05 | one season headless in m$n, books balance |
| ECO-07 | `price_index.json` per country (UK anchors, Argentina yearly placeholder); `TodayValue` reads it | ECO-01 | interpolation, rebasing over redenomination |
| ECO-08 | `baseYear`/`currency` on money figures; `Inflation.costFactor` = index ratio from the figure's year; Off freezes at the start date (fixes finding 2); admission removed from the price factor | ECO-07 | 1888 start unchanged; 1965 start ~6x costs |
| ECO-09 | redenomination and Decimal Day era events (new franc 1960, cruzeiro novo 1967, peso ley 1970, £ decimal display 1971) | ECO-06, ECO-07 | balances x ratio, news line |
| ECO-10 | cross-border fee conversion: seller's currency, convert on the day, memo on both ledgers, instalments, exchange-control delay | ECO-06; TRANSFERS_ABROAD cards | Italy buys from Argentina; devaluation windfall |
| ECO-11 | 1961-66 wages: `WageCap` null from 18 Jan 1961 (rule event from ERA_RULES_1946_1966), `wages.json` bands 1946-66 England + m$n Argentina + Bundesliga cap as country rule | ECO-08 | cap off, bands by date |
| ECO-12 | 1965 gates: admission tables 1946-66 (England, Scotland, Argentina monthly steps), visitors' share/levy as rule money | ECO-08 | gate per match in range |
| ECO-13 | `LeagueDistributions`: pools/fixture-copyright money (1959-60 on), TV rights (1964-65 on), per member club | ECO-06 | season-end payment, equal shares |
| ECO-14 | floodlights as a ground upgrade (cost, midweek fixtures, floodlit friendly income) | ECO-12 | upgrade enables midweek, cost booked |
| ECO-15 | member-owned clubs: socio count and monthly dues (Argentina first, then Spain/Portugal/FRG), election risk hook for MANAGER_CAREER; limited-company rung with directors' loans and dividend cap | ECO-06; MANAGER_CAREER board | dues track success; election trigger |
| ECO-16 | Bank Rate continued 1892-1971 (placeholder) and per-country overdraft rates (Argentina from its own series) | ECO-02 | overdraft interest by country |

Cards ECO-01 to ECO-06 are the engine; 07-09 make long careers sane; 10-16 are 1965 gameplay and can run in
parallel once 06 and 08 are in.

## 7. Research tables needed (to RESEARCH_PLAN_1965, not duplicated there)
Exchange rates 1946-71 (IMF par values, T1-T2 + Mexico, Uruguay, Brazil); Argentina monthly official/free rates
1930-70 and yearly CPI 1888-1970; UK yearly price index 1888-1971 (ONS composite); Bank Rate 1892-1971; England wage
evidence 1961-66 (PFA, club accounts, press); admission prices 1946-66; pools and TV sums 1959-66; floodlight
installation dates and costs; Argentine socio counts and dues 1960s; Bundesliga cap figures.

## 8. Open questions (recommended answer first, marked A)

**Decided (D73, producer 2026-12-06):** all as recommended except **Q4: every cross-border fee is recorded in US$**, converted to each club's money on the day.

| # | Question | A (recommended) | B | C |
|---|---|---|---|---|
| 1 | Storage of amounts | `BigDecimal` + currency id, minor-unit rounding at entry | `long` minor units now (refactor + migration) | keep £ inside (that was Q4 B, rejected) |
| 2 | Rate used for conversion | official rate; `free` records only as text/flavour | official + free market chosen by the deal (Argentina, Brazil) | yearly average only |
| 3 | Old D71 Argentine saves | convert books once at load (same figures shown) | keep engine-£ forever for those saves | refuse old saves |
| 4 | Fee currency | seller's currency, converted on the day | buyer's currency | always US$ |
| 5 | Display | club's own money + optional reference line (£ or US$) | player picks one home money for every screen | own money only |
| 6 | Price for a 1965 start | index ratio from each figure's base year (one rule for every start) | a hand-written 1965 `rules.json` | both: hand values override the index where sourced |
| 7 | Argentina's in-season inflation | monthly price, gate and dues steps; wages by bonus clauses | yearly steps like the UK | off in Argentina |
| 8 | Exchange control | delay and news only | hard limits on fees abroad by date | none |
| 9 | Decimal Day | display switch on 15 Feb 1971 automatically | player option only | never |
| 10 | Unstaged countries' price index | UK index through the exchange rate (placeholder) | flat | random walk (seeded) |

## 9. Unverified facts in this page (to staging before use)
Exact parities and change dates in §2.3; every Argentine rate and inflation figure in §2.4; the 1970 peso ley date;
cruzeiro dates; 1965 wages, admission prices, gate levy and visitors' share; pools sum and split (1959); the BBC 1964
fee; floodlight costs; Entertainments Tax end; Bundesliga caps; Italian SpA conversion year; Quiniela share; Prode
start year; Argentine socio counts; Sivori, Suárez and Ball fees; Bank Rate 1964-66.
