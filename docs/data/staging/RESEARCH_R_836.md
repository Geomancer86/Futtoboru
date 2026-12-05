# R-836: Rio and Sao Paulo 1921-1925 (continues R-830)

Sources: RSSSF Brasil `rsssfbrasil.com/tablesr/rj<YYYY>.htm` (Rio) and `tablessz/sp<YYYY>.htm` (Sao Paulo), one fetch per page through a summarising tool (match lists and tables checked against each other; the tool refused verbatim copies and returned fact lists). Cross-checks read on pt Wikipedia: Sao Paulo 1921, Sao Paulo 1923, Rio 1925 (organiser). Everything else rests on RSSSF alone. No Wikidata. Players, scorers, referees not entered.

## Rules applied
As R-830: walkover/award rows have no goals and the note quotes what is printed; the credited side is never decided unless the page states it (here: Rio 1923 awards to Vasco and Sao Cristovao, Sao Paulo 1923 "awarded 0-1"). Void rows (annulled, or matches of a club that abandoned the league whose printed table drops them) have no goals and carry the printed score in the note. Tie-breaks and qualifiers are in `_playoff` files.

## Scope decisions
- Rio: only the top series is staged. 1921-1923 are "Serie A" (7-8 clubs) of a two-series league (Serie B not staged; its winner played a qualifier with the last of Serie A, in the `_playoff` file). 1924-1925 had two rival leagues: LMDT (competition `campeonato-carioca`, Serie A staged, Series B and C not) and AMEA (`campeonato-carioca-amea`, new competition in `competitions.json`). The 1925 table is the AMEA (pt Wikipedia); the 1925 LMDT tournament (unofficial) has no printed table and is not staged.
- Sao Paulo: one league per year (`campeonato-paulista-apea`, assumed APEA as in R-830); no second league printed for 1921-1925.
- 1922 Sao Paulo rows run to 4 Feb 1923 (second round), kept in the 1922 file.

## Per season and league (clubs / rows / table check / exceptions)
- 1921 Rio Serie A: 7 clubs; 42 rows + 2 playoff (Flamengo 2-1 America tie-break, Fluminense 3-1 Villa Isabel qualifier); table equals rows for all 7; none.
- 1921 Sao Paulo: 12 clubs; 132 rows; table equals rows except Paulistano and Ypiranga (W/L swapped in both printed tables; goals equal); exception.
- 1922 Rio Serie A: 7 clubs; 43 rows (1 void, 1 walkover) + 1 playoff (Vasco 0-0 Sao Cristovao); equals rows except America and Fluminense (the walkover); exception.
- 1922 Sao Paulo: 12 clubs; 94 rows; table equals rows for all 12; none.
- 1923 Rio Serie A: 8 clubs; 56 rows (2 awards, 1 walkover) + 1 playoff (Botafogo 3-1 Villa Isabel); equals rows except Vasco, Andarahy, Sao Cristovao, Botafogo; exception.
- 1923 Sao Paulo: 12 clubs (Paulistano abandoned, 8 void rows); 91 rows (1 walkover); RSSSF differs from rows for 6 clubs (goals; pt Wikipedia equals rows); exception.
- 1924 Rio LMDT Serie A: 8 clubs; 56 rows (1 walkover) + 2 playoff (final phase); equals rows except Carioca and Villa Isabel; exception.
- 1924 Rio AMEA: 8 clubs; 56 rows; table equals rows for all 8; none.
- 1924 Sao Paulo: 12 clubs (Palestra Italia abandoned, 2 void rows); 84 rows (2 walkovers) + 3 playoff (three-way tie-break); equals rows except Sao Bento, Santos, Portuguesa (walkovers) and Germania, Palmeiras (list v table on one match); exception.
- 1925 Rio AMEA: 10 clubs; 90 rows (2 walkovers); equals rows except Fluminense, America, Botafogo, Bangu (walkovers); exception.
- 1925 Sao Paulo: 12 clubs (Palmeiras abandoned, 7 void rows); 62 rows; equals rows except Germania and Palestra Italia (a 1-1 counted as a win); exception.

## Files and notes
- `seasons/1921..1925/season.json`: 1921 and 1922 keep their existing editions, countries and calendars and add the Brazil editions and one Brazil calendar; 1923-1925 are new (only `squads.json` existed). Calendar weekdays computed, unverified.
- New clubs (`clubs.json`): River (Rio), Mackenzie (Rio), Helenico (Rio), Syrio e Libanez (Rio), Engenho de Dentro, Bras (Sao Paulo), Auto-Audax (Sao Paulo). Vasco da Gama, Sirio (Sao Paulo), Portuguesa (1923 on, `portuguesa-sao-paulo`) and Sport Club Brasil use existing ids. 1921-1922 "Mackenzie-Portuguesa" stays the R-830 record `mackenzie-portuguesa-sao-paulo` (no source read links it to Portuguesa); Rio "Mackenzie" is not Mackenzie College of Sao Paulo.
- `competitions.json`: new `campeonato-carioca-amea`; the description of `campeonato-paulista-apea` (1913-1917) is untouched.
- Not staged: Rio Serie B/C and second divisions, the printed top scorers, line-ups.

## Fold (R-836, 2026-12-05)
- `incoming/R-836/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
