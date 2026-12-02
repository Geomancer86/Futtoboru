# Founder institutions: clubs born from works, churches, schools, cricket clubs and regiments (DSN)

Status: **design and data proposal only** (WORKSTATION, 2026-12-02). No code, no gameplay data and no validator
change comes with this file. It follows `docs/VISION.md` (pillars 1-3), D14 (source + confidence per record), D17,
D30 (placeholders never block), D31 (AI clubs get every system) and D46 (words + stars). Data shapes follow the style
of [STAGING_SCHEMA_PROPOSALS.md](STAGING_SCHEMA_PROPOSALS.md) and [HISTORY_DATA_PROPOSAL.md](HISTORY_DATA_PROPOSAL.md).
Settings are specified here and belong in `SETTINGS_V2.md` (referenced by filename; not on develop when this was
written, so section 7 is self-contained).

**How far to trust the history here.** Facts marked **repo** are already in `docs/data/history/clubs/*.md` with
their own sources. Everything else was written from memory of the cited pages; the pages were **not re-fetched in
this lane**, so those rows are `unverified` (DATA_MODEL scale) and a data lane must check each before it becomes a
record. Where sources are known to disagree, the row says so.

## 1. The idea in one paragraph
Most early clubs were started by a body that already existed: a works, a railway depot, a chapel, a school, a
cricket club, a regiment, or a set of men who met in a public house. That body gave the club what a new club lacks:
a field, members, jobs for players, a guarantor, a name. Then the two drifted apart, or the body declined and the
club with it, or the club outgrew it. The game stores the founding body as **data linked to the club**, gives it a
**condition of its own** that changes over the seasons, and lets that condition move the club's **money, backing
and stability, never its results**. By default the body's future is simulated like everything else. Its real
historical course exists as data too, but drives the world only under an optional, labelled setting that is off at
New Game.

## 2. The history

### 2.1 What a founding body actually gave (the channels)
| Channel | What it was in the period | Example |
|---|---|---|
| **Ground** | a field free or cheap; often the cricket club's, or the works' recreation ground | Derby at the County Ground; Accrington at Thorneyholme Road (repo) |
| **Jobs** | work found for players at the works or mill: the inducement before and beside open wages | Sudell's mill at Preston; Mitchells brewery at Smethwick (repo) |
| **Money** | a grant, a guarantee at the bank, a loan for a stand | Arnold Hills at Thames Ironworks; Houlding at Anfield |
| **Members** | players, committee men and the first paying crowd come from the works or congregation | Salter's works at West Bromwich; St Domingo's chapel |
| **Standing** | a respectable name and a president; in return, conditions (amateur only, temperance, no Sunday play) | the vicar at Christ Church, Bolton; Hills's amateur ideal |

The **conditions** matter as much as the gifts: most of the famous separations were quarrels over professionalism,
drink, rent or control, not a failing works.

### 2.2 The twelve League clubs of 1888-89
| Club | Founding body (type) | When | Still a live link in 1888? | Live backing in 1888 | Conf. | Src |
|---|---|---|---|---|---|---|
| Accrington | none: a meeting in a public house; plays on the cricket club's field | 1878 | ground only (Accrington Cricket Club, landlord) | none found | repo | [C-acc] |
| Aston Villa | Villa Cross Wesleyan Chapel cricketers (church + cricket) | 1874 | no, lapsed within a few years | committee of tradesmen (McGregor, a draper) | repo | [C-avl] |
| Blackburn Rovers | old boys (Lewis and Constantine of Shrewsbury School); meeting at the (St) Leger Hotel | 1875 | no | none found | repo | [C-bla] |
| Bolton Wanderers | Christ Church and its school (church) | 1874 | **no: left the church in 1877 after a dispute with the vicar**, hence "Wanderers" | none found | repo | [C-bol] |
| Burnley | Burnley Rovers rugby club (rugby) | 1882 | ground (Burnley Cricket Club, Turf Moor) | benefactor Charles Massey | repo | [C-bur] |
| Derby County | **Derbyshire County Cricket Club**, to earn winter income (cricket) | 1884 | **yes**: ground, colours, committee | the cricket club itself | repo | [C-der] |
| Everton | St Domingo Methodist chapel (church; a cricket side first) | 1878 | no, renamed Everton in 1879 | **John Houlding**, brewer, president and landlord of Anfield, until the 1892 split | repo | [C-eve] |
| Notts County | none: a gentlemen's club (bankers, solicitors, lace men) | 1862/64 | no | ground from the county cricket club at Trent Bridge (unverified) | repo / unv. | [C-not] [W-nc] |
| Preston North End | its own cricket club (cricket, then rugby, then association) | 1863 / 1880 | the club is the old cricket club | **William Sudell**, mill manager: jobs at the mill, and money later found to be embezzled (convicted 1895) | repo | [C-pne] |
| Stoke | the club's claim: ex-Charterhouse apprentices at the **North Staffordshire Railway** works, 1863; first documented match 1868 | 1863 / 1868 | no | Victoria Ground came with the 1878 merger with Stoke Victoria Athletic Club | repo (origin disputed) | [C-sto] |
| West Bromwich Albion | workers at **George Salter's Spring Works** (works), as West Bromwich Strollers | 1878 | weak: men and committee, no works control | none found | repo | [C-wba] |
| Wolverhampton Wanderers | pupils of **St Luke's Church School**, Blakenhall (school), merged 1879 with the Blakenhall Wanderers cricket club | 1877 | weak: secretary Addenbrooke was a St Luke's teacher | landlord: a brewery company at Molineux from 1889 (unverified) | repo / unv. | [C-wol] [W-mol] |

