# RP-H08b: fewer strangers, Celtic / Rangers / Hearts / Hibernian 1965-66

File: `proposed/squads_1965-66_RP-H08b.json` (RP-H08 shape). One request at a time, no Wikidata, no curl. Ids are `<name>-<club>-u` (never a staging id); every same-name staging record is in `overlapStaging`/`overlaps` by name only, not linked. Men whose name is already in the same club's pack squad are in `overlaps` only (not re-added).

Sources read: londonhearts.com `scores/games/<date>1.html` (Hearts XI + opponent XI): 1965-08-14, 08-28, 09-18, 10-09, 11-13, 12-25, 1966-01-01, 01-29, 02-21, 03-05, 03-09, 03-12; `scores/a1960/celtic1966.htm`, `heartofmidlothian1966.htm` (fixture lists); en Wikipedia 1966 Scottish Cup final, 1965 Scottish League Cup final (line-ups, positions); 1965-66 Hibernian season page (scorer column only); therangersarchives.co.uk season-summary-1965-66; each new man's own Wikipedia article for births.

Dead / empty (not retried): en.wikipedia 1965-66 Celtic, Rangers, Heart of Midlothian season pages have NO squad/appearance table (Hibernian page: scorers only); national-football-teams.com (Anubis bot check); statscrew Rangers roster (empty table); worldfootball.net (402, earlier); thecelticwiki (403, per brief); fitbastats.com/hibs: site menu is form-driven, `player_list_season.php` shows no 1965/66 list without a season parameter I could not learn (tried once, not pursued); londonhearts `Scotland/sea/1965-66.html` is the Scotland team page, not a club squad. Wikipedia article URLs that 404 (not retried): Jim_Craig_(footballer,_born_1943), Davie_Wilson_(footballer,_born_1939), Davie_Wilson_(Scottish_footballer), Bobby_Watson_(footballer,_born_1939), Thorolf_Beck, Alan_Gordon_(footballer,_born_1944); Eddie_O'Donnell is an American racing driver (not him).

## Celtic: real before (pack) 13 -> +2 found (15)
New: Jim Craig (b. 1943-04-30, right back), Bertie Auld (b. 1938-03-23, inside left): both in the Hearts line-ups and the Scottish Cup final replay XI. The other 13 pack men appear again (overlaps, name only). Not found for lack of a source: Fallon, Wallace, Taylor, O'Neill, Kennedy and the rest (the only full Celtic squad page, thecelticwiki, is 403). Short of 18.

## Rangers: real before 13 -> +7 found (20)
New: Dave Provan (b. 1941-03-11, left back), Wilson Wood (1943-01-25, right half), Alex Willoughby (1944-09-17; 34 apps, 12 goals in 1965-66 per his article), Bobby Watson (1946-05-15, left half), Davie Wilson (born null: his article gives 1937-01-10 but notes most sources give 1939; staging has davie-wilson-1939), Thorolf Beck, David Craig Watson (no articles fetched). Name-only overlap: "Jimmy Miller" (Hearts site) vs pack Jimmy Millar (Wikipedia prints Millar); "Kaj Johansen" vs pack kai-johansen.

## Hearts: real before 13 -> +6 found (19)
New: Roald Jensen (b. 1943-01-11, winger), Roy Barry (1942-09-19, defender), Don Kerrigan (1941-05-07, right winger), Alan Gordon, Eddie O'Donnell, Frank Sharp (births not found). "Davie Holt" printed = pack David Holt (name only). Hearts' own season table was not found, so only men seen in the 12 match pages read.

## Hibernian: real before 12 -> +7 found (19)
New: Thomson Allan (b. 1946-10-05, goalkeeper), Alan Cousin (1938-03-07, striker), Colin Stein (1947-05-10, forward), Bobby Duncan, Colin Grant, David Hogg, Jimmy Stevenson (no births; Stevenson's own article not identified, James Stevenson is a disambiguation page). Stein, Grant, Hogg, Stevenson, Cousin also appear as scorers on the Wikipedia season page.

## Overlaps with staging (name only, not linked)
Same-name staging ids exist for Craig, Auld, Wood, Willoughby, Watson, Wilson (davie-wilson-1939), Jensen, Barry, Gordon, Kerrigan, Sharp (frank-sharp-1899, a different era), Allan, Duncan, Cousin, Stevenson, Stein; listed per man in the JSON.

## Fold (RP-H08b, 2026-12-08)
- `incoming/RP-H08b/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/squads_1965-66_RP-H08b.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
