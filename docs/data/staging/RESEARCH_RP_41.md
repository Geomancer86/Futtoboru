# RP-41: caps and honours to 1965 for the 1965-66 stars (feeds RG-2)

Output: `proposed/evidence_honours_RP-41.json`, 34 rows {person, season "1965-66", capsTo, capsAsOf, honours[{kind, competition, season}], source, confidence, note}.
Persons are staged ids from `seasons/1965-66/squads.json` only.

Method. The 1966 World Cup squad table prints caps with no date, so it is NOT used as a 1965 figure. A figure is recorded only where a player's Wikipedia article prints a by-year appearances table (sum to 31 Dec 1964, capsAsOf 1964-12-31), a dated per-match list, or an infobox start year/debut date that proves no cap before the cut (capsTo 0). Undated career totals leave capsTo null. The 1965 row of a by-year table is not split at 31 Jul 1965, so those men are dated 31 Dec 1964. englandfootballonline.com refused connections (ECONNRESET), so it was not used. No Wikidata.

Honours kinds: champion (top league), cup-winner, cup-finalist, international-trophy. Second/Third Division titles, Charity Shields, Glasgow Cup and promotions are omitted (no such kind).

Counts: England: all 22 WC men have a row; 16 with a capsTo figure (Banks 14, Wilson 29, Stiles 0, Charlton 56, J Charlton 0, Moore 26, Ball 0, Greaves 42, Hurst 0, Peters 0, Springett 30, Bonetti 0, Byrne 1, Hunter 0, Callaghan 0, Eastham 12), 6 null (Cohen, Connelly, Armfield, Flowers, Paine, Hunt). Scotland 11 rows (Baxter 24, Law 28, St John 20, McNeill 13, Johnstone 2, Yeats 1, Bremner 0, Murdoch 0; Gilzean, A Young, A Scott null). Argentina 1 row (Ferreiro, caps null).

Gaps: other England internationals capped 1960-66 in staged squads (e.g. Bobby Smith, Peter Thompson, Joe Baker, Tambling) were not reached; Scots Bobby Collins (page URL guesses 404), McCreadie, Gemmell, Lennox, Simpson, Beattie, Wallace and others not reached; Argentina: the staged 1965 squads for Boca, River, Racing, San Lorenzo etc. hold generated filler ids, so the real internationals (Rattin, Roma, Marzolini, Perfumo, Onega, Artime, Albrecht...) have no staged person id and are NOT matched by name; only Ferreiro is a real staged id. Greaves' Tottenham honours come from article text (honours section partly unread). Eastham's by-year table (18) disagrees with his infobox (19).

## Fold (RP-41, 2026-12-06)
- `incoming/RP-41/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_honours_RP-41.json`: 34 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
