# TR-8: sourced costs and arrival years for the training placeholders (1885-1895)

Status: research note, staging only. `gamedata/core` is not touched (D42, before 16 Dec). Prices in pence (240d = 1 pound).
Web search reached open pages only (club histories, Spartacus, Papers Past snippets). The British Newspaper Archive,
Welsh Newspapers Online and Trove full texts were not reachable, and nothing paywalled is copied. Honest result: **2 low-confidence
anchors, 0 high, 1 medium (diet/camp kind), the rest not found**; placeholders stay.

## Findings by placeholder

| Key (code) | Placeholder | Finding | Source | Conf. | Note |
|---|---|---|---|---|---|
| `AwayVenues` INN `perManDayPence` | 32d | not found | - | - | no country-inn tariff for a team in 1885-95 located; keep |
| `AwayVenues` SEASIDE `perManDayPence` | 44d | not found for 1888-93. Later anchor: Liverpool's special training at Fairhaven (Lytham) cost "35 pounds a week" for the team (Feb 1900) | Evening Telegraph 9 Feb 1900, via playupliverpool.com/1900/02/09/expensive-training-for-liverpool | low | 8400d / week; for ~14 men + trainer x 7 days = ~80d per head per day all found (hotel, trainer, extras). 1900, not 1888-93; shows 44d board only is a fair floor, not a contradiction. Keep 44d |
| `AwayVenues` SPA `perManDayPence` | 64d | not found | - | - | Droitwich brine baths used by Aston Villa 1886-87 week (Holt Fleet hotel), no price; keep |
| `AwayVenues` fares (inn 8d, seaside 36d, spa 48d) | per man, return | Ceiling only: Parliamentary-train 1d a mile (Railway Regulation Act 1844); no 1890 Bradshaw fare table or club party fare found | Wikipedia "Parliamentary train" (citing MacDermott, Hist. of the GWR, 1927) | low | Preston to Southport ~35 miles x 2 x 1d = 70d at the ceiling; party and excursion fares were below it, so 36d is plausible. Keep |
| Turkish / brine bath, rubbing cost (`TrainingMethods` baths) | placeholder | Public Turkish bath admission 1s (12d) in 1859-60 (Cork, London); shampooing extra 6d in early baths. Not 1888-93 | victorianturkishbath.org and Wikipedia "Victorian Turkish baths" | low | A 12d-per-bath ceiling by the 1860s; a club block rate lower. Cannot fix a weekly figure; keep |
| Trainer's wage (`TrainerHiring` ASK band) | see code (ASK_MIN_PENCE..+SPAN) | Luton Town (non-League, Southern): attendant 12d/wk (Sep 1892); first "trainer" 30d/wk (1893-94); tenders 26 Aug 1895: 120d, 144d (+24d for washing kit), 240d a week; appointed man 10s | thestrawplaiters.com/hall-of-fame/k-to-l/william-billy-lawson/ (club minute book) | medium for Luton, low for League clubs | Part-time trainers cost 30-240d a week. A League trainer with a full-time post is surely higher; no League figure found. The code band starts at 240d (one pound) a week, above every Luton tender: plausible for a League trainer; keep |
| Training-table diet cost | placeholder | not found as a price. Kind sourced: Villa 1886-87 camp ate mostly fish at dinner, no lunch or supper; Blackburn Olympic 1883 a week at Blackpool on a set diet, paid by a foundry owner | Spartacus "Coaching and Training 1870-1918" (citing Walvin 1975, Keech) | medium (practice), none (price) | Supports "table" as a real, paid method in 1880s; no number |
| Wage made good, `WAGE_PENCE_PER_MAN_DAY` 24d | 24d | not found. General: average wage a man can earn 30s a week (1888, Papers Past OW18888-02-17); 30s / 6 days = 60d a day for a skilled man | paperspast.natlib.govt.nz/newspapers/OW18880217.2.63.3 (as returned by search; not opened) | low | 24d a day (12s a week) is an unskilled floor; skilled players in work earned more. Do not change |
| Arrival year, `massage` (Lancashire 1890) | 1890 | not found. Luton's trainer was expected to give massages by 1893-95 (job description), so rubbing was normal in the South by then | thestrawplaiters.com Luton page | low | Supports "by 1893 everywhere"; the Lancashire origin year is not sourced. Keep 1890 |
| Arrival year, `swedish-drill` (Sheffield 1891) | 1891 | not found. Ernest Needham (Sheffield United) 1901 lists skipping, walking, sprinting, Indian clubs, dumbbells as 1890s practice; Tom Robinson (Thames Ironworks, 1896) used punchball and Indian clubs | Spartacus coaching page (Needham 1901) | low | Clubs and dumbbells are drill by another name; "Swedish drill" by name not found. Keep |
| Arrival year, `scientific-diet` (Birmingham 1893) | 1893 | not found | - | - | keep |
| Arrival year, `ball-much` (1895) | 1895 | Needham 1901 and Robinson 1896: little ball work in training; Villa 1886-87 had 1.5 hours of football practice in a camp week | Spartacus coaching page | low-medium | Agrees that ball work stayed light well into the 1890s. 1895 stands |
| Seaside venues list (Southport, Lytham, Blackpool) | list | Attested: Blackburn Olympic at Blackpool 1883; Everton and Liverpool at hotels by 1894; Sheffield United at Lytham (Lisbon House) 1899; Bolton at Rivington; Liverpool at Fairhaven 1900 | Spartacus; Mason, Hist. Soc. of Lancs. and Cheshire (via search snippet); thepinch.uk "SUFC vs the Conference of Railway..."; playupliverpool | medium | The venue list is right in kind. Villa used Holt Fleet / Droitwich (spa-type) from 1886-87 |

## Replace table for the 16 Dec core push

| Replace | With | Basis |
|---|---|---|
| (nothing at high confidence) | - | no placeholder has a high-confidence sourced price |
| `ASK_MIN_PENCE` 240d | keep (Luton 1895 part-time tenders 120-240d sit below it) | low/medium |
| `ball-much` 1895 | keep | consistent with Needham 1901 / Robinson 1896 |
| all other keys | keep placeholder, stay listed in PLACEHOLDERS.md | not found |

## Where to look next (needs archive access, a human with BNA/Trove, or a library)
- BNA / Lancashire Evening Post and Preston Herald, Jan-Feb of 1889-93: "special training at Southport/Lytham/Blackpool", with the stay's cost per head.
- Bradshaw's Railway Guide, 1890 (archive.org): Preston-Southport, Preston-Blackpool, Derby-Matlock, Manchester-Buxton third-class returns.
- Club minute books and histories (Burnley, Blackburn Rovers, Everton, Villa, Wolves) for the trainer's wage and the cost of the baths.
- Board of Trade Labour Gazette (from 1893) and the Board of Trade wage returns for the day-wage anchor.
- Mason, Hist. Soc. of Lancs. and Cheshire vol. 134 (scanned PDF, needs OCR): hotel stays of 1894.
