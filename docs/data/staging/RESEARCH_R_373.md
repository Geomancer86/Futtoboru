# R-373: births for the 2026 South American squad placeholders (R-370 clubs)

Model: Sonnet 5.5. Files: `proposed/staging_corrections.json` (born, confidence, country rows) and `proposed/dedupe.json`. Method as RESEARCH_R_349.md / RESEARCH_R_355.md.

## Method
1. Scope: the `-1865` men (born still 1865-01-01) in the `seasons/2026/squads.json` rows of the 15 Brasileirao clubs, Boca Juniors and Lanus: 169 men (Remo 0, Boca 1, Mirassol 2).
2. Link titles: the club's 2026 season page on en.wikipedia (`action=raw`, whole page or `section=1`; Flamengo's `2026 Clube de Regatas do Flamengo season` is a redirect to `2026 CR Flamengo season`; Vasco's squad table is under "Squad statistics"). A small model printed `Display => link target` for the placeholder names; no title was guessed. Pages over 100,000 characters (Palmeiras, Flamengo, Santos, Corinthians, Boca) were read to character 100,000.
3. Wikidata (query.wikidata.org, fetch tool, batches under 2000 characters) by en sitelink (`schema:name`): birth kept only at day precision (11) and a single value; country = single P1532, else single P27; two values or "United Kingdom" give no country row; a country row is written only where it differs from the staged one. Name must equal the linked name (parenthetical ignored); a "born YYYY" in the title must equal the Wikidata year; age 14-45 in 2026. No pt sitelink was needed.
4. Era-split check: every id was grepped against all pre-1950 squad rows (staging and core): **0 era splits**.
5. Dedupe rows: a dated staged man with the same name and the same birth date (8 certain rows).
6. Source of every row: the man's English Wikipedia article plus its Wikidata item; confidence `unverified`.

## Result

98 births set (born + confidence rows, plus country rows where they differ), 8 dedupe rows, 0 era splits, 71 men still placeholder.