**Finding.** Six of the twelve are church or school sides, four came out of cricket or rugby clubs, two out of a
works or railway (one of those disputed), and by 1888 **only Derby still has a living founding body**. The live
backing of 1888 is **persons and landlords**: a mill manager, a brewer, a benefactor, a cricket club. So the model
needs two things from the start: a founding body may be *heritage only* (strength 0), and a **patron person** or a
**landlord** uses the same link shape as an institution.

### 2.3 Clubs inside the 1.0 window (1888-92) where the body still carried the club
| Club | Body (type) | Facts | Course | Conf. | Src |
|---|---|---|---|---|---|
| Crewe Alexandra | railway works staff's cricket club (railway + cricket) | football section 1877; plays beside the station | stays a railway-town club | repo | [C-cre] |
| Birmingham St George's | **Mitchells brewery**, Cape Hill (works) | merged 1886 as Mitchell St George's; Harry Mitchell gave a ground and jobs; "Mitchell" dropped 1888 | dissolved 1892 (link to the end of brewery backing unverified) | repo / unv. | [C-bsg] |
| Linfield | Ulster Spinning Company's Linfield Mill, Belfast (works) | March 1886; opened to non-employees at once | outgrew the mill quickly | repo | [C-lin] |
| Newton Heath LYR | Carriage and Wagon department, **Lancashire and Yorkshire Railway**, Newton Heath depot (railway) | 1878; Football Alliance 1889; Football League 1892 | drops "LYR" and the railway tie about 1892 on becoming a company; winding-up order 1902; refinanced by J. H. Davies, a brewer, and renamed Manchester United | unverified | [W-nh] |
| Royal Arsenal | workers of the **Royal Arsenal**, Woolwich, as Dial Square (works, state armaments) | late 1886; professional 1891; limited company and League as Woolwich Arsenal 1893 | gates tied to the works' employment; liquidation 1910, new owners, move to Highbury 1913 | unverified | [W-ars] |
| Derby Midland | **Midland Railway** workers (railway) | 1881; absorbed by Derby County in 1891 when railway support ended | a works club swallowed by its town rival | unverified | [W-dm] |
| Millwall Rovers | workers at **J. T. Morton's** preserve and canning works, Isle of Dogs (works) | 1885; Millwall Athletic 1889 | open club within a few years | unverified | [W-mil] |
| Sheffield United | the **Sheffield United Cricket Club** committee at Bramall Lane (cricket) | March 1889, days after a Cup semi-final gate at the ground | founded *by a ground that wanted a tenant* | unverified | [W-shu] |
| Sunderland | schoolteachers (James Allan, Hendon Board School) as a teachers' association club (school) | 1879; opened to non-teachers 1881 | Allan leaves in 1888 and founds Sunderland Albion (repo) | unv. / repo | [W-sun] [C-sal] |
| Ardwick | **St Mark's Church**, West Gorton (church) | 1880; Ardwick 1887; Manchester City 1894 | church side to company club in 14 years | unverified | [W-mc] |
| Celtic | Brother Walfrid's charity at St Mary's church hall, Glasgow (church / charity) | 6 Nov 1887; first match May 1888 | charity aim gives way to a company by 1897 | unverified | [W-cel] |
| Third Lanark | **3rd Lanarkshire Rifle Volunteers** (military) | 1872; Scottish League founder 1890 | tie to the regiment cut 1903 | unverified | [W-3l] |
| Royal Engineers | the corps at Chatham (military) | 1863; FA Cup 1875 | players are posted away; cannot turn professional | unverified | [W-re] |
| Blackburn Olympic | backed by Sydney Yates, iron founder (patron) | Cup winners 1883 | folded 1889, unable to compete with Rovers for gates | unverified | [W-bo] |
| Rosario Central | **Central Argentine Railway** workers (railway) | 24 Dec 1889 | opened to non-employees 1903 | unverified | [W-rc] |
| CURCC (later Peñarol) | **Central Uruguay Railway** Cricket Club (railway + cricket) | 28 Sep 1891 | football section breaks from the railway 1913 (the succession is disputed to this day) | unverified | [W-cur] |

