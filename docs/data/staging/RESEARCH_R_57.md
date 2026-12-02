# R-57: Brazil 1907-1914 (Paulista, Carioca, first Brazil matches)

Sources (all fetched with the normal fetch tool, none blocked): Portuguese Wikipedia season pages Campeonato Paulista 1907-1912, 1913 and 1914 (LPF and APEA), Campeonato Carioca 1908-1914 (1912 LMSA and AFRJ), club pages (Corinthians and its history, Palmeiras history, Flamengo history, Americano (São Paulo), Campos Elíseos, Ypiranga, AA das Palmeiras, São Bento (São Paulo), Paulistano), Estádio General Severiano, Brasil 2-0 Exeter City (1914), Copa Roca de 1914, Cronologia da história do futebol no Brasil, player pages via the MediaWiki API (extracts); en Wikipedia Brazil v Exeter City F.C. (1914); campeoesdofutebol.com.br. Not read: ogol, thesefootballtimes, terra, cbf (seen only as search snippets).

## Counts
19 clubs, 3 grounds, 23 men (13 with sourced births), 26 events, squads 1907-1914 (27 entries, scorers and match-placed men only, no full squads), en+pt histories (7 clubs, 2 men), 8 corrections (Gilbert Hime born 1887-11-02, Oswaldo Gomes note, 3 ground notes, 2 Argentina-Brazil events extended).

## Tables (in event notes)
Every Paulista 1907-14 (both leagues in 1913 and 1914) and Carioca 1908-14 (LMSA and AFRJ in 1912) table with champion, top scorer and dates is in the `press-*` events. Champions: Paulista 1907 Internacional, 1908 Paulistano, 1909-10 Athletica das Palmeiras, 1911 SPAC, 1912 Americano, 1913 Paulistano (APEA) and Americano (LPF), 1914 São Bento (APEA) and Corinthians (LPF); Carioca 1908-09 Fluminense, 1910 Botafogo, 1911 Fluminense, 1912 Paysandu (LMSA) and Botafogo (AFRJ), 1913 America, 1914 Flamengo.

## Conflicts and unsure
- The brief's 1912 Rio split: the LMSA winner is Paysandu (not Fluminense, fifth); Botafogo's AFRJ title is the other.
- Paulista 1909: the page table lists the expelled Internacional with 14 points. 1913 LPF table points do not add up (flagged in the event). 1913 Carioca: Flamengo has no rank in the source.
- Flamengo 1912: the club article says it won the 2.º Quadro; the LMSA page lists it second in an eight-club table.
- Americano seat move: 1908 and 1911 both in the article, which is flagged as unreferenced.
- São Bento: the 1914 title is on the APEA page, absent from its own club titles table.
- Brazil v Exeter: attendance 5,000 (en), 3,000 or 13,000 (pt); some English press said 3-3. Exeter XI from the en/pt pages; the Exeter club site (not read in full) names a Pratt.
- Millon: Santos FC founder on his page, Paulistano on the Copa Roca page. Formiga = Xavier Camargo (pt page). Henry Robinson (1912 top scorer) and Harry Robinson (referee 21 Jul 1914, Paysandu CC) probably the same man. james-calvert-1865 (staged England) assumed the 1911 Fluminense scorer.
- Gilbert Hime: the pt page's man (b. 1887) assumed to be the Botafogo forward of 1907. Álvaro Rocha (b. 1874) on pt Wikipedia is a lawyer and politician, not the Paulistano forward: not applied.

## Gaps
No scorers or line-ups for league matches 1907-14 (pages give scores only). Exeter City men not staged as people (event note only). Births for Edwin Cox, Herbert Boyes, Emmanuel Sodré, Horácio Costa Santos and others are not on pt Wikipedia. The categorymembers API returned only the Paulistano category (10 men; Friedenreich, Xavier Camargo, Millon used). Mackenzie, Germânia, Internacional histories not written; Rio Cricket and the small Carioca clubs only table-level. Home grounds of Rio clubs 1909-11 are not named on the pages.

## Next
1. Brazil 1915-1919 (Paulista, Carioca, Copa Roca 1916, first Sudamericano, Palestra and Corinthians squads).
2. Exeter City 1914 South America tour (results, Exeter men) from an Exeter source.
3. Gambeta's 2013 USP thesis or press archives for 1907-14 line-ups.

## Fold (R-57, 2026-12-01)
- `incoming/R-57/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1907/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
