# RP-MON65: 1965 money anchors, fifth pass (England, Argentina)

File: `proposed/economy_1965_RP-MON65.json` = `{"rows": [], "anchors": [...]}` (RP-31d shape), all `unverified`. Fetch summaries were short-quoted; OCR-garbled digits flagged. Nothing inferred. `docs/data/PLACEHOLDERS_1965_SEEN.md` exists only on develop (read from there).

## (1) Chester Report tail (offset 400000 to end, about 68,800 chars, same archive.org URL)
- Read fully; it is the evidence/pools/FA chapter: no division finance tables, no wage bills, no gate averages, no per-club figures, no profit/loss club counts.
- Anchors: overall League loss 1965-66 1.4 million; net tax paid 258,000 (1965-66); remaining deficit 587,QQQ (OCR garbled, seasons 1963-64 to 1965-66); Football League receipts 1966-67 822,000; FA income 1966 about 300,000. Para 460 "profits not less than 3 million a year" is the pools promoters, no year: not an anchor.
- Feeds: `balance (per club)` and `wageBill (per club)` only as a whole-League bound (1.4m loss across 92 clubs); no per-club number. Nothing for `subscriptions`.

## (2) Other new source types
- Hansard (api.parliament.uk historic-hansard): 4 Aug 1966 written answer, World Cup ground grants and loans to six First Division clubs (6 anchors, loans in `loanPounds`); 15 Oct 1969 Chester debate: FA reserves 1965 over 300,000 (anchor), copyright fixture-list income 1967-68 757,000 and 1968-69 566,000 (not anchored: outside window, not a club). 5 Aug 1965 television debate: no money figure. Feeds: `balance (per club)` context for the six clubs' ground works and `capacityHistory.capacity`; nothing for wages.
- Searched, nothing usable: web search on Hansard 1965 football finances (other hits 1953/1956/1960/1969/1972/1976 or grant pages; the 1960 players' pay debate is outside the window, not fetched). Spectator archive 7 June 1968 article: fetch returned an empty page (dead for this run, not retried; a search summary mentions First Division profit 1.3m and other divisions loss 3.7m for 1963-66: summary only, not a value).
- Not searched: digitised club annual reports or programmes for First and Second Division clubs (not attempted in this pass).

## (3) Argentina 1964-66, new source type (Revista Panorama, Oct 1965, reproduced on magicasruinas.com.ar)
- 12 anchors: legal annual pay 33,800 pesos; 2,600 monthly under the standard agreement; River/Boca win bonus about 40,000 a match; 80 players above 1 million, 20 above 320,000 a month; prima up to 3 million a season; free tickets 80 million loss; 600 free tickets about 120,000; State stadium-loan debts Velez 5,192,374, Racing 12,551,651, Independiente 15,162,793; River credit up to 10 million in 1964.
- No ticket price or club dues printed.
- Searched, nothing: Boca socios/memoria query (modern pages only); a wages/deficit thesis query (UNS, UNLP, UBA hits are modern or about River generally, not fetched).
- Feeds the Argentine pack (wage floor and typical wage), not the England A rows.

## Dead this pass
Spectator archive page (empty). No refusals.

## Fold (RP-MON65, 2026-12-08)
- `incoming/RP-MON65/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/economy_1965_RP-MON65.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