Other church and school origins worth a record when their clubs enter a pack: Small Heath Alliance (Holy Trinity
cricketers, 1875; **not confirmed** in the repo file), Heeley (Christ Church, 1862, repo), Bootle (St John's, 1879,
repo), Southampton St Mary's (church young men's association, 1885), Fulham St Andrew's (Sunday school, 1879),
Barnsley St Peter's (1887), Tottenham Hotspur (schoolboys of a cricket club, 1882), Hibernian (a Catholic young
men's society, 1875); The Wednesday (cricket club, football 1867, repo), Middlesbrough (cricketers, 1876), Grimsby
(cricketers at the Wellington Arms, 1878, repo), Nottingham Forest (shinty players at the Clinton Arms, 1865, repo).

**Public houses.** The sources rarely show a pub *founding* a League-level club. What they show is the pub as
meeting place, headquarters and changing room (Accrington 1878, Blackburn 1875, Forest 1865, Burnley's Bull Hotel
1882, Everton's Sandon Hotel), and the **brewer or landlord as patron** (Houlding, Mitchell, Davies). The model
keeps both, as a relation (`meeting-place`) and as a patron link, and does not invent pub ownership.

### 2.4 Later cases that show the whole arc (season packs after 1.0)
| Club | Body | Founded | Arc | Pack | Conf. | Src |
|---|---|---|---|---|---|---|
| Thames Ironworks, then West Ham United | Thames Ironworks and Shipbuilding Co. (owner Arnold Hills, foreman Dave Taylor) | 1895 | Hills pays for a ground and insists on amateurs; professionalism wins; club wound up and re-formed as West Ham United, 1900; the yard closes 1912, the club lives on | 1895+ | unverified | [W-ti] |
| Newton Heath, then Manchester United | L&Y Railway (2.3) | 1878 | independent 1892, insolvent 1902, rescued by a new patron | in window, arc ends 1902 | unverified | [W-nh] |
| Woolwich Arsenal | Royal Arsenal (2.3) | 1886 | works crowd shrinks, club moves across London in 1913 | in window, arc ends 1913 | unverified | [W-ars] |
| Singers, then Coventry City | Singer cycle works | 1883 | renamed 1898 | 1898+ | unverified | [W-cov] |
| Bayer 04 Leverkusen | Farbenfabriken vorm. Friedr. Bayer & Co. (chemical works) | 1 July 1904 as the works' gymnastics and sports club, after a workers' petition; football section 1907 | **stays** a works club and grows with the company | 1904+ | unverified | [W-b04] |
| PSV | Philips, Eindhoven (*Philips Sport Vereniging*; a works eleven from 1910) | 31 Aug 1913 | stays tied to the company for decades | 1913+ | unverified | [W-psv] |
| Bangu | Companhia Progresso Industrial (textile mill, Rio) | 1904 | works club in a mill suburb | 1904+ (staged) | unverified | [W-ban] |

**Two families.** In Britain the works club either **separates** when professionalism arrives (a limited company,
a dropped works name, a quarrel) or stays a minor works side. On the Continent and in South America after 1900
the works or railway club can **stay inside the body** for generations. One model has to hold both: the difference
is a number (how far the club depends on the body) and a rule (may it leave), not two systems.

## 3. The model

### 3.1 Three things
1. **Institution**: a record for the body (type, place, founded, dissolved). It exists in the world whether or
   not a club leans on it.
2. **Link**: club to institution (or to a patron person), with a relation, dates, the channels it carries
   (2.1) and a **strength 0-3**: 0 heritage only, 1 slight, 2 useful, 3 lifeblood.
3. **Condition**: the institution's state in a given season, **1-5** (Failing, Struggling, Steady, Prosperous,
   Thriving) or Closed. This is the "trajectory parameter". It is runtime state in the save.

