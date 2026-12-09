# R-18: Brazil 1894-1906 (research for a later 1.x Brazil pack)

Sources read: Portuguese Wikipedia (Charles Miller, Oscar Cox, Hans Nobiling, História do futebol do Brasil, Campeonato Paulista 1902-1905, Campeonato Carioca 1906, SPAC, Paulistano, Mackenzie College, Internacional SP, Pinheiros/Germânia, Fluminense, Botafogo, Bangu, Paysandu, America RJ, Velódromo Paulistano, Estádio das Laranjeiras), English Wikipedia (Charles William Miller, Campeonato Paulista list, History of São Paulo). Not reached: RSSSF Brazil, club-history sites, Rio Cricket / Football and Athletic / Riachuelo / Athletica das Palmeiras pages, the 1890/1900 census pages (only rounded figures on the English São Paulo history page), Portuguese Wikipedia Campeonato Carioca 1907, any 1903-05 match results or line-ups. The en Wikipedia "Charles Miller (footballer)" URL is a 404; the page is "Charles_William_Miller".

Format: `text/pt/history.json` was accepted by the validator (it ignores non-en text), so Portuguese histories are in `text/pt/history.json` with the same shape as `text/en`; folding handles any `text/<lang>/` file. Core Brazil id is `brazil`. Events use authority `press`, scope countries `brazil`. Club ids with a city suffix only when a name could clash.

## Competition formats (for later competitions.json entries)
Common rule: win 2 points, draw 1, loss 0; calendar-year season; tie for first place settled by a playoff (extra time of up to 30 minutes, then a replay); no relegation recorded.

### Liga Paulista de Foot-Ball (LPF), Campeonato Paulista
Founded 13 Dec 1901 (Paulistano page) or 19 Dec 1901 (history page) by SPAC, Paulistano, Mackenzie, Internacional, Germânia; Antônio Casimiro da Costa "idealised" it (Paulistano page). Home-and-away round-robin.
- **1902** (3 May-26 Oct; 21 matches, 60 goals; 5 clubs, 8 games each): SPAC 12 (5-2-1, 21-5), Paulistano 12 (5-2-1, 14-8), Mackenzie 9 (3-3-2, 13-15), Germânia 4 (1-2-5, 5-15), Internacional 3 (0-3-5, 4-14). Playoff 26 Oct, Velódromo: SPAC 2-1 Paulistano (Miller 2, Álvaro Rocha). Champion SPAC; top scorer Charles Miller 10. All 20 league results were read (first match Mackenzie 2-1 Germânia 3 May) and are on the Portuguese page; not copied here.
- **1903** (21 May-25 Oct; 21 matches, 64 goals; 5 clubs): table including playoff: SPAC 15 (9 P, 7-1-1, 23-6), Paulistano 13 (9, 6-1-2, 15-6), Mackenzie 7 (8, 3-1-4, 10-8), Internacional 4 (8, 2-0-6, 8-27), Germânia 3 (8, 1-1-6, 8-17). Playoff 25 Oct at Parque Antarctica, SPAC 2-1 Paulistano (referee Egídio de Souza Aranha criticised, ended six minutes early; appeal rejected). Top scorers Álvaro (Paulistano) and Herbert Boyes (SPAC) 4 each.
- **1904** (3 May-30 Oct; 31 matches, 99 goals; 6 clubs, Athletica das Palmeiras through a playoff): SPAC 20 (11 P, 9-2-0, 29-4), Paulistano 18 (11, 8-2-1, 20-7), Internacional 12 (10, 6-0-4, 22-15), Mackenzie 6 (10, 3-0-7, 11-21), Germânia 4 (10, 2-0-8, 11-18), Palmeiras 2 (10, 1-0-9, 6-34). Decider 30 Oct, Velódromo: SPAC 1-0 Paulistano (Miller). SPAC's first unbeaten title. Top scorers Miller and Boyes 9.
- **1905** (3 May-1 Nov; 30 matches, 119 goals; 6 clubs): Paulistano 18 (10 P, 8-2-0, 20-3), Germânia 13 (5-3-2, 30-16), Internacional 11 (4-3-3, 15-19), SPAC 8 (4-0-6, 16-26), Mackenzie 7 (3-1-6, 27-27), Palmeiras 3 (1-1-8, 10-27). Champion Paulistano (first title). Top scorer Hermann Friese (Germânia) 14. Biggest win Palmeiras 1-7 Germânia, 10 Sep, Velódromo.
- **1906**: only the winner (Germânia) and runner-up (Internacional) read, from the English list; the brief's "1903-05 SPAC titles" is wrong, SPAC won 1902-04 and Paulistano 1905. Not read: the 1906 page.

