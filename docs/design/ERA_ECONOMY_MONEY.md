# Era economy and money: £sd, inflation, standards (design proposal)

_Lane DSN-era-economy (WORKSTATION), 2026-12-02. Status: **proposal, design only**. No code, no game data, no
validator change. Serves VISION pillar 1 (era truth: "the laws, **money**, contracts..."), D14 (source + confidence
per record), D17 (history is the start, never the script), D30 (placeholders never block), D46 (words + stars),
R-FUT-D19 ("Show figures"). Settings land in `SETTINGS_V2.md` (not on `origin/develop` on the day of writing; this
page gives the rows to paste there). Related: `ERA_EVENTS_PROPOSAL.md`, `STAGING_SCHEMA_PROPOSALS.md`,
`docs/data/staging/proposed/economy_notes_R-12.md` (the sourced 1888-92 figures this page builds on)._

**How to read the sources.** Figures marked *repo* are already sourced in this repository (file named). Every other
figure was written from the standard literature **without re-fetching the page in this lane**: its confidence is
therefore one grade lower than the source deserves, and a data lane must open the source before a number enters a
pack (no source read, no record: staging README). Grades: high / medium / low, as R-12. Books used as the frame:
Mason, *Association Football and English Society 1863-1915* (1980); Vamplew, *Pay Up and Play the Game* (1988);
Taylor, *The Leaguers* (2005); Tischler, *Footballers and Businessmen* (1981); Feavearyear, *The Pound Sterling*
(1963); Feinstein, *National Income, Expenditure and Output of the UK 1855-1965* (1972).

## 0. Findings first
1. **1.0 (1888-89 to 1891-92) sits in the flattest price stretch of modern British history.** The general price
   level moves about 1-3% over the four seasons. A "historical inflation" switch is almost invisible inside 1.0; what
   moves is **football's own money**: wages roughly double for the best men, crowds grow, the League fixes a minimum
   admission. Those are market and rule effects, not inflation, and are modelled apart (section 3.4).
2. **On `origin/develop` there is no £sd format yet.** `engine/finances/Money.java` prints decimal `£1,234.50` only;
   wages already move in whole shillings (`ContractBand`) and admission in pence (`ClubEconomy`). The £sd format is
   specified in section 1 so one lane can add it (or check an existing branch against it).
3. **Pounds with two decimals cannot hold a penny** (1d = £0.0041666...). Ledgers that sum gates must round once, at
   the display edge, to the nearest penny; long term the canonical amount is whole pence (section 1.4).
4. **The maximum wage (1901) and the retain-and-transfer fee market (1893 on) are outside 1.0.** `era/baseline.json`
   already carries `maxWagePerWeek: 0` and `transferFeeCap: 0`; they stay rule events, never part of inflation.
5. **Gold matters to a club secretary of 1888 as the reason nothing changes**; the local trade (cotton, coal, iron,
   ships) matters far more. The commodity/standard simulation is post-1.0 and is phased by date in section 4.

## 1. Era money: £sd
### 1.1 Units (United Kingdom, to 15 Feb 1971)
| Unit | Value | Written | Note | Conf. |
|---|---|---|---|---|
| pound (sovereign, gold) | 20s = 240d | `£1` | unit of account; the sovereign is the gold coin | high |
| shilling | 12d | `1s.` or `1/-` | wages are quoted in shillings a week | high |
| penny | 1/240 of £1 | `1d.` | admission is quoted in pence | high |
| halfpenny, farthing | 1/2d, 1/4d | `½d.`, `¼d.` | display only for prices; never in club ledgers | high |
| guinea | 21s | `1 gn.` | unit of account only (no coin since 1814): fees, subscriptions, prizes | high |
| half-crown, florin, crown, half-sovereign | 2s 6d, 2s, 5s, 10s | words | flavour in text ("half-a-crown a match", South Shore, *repo*) | high |

Paper: in England the smallest Bank of England note was £5 until the Treasury £1 and 10s notes of August 1914;
Scottish banks issued £1 notes (medium). So a gate is **taken in coin** (copper and silver by the bagful) and wages
are paid in coin: text and pictures should never show a £1 note in England before 1914.
Decimal Day is 15 Feb 1971 (£1 = 100 new pence; high). A game that reaches it switches format on that date (era event).

### 1.2 Formatting rules (one place: `Money`)
| Amount | Era ledger style (default) | Short style (tables, tight cells) |
|---|---|---|
| £1 5s 6d | `£1 5s. 6d.` | `£1/5/6` |
| 5s 6d | `5s. 6d.` | `5/6` |
| 5s | `5s.` | `5/-` |
| 4d | `4d.` | `4d.` |
| £12 | `£12` | `£12` |
| £1,234 10s | `£1,234 10s.` | `£1,234/10/-` |
| negative | `-£3 2s. 6d.` (ledgers: red or brackets as the screen already does) | same |
| zero | `nil` in ledgers, `£0` elsewhere | `-` |