### 3.2 Backing: one bounded number
```
backing = strength (0-3) x condition (1-5)/5 x dependence (0.0-1.0)        range 0.0 - 3.0
```
**Dependence** is how much of the club still runs through the body. It starts from data (Derby 1888 high, Villa
0), and afterwards the simulation moves it: it falls as the club's own gate income grows, falls sharply when the
club becomes a limited company or turns professional against the body's conditions, and goes to 0 when the link
ends. It rises only by a decision of the club (3.5). So a club that prospers frees itself, which is what happened.

### 3.3 What backing may touch, and its caps
| Area | Effect | Cap at `period` (default) | Existing hook |
|---|---|---|---|
| Subscriptions and members | more members when the body does well | +/-10% of `subscriptions` | `economy.json` `subscriptions` |
| Ground | rent relief or a secure tenancy; a landlord in bad condition raises rent or gives notice | rent between 0.5x and 1.25x | `grounds.json` rent, proposed `landlord` (GROUNDS proposal) |
| Guarantor | the named patron or body is the guarantor at the bank and lends above the facility | facility up to +25%; never below the base | `BudgetManager` patrons' loans, `Budget` overdraft |
| Jobs | a works job as an inducement in recruitment, and a reason a man stays | one inducement step; N jobs a season = strength | `RECRUITMENT_AND_TRIALS.md` |
| Grants | a one-off sum for a stand or a debt, asked for by the secretary (3.5) | at most one a season, at most 10% of a season's income | finances ledger |
| Committee | body's men sit on the committee; its condition and its conditions colour the mood | confidence drift within +/-5 points a season | `committee/rules.json` |
| Crowd base | works hands and congregation as the first supporters | within the `fans.json` range, small | `fans.json` |

