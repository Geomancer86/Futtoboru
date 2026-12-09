# R-830: Rio and Sao Paulo 1916-1920 (continues R-824 and R-825)

Sources: RSSSF Brasil `rsssfbrasil.com/tablesr/rj<YYYY>.htm` (Rio, 1916-1920) and `tablessz/sp<YYYY>.htm` (Sao Paulo, 1916-1920), one fetch per page through a summarising tool (broken accents; match lists, tables and notes checked against each other). pt Wikipedia season pages read for Sao Paulo 1916 (APEA), 1917, 1918, 1919 where the RSSSF table did not equal the rows; the Rio years and Sao Paulo 1920 rest on RSSSF alone (no second source read), so nothing there is decided by two sources. No Wikidata. Players, scorers and referees not entered.

## Rules applied
Walkover rows: no goals, the note names who got the award; the printed WO marker sits on the side that did not appear (every printed "nao compareceu" note agrees). Annulled or cancelled rows: no goals, printed score in the note with "annulled", "void" or "cancelled". Annulments reversed by the League (Rio 1916 x2) keep their goals. Interrupted matches concluded later keep the printed score. Play-offs and tie-breaks are in `_playoff` files (not in any printed table, except the 1920 Paulista goals, see exceptions).

## Per season and league (clubs / rows / table check / exceptions)
- 1916 Rio: 7 clubs; 43 rows + 2 playoff (17 Dec tie-break Botafogo 2-1 Bangu; 14 Jan 1917 SC 5-3 Carioca); table equals rows for all 7; none.
- 1916 Sao Paulo LPF (campeonato-paulista): 14 clubs (12 in table); 51 rows (4 walkovers, 6 void rows of Germania and Internacional which abandoned); table equals rows for all 12; none.
- 1916 Sao Paulo APEA: 7 clubs; 43 rows; pt Wikipedia table equals rows except Paulistano GF 39 (40); RSSSF table differs for 4 clubs; exception.
- 1917 Rio: 10 clubs; 90 rows (2 walkovers, Bangu) + 1 playoff (Villa Isabel 5-0 Cattete, 24 Feb 1918); table equals rows for all 10; none.
- 1917 Sao Paulo APEA: 9 clubs; 72 rows (1 walkover, awarded to Santos as both tables count); pt Wikipedia table equals rows for all 9; RSSSF differs for Santos and Mackenzie; exception.
- 1918 Rio: 10 clubs; 90 rows (2 walkovers) + 2 playoff (tie-break 6 Apr 1919, qualifying test 23 Feb 1919); table equals rows for all 10; none.
- 1918 Sao Paulo APEA: 10 clubs (Palestra Italia abandoned); 67 rows; pt Wikipedia table equals rows for all 10; RSSSF table differs for 8 clubs; exception.
- 1919 Rio: 10 clubs; 90 rows (2 walkovers) + 2 playoff (11 Jan 1920 annulled, 21 Mar 1920 Palmeiras 4-2 Carioca); table equals rows for all 10; none.
- 1919 Sao Paulo APEA: 10 clubs; 84 rows (2 walkovers); both tables equal rows for all 10; exception on the unexplained Minas Gerais-Santos WO marker.
- 1920 Rio: 10 clubs; 90 rows (1 walkover); table equals rows for all 10 (counts the played score of the match later awarded to Villa Isabel); exception for that note.
- 1920 Sao Paulo APEA: 10 clubs (Santos abandoned, 9 void rows); 81 rows + 1 playoff (19 Dec Palestra Italia 2-1 Paulistano); table equals rows for 7 clubs, Palestra and Paulistano GF/GA include the play-off goals; exception.

## Files and notes
- `seasons/1916..1920/season.json`: new (those season folders held only `squads.json`); `countries` brazil only, one Brazil calendar (first and last printed in-year dates across both leagues; weekdays computed, unverified).
- 1916 Sao Paulo is the LPF's last season; 1917 onward is the APEA alone (pt Wikipedia 1917, 1918, 1919 say "organizado pela APEA"; 1920 assumed). `competitions.json` is untouched: the description of `campeonato-paulista-apea` still says 1913-1917.
- New clubs (`clubs.json`): Alumni, Ruggerone, Italo, Paysandu (Sao Paulo), Carioca, Villa Isabel, Palmeiras (Rio), Mackenzie-Portuguesa (separate from Mackenzie College as no source links them). Americano (Rio) is the R-824 `sport-club-americano-rio`; Cattete and Mangueira existing.
- Not entered: the printed Rio 1916 note on the 12 Nov Sao Cristovao-America "record also printed" (no extra row), 1916 LPF table rows for Germania and Internacional (no figures printed).

## Fold (R-830, 2026-12-05)
- `incoming/R-830/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
