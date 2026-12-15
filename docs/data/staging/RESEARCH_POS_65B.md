# POS-65B: slot-level positions, English First Division 1965-66 (staging)

CSV: `positions_eng1965_POS-65B.csv` (306 men, 22 clubs of the pack `season-1965-66`; same columns as `positions_1965-67_POS-65.csv`: pack, club, person_id, name, position, reading_rule, source, confidence). The reading_rule column holds the slot (`slot 4=right-half`), the shirt histogram (`shirts 4x8,10x1`) and n = reads at the top slot / starts read.
- Source: LFChistory.net (season-archive/games/7, game pages /games/296-348). Each of Liverpool's 53 games prints both XIs numbered 1-11 (the club's own for Liverpool, the opposition for the other 21). 47 Liverpool XIs read; each other club 1-3 XIs (Manchester United 3, Chelsea 3, Leeds 2, Everton 2, most others 2, Northampton 1). One site only: no second-source cross-check (11v11 and Wikipedia season pages were 403/404 or had no line-ups; evertonresults match pages flatten both teams).
- Reading rule (all clubs): the printed number is the slot: 1 GK; 2 right-back; 3 left-back; 4 right-half; 5 centre-half; 6 left-half; 7 outside-right; 8 inside-right; 9 centre-forward; 10 inside-left; 11 outside-left (pack positions: full-back, half-back, centre-half, right-wing, inside-right, centre-forward, inside-left, left-wing). The man's position = his most played number. Only starters count; substitutes are not read.
- Confidence: "sourced" = 2+ starts and top slot in 60%+; "low" = 1 start or a split. Spread: 133 sourced, 173 low.
- Club notes: Liverpool played 2-3-5 numbering all season; Strong filled 2, 4, 6, 10, 11 (sourced as a utility man at 4), Tommy Smith wore 10 until Apr 1966, then 4 (a withdrawn midfielder: map to half-back). Manchester United: 4-2-4 forwards swap 7-11 (Best, Law, Charlton, Connelly, Herd), so those slots are only "low". Leeds: Bremner, Giles, Lorimer, Madeley rotate 4/8/10 (the Revie midfield trio). Chelsea: Venables, Graham, Hollins in 4/8/10; Everton: a plain W-M with Gabriel 4, Harris 6.
- Not in the CSV: squad men with no start in the games read (reserves, subs, 5-9 per club), and 5 names unmatched to a pack id (Mike O'Grady, Joe Kirkup, Bill Brown, Joe Baker, Jim McCalliog: not in the club's pack squad, moved in the season).
- Coverage (men with a read, of pack squad): Liverpool 14/20, Man Utd 14/20, Leeds 11/22, Chelsea 16/21, Everton 13/26; the other 17 clubs 11-17 each.

## For the code lane
1. Apply "sourced" rows to `season-1965-66/seasons/1965-66/squads.json` positions (source = the lfchistory URL) over placeholders.
2. "low" rows only where the placeholder is a line or goalkeeper mismatch; do not apply Man Utd/Leeds forward slots without the D86 shape pass.
3. Next research: a second source for Leeds and Everton (2 reads only), and the 1-read Northampton.