**Never touched:** match engine inputs, ratings, attributes, fixtures, results, tables, the re-election vote
itself. Backing reaches the pitch only the way any money does: through what the secretary and the committee do
with it. Total institution income is capped per season (a `rules.json` value, proposed 25% of a non-League club's
income and 10% of a League club's at `period`), so no body can carry a club up the table by itself. All numbers
here are `placeholder` (D30) and live in data, not code.

### 3.4 How the condition moves (the default: simulated, not historical)
At the season rollover each institution takes one seeded step, from its own seed fork, with parameters by type:
| Type | Behaviour | Typical events (news + a "why" line) |
|---|---|---|
| works | volatile; follows a generated trade mood for its town | orders up, short time, strike, new owner, closure |
| railway | steady and large; rare shocks | depot enlarged, works moved, company withdraws support |
| church / chapel | very steady, small; sensitive to *conduct* | new vicar, objection to professionals or drink |
| school / old boys | steady; members age out | cohort leaves, master moves away |
| cricket club | steady; moves with its own gates | bad cricket summer, wants the ground back or a higher rent |
| military | condition steady, but the **unit moves** | posted away: the link ends at once |
| pub / brewer, patron person | tied to one man: his purse, his temper, his life | quarrel, bankruptcy, death, heirs lose interest |

Starting condition in the start season comes from sourced data where there is any (else Steady, `placeholder`).
After New Game **no real date is read**: in a default career the Thames yard may close in 1899, last to 1930 or
never exist, exactly as Preston may or may not be champions. That is pillar 2 applied to the world next to the pitch.

### 3.5 What the secretary can do (the visible choices)
- **Ask the body**: a job for a man you want to sign; a grant for a stand; its name on the bank guarantee.
  Each ask raises dependence and, if refused, costs a little goodwill.
- **Accept or refuse its conditions**: amateur only, no drink sold at the ground, no Sunday practice, a place
  on the committee. Refusing lowers backing; accepting limits recruitment.
- **Stand alone**: propose to the committee that the club becomes a limited company, takes its own ground or
  **drops the works name** (Newton Heath LYR, Thames Ironworks, Dial Square, St Domingo's all did). Dependence
  falls to a floor; the body's channels close over a season; the gate must now pay for everything.
- **Find a new patron** when the old one fails (the Davies rescue of 1902 as a system, not an event).
A separation is therefore **offered or forced by the simulation's own state** (a quarrel event, a closed body, an
insolvent club under the existing rules), never by a date.

### 3.6 AI clubs (D31)
Every club with a link runs the same rollover step and the same choices through simple policies: a club asks for
jobs and grants when short of money; proposes to stand alone when its gate income passes a share of its income and
a quarrel is open; seeks a patron when its body closes. A club with no link has backing 0 and loses nothing.

## 4. Reconciling with the vision
| Vision line | How this design meets it |
|---|---|
| Pillar 1, era truth | Channels, conditions and separations are the period's own (jobs at the mill, the vicar's objection, the limited company). Every record carries sources and confidence. |
| Pillar 2, history is the start | Real founding bodies and their 1888 state **begin** the world. Default play never reads a later real date. Real trajectories are reference data (same standing as `results.json`, D17). |
| Pillar 3, one living world | Institutions step from seeds like everything else; AI clubs use the same rules. |
| "No scripted history" | No club is renamed, merged, bankrupted or rescued by a date, in **any** mode. |
| "No anachronisms by default" | Outright company ownership of a professional club is an anachronism for England 1888-92: an option, labelled, off (7). |
| "A visible choice for the secretary" | 3.5. |

**The guided mode, and its limit.** The optional setting *Institutions follow their real history* (off at New
Game, labelled "Guided history") makes each institution's **condition** follow its sourced trajectory: the yard
closes in its real year. It still does not script the club: backing stays inside the same channels and the same
kind of caps (wider, see 7), the club may already have left the body, and what the club does about a closing works
is decided by its own state. It guides the world *around* football and is labelled because it is the one place the
game reads the future.

**Window.** In 1888-92: the twelve (2.2), Crewe, St George's, Linfield, Newton Heath, Royal Arsenal, Derby
Midland, Millwall, Sheffield United, Sunderland, Ardwick, Celtic, Third Lanark, Royal Engineers, Blackburn Olympic
(to 1889), Rosario Central, CURCC. **Later packs:** Thames Ironworks (1895), Singers to Coventry (1898), West Ham
(1900), Manchester United (1902), Bayer and Bangu (1904), PSV (1913). The staying-inside family (2.4) is not
needed before the 1904 pack; nothing in 1.0 depends on it.

## 5. Data-model proposals
Proposals to the data owner (BOOK3PRO), in the form of the staging proposals. New fields optional; old packs stay
valid. Staged first under `docs/data/staging/proposed/`, promoted after the 15 Dec core freeze lifts.

### 5.1 `institutions.json`, kind `institution`
**Problem.** `club.origin` is one enum word; the body itself, its dates and its sources are prose in
`docs/data/history/clubs/`. **Evidence.** Core: 12 of 35 clubs have `origin`. Staging (2026-12-02, `clubs.json`,
440 records): `other` 204, none 135, `works` 32, `cricket` 21, `school` 17, `merger` 12, `church` 8, `old-boys` 7,
`rugby` 4; `royal-arsenal` and `third-lanark` have no origin, `celtic` is `other`: the enum cannot say railway,
military or charity.
| Field | Type | Meaning |
|---|---|---|
| `id` | id | `salters-spring-works`, `lyr-newton-heath-carriage-works`, `derbyshire-ccc`, `christ-church-bolton` |
| `name` | str | period name |
| `type` | `enum:institution_type` | `works`, `railway`, `church`, `school`, `old-boys`, `cricket`, `rugby`, `athletic`, `pub`, `brewery`, `military`, `charity`, `other` |
| `place` | `ref:place` | once places exist (staging proposal 2); `country` until then |
| `founded`, `dissolved` | int year | optional; `dissolved` is reference data (5.4 guard) |
| `successor` | `ref:institution` | a merger or renaming of the body |
| `stance` | `strs` | conditions it sets: `amateur-only`, `temperance`, `no-sunday`, `members-only` |
| `scale` | int 1-5 | size of the body at `founded` or at the pack's first season (workforce, congregation) |
| `confidence`, `sources`, `notes` | as people | D14 |
Runtime numbers by `assign_ids.py` (saves point at institutions). Text (a hook and a paragraph) goes in
`text/<lang>/history.json` under a new `institution` key, as HISTORY proposal section 2.

