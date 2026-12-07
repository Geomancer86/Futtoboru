# RP-31d: 1965 money holes (England/Scotland), third pass (ECO65-PH2)

Files: `proposed/economy_1965_RP-31d.json` = `{"rows": [], "anchors": [27]}` (RP-31c shape; `club`/`division`/`decimalPounds` only where given). All confidence unverified. Nothing inferred: a division is set only where the fetched page names it (Leicester and Port Vale rows carry none). Leicester and Port Vale ids are not both in staging clubs.json (`leicester-city` is a plain slug; Port Vale uses `burslem-port-vale`).
New productive sources: Grecian Archive (grecianarchive.exeter.ac.uk, Exeter City press cuttings, fetchable), nufc-history.co.uk, lcfc.com handbook article, en Wikipedia Port Vale season pages (Finances sections from Jeff Kent's book), Chester Report full OCR text (`archive.org/stream/.../op1269254-1001_djvu.txt`, 468k characters, read in 100k chunks).

## (1) Season tickets / members
- Found: Leicester City 1964-65 season tickets 10 guineas (10.50) to seven guineas (7.35), terrace 4s (20p), best Main Stand seat 11s (55p), boys half price on terraces (club handbook article, year 1964-65, next-year rises not printed).
- Found: Newcastle United Supporters Club joining 3s in 1965-66, membership about 3,500 (fan history site).
- Found: Exeter City: season-ticket revenue named as a reason for the 1964-65 surplus (no figure); normal season ticket "7 or 8" pounds, old age pensioner 2 10s (press, 17 June 1966, season not named, flagged); Supporters Club profit 461 6s 11d (year to 30 June 1965); Red and White Club revenue 8,950 to 23,000.
- Not found: any First Division club other than Leicester and Man Utd/Everton (RP-31/31c); Scotland nothing (Celtic Wiki 403; search saw only fan recollections, £11 undated, 500-ticket cap in 1968: not anchors).

## (2) Friendly guarantees and prices
- Found: Exeter City v Swindon, Barry Redwood testimonial, 26 April 1965: raised 401 (tickets, raffle, donations), half-time collection 96, only deduction the visitors' travelling expenses (so no guarantee fee). Exeter 1965 pre-season friendlies (7-18 Aug) list attendances (Yeovil 1,382; Plymouth 3,217) but no money or prices. Everton Aug 1965 friendlies abroad (Oslo 9,215, Stavanger 6,800) attendance only.
- Not found: any friendly guarantee in pounds, any friendly admission price. Oxford Times (403) and Papers Past (403) were the leads; a search snippet said Oxford United raised adult admission 3s to 4s and juniors 1s 6d to 2s in 1965: snippet only, not fetched, not used. Griffin Park (Brentford) forum 403 (also a forum).

## (3) The 1965 wage ceiling
- Found (Chester Report, 1968): para 165 "Wages have now found their competitive level in each division", Committee does not favour a per-division maximum; para 117/118 wages rose most since abolition in 1961, First Division first-team earnings +1,140 1961-64 vs +339 in the Fourth; para 185 "the Scottish League has never had a maximum wage". These are 1968 statements: nearest printed year kept, flagged. They show no League-wide ceiling after 1961, but no sentence says so in 1965 itself.
- Note only (no printed year with figure): Spartacus Educational "Footballer Wages" says "some clubs such as Liverpool attempted to enforce unofficial wage ceilings" and "Manchester United paid a maximum wage of 50 a week", with no year and no Liverpool figure. Everton's manager Catterick: Wolves reportedly offered a salary of 10,000 (Liverpool Echo, 21 Aug 1965), denied; a rumour about a manager, note only.
- Not found: Fulham/Haynes club cap beyond 100 a week (1961, Sky, Irish Times, undated there), any Spurs cap, any Liverpool figure. Sporting Intelligence has its wage table as an image only.

## (4) Club accounts 1964-65 / 1965-66
- Found: Exeter City 1964-65 profit 9,577, deficiency 38,500 after it, wage bill down 2,000, gates up about 3,000 (press, 5 Aug 1965; Division 3).
- Found: Port Vale (Kent, via en Wikipedia): 1965-66 loss 29,696, wages 54,552 (+25%), gate receipts 30,994 (+25%); 1964-65 gate receipts 24,117, wage bill 41,092, transfer profit 6,250. A line "15,497 was recorded despite a 16,320 donation" does not say profit or loss: not kept.
- Not found: any other First Division account. Wolves 1965-66 loss of 99,760 appeared only in a search snippet (wolvescompletehistory.co.uk ECONNREFUSED twice): not used. Liverpool balance sheets at playupliverpool: pages end before 1963; page 2 returned 429. Hull City, Stoke, Chester season pages hold no money lines.

## Dead this pass
Oxford Times 403, Griffin Park forum 403, thechels.info and wolvescompletehistory ECONNREFUSED, Papers Past (not retried), playupliverpool page 2 429, nufc-history 1964-65 page (no figures), lcfc.com news/3847245 (page not found).


## PM at fold (2026-12-07)
Leicester rows remapped leicester-city -> leicester-fosse: the staged 1965-66 editions name the club by that id (one club, renamed 1919; D73 keeps the stable id).

## Fold (RP-31d, 2026-12-07)
- `incoming/RP-31d/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/economy_1965_RP-31d.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
