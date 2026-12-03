# R-411 research: League money facts 1888-93 (D57)

Files: `proposed/era_bank_rate_R-411.json` (56 dated Bank Rate changes plus the 1888 opening rate, 1888-93, `economy.bankRate`),
`proposed/era_money_R-411.json` (subscription, visitors' guarantee, 6d minimum, fines, one cup-gate practice).
No `era/events.json` rows: the economy params do not exist in core yet, so these are proposals (R-405 style).

## Found
| Item | Fact | Source | Confidence |
|---|---|---|---|
| Subscription | 2 guineas (42s) per club per year, 1888 | footballsite.co.uk Formation of Football League; euroweeklynews.com 2013 ("GBP 2.2s") | unverified (secondary; no day, no later change found) |
| Visitors' guarantee | "Each club shall take its own gate receipts, but shall pay its opponents a sum of GBP 12", cut from an initial GBP 15 | the1888letter.com review (rule line); same site preview says "set at GBP 15" | unverified |
| 6d minimum admission | "imposed a minimum admission fee, set at six pence, for the first time at its 1890 Annual Meeting" (fn: Inglis, Centenary History p. 21) | Northumbria honours dissertation, O. White, p. 39 | unverified (year 1890 only) |
| Bank Rate | 1888: 4 → 5; 1889: 5 → 6; 1890: 6 → 5 (6% again from 7 Nov); 1891: 5 → 3.5; 1892: 3.5 → 3; 1893: 3 → 3; 56 dated changes | US National Monetary Commission 1910 (Palgrave), Table 13, FRASER PDF (read from the page image; counts per year match the table's own "number of changes": 9, 8, 11, 12, 4, 12) | verified |
| Fines | GBP 50 for poaching, ignoring the fixture list, ineligible players (by summer 1890); GBP 25 + 2 points for a weakened side; 1889-90 League income GBP 141 11s of which GBP 71 1s fines | Northumbria dissertation p. 23 (Inglis p. 7, p. 21) | unverified |
| Cup tie practice | Luton v Norwich CEYMS, 25 Nov 1893: GBP 24 3s 4d to divide, Norwich portion GBP 12 1s 8d + travelling GBP 6 11s 1d | thestrawplaiters.com ch. 39 (club minutes) | unverified, one club, after the window |

## Flag for REPIN-16 (16 Dec): the GBP 12
A free source prints the rule line: the1888letter.com/the-football-league-1888-89-review/ ("Each club shall take its own
gate receipts, but shall pay its opponents a sum of GBP 12", reduced from an initial GBP 15). It names no proposer and no
date and cites no minute book; the same site's preview page gives GBP 15 only. So the number 12 has a free printed text
but NOT a primary one; who set it and when is still open. The primary text is probably in Inglis, "League Football and the Men
Who Made It" (1988) or the League's 1888 minute book: both are not free (archive.org copies leaguefootballme0000ingl
and footballleague180000butl are borrow-only: the fetch returns only the page frame).

## Not found (where looked)
- FA Cup gate split and the FA's percentage 1888-93: Wikipedia FA Cup, History of the FA Cup, 1890-91 Football League
  (no money text); Stirling "Beyond Altruism" (charity rules of 1898, and the 1882 semi-final gate held by the FA);
  searches on club minute books. Modern rules (equal split before round 3) are not period evidence.
- League visitors' share vs guarantee 1889-93 (did the 12 pounds change?): the1888letter, Northumbria, Scambler,
  Wikipedia 1888-89 League. Nothing after 1888-89. White p. 23 says gate-sharing was resisted by most members.
- 6d: the day of the 1890 Annual Meeting and the rule's wording (Inglis not free). R-12 notes had a 1880s guess: no source supports it.
- Gibson & Pickford "Association Football and the Men Who Made It": no archive.org text; NLS scans are PDFs over the 10 MB fetch limit (not read).
- Bank of England page "Official Bank Rate history" is a spreadsheet link (not read: not text); Wikipedia Bank rate and
  Britannica 1911 "Bank Rate" carry no 1888-93 table.
- Hansard: not searched usefully (no football gate-money debate to expect in 1888-93).

## Corrections noted (not applied: core read-only, staged event not mine)
- Staged `press-1890-baring-crisis` dates 1890-11-15 "from general knowledge". Table 13 shows Bank Rate to 6% on 7 Nov 1890
  and down to 5% on 4 Dec 1890; ERA_ECONOMY_MONEY.md's "6% in the Baring crisis, Nov 1890" is right for the rate (from 7 Nov).
- ERA_ECONOMY_MONEY.md says Bank Rate 1888-92 "between 2.5% and 6%": the table has 2% (15 Mar 1888 and 28 Apr 1892).

## Next
1. Inglis centenary history extracts on a free page (League AGM 1889/1890 minutes quoted by club histories, e.g. Preston, Burnley, Everton sites).
2. FA council minutes quoted by club histories for cup-tie gate division 1888-93.

## Late additions
- historyandpolicy.org (Johnes and Taylor): "From its beginnings in the 1880s, the Football League insisted on a minimum
  admission charge ... so as to prevent price competition between its clubs." This says "from its beginnings" but gives no
  sum and no year: it conflicts with the Northumbria "first time at its 1890 Annual Meeting" (the 6d row keeps 1890; before
  it, a minimum of an unstated amount may have existed). Unresolved, flagged.
- Wikipedia 1891-92 St. Mary's season: Reading's secretary "asked for, and received, an advance of GBP 3 on the share of the
  gate money" after an FA Cup tie (1891): a cup-tie gate was shared between the clubs, no rule or percentage printed.

## Fold (R-411, 2026-12-03)
- `incoming/R-411/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/era_bank_rate_R-411.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/era_money_R-411.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