### 5.2 `club_links.json`, kind `club_link`
One row per tie, the shape of `officials.json` (staging proposal 3):
| Field | Type | Meaning |
|---|---|---|
| `id` | id | `derby-county--derbyshire-ccc--founder` |
| `club` | `ref:club` | |
| `institution` or `person` | ref | exactly one; a `person` row is a patron or landlord (Houlding, Sudell, Massey) |
| `relation` | `enum:club_relation` | `founded-by`, `section-of`, `works-team-of`, `patron`, `landlord`, `shares-ground`, `meeting-place`, `absorbed` |
| `from`, `until` | `yyyy[-mm[-dd]]`, optional `dateCertainty` | as officials and era events. `until` after the start season is reference data (5.4) |
| `channels` | `strs` | `ground`, `jobs`, `money`, `members`, `standing` |
| `strength` | int 0-3 | at `from`; 0 = heritage only |
| `dependence` | number 0-1 | per pack start season, optional; default from strength |
| `endReason` | enum | `quarrel`, `professionalism`, `company-formed`, `body-closed`, `posted-away`, `lapsed`, `unknown` |
| `confidence`, `sources`, `notes` | | each `channels` claim needs a source or the row is `placeholder` |
`club.origin` stays as the one-word summary. Validator: a club with `origin` `works`, `church`, `school` or
`cricket` and no `founded-by`/`section-of` link is a warning; `from` <= `until`; one of institution/person;
`strength` 0 requires no `channels`. Staging proposal 3 already lists `founder` and `landlord` as official roles:
keep those for **office holders**, and use `club_link` for **backing**; a man may have both rows.

### 5.3 `institution_trajectories.json` (reference data)
```json
{ "institution": "thames-ironworks-shipbuilding", "points": [
  { "year": 1895, "condition": 4, "event": "works club founded by the owner", "confidence": "unverified", "sources": ["..."] },
  { "year": 1912, "condition": 0, "event": "yard closes", "confidence": "unverified", "sources": ["..."] } ] }
```
`condition` 0-5 (0 = closed), an optional `event` enum (`growth`, `decline`, `strike`, `merger`, `relocation`,
`support-withdrawn`, `closure`), optional `workforce` int with its source. Values, not records: no `ids.json`
numbers. Between points the guided mode interpolates; outside them it holds the nearest.

### 5.4 The guard
`institution_trajectories.json`, `institution.dissolved` and any `club_link.until` later than the game's start
date are **reference data**: read by the history screens and by the guided setting only. Proposed test, beside
`ReferenceDataGuardTest`: with the setting off, two careers from one seed give identical institution states whether
or not the trajectory file is present.

### 5.5 Rules: `institutions/rules.json`
Like `committee/rules.json`: the caps of 3.3, the step parameters of 3.4 by type, the dependence thresholds, all
`{id, value, confidence: placeholder, sources, notes}`, listed in the placeholder register (PH-01).

### 5.6 Fit with `NewGameClubs` and the history code
- `NewGameClubs.addTo` already lists each club once. A following step (working name `InstitutionSeeder`, in
  `system/newgame`) takes every `club_link` that covers the start date, as the officials proposal does for the
  opening day, and creates the runtime **backing state** per club: link, strength, dependence, condition. It runs
  for every listed club, player's and AI alike, in the data's order (stable for seeds).
- Institutions are data objects (data id + `ids.json` number); condition and dependence are runtime state in the
  save, so one `saveVersion` step with a migration that gives old saves no links (backing 0, nothing changes).
- `history/` (`HistoryFacts`, `HistoryProvider`): a "founded by" line and the links that ended **before** the
  start season are plain history and may be shown at once; later real events only in guided mode or after they
  happen in play.
