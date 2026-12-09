# R-394: club-gap scan 1960-2009, part 2 (lane, 2026-12-03)

Sonnet. Fetch tool only; no bot check or refusal met. en/es/pt Wikipedia club pages read through the fetch tool's small summariser (first 100,000 characters of long pages), so every figure is a page summary. Page titles were taken from links on the events' source pages (league, cup and Libertadores season pages), never guessed. No new matches or people.

## Decisions (task 1)
- Varteks is NOT `nk-varazdin`: the page `NK Varaždin (1931–2015)` (link title on the 1995-96 Croatian Cup page) is the club of 1931 (Slavija, Tekstilac, Varteks 1958, NK Varaždin June 2010; folded 2015); its hatnote calls the 2012 club (staged `nk-varazdin`) an unassociated active club. New record `nk-varazdin-1931`.
- Tatabányai Bányász = `tatabanyai-sc` (page `FC Tatabánya` is the 1910 club with Tatabányai Bányász SK 1951-56 and Tatabányai Bányász SC 1957-92; no refounded club printed). nameHistory proposed (proposed/staging_corrections.json, `applied: false`). The three page-listed names with no printed year of change were left out.
- Dunaújvárosi Kohász is NOT `dunaujvaros-fc`: page `Dunaújváros FC (1952)` treats the 1998 club as separate (and never names Dunaújváros PASE). New record `dunaujvarosi-kohasz-1952`.
- `vfb-leipzig` v `1-fc-lokomotive-leipzig`: left as two ids (no new page read; the R-392 reading stands: the 2003 club is a refounding, the 2018 merger announced to claim VfB's titles).
- Also found: Steagul Roșu Brașov = staged `fc-brasov-1936` (page `FC Brașov (1936)`: Uzinele Astra Brașov 1936, Steagul Roșu Brașov 1948; nameHistory proposed). Croatia Zagreb = `dinamo-zagreb` (link target GNK Dinamo Zagreb); the page gives 1993 in the history and 1994 in the lead for the name, so no nameHistory. FC Vorwärts Frankfurt = FC Vorwärts Berlin = ASK Vorwärts Berlin (one club, new record `fc-vorwaerts-frankfurt`).

## Hand aliases found (no new record)
Dep.Quito / Deportivo Quito = `deportivo-quito` (page `Sociedad Deportivo Quito`); Dep.Cuenca = `deportivo-cuenca`; VPS Vaasa = `vaasan-palloseura`; MTK-VM = `mtk-budapest` (page `MTK Hungária FC`); Vorwarts Berlin = `fc-vorwaerts-frankfurt`; Steagul Roșu Brașov = `fc-brasov-1936`; Croatia Zagreb = `dinamo-zagreb`; MP Mikkeli = `mikkelin-palloilijat`; Čelik (Serbia events) not decided.

## Records written (19 clubs, 14 grounds, en + es, pt for the 4 Brazilian)
Brazil: Campo Grande (`campo-grande-atletico-clube`), Goytacaz (`goytacaz-futebol-clube`), Rio Branco of Americana (`rio-branco-esporte-clube-americana`), São José of São José dos Campos (`sao-jose-esporte-clube-sp`). Chile: Fernández Vial (`club-deportivo-arturo-fernandez-vial`), Regional Atacama, Lota Schwager. Peru: San Agustín (`ad-san-agustin`). India: JCT (`jct-fc-phagwara`), Border Security Force. Ecuador: Filanbanco (`cdp-filanbanco`). Germany: FC Vorwärts Frankfurt. USA: Maccabee Los Angeles. Croatia: Varteks (`nk-varazdin-1931`). Hungary: Dunaújvárosi Kohász. New Zealand: Napier City Rovers. England: Rushden & Diamonds. Greece: Olympiacos Volos. Turkey: Vefa (`vefa-sk`; ground already staged). Reused staged grounds: Stadion Varteks, Ester Roa Rebolledo, Luis Valenzuela Hermosilla (Atacama, infobox v body conflict kept in the note), Estadio Nacional Lima, Vefa Stadium.
Pt texts exist only for the 4 Brazilian clubs.

## Unsure / doubts
- Rio Branco: the Paulista 1991 rows are the Americana club; the 1984/1987 Brasileiro rows name a Rio Branco of Espírito Santo (Rio Branco-ES) whose page title was not on the source page: no record. São José: the 1981-82 Paulista rows are the São José dos Campos club.
- Mount Wellington (NZ): the Chatham Cup page gives two different link targets (`Uni-Mount_Bohemian_Celtic`, `University-Mount_Wellington`): no record. Waitakere City: two targets (`Waitakere_City_FC`, `Waitakere_City_F.C.`), not read; `waitakere-united` is a different club. Feriköy: two targets (G.K. and S.K.), not read.
- San Agustín name list: the table gives A.D. 2011-2016 and C.D. again 2025 without explanation (not staged).
- JCT and Border Security Force pages: no colours printed; no coordinates read for any ground.

## Names left (ranked list of RESEARCH_R_392.md, with no record yet)
Not done: Čelik (9 events, serbia), Croatia Zagreb (alias), Mt Wellington, Waitakere City, Feriköy, Deportivo Canarias, Kuusysi Lahti (variant of `fc-kuusysi`), MiPK Mikkeli, KPT Kuopio, Union de Curtidores, Deportivo Mandiyú, Pelita Jaya, Iberoamericana, Mons, FICA, Durban City, Highlands Park, Tampico, Malaya, Jena, United Team of Germany, El Sekka El Hadid, El Qanah, Türk Telekomspor, Frigg, San Pedro Yugoslavs, Thurles Town, Deportes Arica and every name from rank 54 on (about 1,770 names).

## Next
1. Ranks 20-100 of the R-392 list, links from the season pages first; Rio Branco-ES, Mount Wellington, Waitakere City, Feriköy need the link-title fetch from a page that links one target only.
2. Coordinates and opening years for the 14 new grounds.
3. Re-read the 100,000-character cut-offs where honours matter (Fernández Vial, JCT, Border Security Force, São José, Lota Schwager).

## Fold (R-394, 2026-12-03)
- `incoming/R-394/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
