# R-227: Continental Europe 1990-91 to 1993-94 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-227`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met (one 404: the 1991-92 First League of FR Yugoslavia page). Pages came through the fetch tool's small summariser, so scores are `unverified`; the summariser sometimes swapped team headings over line-ups, which the notes say where it happened.

## Counts (incoming/R-227)
- `era/events.json` 190 (all `press`, news-only):
  - 43 league tables checked in code: Serie A, La Liga, Bundesliga, French Division 1, Eredivisie, Primeira Divisao and Belgian First Division 1990-91 to 1993-94 (28); the last Yugoslav First League (1990-91), the last Soviet Top League (1991); Russia 1992 and 1993; Ukraine 1992 (Groups A and B), 1992-93, 1993-94; Czechoslovakia 1992-93; Czech Republic 1993-94; Croatia 1992, 1992-93, 1993-94; Slovenia 1991-92; Slovakia 1993-94.
  - 86 European Cup / Champions League ties without a British or Irish club (1990-91 to 1993-94, with legs, dates where printed, aggregates checked in code against the page); the group stages recomputed in code from the results (1991-92 groups A and B, 1992-93 group B, 1993-94 groups A and B; all equal the printed tables); 1992-93 group A only its non-Rangers matches.
  - Finals with both XIs, substitutes and managers: European Cup 1991 (Red Star v Marseille, Bari, penalties), 1992 (Barcelona 1-0 Sampdoria, Wembley), Champions League 1993 (Marseille 1-0 Milan, Munich), 1994 (Milan 4-0 Barcelona, Athens); Cup Winners' Cup 1992 (Werder Bremen) and 1993 (Parma); UEFA Cup 1991-94 (both legs); Super Cups 1992 and 1993 (both legs).
  - The VA-OM affair as one neutral event; Marseille's 1993 title as printed on the league page (Marseille first with 53 points, title revoked, left unattributed).
  - National cup finals (scores, scorers, XIs where printed): Coppa Italia 1991-94, Copa del Rey 1991-94 (with XIs), DFB-Pokal 1991-94 (XIs 1992-94 where printed), Coupe de France 1991, 1993, 1994 and the unplayed 1992 final (Furiani), KNVB Cup 1991-94, Taca de Portugal 1991-94, Belgian Cup 1991-94.
  - Euro 1992: Yugoslavia's exclusion and Denmark's late entry as one event; the non-England/Scotland group matches; both semi-finals; the final with both XIs. Qualifying: groups 1, 3 and 6 (all sides outside the British Isles: tables recomputed in code, equal to the printed ones) and the non-British matches of groups 2, 4, 5 and 7.