- A club with no link data gets none; nothing is generated for it in the December phase. After 1.0, a club
  founded during play draws a founding body by type weights taken from the sourced distribution per decade and
  country (the staging counts above are the first evidence).

## 6. Screens and D46 surfaces (words + stars; figures only behind "Show figures")
| Where | What shows |
|---|---|
| New Game club picker | one line: "Founded 1884 by the county cricket club" + the backing word |
| Club screen, new "Backing" panel | each link: body or patron, relation, channels as words, **condition word + stars**, **backing word + stars** (None, Slight, Useful, Strong, Lifeblood), dependence word (Standing alone, Leaning, Works side) |
| Finances | subscription, rent and guarantee lines name the body; a "why" line for every change |
| Committee | the body's seats and its conditions; "why" lines on mood |
| Recruitment | "a place at the works" as an inducement, with how many remain this season |
| News and rollover summary | the body's event of the year and what it changed |
| Rival clubs | the same panel; star spread wider because the observer knows less (`PerceptionStars`) |
Stars follow knowledge: the secretary reads his own patron closely, a rival's works from the press.

## 7. Settings (for `SETTINGS_V2.md`)
| Key | Name | Control | Default | Label | Help |
|---|---|---|---|---|---|
| `world.institutions.backing` | Founding bodies and patrons | choice: Off / Period | **Period** | Period | Works, churches, cricket clubs and patrons back their clubs with grounds, jobs and guarantees, within limits. Off: they are history only. |
| `world.institutions.guided` | Institutions follow their real history | toggle | **Off** | **Guided history** | The works, railways and chapels grow, decline and close in the years they really did. Clubs are still not scripted: what a club does about it is played out. |
| `world.institutions.weight` | Weight of backing | choice: Light / Normal / Heavy | Normal | Tuning | How much a founding body can matter. Heavy doubles the caps; a result is still never decided by it. |
| `world.institutions.ownership` | Company-owned clubs | toggle | **Off** | **Anachronism** before the first pack whose era data allows it (1904 at the earliest, by country) | A company may own and fund its club outright. In England in 1888 no professional club was run this way. |
Rules: all four are chosen at New Game, saved with the career and shown read-only afterwards (they change the seed
stream). `guided` and `weight` are disabled when `backing` is Off. Heavy caps at 2x the `period` caps; guided mode
uses the Heavy caps at most. No new figure setting: the existing "Show figures" option covers the numbers.

### Language-bundle keys (list only, not implemented)
```
settings.institutions.backing.name / .help / .off / .period
settings.institutions.guided.name / .help / .label
settings.institutions.weight.name / .help / .light / .normal / .heavy
settings.institutions.ownership.name / .help / .label
settings.label.period   settings.label.guidedHistory   settings.label.anachronism   settings.label.tuning
institution.type.works / .railway / .church / .school / .oldBoys / .cricket / .rugby / .athletic / .pub / .brewery / .military / .charity / .other
institution.condition.closed / .failing / .struggling / .steady / .prosperous / .thriving
institution.backing.none / .slight / .useful / .strong / .lifeblood
institution.dependence.alone / .leaning / .worksSide
institution.relation.foundedBy / .sectionOf / .worksTeamOf / .patron / .landlord / .sharesGround / .meetingPlace / .absorbed
institution.channel.ground / .jobs / .money / .members / .standing
institution.stance.amateurOnly / .temperance / .noSunday / .membersOnly
institution.event.growth / .decline / .strike / .merger / .relocation / .supportWithdrawn / .closure / .postedAway / .quarrel / .patronDied
institution.why.subscriptions / .rent / .guarantee / .jobs / .grant / .committee
institution.ask.job / .grant / .guarantee / .refused / .granted
institution.standAlone.propose / .company / .dropName / .done
club.backing.title   club.backing.foundedBy   club.backing.noBody   newgame.club.foundedBy
```