- Zero parts are dropped in ledger style (`£5 0s. 6d.` is written `£5 0s. 6d.` only in the short style `£5/0/6`,
  where position carries the meaning). Thousands separator as today (`Locale.UK`).
- Amounts of £100 and over shown as a season total may drop the pence (`£1,234 10s.` stays; `£12,340` for a headline).
- A **wage** is always per week in shillings up to 99s. (`45s. a week`, as the newspapers wrote it), pounds from £5.
- An **admission** is always pence up to 11d. (`6d.`), then shillings (`1s.`).
- Guineas only in text chosen by the writer (prizes, referee's fee, subscriptions), never by the formatter.
- Rounding: to the nearest penny, half up, **once**, at display. No rounding inside the books.
- Decimal style (today's `£1,234.50`) stays available as an option and is the era style from 15 Feb 1971.
- Language bundles: the unit marks are keys (section 6), so `es`/`pt` bundles can print `£1 5ch. 6p.` or keep `s. d.`

### 1.3 Other moneys (post-1.0, when a non-UK country is playable)
Under the gold standard the exchange rates are fixed parities, so a table by date is enough (no market): US dollar
4.866 to the £; French, Belgian, Swiss franc and lira (Latin Monetary Union) 25.22; German mark 20.43 (all high).
The staged South American countries are the hard cases, and they are hard **inside the 1.0 window**: Argentina's
paper peso collapsed against gold in the Baring crisis of 1890-91 and was fixed again by the Conversion Law of 1899
(0.44 gold peso; high for the law, low for yearly premiums); Brazil's milreis fell from about 27d (1889) to about 7d
(1898) through the Encilhamento (medium); Uruguay kept a gold peso (about 4.70 to the £; medium). See 5.1 `money.json`.

### 1.4 Alignment with the code (no change made here)
| Class / file | Today | Proposal |
|---|---|---|
| `engine/finances/Money` | `format(BigDecimal)` -> `£1,234.50` | add the style switch (era / short / decimal) here and nowhere else; every screen already calls it |
| `data/ContractBand` | shillings <-> pounds, exact at 2 decimals | unchanged; its `shillings()` feeds the wage formatter |
| `data/ClubEconomy`, `GateBook`, `GatePrice` | admission in pence, `PENCE_PER_POUND`, scale 4 | keep scale 4 in sums; display rounds to the penny |
| `ExpenseCalculator` | hard-coded 1888 pounds (`SECRETARY_WAGE` 1.50, trainer 1-2, 5% + 2% of ground value...) | multiply the weekly cost lines by one factor `EraPrices.costFactor(date)` (section 3); the constants move to data in CAL-01 |
| `BudgetManager`, `FinanceForecast`, `FinancialSnapshots` | nominal pounds | unchanged; forecasts use next season's factor once known (announced at rollover) |
| `PrizeIncome`, `FriendlyGuarantee` | nominal constants / shillings | rule money: changed by era events or season `economy.json`, **not** by the index |
| `era/baseline.json` | `maxWagePerWeek`, `transferFeeCap` | add an `economy.*` group (5.4) |
| saves | BigDecimal pounds | additive only: the chosen inflation mode and the index base season |

Canonical unit, long term: **whole pence in a `long`** (a £1m fee of 1979 is 240,000,000d; no overflow risk). It is
a refactor with a save migration, so it waits for a release boundary after 1.0; nothing in December needs it.

## 2. Football money 1888-1892 (what the model must reproduce)
### 2.1 Income
| Fact | Figure | Source | Conf. |
|---|---|---|---|
| The gate is nearly the whole income of a League club | 80-90% of receipts; the rest members' and season tickets, a little from letting the ground | Mason ch. 2; Vamplew ch. 6 | medium |
| Admission found in 1888-89 | 3d, 4d, 6d; 2d at small fenced grounds; stand extra | *repo* `docs/data/history/GROUNDS_1888-89.md`, `economy.json` | medium |
| League minimum adult admission 6d (boys and ladies cheaper or free by club) | adopted about 1890, to stop undercutting | Taylor; R-12 (Johnes/Taylor) | medium (year to confirm) |
| Visiting League club takes a fixed £12, home club keeps the rest | 1888-89 (first proposal £15) | *repo* R-12 | high |
| Average League crowd | about 4,600 in 1888-89; Everton 7,000+, Derby about 3,000 | *repo* R-12 | medium |
| A big League gate | Everton v Accrington 8 Sep 1888: 8-12,000, "considerably over £100" | *repo* GROUNDS_1888-89 | medium |
| Arithmetic: mean crowd x 4d-6d | £75-£115 a home match, about £850-£1,250 over 11 home League matches, before friendlies and Cup | from the rows above | derived |
| Friendlies and Cup ties still fill most Saturdays; outside the League they are the income | guarantee or half gate | *repo* `economy.json` notes | placeholder |
| FA Cup: gate shared between the two clubs after expenses; semi-finals and final pooled with the FA | shares by round | Mason | low (exact shares: GAP) |
| League annual subscription | 2 guineas a club | founding rules, 1888 | low (confirm) |

### 2.2 Spending
| Fact | Figure | Source | Conf. |
|---|---|---|---|
| Professionalism legal from July 1885 (FA), with birth or two years' residence for Cup ties until 1889 | - | FA minutes via Mason; Wikipedia "Professionalism in association football" | high / medium for the 1889 repeal |
| Good League professional | 20-50s a week in the season, about 20s in summer (Everton's offer to Holt: 45s and 20s) | *repo* `contracts.json`, RECRUITMENT_1888-1900 4.2 | medium |
| Small club professional | 2s 6d-25s, often a job found | *repo* R-12 (Webb, Leicester Fosse 2s 6d) | medium |
| Star pay | Nick Ross £10 a month at Everton 1888 (one source says a week) | *repo* R-12 | disputed |
| Wage drift | £1-£1 5s for good men 1885-88; "£5 a week" claimed at the top by the early 1890s | *repo* R-12 | low |
| Season wage bill | Blackburn Rovers £615 in 1885-86 | *repo* R-12 | medium |
| Wages + outfit + travel | over 70% of gross receipts by 1894 (J. J. Bentley) | *repo* R-12 | medium |
| Outside work for comparison | labourer 20-25s, skilled man 30-40s a week; dockers won 6d an hour in 1889 | *repo* R-12; Bowley | low / high for the dockers |
| Ground rent | Turf Moor £77, Ewood £60, Newcastle Road £15 rising to £100; Anfield £100 raised to £250 by the landlord-president (the 1892 Everton split) | *repo* R-07 via R-12; Wikipedia "Anfield" | medium |
| Building | a covered stand in the hundreds of pounds; Goodison Park 1892: land about £8,000 on mortgage, first stands under £2,000 | Wikipedia "Goodison Park" | low (confirm both) |
| Rail travel | about 1d a mile third class; London-Sheffield return 17s 3d (1891) | *repo* R-12 | medium |
| Signing-on fee limit £10 | League rule about 1891 | Taylor | low (year to confirm) |
| League fines and deductions | Sunderland 1890: £50 and two points for an unregistered man (Doig) | Wikipedia "1890-91 Football League" | medium |

### 2.3 Transfer fees: not yet
Between 1885 and 1893 a professional signs for a season and is free at its end; clubs compete with wages, summer
pay, signing-on money and a job (*repo* R-12, medium). A fee between clubs appears once League registration lets a
club hold a man (retain-and-transfer, 1893 in the repo's rules data): Groves, West Bromwich to Aston Villa, £100,
1893 (high). Later markers for the packs after 1.0: £1,000 Alf Common 1905 (high); a £350 fee limit tried and
dropped in 1908 (medium); £5,000 Puddefoot 1922, £10,890 Jack 1928 (high); £1m Francis 1979 (high).
**Design consequence:** in 1.0 the "transfer budget" is a **signing budget** (signing-on money and wages); the word
"transfer fee" appears only when `rules.retainAndTransfer` turns true.

### 2.4 Who carries the debt: committees, guarantors, directors
| Fact | Source | Conf. |
|---|---|---|
| Most clubs of 1888 are members' clubs run by a committee; a loss is covered by the treasurer's overdraft, signed for by **guarantors** (committee men personally liable), by a patron's loan, or by the landlord waiting for his rent | Mason ch. 2; Tischler | medium |
| Limited companies arrive in the window: Small Heath 1888 (first), then most League clubs by the late 1890s (Everton and Liverpool 1892) | Wikipedia "Birmingham City F.C."; Mason | high / medium |
| Shares are £1 (some 10s or 5s), held by local tradesmen, publicans, clerks and skilled men; directors unpaid; FA limits dividends to 5% (1896; 7.5% from 1920) | Mason; Vamplew; Tischler | medium |
| Typical debt sizes: tens to a few hundred pounds for a League club in 1888-92; a ground purchase means a mortgage in the thousands | Mason (club balance sheets) | low (per-club figures: GAP) |
| Patrons with a trade interest: brewers and publicans (Houlding at Everton), mill and works owners (Sudell at Preston, who took £5,326 from his employers for the club; convicted 1895), shipbuilders and coal owners (Sunderland) | Wikipedia "William Sudell", "John Houlding"; Mason | medium |
| Failure is real: Accrington resign 1893 in debt; Newton Heath wound up 1902 owing £2,670 and refounded by a brewer | Wikipedia | medium |
| Money costs: Bank Rate moved between 2.5% and 6% in 1888-92 (6% in the Baring crisis, Nov 1890); an overdraft about 5%; Consols yielded about 2.75% after Goschen's 1888 conversion | Bank of England "A millennium of macroeconomic data" | high |

**Design consequence (already half built):** the committee is the lender of first resort. Proposal for a later
gameplay lane: an overdraft **limit set by named guarantors** (officials with a `means` rating, section 5.5), interest
at Bank Rate + 1-2 points charged at the season's end, a guarantor who withdraws when the club's standing falls, and
the option to float a company (share issue = one-off cash, then a board instead of a committee). AI clubs get the
same (D31).

## 3. Inflation model
### 3.1 What the UK price level did (anchors, 1888 = 100)
Composite retail/consumer price index (O'Donoghue, Goulding and Allen, "Consumer price inflation since 1750", ONS
*Economic Trends* 604, 2004; House of Commons Library RP 12/31; Bank of England millennium dataset). **Rounded
anchors written from memory of that series: medium for the shape, low for any single value. The data lane rebuilds
the yearly series from the published table; do not copy these numbers into a pack.**

| Year | Index | What happened | Game meaning |
|---|---|---|---|
| 1873-1896 | falling to ~96 | the long price fall under gold | a pound buys slightly more each year |
| 1888 | 100 | start | - |
| 1892 | ~101 | flat (small rise 1889-91, fall after) | **inside 1.0: nothing visible** |
| 1900 | ~103 | Rand gold, Boer War | still flat |
| 1914 | ~112 | slow rise 1896-1914, under 1% a year | rents and wages creep |
| 1920 | ~280 | war finance off gold: prices x2.5 in six years | first real shock: 1s minimum gate (1919), Entertainments Tax (1916), max wage £9 (1920) |
| 1923 | ~195 | the 1920-22 deflation, about -30% | max wage **cut** to £8 (1922): wages can fall |
| 1933 | ~158 | slow fall; back on gold 1925, off 1931 | cheap years; depressed towns lose crowds |
| 1938 | ~175 | mild recovery | - |
| 1950 | ~340 | war and post-war | record crowds, max wage £12-14 |
| 1970 | ~740 | 3-5% a year | max wage gone (1961) |
| 1980 | ~2,700 | the 1970s: peak about 24% in 1975, oil shocks | prices change within a season |
| 1990 | ~5,000 | 1980s disinflation | - |
| 2000 | ~6,800 | about 3% | - |
| 2025 | ~15,000 | 2% target; 2022 spike about 11% | £1 of 1888 is roughly £120-150 of today |

Two lessons for the model: (a) for the game's first quarter-century **deflation is as likely as inflation**; the
model must allow a factor below 1; (b) football money outruns prices (a £100 record fee in 1893 against £1m in 1979
is x10,000 while prices rose about x27), so player wages and fees must **not** be driven by the price index.

### 3.2 Three indices, one rule each
| Index | Drives | Does not drive |
|---|---|---|
| `prices` (general price level) | `ExpenseCalculator` lines: upkeep, materials, office, medical, travel; building costs; ground value; rent at a lease renewal (not during a lease) | wages, admission |
| `earnings` (average money wages) | staff wages (secretary, trainer, groundsman); the **crowd's purse**: what a working man can spend, so the price a crowd accepts (`GatePrice`); wage asks of ordinary players (the floor of `ContractBand`) | star pay |
| football rule money (not an index) | minimum admission, visitors' share, maximum wage, signing-on and fee caps, prize money, Entertainments Tax: **era events** setting `economy.*` parameters at their real dates | - |

Star pay and transfer fees come from the market (club receipts, competition for men, the caps), as they do today.

### 3.3 The modes
The factor for a date is `f = index(date) / index(base)`, where base is the start season of the save.

| Mode | Factor used | Rule money (caps, minimum gate) | For whom |
|---|---|---|---|
| **Historical** (default) | `f` from the sourced yearly series, stepped once a year at the rollover (1 May) with a letter | nominal, at the real dates | era truth |
| **Reduced** | `f ^ 0.5` and no yearly step larger than +/-5% (the remainder is carried forward) | nominal, scaled by `reduced f / f` so a cap keeps its real bite | long careers without the 1914-20 and 1970s lurches |
| **Off** | 1 always: the money of the start season for ever | deflated to base-season money (`nominal x 1/f`), so the 1901 maximum wage still bites as it did | players who want one stable scale; tests |

- The yearly step is **announced**, never silent: one line in the season's-end committee letter (words by default:
  "Prices in the town are much as they were", "dearer", "a good deal dearer", "cheaper"; with Show figures the
  percentage). Inside 1.0 the Historical line reads "much as they were" every year, which is the truth.
- **After the sourced series ends**, or in a world that has diverged, the series continues from a seeded generator
  fitted per regime (gold standard: mean 0, sd about 2%; fiat: mean 3-4%, sd 3%), so a save can run past any date.
- **D17 check:** a price index is world environment, like the laws and the calendar; it never decides a match. The
  post-1.0 "Simulated" world-economy option (section 4.4) lets the series come from the simulation instead.
- **Determinism:** the factor is a pure function of (mode, base season, date, world seed). The mode is chosen at New
  Game, stored in the save, and can be changed only at a rollover (a change mid-season would re-price a signed lease).
- Contracts are nominal: a wage agreed is paid as agreed until renewal. Inflation therefore hurts the side that
  signed long: a real decision once prices move (1915 on), invisible before.

### 3.4 Football's own drift inside 1.0 (not inflation, all modes)
Seasonal data in `seasons/<id>/economy.json` and `contracts.json` already carries it; the next packs should encode:
wage bands rising each season (league `seasonWageMax` 50s in 1888-89 towards 80-100s by 1891-92; low confidence,
R-12), the 6d minimum admission when its year is confirmed, crowd growth (the League mean roughly doubles in the
1890s; low, to source per season), and the £10 signing-on limit. These are per-season sourced records, so no formula.

### 3.5 Words, stars and "Show figures" (D46, R-FUT-D19)
Default is words + stars; figures appear behind "Show figures". Money itself is a figure the secretary always had
(his cash book), so: **amounts in the books are always shown; judgments about them are words + stars; rates,
indices and percentages are figures-only.**

| Surface | Words (1-5 stars) | With Show figures |
|---|---|---|
| Club's finances (Finances head line, club page, job advert) | Insolvent / Precarious / Getting by / Comfortable / Wealthy | weeks of running costs in hand |
| Wage bill | Ruinous / Heavy / Fair / Light / Trifling (against receipts; Bentley's 70% is "Heavy") | share of receipts |
| A wage offer or ask | Paltry / Low / The going rate / Handsome / Extravagant | against the band, in shillings |
| A gate | Wretched / Thin / Fair / Good / Bumper | against the ground and the season mean |
| Admission price | Cheap / Fair / Dear (for this town, this year) | pence against the crowd's purse |
| Debt | Clear / Light / Heavy / Crushing | against a season's receipts, interest rate |
| A guarantor's or patron's means | Modest / Comfortable / Well-to-do / Wealthy / Magnate (spread by how well you know him, `PerceptionStars`) | never a figure (nobody saw his bank book) |
| Prices this year | Cheaper / Much as they were / Dearer / A good deal dearer / Runaway | the year's percentage and the index |
| Trade in the town (post-1.0) | Slump / Slack / Steady / Brisk / Booming | local trade index |
| Other clubs' finances | the same words, wider star spread (perception) | still no exact balance unless published |

## 4. Standards, commodities and the wider economy, by date
### 4.1 Monetary standards (UK)
| Dates | Standard | Fact | Conf. | Matters to a club as |
|---|---|---|---|---|
| 1821 - Aug 1914 | gold | sovereign of 113 grains fine gold; mint price £3 17s 10½d an ounce of standard gold | high | stable prices, fixed exchange; Bank Rate is the only lever (dear overdraft in a crisis: Nov 1890, 1907) |
| 1886-1888 | (debate) | Royal Commission on Gold and Silver reports 1888; the Bimetallic League is a Lancashire cause | medium | newspaper colour in the start year; cotton towns' mood |
| Aug 1914 - 1925 | gold suspended in practice; Treasury notes | prices x2.5 by 1920 | high | first inflation; war football |
| Apr 1925 - 21 Sep 1931 | gold bullion standard at the old parity ($4.86) | export trades squeezed; coal lock-out and General Strike 1926 | high | gates fall in coal, cotton and shipbuilding towns; southern clubs rise |
| 21 Sep 1931 on | off gold, managed pound | cheap money, recovery from 1933 | high | uneven recovery by region |
| 1944 - 1971/72 | Bretton Woods peg (devalued 1949 to $2.80, 1967 to $2.40); floated June 1972 | - | high | foreign tours and transfers priced by the peg |
| 15 Feb 1971 | decimal currency | - | high | the format changes |

### 4.2 Silver
Germany (1871-73), the United States (Coinage Act 1873) and the Latin Monetary Union (1873-78) stop free silver
coinage; silver falls from about 60d an ounce (1872) to about 42d (1888-89) and under 30d (mid-1890s) (medium). The
Sherman Silver Purchase Act (1890, repealed 1893) and the closing of the Indian mints (1893) fall inside or just
after 1.0 (high). **In Britain silver is small change, not money**: the effect on an English club is indirect
(Lancashire's exports to silver-using India and China). It matters directly only for countries on silver or paper
(Mexico to 1905, China, the 1890s United States debate) and so only when those are playable. British silver coin is
debased to 50% in 1920 and to cupro-nickel in 1947 (high): flavour only.

### 4.3 What really moves a club before 1914: the local trade
| Town group (League and near-League clubs) | Trade | Dated shocks in or near 1.0 | Conf. |
|---|---|---|---|
| Blackburn, Bolton, Burnley, Preston, Accrington, Darwen | cotton | spinners' lock-out Nov 1892 - Mar 1893 (Brooklands agreement) | high |
| Sunderland, Newcastle, Middlesbrough | coal, ships, iron | shipbuilding boom 1888-90, slump 1892-94 | medium |
| Sheffield, Rotherham | steel, cutlery | McKinley tariff 1890 on exports to the US | medium |
| Stoke, Burslem | pottery | same tariff | medium |
| Wolverhampton, West Bromwich, Birmingham (Villa, Small Heath) | metal trades | trade cycle | medium |
| Nottingham, Derby, Leicester | lace, hosiery, railway works | - | medium |
| Coalfields generally | coal | miners' lock-out Jul-Nov 1893 | high |
| London (Woolwich Arsenal, Millwall) | docks, ordnance | dock strike Aug-Sep 1889 (*repo* R-12) | high |
| Whole country | trade cycle | boom 1888-90 (trade-union unemployment about 2%), Baring crisis Nov 1890, slump to 1893-94 (about 7.5%) | medium |

A strike or lock-out in the town means thin gates, and patrons in that trade with less to lend. This is the part of
the "macro-economy" worth building first, because a secretary of 1892 would have named it as his problem.

### 4.4 Oil and the later commodities
| Dates | Fact | Conf. | Game meaning |
|---|---|---|---|
| before 1914 | oil is lamp oil; the Navy turns to oil 1912 | high | none |
| 1920s-30s | motor coaches and private cars | medium | away travel cost and away crowds |
| Oct 1973 - Mar 1974 | oil shock, three-day week, floodlights restricted; first Sunday League football Jan 1974 | high | fixtures, energy costs, inflation over 15% |
| 1975 on | North Sea oil; sterling as a petro-currency around 1979-81 | medium | exchange rate, manufacturing towns' slump |
| 2003 on | owners whose wealth is oil and gas (2003 Chelsea, 2008 Manchester City, 2011 Paris, 2021 Newcastle) | high | benefactor wealth tied to the oil price |

### 4.5 How a "standard and commodity simulation" feeds the game (phased)
One small world model, yearly step (monthly for shocks), per country, all data-driven:
```
standard(date, country)  -> regime (gold / paper / peg / float) -> generator of the price index when unsourced
commodity series (gold, silver, coal, cotton, iron, wheat, later oil) -> trade index per area (areas.json trades)
trade index + earnings index -> crowd's purse (GatePrice), local unemployment -> attendance
bank rate (era event or generator) -> overdraft and mortgage interest
patron/guarantor: industry + means -> his means follow his trade's index -> loans, guarantees, withdrawals
exchange table/market -> foreign tours, foreign signings, foreign prize money
```
| Piece | Earliest date it changes a decision | Phase |
|---|---|---|
| Bank Rate on the overdraft | 1890 (Baring) | post-1.0, first slice (needs the debt/guarantor lane) |
| Local trade index and strikes | 1889-93 | post-1.0, first slice; as **news-only era events** already possible in 1.0 |
| Price index beyond flat | 1915 | with the wartime packs |
| Gold standard exit/return as regime switches | 1914, 1925, 1931 | with the packs that reach them; data can be staged now |
| Fixed parities table | 1888 if a foreign country is playable | with the first non-UK playable country |
| Paper currencies that float against gold (Argentina, Brazil) | 1889-91 | with those countries; **ambitious**: needs a second currency in every ledger |
| Silver | never for a UK club; 1890s for US/Mexico | far (only with those countries) |
| Club reserves invested (Consols, deposit, shares) | plausible from the 1890s, rare in practice | far; low value: era clubs put spare money into the ground |
| Oil-linked benefactors, energy costs | 1973, 2003 | far (a modern-era pack) |
| "Simulated" world (series generated from the model, history only as the start state) | - | far; the D17-pure option |

Honest scope: everything in this section except news-only events is **post-1.0**. A full commodity market with
prices the player can trade is **not proposed**: the secretary runs a football club; the world model exists to make
his town, his patrons and his costs move for reasons he can read in the paper.

## 5. Data-model proposals (to BOOK3PRO; shapes follow DATA_MODEL and the staging pack)
All records: stable slug `id`, `confidence`, non-empty `sources`, optional `notes`; unknown fields are errors (D14).
Research lands first in `docs/data/staging/` (D42); none of these need `ids.json` numbers (static series, like
`economy.json`), to confirm.

### 5.1 `era/money.json`, kind `money-system`
```json
{ "id": "gbp-lsd", "country": "england", "symbol": "£", "from": "1707-05-01", "until": "1971-02-15",
  "units": [ {"id": "pound", "pence": 240, "mark": "money_unit_pound"},
             {"id": "shilling", "pence": 12, "mark": "money_unit_shilling"},
             {"id": "penny", "pence": 1, "mark": "money_unit_penny"} ],
  "smallestNote": [ {"from": "1829", "pence": 1200}, {"from": "1914-08-07", "pence": 120} ],
  "confidence": "high", "sources": ["https://en.wikipedia.org/wiki/Decimal_Day"] }
```
Countries point at a system by date (UK home nations share `gbp-lsd`, then `gbp-decimal`). Validator: periods of one
country do not overlap; `units` sorted, the last has `pence: 1` (or the system's base unit); marks exist in bundles.

### 5.2 `economy/indices.json`, kind `index`
```json
{ "id": "uk-prices", "country": "england", "measure": "prices", "base": 1888,
  "points": [ {"year": 1888, "value": 100.0}, {"year": 1889, "value": 101.4, "confidence": "medium"} ],
  "method": "ONS composite price index 1750-2003, rebased", "confidence": "medium",
  "sources": ["https://researchbriefings.files.parliament.uk/documents/RP12-31/RP12-31.pdf"] }
```
`measure`: `prices`, `earnings`, `trade` (with optional `area` and `trade` for a local series), `bank-rate`
(percent, dated points instead of yearly). A missing year is interpolated (warning); a point may override the
record's confidence. The example values are **illustrative**. Earnings source to use: Feinstein / Bowley average
money wages; Bank Rate: the Bank of England's published history of official rate changes (exact dates, high).

### 5.3 `economy/standards.json`, kind `monetary-standard`
```json
{ "id": "uk-gold-1821", "country": "england", "standard": "gold", "from": "1821-05-01", "until": "1914-08-06",
  "parity": {"metal": "gold", "grainsFinePerUnit": 113.0, "usdPerUnit": 4.8665},
  "generator": {"mean": 0.0, "sd": 0.02}, "confidence": "high",
  "sources": ["https://en.wikipedia.org/wiki/Gold_standard#United_Kingdom"] }
```
`standard`: `gold`, `gold-bullion`, `gold-exchange`, `silver`, `bimetallic`, `paper`, `peg`, `float`. `generator`
is the placeholder regime for unsourced years (3.3), always `confidence: placeholder` on its own. A companion
`economy/exchange.json` (pairs by date, `fixed` or yearly points) is needed only with a second playable currency.

### 5.4 Economy parameters and events (extends `ERA_EVENTS_PROPOSAL.md`, no new machinery)
New group in `era/baseline.json` (values on 8 Sep 1888; 0 = no rule):
`economy.minAdmissionPence` 0, `economy.visitorGuaranteePence` 2880 (£12, *repo*, high),
`economy.visitorGateShare` 0, `economy.signingOnCapPence` 0, `economy.dividendCap` 0,
`economy.entertainmentTaxRate` 0, `economy.bankRate` 3.0 (to confirm for the day), `economy.moneySystem` `gbp-lsd`.
Events use the existing schema with one new `kind: "economy"` and, for non-football bodies, authorities from
`authorities.json` (STAGING_SCHEMA_PROPOSALS section 5: `treasury`, `bank-of-england`, `parliament`). First list
(dates to verify when staged): League minimum admission 6d (about 1890); signing-on limit £10 (about 1891); Baring
crisis, Bank Rate 6% (Nov 1890; news + `set economy.bankRate`); cotton lock-out (Nov 1892, news-only, area scope);
FA dividend limit 5% (1896); maximum wage £4 (1901; exists as `maxWagePerWeek`); gold suspended (Aug 1914);
Entertainments Tax (1916); minimum admission 1s (1919); return to gold (1925); off gold (1931); Decimal Day (1971).
Proposal to add to event `scope`: optional `areas` (area ids), so a strike can hit one coalfield.

### 5.5 Smaller additions
- `seasons/<id>/economy.json`: optional `wageDrift` note fields are **not** proposed; the bands in `contracts.json`
  per season already carry drift. Add only `visitorGuarantee` once `economy.*` parameters exist (single source).
- `seasons/<id>/club_finance.json` (reference/start state, D17-safe: money, not results): per club `receipts`,
  `gateReceipts`, `wageBill`, `rent`, `debt`, `constitution` (`committee` / `limited-company`), each optional with
  its own source; used to seed a club's opening books and to calibrate CAL-01. Most cells will be GAP for 1888-89.
- `officials.json` (STAGING section 3): add role `guarantor` and `patron`; optional `means` (1-5, the D46 scale) and
  `trade` (enum shared with areas: `cotton coal iron-steel shipbuilding brewing pottery lace-hosiery railway
  metal-trades docks commerce land`), both `placeholder` unless sourced.
- `areas.json` / places: optional `trades` (list of the same enum, main first) so a local index can resolve.
- `clubs.json`: optional `constitutionHistory` (`{form, from, sources}`), e.g. Small Heath `limited-company` 1888.

## 6. Settings exposed (rows for `SETTINGS_V2.md`; not implemented here)
| Name | Control | Options (default first) | Help line | Era label | When it can change |
|---|---|---|---|---|---|
| Money format | select | Of the season / Pounds, shillings and pence / Decimal pounds | "How sums of money are written. 'Of the season' follows the coinage of the year being played." | Decimal before 1971 and £sd after it are marked **Anachronism** | any time (display only) |
| £sd style | select | Ledger (£1 5s. 6d.) / Short (£1/5/6) | "Short saves room in tables." | none (both period) | any time |
| Inflation | select | Historical / Reduced / Off | "Whether prices and ordinary wages drift from season to season as they really did. Off keeps the money of your first season for ever." | Off and Reduced are marked **Not historical** | New Game; later only at a season's end |
| Today's value | checkbox | off | "Shows roughly what a sum would be in present-day pounds when you hover it." | **Anachronism** | any time (display only) |
| World economy (post-1.0) | select | Historical events / Simulated / Off | "Trade booms, slumps, strikes and money crises that touch your town. Simulated lets them come from the game's own world." | Off marked **Not historical** | New Game |
| Show figures (exists, R-FUT-D19) | checkbox | off | unchanged; here it adds percentages, indices and rates next to the finance words (3.5) | - | any time |

Language-bundle keys (four bundles; names only):
```
settings_money_format, settings_money_format_help, settings_money_format_season, settings_money_format_lsd,
settings_money_format_decimal, settings_money_lsd_style, settings_money_lsd_style_help,
settings_money_lsd_style_ledger, settings_money_lsd_style_short,
settings_inflation, settings_inflation_help, settings_inflation_historical, settings_inflation_reduced,
settings_inflation_off, settings_inflation_locked (shown mid-season), settings_today_value, settings_today_value_help,
settings_world_economy, settings_world_economy_help, settings_world_economy_events, settings_world_economy_simulated,
settings_world_economy_off, settings_label_anachronism, settings_label_not_historical,
money_unit_pound, money_unit_shilling, money_unit_penny, money_unit_guinea, money_nil, money_per_week, money_today_value,
prices_word_cheaper, prices_word_steady, prices_word_dearer, prices_word_much_dearer, prices_word_runaway,
prices_letter_title, prices_letter_body, prices_letter_figures,
finances_health_1..5, finances_wagebill_1..5, finances_wage_1..5, finances_gate_1..5, finances_admission_1..3,
finances_debt_1..4, finances_means_1..5, finances_trade_1..5,
era.economy.<event-id>.title / .body (one pair per economy era event)
```

## 7. Phased plan
**December season (small, one code lane of S size after this page is approved):**
1. `Money`: £sd ledger and short styles and the "Money format" setting, default "Of the season"; wages in shillings
   a week, admission in pence; unit tests for the table in 1.2 (pence edge cases, negatives, thousands, rounding).
2. "Inflation" setting with the three modes, stored in the save (additive); `EraPrices.costFactor` reads a small
   `uk-prices` series 1888-1892 (staged first, sourced from the published table) and scales the `ExpenseCalculator`
   cost lines at the rollover; the season's-end letter gets the price line. Expected visible effect in 1.0: about
   nil, by design; the seeded-season expectations should not need re-pinning in Historical mode if the factor is
   applied from the first rollover only (to check in the lane).
3. Finance words + stars on the Finances head line (health, wage bill) per 3.5; figures behind Show figures.
4. Data/docs lane: stage `uk-prices`, `uk-earnings`, Bank Rate 1888-1914 and the standards table; confirm the three
   "about" dates (6d minimum, £10 signing-on, 1889 residence repeal) and the Goodison figures.

**After 1.0, in order:** (a) debt, guarantors and the overdraft with Bank Rate (2.4), AI clubs included;
(b) limited-company conversion; (c) local trade index, strikes as area-scoped events, patron means following trade;
(d) `economy.*` rule events through the packs (1901, 1916, 1919...); (e) whole-pence canonical money at a save
boundary; (f) regime switches and the generator for unsourced years; (g) second currency and exchange with the
first non-UK playable country; (h) "Simulated" world economy; (i) oil-era pieces with a modern pack.

## 8. Decisions asked (default A; the lane proceeds on A unless told)
| # | Question | A (default) | B |
|---|---|---|---|
| 1 | Default money format | "Of the season" (£sd before 1971) | decimal, £sd as the option |
| 2 | Default inflation | Historical | Off until a pack reaches 1914 |
| 3 | Off mode and nominal rule money (max wage...) | deflate to base-season money | keep nominal |
| 4 | Price index as history-driven environment (like the laws) | yes, with "Simulated" later | simulated only (D17 strict) |
| 5 | Economy events inside `era/events.json` with `kind: economy` | yes | a separate `economy/events.json` |
| 6 | Whole-pence canonical money | after 1.0 at a save boundary | never (keep BigDecimal pounds, scale 4) |

## 9. Gaps to research (searched in R-12 or known missing)
First-season wage bills and balance sheets of the twelve League clubs; FA Cup gate shares by round in 1888-92; the
exact year and text of the 6d minimum admission and the £10 signing-on limit; per-season mean League attendance
1889-92; bank overdraft terms actually given to a club; a labourer/artisan weekly rate for 1888-92 from Bowley's
tables; yearly Argentine gold premium 1889-99; Goodison Park's 1892 costs from a primary source.
