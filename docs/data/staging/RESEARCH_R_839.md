# R-839: Rio and Sao Paulo 1926-1930 (continues R-836)

Sources: RSSSF Brasil `rsssfbrasil.com/tablesr/rj<YYYY>.htm` and `tablessz/sp<YYYY>.htm`, one fetch per page through a summarising tool (the 1927 Sao Paulo page twice, for the spelling of Corinthians and the footnotes). pt Wikipedia was not read this batch (time); everything rests on RSSSF alone. No Wikidata. Players, scorers, referees not entered. Rules as R-836: awards/walkovers are rows without goals with the printed text in the note and no credited side unless the page states it; annulled/void rows have no goals and the printed score in the note; continuation/replay rows say so; matches of a club that abandoned a league are void when the printed table drops them; tie-breaks in `_playoff` files.

## Scope
- Rio: only the top series. 1926-1928 and 1930 print the AMEA as the official championship and the LMDT as an unofficial one without table or match list (not staged). 1929 prints one table with no organiser named (LMDT only for the unofficial series): staged as `campeonato-carioca-amea`, assumed.
- Sao Paulo: APEA 1926-1930 and the LAF (new competition `campeonato-paulista-laf`) 1926-1929. 1930 prints one league, organiser not named (assumed APEA).

## Per season and league (clubs / rows / table check / exceptions)
- 1926 Rio AMEA: 10 clubs; 91 rows (1 void: 1 Aug Flamengo-Sao Cristovao interrupted and cancelled, replay 21 Nov); table equals rows; none.
- 1926 Sao Paulo APEA: 10 clubs; 45 rows (1 walkover); equals rows except Santos and AA Sao Bento (the walkover); exception.
- 1926 Sao Paulo LAF: 8 clubs; 56 rows; equals; none.
- 1927 Rio AMEA: 10 clubs; 90 rows (1 continuation); equals; none.
- 1927 Sao Paulo APEA: 14 clubs (+ Comercial (SP) once); 91 rows (1 award) incl. second-round matches to Mar 1928; equals except Guarani, Portuguesa, Comercial (RP), Silex; exception (page inconsistent).
- 1927 Sao Paulo LAF: 10 clubs in the table, 5 more abandoned (Corinthians, Independencia, Taubate, Silex, Sirio); 73 rows (29 without goals: 28 void, 1 walkover); equals except Paulista, SC Internacional (walkover), Atletico Santista, Sant'Anna; exception.
- 1928 Rio AMEA: 11 clubs; 100 rows (3 without goals: 2 awards, 1 walkover; 1 continuation); equals except America, Botafogo, Fluminense, Bangu, SC Brasil (those rows); exception.
- 1928 Sao Paulo APEA: 7 clubs (Comercial (RP) abandoned, 5 void rows); 48 rows; equals except Palestra Italia, Portuguesa (three meetings listed), Guarani, Sirio; exception.
- 1928 Sao Paulo LAF: 12 clubs (+ Sant'Anna before the 24 Jun merger); 132 rows (1 walkover) + 1 playoff (30 Dec Paulistano 0-2 SC Internacional); equals except SC Internacional, Atletico Santista, AA Sao Bento, Independencia; exception.
- 1929 Rio: 11 clubs; 112 rows (1 annulled, 1 walkover rematch, 1 continuation) + 3 playoff (Vasco-America tie-break); equals except Bonsucesso, SC Brasil (the walkover); exception.
- 1929 Sao Paulo APEA: 8 clubs; 28 rows; equals; none.
- 1929 Sao Paulo LAF: 12 clubs; 116 rows (3 walkovers); interrupted league, 9 clubs differ; exception.
- 1930 Rio: 11 clubs; 111 rows (1 annulled, 1 replay, 2 continuations); equals except Andarahy (GA 53 v 51); exception.
- 1930 Sao Paulo: 14 clubs; 182 rows; 8 clubs differ without a stated cause; exception.

## Notes
- New clubs (`clubs.json`, 16): Silex, Independencia, Antarctica, Atletico Santista, Paulista (Jundiai), Britannia, Barra Funda, SP Alpargatas, Comercial (SP), Primeiro de Maio, Republica, Corinthians (SBC), Taubate, Hespanha, Sant'Anna, CE America (SP). Existing ids reused: Ponte Preta, Uniao Lapa, Comercial (RP) Ribeirao Preto, Juventus, Guarani, Americano (SP), Bonsucesso, Andarahy, Portuguesa Santista, Sao Paulo FC (the 1930 club). Not merged on name alone: Taubate (ec-taubate exists), Comercial (SP) v (RP), Corinthians (SBC) v Corinthians. Silex (1926, 1929) and Selex (1927) are one id because the 1927 page says that club left the LAF for the APEA; Hespanha/Espanha one id.
- `seasons/1926..1930/season.json` are new here (only `squads.json` existed); one Brazil calendar each, weekdays computed from the first and last printed dates, unverified.
- 1927 Sao Paulo APEA runs to 12 Mar 1928 and 1930 to 4 Jan 1931 (rows kept in the year file).
- The match lists came through a summarising tool; small misreadings are possible where table and rows differ without a cause (1930 Sao Paulo above all).
- Not staged: LMDT (unofficial) championships of Rio, top scorers, line-ups.

## Fold (R-839, 2026-12-05)
- `incoming/R-839/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