## 8. Phased plan
**December season (light, safe before the tags).**
1. Data lane: `institutions` + `club_links` for the twelve League clubs from the repo club files (2.2), staged under
   `proposed/`; stretch: the other 23 core clubs (Crewe, St George's, Linfield, Heeley, Bootle...). No trajectories.
   Patron persons Houlding, Sudell and Massey as `person` links. Each unverified row checked against its page.
2. Validator + loader lane (BOOK3PRO, after 15 Dec): kinds, enums, `assign_ids`, `InstitutionSeeder`, save step.
3. One gameplay lane, three effects only: the named guarantor on the existing patrons' loans, the subscription
   modifier, and the works job as a recruitment inducement; AI clubs included; condition fixed at its start value
   (no yearly step yet). Club screen line and New Game line with word + stars. Setting `backing` Off / Period only.
4. Tests: unit tests for the caps and the seeder; a headless screen test for the Backing panel (D46).

**After 1.0.**
5. The yearly condition step (3.4), dependence and the secretary's asks and "stand alone" proposal (3.5), AI policies.
6. Ground and committee channels, once landlords (GROUNDS proposal) and officials (staging proposal 3) are in core.
7. Trajectory records, the guard test and the guided setting; the `weight` setting.
8. Packs: each season pack adds its clubs' institutions; the 1895 and 1900 packs carry Thames Ironworks; the 1904
   pack adds the staying-inside family (Bayer, Bangu) and the per-country ownership rule; 1913 adds PSV.
9. Founding bodies for clubs founded during play.

## 9. Open questions for the producer / BOOK3PRO
1. Patron persons as `club_link` rows (this proposal) or only as `officials` rows with a `patron` role?
2. Is a generated town "trade mood" (3.4) wanted, or one independent step per institution?
3. May the guided setting be switched **off** mid-career (never on)? This design says fixed at New Game.

## Sources
Repo files (each lists its own URLs): [C-acc] `docs/data/history/clubs/accrington.md`, [C-avl] `aston-villa.md`,
[C-bla] `blackburn-rovers.md`, [C-bol] `bolton-wanderers.md`, [C-bur] `burnley.md`, [C-der] `derby-county.md`,
[C-eve] `everton.md`, [C-not] `notts-county.md`, [C-pne] `preston-north-end.md`, [C-sto] `stoke.md`,
[C-wba] `west-bromwich-albion.md`, [C-wol] `wolverhampton-wanderers.md`, [C-cre] `crewe-alexandra.md`,
[C-bsg] `birmingham-st-georges.md`, [C-lin] `linfield.md`, [C-sal] `sunderland-albion.md`.

Pages to verify (not fetched in this lane; rows using them are `unverified`):
- [W-nh] https://en.wikipedia.org/wiki/History_of_Manchester_United_F.C._(1878%E2%80%931945)
- [W-ars] https://en.wikipedia.org/wiki/History_of_Arsenal_F.C._(1886%E2%80%931966)
- [W-ti] https://en.wikipedia.org/wiki/Thames_Ironworks_F.C.
- [W-dm] https://en.wikipedia.org/wiki/Derby_Midland_F.C.
- [W-mil] https://en.wikipedia.org/wiki/History_of_Millwall_F.C.
- [W-shu] https://en.wikipedia.org/wiki/History_of_Sheffield_United_F.C.
- [W-sun] https://en.wikipedia.org/wiki/History_of_Sunderland_A.F.C.
- [W-mc] https://en.wikipedia.org/wiki/History_of_Manchester_City_F.C._(1880%E2%80%931928)
- [W-cel] https://en.wikipedia.org/wiki/History_of_Celtic_F.C._(1887%E2%80%931994)
- [W-3l] https://en.wikipedia.org/wiki/Third_Lanark_A.C.
- [W-re] https://en.wikipedia.org/wiki/Royal_Engineers_A.F.C.
- [W-bo] https://en.wikipedia.org/wiki/Blackburn_Olympic_F.C.
- [W-rc] https://en.wikipedia.org/wiki/Rosario_Central
- [W-cur] https://en.wikipedia.org/wiki/Central_Uruguay_Railway_Cricket_Club
- [W-cov] https://en.wikipedia.org/wiki/History_of_Coventry_City_F.C.
- [W-b04] https://en.wikipedia.org/wiki/Bayer_04_Leverkusen
- [W-psv] https://en.wikipedia.org/wiki/PSV_Eindhoven
- [W-ban] https://en.wikipedia.org/wiki/Bangu_Atl%C3%A9tico_Clube
- [W-nc] https://en.wikipedia.org/wiki/Trent_Bridge
- [W-mol] https://en.wikipedia.org/wiki/Molineux_Stadium
