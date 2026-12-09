# R-351: births for recent placeholders part 2

Model: Sonnet 5.5. Files: `proposed/staging_corrections.json` (born, confidence, country rows) and `proposed/dedupe.json`. Method as in RESEARCH_R_349.md.

## Method
1. Club season page wikitext (`action=raw`, fetch tool): a small model printed `Name => link target` for the placeholder names; a title the page did not print was dropped ("(no link)"). Where a Wikipedia redirect/long title did not resolve as a sitelink it simply returned no Wikidata row.
2. Titles looked up on query.wikidata.org by English Wikipedia sitelink (`schema:name`), batches under 2000 characters; birth kept only at day precision (P569, precision 11); country = single P1532, else single P27; two values or "United Kingdom" = no country row.
3. A row is written only when the table name equals the linked name (parenthetical disambiguator ignored). Dedupe rows: a dated staged man with the same name and the same full birth date.

## Clubs done (season page = the placeholders' source URL)
2025: Santos, Vasco, Cruzeiro, Boca Juniors, River Plate, Gremio, Internacional, Juventude, Botafogo.
2025-26: Arsenal, Man City (ardwick), Man United (newton-heath), Inter, Juventus, Milan, Napoli, Atalanta, Chelsea, Tottenham, Liverpool, Brentford, Aston Villa, Burnley, Newcastle, Forest, Everton, Leeds, Crystal Palace, Wolves, Bournemouth, Brighton, Fulham, West Ham, Real Madrid (madrid-fc). PSG: the 2025-26 PSG season page title was not found (404), so its 2 men stay placeholders. Barcelona has no placeholders in the 2025-26 squad rows.

## Held out of the corrections (listed, nothing set for the held field)
- santos-futebol-clube: `joao-fernandes-santos-futebol-clube-1865` (João Victor Pereira Fernandes): link name differs from table name
- santos-futebol-clube: `joao-ananias-santos-futebol-clube-1865` (João Paulo Ananias Bento): link name differs from table name
- santos-futebol-clube: `joao-alencar-santos-futebol-clube-1865` (João Alencar Santos Paes da Costa): link name differs from table name
- santos-futebol-clube: `leo-godoy-santos-futebol-clube-1865` (Leonardo Godoy): link name differs from table name
- vasco-da-gama: `riquelme-vasco-da-gama-1865` (Riquelme (footballer, born April 2002)): title year 2002 vs 2004-04-28
- vasco-da-gama: `jair-vasco-da-gama-1865` (Jair (footballer, born 26 August 1994)): dates ['1994-08-26', '1994-08-28']
- cruzeiro-esporte-clube: `helibelton-palacios-cruzeiro-esporte-clube-1865` (Helibelton Palacios): dates ['1993-06-09', '1993-06-11']
- boca-juniors: `agustin-marchesin-boca-juniors-1865` (Agustín Marchesín): implausible birth 1945-03-16
- boca-juniors: `cristian-lema-boca-juniors-1865` (Cristian Lema): dates ['1990-03-24', '1990-09-12']
- boca-juniors: `agustin-martegani-boca-juniors-1865` (Agustín Martegani): dates ['2000-03-20', '2000-05-20']
- river-plate-buenos-aires: `paulo-diaz-1865` (Paulo Díaz): dates ['1994-03-24', '1994-08-25']
- sport-club-internacional-porto-alegre: `ivan-sport-club-internacional-porto-alegre-1865` (Ivan (footballer, born 1997)): dates ['1997-02-07', '1997-07-02']
- esporte-clube-juventude: `giovanny-esporte-clube-juventude-1865` (Giovanny (footballer)): dates ['1991-09-19', '1997-09-19']
- esporte-clube-juventude: `rodrigo-sam-esporte-clube-juventude-1865` (Rodrigo Sam): dates ['1983-12-23', '1995-07-24']
- botafogo-football-club: `vitinho-botafogo-1865` (Vitinho (footballer, born July 1999)): country for sport ['Brazil'] differs from citizenship ['Italy']: country not set
- botafogo-football-club: `bastos-botafogo-football-club-1865` (Bastos (footballer, born 1991)): dates ['1991-03-27', '1991-11-23']
- botafogo-football-club: `kaio-pantaleao-botafogo-football-club-1865` (Kaio Pantaleão): dates ['1995-09-08', '1995-09-18']
- botafogo-football-club: `danilo-botafogo-football-club-1865` (Danilo (footballer, born 2001)): dates ['2001-04-19', '2001-04-29']
- liverpool: `harvey-davies-liverpool-1865` (Harvey Davies): dates ['2003-09-03', '2003-09-23']
- aston-villa: `brian-madjo-aston-villa-1865` (Brian Madjo): country Luxembourg not a staged country
- burnley: `marcus-edwards-burnley-1865` (Marcus Edwards): country for sport ['England'] differs from citizenship ['Cyprus']: country not set
- burnley: `andreas-hountondji-burnley-1865` (Andréas Hountondji): country Benin not a staged country
- everton: `beto-everton-1865` (Beto (footballer, born 1998)): country for sport ['Guinea-Bissau'] differs from citizenship ['Portugal']: country not set
- leeds-united: `joel-piroe-leeds-united-1865` (Joël Piroe): country Suriname not a staged country
- crystal-palace: `justin-devenny-1865` (Justin Devenny): country Northern Ireland not a staged country
- wolverhampton-wanderers: `mateus-mane-wolverhampton-wanderers-1865` (Mateus Mané): country for sport ['England'] differs from citizenship ['Portugal']: country not set
- wolverhampton-wanderers: `jackson-tchatchoua-wolverhampton-wanderers-1865` (Jackson Tchatchoua): country for sport ['Cameroon'] differs from citizenship ['Belgium']: country not set

