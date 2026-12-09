# R-855: Rio and Sao Paulo 1936-1940 (continues R-849)

Sources: RSSSF Brasil `rsssfbrasil.com/tablesr/rj<YYYY>.htm` and `tablessz/sp<YYYY>.htm`, one fetch per page through a summarising tool (tables and match lists asked for line by line). pt Wikipedia was NOT read (time): everything rests on RSSSF alone, no independent check. No Wikidata. Players, scorers, referees, venues, line-ups not entered. Rules as R-849: awards = rows without goals (printed text in the note), void rows without goals, tie-breaks and finals in `_playoff`.

## Scope and competitions
- Rio 1936: two parallel championships, the FMD (reused `campeonato-carioca-fmd`, files `_rio-fmd`) and the LCF (reused `campeonato-carioca-lcf`, `_rio-lcf`).
- Rio 1937: the FMD championship (unfinished, 26 rows, stopped by the peace between the LCF and the FMD, printed "games not annulled") and the page's LFRJ championship (new `campeonato-carioca-lfrj`, `_rio-lfrj`, record in `competitions.json`). 1938-1940: one table each, no organiser printed, staged as the LFRJ (assumed).
- Sao Paulo 1936: LPF (reused `campeonato-paulista-lpf-pro`, `_sao-paulo-lpf`) and APEA (`campeonato-paulista-apea`, `_sao-paulo-apea`). 1937-1940: one table each, no organiser printed, staged as the professional LPF (assumed, as R-849 1933-34).

## Per season and league (clubs / rows / table check / exceptions)
- 1936 Rio FMD: 7 clubs; 42 rows + 4 playoff (13 Sep tie-break Vasco-Sao Cristovao; finals 6 Dec, 13 Dec, 14 Mar 1937); table equals rows; none.
- 1936 Rio LCF: 6 clubs; 45 rows + 3 playoff (Fluminense-Flamengo tie-break 20, 23, 27 Dec); equals; none.
- 1936 Sao Paulo LPF: 12 clubs; 121 rows + 3 playoff (finals, year 1937 inferred); 7 clubs differ, no stated cause; exception.
- 1936 Sao Paulo APEA: 7 clubs; 42 rows; equals; none.
- 1937 Rio FMD: 8 clubs; 26 rows (16 May Madureira-Vasco 1-1 suspended at 33 minutes, kept with its score as the table counts it); equals; none.
- 1937 Rio LFRJ: 12 clubs; 132 rows (rows run to 30 Jan 1938); equals; none.
- 1937 Sao Paulo LPF: 10 clubs; 60 rows (45 of the 1st turno, 15 of the 2nd); the cumulative 2nd-turno table staged; Corinthians GA and Estudantes GF differ; exception.
- 1938 Rio LFRJ: 9 clubs; 72 rows (1 award, Bonsucesso-Botafogo); equals except the award; exception.
- 1938 Sao Paulo LPF: 11 clubs; 56 rows (1 void: Estudantes abandoned); Corinthians, Ypiranga, Lusitano differ; exception.
- 1939 Rio LFRJ: 9 clubs; 108 rows; equals; none.
- 1939 Sao Paulo LPF: 11 clubs; 110 rows; Sao Paulo, Hespanha, Ypiranga goals differ; exception.
- 1940 Rio LFRJ: 9 clubs; 108 rows (10 marked also valid for the Rio-Sao Paulo Tournament, in the notes); equals; none.
- 1940 Sao Paulo LPF: 11 clubs; 110 rows (6 marked for the Rio-Sao Paulo Tournament); Portuguesa, Comercial, Juventus goals differ; exception.

## Notes
- New clubs (`clubs.json`, 7): Jequia, Lusitano FC, Albion, Tremembe, Primeiro de Maio (APEA 1936), Sao Paulo Railway FC, Comercial (SP, 1939-40). Not merged on name alone: Lusitano v luzitano-sao-paulo (1914), Primeiro de Maio v primeiro-de-maio-sao-paulo (1927), Sao Paulo Railway v the 1895 works team, Comercial (SP) v comercial-sp-sao-paulo (1927). Reused: sao-paulo-futebol-clube (the club of 1930, refounded Dec 1935), Hespanha, Portuguesa, Ypiranga, EC Sao Caetano, Humberto I, Ordem e Progresso, Estudantes and the Rio clubs of R-849.
- Printed "Espanha" in the match lists is Hespanha; "Luzitano" and "Lusitano FC" are one club on the same page.
- `seasons/1936..1940/season.json` are new (only `squads.json` existed); one Brazil calendar each, weekdays computed from the first and last printed dates within the year, unverified.
- The match lists came through a summarising tool; small misreadings are possible where the SP tables differ from the rows (no cause on the page). The 1936 Santos, Estudantes, Hespanha and Paulista lines were read a second time with the same result.
- 1938 Rio: the page's 30 Dec Fluminense 2-2 America is printed under "Title Match" (kept as a league row).
- Not staged: Rio-Sao Paulo Tournament, top scorers, second-level tables, 1937 SP first-turno table alone, the 1939-1940 amateur or APEA championships (not on the pages).
- Remaining: pt Wikipedia cross-check of all thirteen leagues; 1941 onwards.

## Fold (R-855, 2026-12-05)
- `incoming/R-855/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
