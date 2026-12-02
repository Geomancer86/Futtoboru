# R-185: Continental Europe 1966-67 to 1969-70 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-185`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts (incoming/R-185)
- `era/events.json` 153 (all `press`, news-only): European Cup 1966-67 to 1969-70, one event per tie (both legs, scorers, venues, attendances) for every tie without a British/Irish, Albanian or Cypriot club (preliminary round to semi-finals) plus the 1969 final Milan 4-1 Ajax with both XIs; the Cup Winners' Cup finals 1968 (Milan 2-0 Hamburg) and 1969 (Slovan Bratislava 3-2 Barcelona) with XIs; 44 league-season events with the full table (checked in code): Bundesliga, Serie A, La Liga, Eredivisie, Primeira Divisao, French Division 1, Belgian First Division, Yugoslav First League, Czechoslovak First League, Ekstraklasa 1966-67 to 1969-70, Soviet Top League 1967, 1968, 1970 (1969 as text: two-stage table); Copa del Generalisimo finals 1967-70 with XIs (headings swapped on three pages, assigned by scorers and managers); DFB-Pokal finals 1967-70, Coppa Italia 1967-70, Coupe de France finals 1967-70, Taca de Portugal finals 1967-69 (no XIs printed); Euro 1968: the Italy-USSR semi-final (coin toss), the final 1-1 and replay 2-0 v Yugoslavia with XIs, seven qualifying groups (results lists) and three qualifying quarter-finals.
- `people.json` 90 new men: 50 with a Wikidata birth (exact en label, footballer, born before 1952, club list holding a club a staged page places him at), 40 placeholders (1865). About 50 existing men reused (see ids in the squads).
- `seasons/1966-67..1969-70/squads.json` 13 club-season entries from the final XIs (Ajax, Milan x2, Hamburg, Barcelona x2, Slovan Bratislava, Valencia x2, Athletic x2, Real Madrid x2).
- No clubs, grounds, places or core corrections.

## Tables checked in code
44 tables: W+D+L = games, 2W+D = points (with the points deductions the pages print: Celik 4, Olimpija 3, Dukla Banska Bystrica 2), points in order, wins = losses, goals for = goals against. One defect, from the page: 1968-69 Ekstraklasa prints 29 games for Polonia Bytom (26 for all others).

## Sources read (fetch tool)
en.wikipedia: European Cup 1966-67 to 1969-70 (chunks 0-200,000), 1969 European Cup final, 1968 and 1969 Cup Winners' Cup finals, the league seasons listed above, Copa del Generalisimo finals 1967-70, DFB-Pokal, Coppa Italia, Coupe de France 1966-67 to 1969-70, Taca de Portugal 1966-67 to 1968-69, UEFA Euro 1968, its qualifying page and the final page; es.wikipedia and it.wikipedia Euro 1968 (no XIs). query.wikidata.org SPARQL (two batches under 1,900 characters; the first query shape returned empty club lists and was redone).

## Skipped on purpose
Every tie and final with an English, Scottish, Welsh or Irish club (Celtic 1967/1970, Manchester United 1968, Rangers 1967, Leeds/Newcastle Fairs, Manchester City 1970 CWC); the Fairs Cup finals 1967-70 (all British); Intercontinental Cups; the Euro 1968 semi-final Yugoslavia-England, the third-place match v England and the qualifying matches v the British nations; 1970 World Cup matches and qualifiers; ties with Albanian or Cypriot clubs (Real Madrid-AEL, Standard-17 Nentori).

## Conflicts and unsure
- Page summaries came in chunks through the fetch tool (a small model): scores are `unverified`. The 1966-67 and 1968-69 first-round second legs not printed with a date use the printed table score. 1968-69 Rapid-Rosenborg second leg: scorer lines of the two summaries disagree (Rapid 3-3), kept as printed. 1967-68 Hvidovre-Basel second leg: the three goals printed cannot be tied to a team.
- 1969 final: Prati's second and third goals 39'/40' and 74'/75', Sormani 66'/67', Vasovic 60'/61' differ between the final page and the season page (both printed in the note).
- Euro 1968 XIs come from the English final page only; the shirt numbers it prints do not follow the usual order. Attendance 32,886 v 32,866 for the replay is inconsistent on the page itself.
- Taca 1967 final: Setubal's third goal is printed at 144', impossible in a 120-minute match.
- 1969 Soviet league: stage tables mixed on the page; not checked.
- Belgian relegations unclear on three pages; top scorers not on those pages.
- Charly Dorfel, Ton Pronk, Josep Franch, Pedro Zabalza, Carlos Pellicer, Vicente Jara, Juan Sol, Manuel Mestre (no Wikidata row with the exact label) and Nebot, Fuertes, Anibal Perez (club list holds no club a page places him at) are placeholders; nicknames (Paquito, Poli, Tatono, Waldo, Roberto, Abelardo, Anton, Claramunt I) were not queried. The Capkovic twins (Jozef and Jan, both born 1948-01-11) are two men.
- Euro 1968 and Elche men: no club record, so Elche's XI is only in the event note and the Italy/Yugoslavia XIs are people without squads.
- Existing duplicates not merged here: `francisco-gento-1865` and `paco-gento-1933`.

## Gaps (source ceiling and time)
- Austria, Switzerland, Hungary, Romania, Bulgaria, East Germany, Greece, Turkey, Scandinavian leagues 1966-70 not read; KNVB Cup and Belgian Cup finals not read; Taca de Portugal 1970 page 404 (not retried).
- Cup Winners' Cup and Fairs Cup rounds other than the finals, and the 1966-67 to 1969-70 European Cup rounds not on the first 200,000 characters of each page (all rounds were reached except the 1969-70 final chunk, skipped as British).
- Beckenbauer (existing id) and the Bayern 1968-69 squad not staged (Wikidata birth rule needs a page placing him: none read).

## Next
1. Austria, Switzerland, Hungary, Romania, Bulgaria, East Germany, Greece, Turkey and Nordic league tables 1966-70; KNVB Cup and Belgian Cup finals.
2. Cup Winners' Cup and Fairs Cup 1966-70 ties (non-British) round by round.
3. Club-season squads from the season pages of Bayern 1968-69, Gladbach 1969-70, Cagliari 1969-70, Feyenoord 1969-70 (squad tables place men at a club, so Wikidata births apply).

## Fold (R-185, 2026-12-02)
- `incoming/R-185/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 153 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 86 new, 0 identical, 4 differing, 0 squads unioned
- `seasons/1966-67/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1967-68/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1968-69/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1969-70/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `theo-van-duivenbode-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fabio-cudicini-1935` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `angelo-anquilletti-1943` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `pierino-prati-1946` differs from the top-level record (top-level kept, sources/notes merged)
