# RP-37 + RP-38: calendar anchors 1965-66 (England, Scotland) and 1965 (Argentina)

File: `calendar_anchors_RP-37.json` (rows country, season, anchor, date, source, confidence, note); the design's home is `season.json countryCalendars`, this is the proposed feed.
Sourced from staged CSVs where the date is a printed match date: English League (Div1 251/462, Div2 189/462 dated, Div3/4 none), League Cup and FA Cup, Scottish League and cups (all dated), Argentina Primera (306/306).
Pages: en Wikipedia Football League 1965-66 and Scottish Division One print no opening/closing/Boxing Day/Easter dates; League Cup page prints the round calendar; Argentina 1965/1966 pages print start/end.
Disagreement: League Cup R1 page 1 Sep vs CSV 6-8 Sep, unresolved. Gaps: English League last scheduled day, Div3/4 dates, Argentina fecha count, origin of the B-to-Primera promotion.

## Fold (RP-37, 2026-12-06)
- `incoming/RP-37/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/calendar_anchors_RP-37.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
