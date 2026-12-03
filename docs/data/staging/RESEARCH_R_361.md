# R-361: births for recent placeholders part 5

Model: Sonnet 5.5. Files: `proposed/staging_corrections.json` (born, country, confidence rows; confidence goes to `unverified`) and `proposed/dedupe.json`. Method as in RESEARCH_R_358.md / RESEARCH_R_355.md.

## Method
1. Squad sections of the club main articles read with `action=raw&section=N` (N from `action=parse&prop=sections`), link target printed for the placeholder names only. Pages are dated 2026-27; every man was already in the staged 2025/2026/2025-26 row of the club, so the page gave only the link target.
2. Titles looked up on query.wikidata.org by en sitelink (`schema:name`), URL under 2000 characters; day precision only, one date only; country = single P1532, else single P27; two values / "United Kingdom" give no country row.
3. A man got a row only if the link target (parenthetical ignored) equals the staged name. Era-split check: every id grepped against all pre-1950 squad rows in staging and core: 0 shared. Dedupe: dated man with same name and same birth date.

## Done
47 births (Chelsea 3, Dortmund 6, Sporting CP 6 + Francisco Silva, Inter Miami, Dynamo Kyiv 3, Spartak 3, Chernihiv 10, Dukagjini 1, Ferizaj 3, Torreense 9, Arsenal 1). Dedupe: 1 (Stopira). Era splits: 0.

## Held / still placeholder
- Two birth dates: Harvey Davies (Liverpool), Rodrigo Sam (Juventude, pt sitelink), Andrés Cubas (Vancouver, earlier).
- Link target differs from name: Estêvão (Estêvão Willian), Filippo Mané (Filippo Mane, accent), Yeimar Gómez Andrade (Yeimar Gómez), Maximilian Kilman (redirect of Max Kilman), Daniel Ballard (Dan Ballard (footballer)), Otávio (Otávio Costa, Cruzeiro).
- No Wikidata row or birth on the sitelink: Josh Stephenson (Brentford), Guilherme Liberato (Torreense).
- No link in the page (plain text or not in the squad section): Ollie Shield, Riley Owen, Aidan Harris, Adam Harrison, Trevan Sanusi, I-Lani Edwards, Mason Cotcher, Ben Winterburn, Elijah Campbell, Trey Samuel-Ogunsuyi, Eduard Halstyan, Egzon Lekaj, Tun Bardhoku, Vitor Hugo and most other Dukagjini and Ferizaj men, Léo Azevedo (Torreense), Vancouver's Daniel Ríos, J.C. Ngando, Joedrick Pupe, Matheus Reis, João Virgínia, Mateo Tanlongo, Gedson-page others.
- Brazil: pt.wikipedia has "Temporada do ... de 2025" pages only for Corinthians, Flamengo, Benfica (search); none for São Paulo, Atlético Mineiro, Cruzeiro, Juventude, Vasco. Squad sections of those pt club articles are templates ({{Elenco do ...}}) or display mononyms with a longer target (Cássio Ramos). The Corinthians/Flamengo 2025 pages (read to 100000 characters) link none of the staged placeholders. Nothing set for Brazilian mononyms and youths; they need a link source other than the season page (e.g. the CBF/ge.globo squad lists are not wiki links).

## Next
Remaining ~880 placeholders sit in clubs whose pages carry them as mononyms or plain text; a birth source other than a wiki link (club official site squad pages with day-precision births) would be the next idea.

## Fold (R-361, 2026-12-03)
- `incoming/R-361/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 115 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
