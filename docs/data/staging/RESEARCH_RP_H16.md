# RP-H16: golden facts, research half (1965-66 England, Scotland; 1965 Argentina)

`proposed/golden_facts_RP-H16.json`: 52 facts (ids H16-001..052), fields: what, kind, category, season, competition, clubs (pack ids by club name only; null = no name match, see note), value, source, quote, quote_verbatim, status. Row shape follows tools/data/golden_facts_1965.json (id/what/kind/club/source) plus extras.

## Method and caveat
Every source is en Wikipedia, one fetch per page. The fetch tool returned SUMMARIES, not page text, so `quote` fields are the summary's wording (marked `quote_verbatim: false`; a few quoted phrases are the summary's own quotation of the page). Numbers were read once, not re-read a second time. Nothing inferred: where a page printed no club or no promotion label, the fact says so.

## Facts per category
league_champion 7, league_runner_up 7 (English 4 divisions, Scottish 2, Argentina 1), promotion_relegation 8, top_scorer 6, FA Cup 2, League Cup 2, Scottish Cup 2, Scottish League Cup 1, manager_captain 3, European (EC, CWC, Fairs, incl. Celtic 1966-67 context) 8, World Cup 1, transfers 3, league_table 1, continental 1.

## Sources (all en.wikipedia.org/wiki/)
- 1965-66_Football_League: English champions/runners-up/promoted/relegated/top scorers (read first 100000 of 152387 chars).
- 1965-66_Scottish_Football_League: Division One/Two champions, runners-up, relegated.
- 1966_FA_Cup_final; 1965-66_Football_League_Cup; 1965-66_Scottish_Cup; 1965-66_Scottish_League_Cup.
- 1965-66_Liverpool_F.C._season; 1965-66_Celtic_F.C._season (managers; Yeats captain in matches only).
- Joe_McBride_(footballer,_born_1938): Scottish top scorer, shared with Alex Ferguson, 31.
- 1965-66_European_Cup, _Cup_Winners'_Cup, Inter-Cities_Fairs_Cup; 1966-67_European_Cup; 1966_FIFA_World_Cup.
- British_football_transfer_record: Hitchens, Greaves, Law rows (table restructured by the summary).
- 1965_Argentine_Primera_Division: Boca champions 50 pts, River 49, Velez 40, Carone 19, none relegated.

## Conflicts and gaps (decide nothing)
- No true source disagreement found. Gaps instead: the Scottish league page prints no top scorers (taken from McBride's page); Chivers's and Irvine's clubs and Carone's club are not printed by the pages read; Argentina runner-up is named only by the table; Hull City promoted is marked in the table but not the infobox; Airdrie not labelled promoted.
- Dates of the CWC final, Celtic's Zurich legs and the Fairs Cup final legs were not read (not in the part of the page returned): not stated.
- Pack ids not matched: Manchester City (pack has only `ardwick`), Leyton Orient (`clapton-orient`), Morton, Independiente. Lineage not asserted. Manchester United = `newton-heath`.
- Not covered (not fetched): biggest wins, later European rounds, Boca 1965 coach, captains of league champions other than Liverpool match line-ups.

## Fold (RP-H16, 2026-12-08)
- `incoming/RP-H16/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/golden_facts_RP-H16.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
