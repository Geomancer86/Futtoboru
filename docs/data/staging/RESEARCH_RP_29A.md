# RP-29a: national-side results 1 Aug 1965 - 31 Jul 1966

Batch RP-29a (RESEARCH_PLAN_1965 card RP-29, NATIONAL_SIDES 4.1). Output: `internationals_1965-66.json` (89 matches),
`competitions.json` (4 records). Reference data only (D17): game code never reads it to decide a match.

## Shape
One flat list, same fields as the core `international_match` record (`id`, `date`, `home`, `away`, `venue`,
`competition`, `confidence`, `sources`, `notes`) plus `city`, `stage`, `scoreHome`, `scoreAway`, `attendance`
(null = blank), `kickoff` (WC finals), `extraTime` (only where printed) and, for the final, `halfTimeScore`/`fullTimeScore`.
Ids: `wc-1966-<stage>-<a>-v-<b>`, `hc-<date>-<h>-v-<a>`, `wcq-<date>-...`, `fr-<date>-...`. For tournament matches
`home` = the first-named side (neutral ground). Country slugs `west-germany`, `soviet-union`, `northern-ireland`,
`republic-of-ireland`, `czechoslovakia` are NOT in core `countries.json` (core has no historical states; `ireland` there
is the 1889 all-Ireland side): they need the country records of NAT-01 before a fold into `internationals/`.
All confidence `unverified`: one source family (Wikipedia). RSSSF was tried (wc66/worldcup-finals66/wk66 URLs on
rsssf.org/tablesw: 404) and not reached, so no match is double-sourced from RSSSF.

## Part 1: 1966 World Cup finals: 32 of 32 matches
Date, kick-off, ground, attendance, score from the five Wikipedia group/knockout pages. Extra time: printed for the
final only (4-2 a.e.t.; West Germany results page prints HT 1-1, FT 2-2). Quarter-finals, semi-finals and the third-place
match print no extra-time note. Conflicts left blank (attendance, group/knockout page vs a team results page):
Argentina-Spain (42,738 v 48,000), West Germany-Spain (42,187 v 51,000), West Germany-Uruguay (40,007 v 35,000),
Portugal-Hungary (29,886 v 37,311), Portugal-Bulgaria (25,438 v 33,355), Portugal-Brazil (58,479 v 62,204),
Portugal-North Korea (40,248 v 51,780). Mexico-Uruguay kick-off printed 16:30 (others 19:30 or 15:00), as printed.

## Part 2: British Home Championship 1965-66: 6 of 6 matches
From the Wikipedia tournament page; England, Scotland results pages agree on every date and score. Date mismatch
between pages: none after checking year headings (the England results page lists 1964 rows under 1964). Conflict left
blank: Scotland-England 2 Apr 1966 attendance (123,052 tournament and Scotland pages, 133,000 England page).
Attendances of England-Wales (30,000), England-Northern Ireland (70,000), Wales-Northern Ireland, Northern Ireland-Scotland
are single-source or round figures as printed.

## Part 3: other full internationals: 51 matches
51 records, each match once (WC finals and Home Championship are in parts 1-2). Matches per side (a match between two
of the nine counts for both): England 9 (incl. the June-July 1966 Scandinavia and Poland tour), Scotland 6, Argentina 7,
Italy 8, Spain 4, France 6, West Germany 9, Netherlands 4, Portugal 7.
Conflicts left blank: Scotland-Italy 9 Nov 1965 (100,393 v 103,000), Italy-Scotland 7 Dec (68,873 v 77,000),
France-Italy 19 Mar 1966 (31,795 v 35,000), Romania-Portugal 21 Nov 1965 (27,532 v 50,500).
Notes: Italy's page labels the 1965 Poland/Scotland qualifiers "1964 FIFA World Cup qualification" (label error);
West Germany-Austria 9 Oct 1965 has a blank competition cell, recorded as friendly; `home` for friendlies = the
side at home by venue country.

## Gaps (not found, not inferred)
- Netherlands: only two qualifiers (17 Oct, 14 Nov 1965) and the two friendlies printed on other sides' pages
  (v West Germany 23 Mar 1966 and v Scotland 11 May 1966, which are listed once each, under West Germany and Scotland).
  The Netherlands results (1960-79) page returned 404 and no search hit gave a list: other friendlies of the window
  (if any) are missing.
- Spain: matches between the end of the first fetched chunk (May 1965) and 27 Oct 1965 may exist; the chunk boundary
  hid them. Syria qualifiers marked "Canc." and are not records.
- Portugal: matches 22-25 June 1966 not in the fetched excerpt; Italy, Argentina, England: the Wikipedia pages were
  trusted as printed, no second source.
- Third-party opponent matches (e.g. Northern Ireland-Albania 24 Nov 1965) are out of scope (nine sides only).
- Squads, scorers, referees: not collected (scope).
- Selection/manager rows (selection.json) are not part of this batch.
- No season.json exists in this incoming folder; none was written.

## Fold (RP-29a, 2026-12-06)
- `incoming/RP-29a/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `internationals_1965-66.json`: 89 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
