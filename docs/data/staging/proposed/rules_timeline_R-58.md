# Rules and authority timeline 1892-1900 (for the game designers)

Core already has (do not duplicate): 1891 penalty kick, referee + linesmen, goal nets; 1892 keeper charge protected; 1893 referee decision final, retain-and-transfer; 1897 eleven players; 1898 added time, automatic promotion and 18 clubs; 1901 maximum wage 4 pounds. R-58 adds 17 news-only events (all `effects: []`) around them.

| When | Authority | Change | Engine hook |
|---|---|---|---|
| Jun 1892 (13th) | IFAB | Penalty taker may not touch the ball twice; dangerous play defined | none |
| Jun 1893 | IFAB | Pushing in the area = penalty | none |
| Sep 1893 | press | Derby propose a 4 pound weekly cap (not adopted) | none |
| 1893 | League | Retain-and-transfer (core); one source: 140 pounds a year wage guideline (unverified) | `league.retainAndTransfer` (core) |
| 1895 | IFAB | Referee has "full power"; offences reported to the national association | none |
| 1896 | IFAB | Penalty: ball kicked forward, charging from behind, appeal dropped; no goal direct from a free kick; corner flags compulsory | none |
| 1897 | IFAB | Re-codified laws: pitch 100-130 x 50-100 yd, half-way line, 6-yd goal-area semicircle, 90 minutes, wilful handling, one keeper | none (pitch size is not an era parameter) |
| 1898 | IFAB | Only intentional handball punished; pushing always a foul | none |
| 30 Apr 1898 | League | Stoke-Burnley 0-0 ends test matches; 18-club divisions, automatic promotion | `league.promotion`, `league.topDivisionClubs` (core) |
| May 1900 | FA | AGM statute: 4 pound weekly maximum, match bonuses banned (League adopts 1901) | `league.maxWagePerWeek` (core) |

Not found: a distinct 1894 "referee's sole authority" change (it is the 1891 package plus 1893/1895 wording), an 1891 FA registration update, and any ban on signing-on fees.

Design note: the 1896 "no direct free-kick goal" and the 1903 `directFreeKicks=true` event imply the baseline `rules.directFreeKicks=false` is only certain from 1896; see RESEARCH_R_58.md.