### Liga Metropolitana de Football (Rio), Campeonato Carioca 1906
Six clubs, home-and-away round-robin (turno and returno), 3 May-28 Oct 1906, 30 matches, 134 goals. Last place plays the second-division champion (Riachuelo) for the next first-division place; 4 Nov: Football and Athletic 5-2 Riachuelo at Rua Guanabara (Barroso Magno scored 2 for Riachuelo; Walmsley and J. Allen for F&AC).
Table: Fluminense 18 (10 P, 9-0-1, 52-6), Paysandu 14 (7-0-3, 26-12), Rio Cricket 12 (6-0-4, 23-9), Botafogo 8 (4-0-6, 18-34), Bangu 6 (3-0-7, 13-18), Football and Athletic 2 (1-0-9, 2-55). Top scorer Horácio Costa Santos 18. No draws at all in the table. First match 3 May: Paysandu 1-7 Fluminense (Costa Santos 3, Emile Etchegaray 3, Edwin Cox 1; Hargreaves for Paysandu). Notable: 6 May Rio Cricket 7-0 F&AC (Mutzenbecher 4, Vero 3, Niterói), Fluminense 8-0 Botafogo. Title decider Fluminense 4-1 Rio Cricket at Niterói, undated. Home bairros: Fluminense Laranjeiras, Paysandu Flamengo, Rio Cricket Praia Grande (Niterói), Botafogo Botafogo, Bangu Bangu, F&AC Andaraí.

## Gaps and decisions
- Brazil's first-match date: 14 April 1895 (Portuguese pages), players not named. Bangu's supporters claim Donohoe in May 1894 (disputed, in event notes).
- 1901 São Paulo-Rio matches: three sources, three sets of dates/scores (18 Oct 1-1; 19-20 Oct 1-1 and 2-2; 2-2 and 0-0). The event is dated 18 Oct 1901 (Velódromo opening).
- Liga Paulista founding: 13 vs 19 Dec 1901. Germânia founding: 7 Sep (Pinheiros, Nobiling pages) vs "three weeks after 19 Aug" (Internacional page). Oscar Cox page says he introduced football in Rio in 1897 (history page) and had organised matches in 1901.
- SPAC left the league after a 9-1 loss to Internacional: only on the English Miller page; the Internacional page does not confirm it. 1906 league-leaving event dated 31 Dec 1906 with `season` certainty.
- SPAC's 1902 ground is "Rua da Consolação" on the league page and Chácara Dulley (Bom Retiro) on the club page; both kept.
- "Álvaro Rocha" (SPAC playoff goal) and the Paulistano forward "Álvaro" (1903 top scorer) are not staged: no club or first name certain.
- Squads: only Fluminense 1906 (12 men, from two lists; goalkeeper Walter/Waterman unclear; Naegely not staged) plus single-man 1902 entries; no 1903-05 or other 1906 line-ups. 36 men, most 1865 placeholders; Miller, Cox, Nobiling have real births. Nationality assumed for surnames.
- Census: São Paulo 31,385 (1872), "about 65,000" (1890), 240,000 "in 1900" from the English history page only, left in notes (no population field); Rio and Niterói populations not found. No lat/lon.
- Not staged: Riachuelo (second division 1906), Petropolitano, Andaraí, Rio Football Club (Fluminense's first opponent), Electro Club only as nameHistory, Ponte Preta, SC Rio Grande, Antônio Casimiro da Costa, Rio Team 1901.
- Rio Cricket and Football and Athletic: no founding year read (omitted).
- Portuguese texts cover 10 clubs and 2 men (Miller, Cox); no Portuguese texts for the other men or grounds.

## Next ideas
1. RSSSF Brazil / Portuguese Wikipedia 1906 Paulista, 1907-1910 Paulista and Carioca (Liga Metropolitana 1907 onwards, Corinthians 1910, Palestra), match results and line-ups, Riachuelo/Rio Cricket pages, first Brazil v Argentina matches.
2. Brazilian census 1890 and 1900/1906 (IBGE) for São Paulo, Rio and Niterói, plus lat/lon for the bairros.
3. Other states 1901-1906: Bahia (Zuza Ferreira 1901), Rio Grande do Sul (Rio Grande 1900, Grêmio 1903, Internacional 1909), Minas (1904), Recife 1905.

## Fold (R-18, 2026-12-01)
- `incoming/R-18/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1902/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