## Men still placeholder (held)
Name must equal the linked name; a link to a longer name or a different name is held, as is a man with no link, no sitelink match, no day-precision birth or two births.
- atletico-mineiro: `maycon-atletico-mineiro-1865` (Maycon: two births 1997-07-15T00:00:00Z/11;1997-07-13T00:00:00Z/11); `caua-soares-atletico-mineiro-1865` (Cauã Soares: no Wikidata birth/sitelink); `robert-atletico-mineiro-1865` (Robert: link target is Robert Pinto Alves Assunção); `indio-atletico-mineiro-1865` (Índio: no Wikidata birth/sitelink); `pedro-cobra-atletico-mineiro-1865` (Pedro Cobra: no Wikidata birth/sitelink)
- boca-juniors: `agustin-marchesin-boca-juniors-1865` (Agustín Marchesín: age 81)
- botafogo-football-club: `gabriel-batista-botafogo-football-club-1865` (Gabriel Batista: two births 1998-06-03T00:00:00Z/11;1998-01-12T00:00:00Z/11); `anthony-botafogo-football-club-1865` (Anthony: link target is Anthony Wesley Ciriano Oliveira); `kaio-pantaleao-botafogo-football-club-1865` (Kaio Pantaleão: two births 1995-09-18T00:00:00Z/11;1995-09-08T00:00:00Z/11); `gabriel-justino-botafogo-football-club-1865` (Gabriel Justino: link target is Gabriel Pereira Justino); `huguinho-botafogo-football-club-1865` (Huguinho: link target is Victor Hugo Custódio de Melo Moura); `lucas-emanuel-botafogo-football-club-1865` (Lucas Emanuel: link target is Lucas Emanuel Jales do Nascimento); `danilo-pereira-botafogo-football-club-1865` (Danilo Pereira: link target is Danilo (footballer, born 1999)); `domingos-andrade-botafogo-football-club-1865` (Domingos Andrade: two births 2003-01-01T00:00:00Z/9;2003-05-07T00:00:00Z/11)
- club-atletico-lanus: `felipe-pena-biafore-club-atletico-lanus-1865` (Felipe Peña Biafore: link target is Felipe Peña); `bruno-cabrera-club-atletico-lanus-1865` (Bruno Cabrera: no link); `alexis-gonzalez-club-atletico-lanus-1865` (Alexis González: no link); `octavio-ontivero-club-atletico-lanus-1865` (Octavio Ontivero: no link); `ronaldo-de-jesus-club-atletico-lanus-1865` (Ronaldo de Jesús: no Wikidata birth/sitelink)
- clube-de-regatas-do-flamengo: `andrew-clube-de-regatas-do-flamengo-1865` (Andrew: no Wikidata birth/sitelink); `daniel-sales-clube-de-regatas-do-flamengo-1865` (Daniel Sales: no link); `douglas-telles-clube-de-regatas-do-flamengo-1865` (Douglas Telles: no link)
- gremio-porto-alegre: `tiago-gremio-porto-alegre-1865` (Tiago: no Wikidata birth/sitelink); `zortea-gremio-porto-alegre-1865` (Zortea: no Wikidata birth/sitelink)
- palestra-italia-sao-paulo: `arthur-gabriel-palestra-italia-sao-paulo-1865` (Arthur Gabriel: no link); `murilo-palestra-italia-sao-paulo-1865` (Murilo: link target is Murilo Cerqueira); `arthur-palestra-italia-sao-paulo-1865` (Arthur: link target is Arthur Gabriel)
- santos-futebol-clube: `joao-alencar-santos-futebol-clube-1865` (João Alencar: no Wikidata birth/sitelink)
- sao-paulo-futebol-clube: `luciano-sao-paulo-futebol-clube-1865` (Luciano: two births 1965-10-13T00:00:00Z/11;1993-05-18T00:00:00Z/11); `iago-borduchi-sao-paulo-futebol-clube-1865` (Iago Borduchi: link target is Iago (footballer, born 1997)); `carlos-coronel-sao-paulo-futebol-clube-1865` (Carlos Coronel: two births 1996-12-29T00:00:00Z/11;1997-12-29T00:00:00Z/11); `arthur-sao-paulo-futebol-clube-1865` (Arthur: link target is Artur (footballer, born 1998)); `lucca-marques-sao-paulo-futebol-clube-1865` (Lucca Marques: no Wikidata birth/sitelink); `felipe-preis-sao-paulo-futebol-clube-1865` (Felipe Preis: no link)
- sport-club-internacional-porto-alegre: `anthoni-sport-club-internacional-porto-alegre-1865` (Anthoni: link target is Anthoni Spier Souza); `kauan-jesus-sport-club-internacional-porto-alegre-1865` (Kauan Jesus: link target is Kauan Jesus Santos Oliveira); `diego-esser-sport-club-internacional-porto-alegre-1865` (Diego Esser: link target is Diego Esser Pereira); `richard-sport-club-internacional-porto-alegre-1865` (Richard: link target is Richard Candido Coelho)
- vasco-da-gama: `pablo-vasco-da-gama-1865` (Pablo: link target is Pablo de Paula Cardoso); `puma-rodriguez-vasco-da-gama-1865` (Puma Rodríguez: link target is José Luis Rodríguez (footballer, born 1997)); `matheus-carvalho-vasco-da-gama-1865` (Matheus Carvalho: link target is Mateus Carvalho); `jair-vasco-da-gama-1865` (Jair: two births 1994-08-26T00:00:00Z/11;1994-08-28T00:00:00Z/11); `samuel-jesus-vasco-da-gama-1865` (Samuel Jesus: no Wikidata birth/sitelink); `andrey-fernandes-vasco-da-gama-1865` (Andrey Fernandes: link target is Andrey Fernandes de Oliveira Nunes); `diego-minete-vasco-da-gama-1865` (Diego Minete: link target is Diego Campos Minete); `walace-falcao-vasco-da-gama-1865` (Walace Falcão: no Wikidata birth/sitelink); `jp-vasco-da-gama-1865` (JP: link target is João Pedro (footballer, born 2005))
- cruzeiro-esporte-clube: `kaua-moraes-cruzeiro-esporte-clube-1865` (Kauã Moraes: link target is Kauã Moraes Silva); `neiser-villarreal-cruzeiro-esporte-clube-1865` (Néiser Villarreal: not printed in the rows read); `marcelo-eraclito-cruzeiro-esporte-clube-1865` (Marcelo Eráclito: link target is Marcelo Eráclito de Souza Filho); `rhuan-gabriel-cruzeiro-esporte-clube-1865` (Rhuan Gabriel: no Wikidata birth/sitelink); `vitor-lamounier-cruzeiro-esporte-clube-1865` (Vitor Lamounier: link target is Vitor Lamounier Rego); `rayan-lelis-cruzeiro-esporte-clube-1865` (Rayan Lelis: link target is Rayan Passaglia Lelis); `otavio-cruzeiro-esporte-clube-1865` (Otávio: no Wikidata birth/sitelink)
- esporte-clube-bahia: `leo-vieira-esporte-clube-bahia-1865` (Léo Vieira: link target is Léo (footballer, born 1990)); `iago-borduchi-esporte-clube-bahia-1865` (Iago Borduchi: link target is Iago (footballer, born 1997)); `ze-guilherme-esporte-clube-bahia-1865` (Zé Guilherme: link target is José Guilherme); `kike-olivera-esporte-clube-bahia-1865` (Kike Olivera: link target is Cristian Olivera)
- esporte-clube-vitoria: `darlan-esporte-clube-vitoria-1865` (Darlan: link target is Darlan Silva Dutra); `kauan-coutinho-esporte-clube-vitoria-1865` (Kauan Coutinho: link target is Kauan Santos Neves Coutinho); `lucas-silva-esporte-clube-vitoria-1865` (Lucas Silva: link target is Lucas Rodrigues (footballer, born 1999)); `fabri-esporte-clube-vitoria-1865` (Fabrí: link target is Fabrício (footballer, born October 2000)); `edenilson-esporte-clube-vitoria-1865` (Edenilson: link target is Edenilson Santos Nascimento Filho); `anderson-pato-esporte-clube-vitoria-1865` (Anderson Pato: no Wikidata birth/sitelink); `fintelman-esporte-clube-vitoria-1865` (Fintelman: link target is Alexandre Fintelman de Mello Ribeiro da Silva); `edu-ribeiro-esporte-clube-vitoria-1865` (Edu Ribeiro: link target is Edu (footballer, born 2000)); `jamerson-esporte-clube-vitoria-1865` (Jamerson: link target is Jamerson Bahia); `caique-goncalves-esporte-clube-vitoria-1865` (Caíque Gonçalves: link target is Caíque (footballer, born 1995)); `mateus-silva-esporte-clube-vitoria-1865` (Mateus Silva: link target is Mateusinho)
- mirassol-futebol-clube: `gabriel-knesowitsch-mirassol-futebol-clube-1865` (Gabriel Knesowitsch: no link); `alesson-mirassol-futebol-clube-1865` (Alesson: no link)

Total held: 71.

## Notes
- Agustin Marchesin (Boca): Wikidata prints 1945-03-16, impossible for the goalkeeper (age 81); held, not set. Check the item by hand.
- Palmeiras: `arthur-palestra-italia-sao-paulo-1865` and `arthur-gabriel-palestra-italia-sao-paulo-1865` look like one man (the page shows "Arthur" linked to "Arthur Gabriel"); both held, pair left for a human or a later page.
- Two placeholders with the same title would get the same birth (none occurred); Luciano (Sao Paulo, Wikidata item holds 1965 and 1993), Carlos Coronel, Maycon, Jair, Gabriel Batista, Kaio Pantaleao, Domingos Andrade have two birth values and stay placeholders.
- The Wikidata query results were read through the fetch tool (a small model copied the rows), so every row is `unverified`.

## Era splits
None: no `-1865` id of this batch appears in a squad row of a season before 1950.

## Next
1. The men held for a longer link target (e.g. Darlan, Kauan Coutinho, Edenilson at Vitoria): a rule change to accept a link whose target contains the placeholder name as first/last word would unlock ~25 more.
2. Squad tables for the clubs R-370 could not stage.

## Fold (R-373, 2026-12-03)
- `incoming/R-373/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 197 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