## Found no day-precision birth / no sitelink (stay placeholders)
- santos-futebol-clube: `gustavo-assis-santos-futebol-clube-1865` (Gustavo Assis)
- santos-futebol-clube: `alejandro-villarreal-santos-futebol-clube-1865` (Alejandro Villarreal)
- santos-futebol-clube: `rafael-freitas-santos-futebol-clube-1865` (Rafael Freitas)
- vasco-da-gama: `paixao-vasco-da-gama-1865` (Paixão (footballer))
- boca-juniors: `mateo-mendia-boca-juniors-1865` (Mateo Mendía)
- boca-juniors: `santiago-dalmasso-boca-juniors-1865` (Santiago Dalmasso)
- boca-juniors: `joaquin-ruiz-boca-juniors-1865` (Joaquín Ruiz (footballer))
- gremio-porto-alegre: `jorge-gremio-porto-alegre-1865` (Jorge (footballer, born 2001))
- gremio-porto-alegre: `tiago-gremio-porto-alegre-1865` (Tiago (footballer, born 2008))
- gremio-porto-alegre: `zortea-gremio-porto-alegre-1865` (Zortea (footballer))
- sport-club-internacional-porto-alegre: `gustavo-santos-sport-club-internacional-porto-alegre-1865` (Gustavo Santos (footballer, born 2006))
- esporte-clube-juventude: `felipinho-esporte-clube-juventude-1865` (Felipinho (footballer, born January 1997))
- esporte-clube-juventude: `emerson-galego-esporte-clube-juventude-1865` (Emerson Galego)
- esporte-clube-juventude: `davi-goes-esporte-clube-juventude-1865` (Davi Goes)
- botafogo-football-club: `john-botafogo-1865` (John (footballer))
- aston-villa: `mason-cotcher-aston-villa-1865` (Mason Cotcher)
- newcastle-united: `trevan-sanusi-newcastle-united-1865` (Trevan Sanusi)
- everton: `elijah-campbell-everton-1865` (Elijah Campbell (footballer))

## Next
- The same method for the rest: Fluminense, Ceara, Bahia, Vitoria, Sport, Fortaleza, Mirassol, Bragantino, the Argentine clubs (Independiente, Huracan, Estudiantes, Rosario Central, San Lorenzo, Tigre, Platense...), Sunderland (the fetch did not return the table), Bundesliga/La Liga/Serie A/Ligue 1/Portugal/Netherlands clubs.
- Pages longer than 100000 characters were read only to that offset; names after it came back as no link and stay placeholders.

## Fold (R-351, 2026-12-03)
- `incoming/R-351/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 972 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