- `people.json` 60 new men: 57 with a Wikidata birth (exact label, footballer, club or national-team list holding the club or team the page places him at; eleven SPARQL batches under 400 characters), 3 placeholders (1865: Nando and Juan Carlos of Barcelona's 1992 final XI, whose names are printed without a surname, and Sergi Barjuan, who had no matching Wikidata row). about 45 men of the finals were already staged and reused by id.
- `seasons/1990-91` to `1993-94/squads.json`: 7 club-season entries (the XI and the used substitutes of the four European Cup finals; unused substitutes are in the event notes only). No staged club `sampdoria` exists, so the 1992 Sampdoria XI is in the event note only.

## Tables checked in code
40 of 43 clean. Left as printed: Portugal 1992-93 (goals for 713, against 715: a misprint or a summariser slip); Russia 1992 and Slovakia 1993-94 are joined from two stage tables (championship and relegation rounds, points carried over), so wins and losses do not balance across the list by design. French Division 1: all printed points fit two for a win (the 1990-91 page text says three, the numbers say two); Marseille 1992-93 and Dynamo Dresden 1993-94 carry their printed deductions in the check.

## Sources read (fetch tool)
en.wikipedia: 28 big-league season pages, the European Cup season pages 1990-91 (first 200,000 characters) and 1991-92, the Champions League season pages 1992-93 and 1993-94 (first ~100,000 characters), the four European Cup finals, UEFA Cup finals 1991-94, Cup Winners' Cup finals 1992-93, Super Cups 1992-93, UEFA Euro 1992 (first 100,000 characters), Euro 1992 final and qualifying (first 100,000 characters), season or final pages of the league and cup competitions named above. query.wikidata.org SPARQL (eleven batches).

## Skipped on purpose
Every tie, group match or final with an English, Scottish, Welsh or Irish club (Rangers' ties and group 1992-93 group A matches, Arsenal, Leeds, Manchester United, Linfield, Glentoran, Dundalk, Cork City, Shelbourne, St Patrick's, Portadown; Galatasaray v Cork City), the matches v England, Scotland, Wales, Northern Ireland, the Republic of Ireland (including the group tables of Euro 1992 and of qualifying groups 2, 4, 5 and 7), the Intercontinental Cups, the 1991 Super Cup and every 1994 World Cup match and qualifier.

## Conflicts and unsure
- Home/away of each European Cup leg is not staged (the summariser does not settle it); scores are first-named club first. 1992-93 and 1993-94 round dates are not printed on the pages read, so those events carry `season` or `month` certainty.
- Eredivisie 1990-91: the page lists Romario (PSV) and Dennis Bergkamp (Ajax) near the top-scorer entry; no top scorer is asserted. Dutch, Belgian and French season-end dates are not printed (month certainty).
- Belgium 1990-91: the page's table marks only Sint-Truidense as relegated while its overview names Beerschot too. The 1992-93 French Division 1 page says both that Marseille "retained league status" and that they were relegated; the 1993-94 table lists Marseille second, "administratively relegated".
- European Cup 1990-91 semi-final Red Star v Bayern second leg: the scorer lines are muddled on the summary, not staged. Milan v Marseille quarter-final second leg: awarded 3-0 (aggregate 4-1 as printed). Dresden second leg: abandoned, awarded 3-0.
- 1991-92 Sparta Prague v Marseille second round: the page prints 4-4 on aggregate and an away-goals decision (Sparta Prague went through); the legs add to 4-4.
- Line-up heading swaps resolved by scorers, managers or penalty sets (events say so): UEFA Cup 1991-94, Super Cups, CWC 1993, Copa del Rey 1993-94, DFB-Pokal 1992-94.
- The 1992-93 Champions League final page gives Boli's goal at 44' (lead text 43').
- `nando-1921` (existing) is an unrelated man; Barcelona's Nando is a new placeholder `nando-fc-barcelona-1865`.

## Gaps (source ceiling and time)
- The page for the 1991-92 First League of FR Yugoslavia (404), Romanian/Bulgarian/Polish/Greek/Turkish/Scandinavian league tables, the other republics' leagues (Belarus, Georgia, Latvia...), last Yugoslav and Soviet cups.
- Euro 1992 qualifying dates and scorers, group-stage XIs (only the final), the rest of the 1990-91 European Cup page (offset 275,000), the last 60,000 characters of the 1992-93 and 1993-94 Champions League pages and of the Euro 1992 page; 1992-93 group A without Rangers has no table.
- Unused substitutes of the finals (names in event notes only), Sampdoria as a staged club, DFB-Pokal and Coupe de France XIs (not printed), cup-final squads for Coppa Italia, KNVB, Taca and Belgian Cup.
- Cup Winners' Cup and UEFA Cup rounds before the finals; Super Cup 1991 and 1994 (British clubs).

## Next
1. Cup Winners' Cup and UEFA Cup 1990-91 to 1993-94 round by round (non-British ties); Eastern European, Scandinavian, Swiss, Austrian, Greek and Turkish league tables 1990-94.
2. Euro 1992 squads page (Wikidata births for the national-team men) and the group-match XIs; the 1991-92 FR Yugoslavia league and the 1992-94 Belarus/Georgia/Latvia/Lithuania/Estonia first leagues.
3. Full club squads for Milan 1991-94 (Capello), Barcelona's Dream Team 1991-94, Marseille 1991-93, Ajax 1992-94.

## Fold (R-227, 2026-12-02)
- `incoming/R-227/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 190 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 60 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1990-91/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1991-92/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1992-93/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1993-94/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
