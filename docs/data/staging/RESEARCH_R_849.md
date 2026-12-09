# R-849: Rio and Sao Paulo 1931-1935 (continues R-839)

Sources: RSSSF Brasil `rsssfbrasil.com/tablesr/rj<YYYY>.htm` and `tablessz/sp<YYYY>.htm`, one fetch per page through a summarising tool (match lists asked for line by line). pt Wikipedia was NOT read this batch (time), so everything rests on RSSSF alone (no independent check). No Wikidata. Players, scorers, referees, venues not entered. Rules as R-839: awards/walkovers are rows without goals (printed text in the note, no credited side unless the page states it); annulled/void rows without goals and the printed score in the note; continuation/replay rows say so; matches of a club that abandoned a league are void when the printed table drops them; tie-break matches in `_playoff`.

## Scope and competitions
- Rio 1931-32: the AMEA (`campeonato-carioca-amea`, the page names it the official championship; the LMDT unofficial one has no table here, not staged). From 1933 the page prints the AMEA and the professional LCF side by side (new `campeonato-carioca-lcf`, files `_rio-lcf`); 1935 prints the FMD (new `campeonato-carioca-fmd`, files `_rio-fmd`, season to 26 Jan 1936) and the LCF, no AMEA.
- Sao Paulo: 1931-32 one table, no organiser named (staged APEA, assumed); 1933-34 one table, no organiser (staged as the professional `campeonato-paulista-lpf-pro`, files `_sao-paulo-lpf`, assumed); 1935 prints LPF (professional) and APEA (amateur).

## Per season and league (clubs / rows / table check / exceptions)
- 1931 Rio AMEA: 11 clubs; 111 rows (1 void: 22 Nov SC Brasil-Flamengo annulled; 2 walkovers; 1 award 6 Dec Carioca-Andarahy); table differs for 6 clubs (walkovers counted as wins, Sao Cristovao and SC Brasil unexplained); exceptions.
- 1931 Sao Paulo APEA: 14 clubs; 182 rows (1 walkover); 9 clubs differ with no stated cause (Santos/Atletico Santista printed with 25 games); exception.
- 1932 Rio AMEA: 12 clubs; 133 rows (1 void "match cancelled", 1 continuation); table equals rows; none.
- 1932 Sao Paulo APEA: 12 clubs; 66 rows; equals except Sao Paulo and Portuguesa goals; exception.
- 1933 Rio AMEA: 10 clubs (Sao Cristovao, Flamengo, Carioca abandoned after 21 May, 10 void rows); 99 rows (1 award, 3 walkovers, 1 continuation); table equals rows except the award and the walkovers; exception.
- 1933 Rio LCF: 6 clubs; 30 rows (1 award, Flamengo-Bonsucesso); equals except the award; exception.
- 1933 Sao Paulo LPF: 8 clubs; 56 rows; table equals rows; none.
- 1934 Rio AMEA: 5 clubs (valid-matches table; 5 clubs withdrew, 22 void or walkover rows); 41 rows; equals except the awarded walkover Andarahy-Portuguesa; exception. The page's second table (all matches, ranked by points lost) not staged.
- 1934 Rio LCF: 7 clubs; 42 rows; equals; none.
- 1934 Sao Paulo LPF: 8 clubs; 56 rows; Santos GF and Sirio GA differ by 1; exception.
- 1935 Rio FMD: 8 clubs (SC Brasil withdrew, 5 void rows); 91 rows (2 annulled + 2 replays, 1 continuation, 4 walkovers, 1 award); equals except walkovers and the award; exception.
- 1935 Rio LCF: 6 clubs; 45 rows (1 award); equals except the award; exception.
- 1935 Sao Paulo LPF: 7 clubs; 42 rows; W-D-L and points equal, goals of 5 clubs differ (printed table GF 155 v GA 165); exception.
- 1935 Sao Paulo APEA: 8 clubs (Independente abandoned, 2 void rows); 56 rows (1 award) + 2 playoff rows (tie-break Portuguesa-Ypiranga, one award, one 5-2); 3 clubs differ; exception.

## Notes
- New clubs (`clubs.json`, 13): Confianca, Cocota, Mavilis, Portuguesa (Rio), Modesto, Paulista (SP), Estudantes, EC Sao Caetano, Sirio Libanes, Jardim America, Humberto I, Ordem e Progresso, Independente. Existing ids reused: Madureira (madureira-esporte-clube), Engenho de Dentro, River, Olaria, Carioca, Hespanha, Portuguesa Santista. Not merged on name alone: Sirio Libanes v esporte-clube-sirio, EC Sao Caetano v associacao-desportiva-sao-caetano, Paulista (SP) v paulista-jundiai, Portuguesa (Rio) v Portuguesa-RJ.
- `seasons/1931..1935/season.json` are new (only `squads.json` existed); one Brazil calendar each, weekdays computed from the first and last printed dates within the year, unverified. Season 1930 untouched.
- Rows of 1934 AMEA run to 13 Jan 1935, 1935 FMD to 26 Jan 1936 and the 1935 APEA tie-break to 12 Jan 1936 (kept in the year file).
- The match lists came through a summarising tool; small misreadings are possible where table and rows differ without a cause (1931 Sao Paulo, 1935 LPF, 1935 APEA above all). The page tables for the walkover cases credit the side printed first (or second in 1931) with a win; the rows do not decide it.
- Not staged: LMDT (unofficial) Rio championships, second-level tables, torneio inicio, top scorers, line-ups.
- Remaining: pt Wikipedia cross-check of all fourteen leagues; 1933 and 1934 amateur APEA of Sao Paulo (not on the RSSSF page); 1936 onwards.

## Fold (R-849, 2026-12-05)
- `incoming/R-849/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
