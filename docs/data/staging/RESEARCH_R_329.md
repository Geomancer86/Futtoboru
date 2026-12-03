# R-329: European club gap fill 2 - English League clubs of the 2010-25 tables, cup finalists, Fehérvár (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. en.wikipedia club pages read through the fetch tool's small summariser (first 100,000 characters of long pages), so every figure is a page summary; nothing was filled from memory. A 404 (MOL Fehérvár under that title, Hødd under `Hødd_IL`, Puskás under an unaccented title) = retried under the right title. No new matches or people.

## (a) English clubs in the staged 2010-11 to 2024-25 table events with no id
Script (`.scratch`, not committed): every club string in `Full table` rows of staged English events (2010-07 to 2025-12) matched, accent-folded, against staged and core `clubs.json` by name, fullName, nameHistory; 36 strings had no match. Mapped from earlier lanes and not repeated: Birmingham City, Leicester City, Manchester City/United, Millwall, Swansea City, Gillingham, Hartlepool United (R-326 list).

Decisions (each from the club page read):
- Leyton Orient = `clapton-orient`. The page: Glyn Cricket Club 1881, Eagle CC 1886, Orient 1888, Clapton Orient 1898, Leyton Orient after the Second World War, Orient F.C. 1966, Leyton Orient 1987. Same club; modern name added by `staging_corrections.json` (nameHistory and notes); no second id.
- Scunthorpe United = `scunthorpe-united` (staged as Scunthorpe & Lindsey United): page says '& Lindsey' dropped in 1958. nameHistory + notes row.
- Port Vale = `burslem-port-vale`: page says Burslem Port Vale from 1884, Port Vale Football Club today; the year of the return is not printed; notes row (no nameHistory row without a year). New ground `vale-park`.
- Chesterfield: NOT merged into `chesterfield-town`. The infobox prints 'original' 19 October 1866 and 'current' 24 April 1919; the text names the 1867 club, the 1884 Chesterfield Town and the 1919 council-formed Chesterfield Municipal (Chesterfield FC from December 1920). The present club is a 1919 foundation, so `chesterfield-fc` is its own record and `chesterfield-town` carries a pointer note. (Judgement call: a reader who treats the 1919 club as the same club can add a nameHistory row later.)
- AFC Bournemouth: no early-name id in staging or core (searched Boscombe, Bournemouth, B&BA) -> new `afc-bournemouth` with nameHistory Boscombe (1899), Bournemouth & Boscombe Athletic (1923), AFC Bournemouth (1971). The page does not print 'Boscombe St John's Lads Institute' (only Boscombe St. John's Institute FC).
- MK Dons: new record, formed 2004 after the relocation of Wimbledon F.C.; `wimbledon-old-centrals` (R-216, the 1889 club) is left as the Wimbledon id; AFC Wimbledon (30 May 2002, from scratch by supporters) is new. Neutral wording from the pages; the 2006 Merton agreement is quoted as the page prints it. Pointer note on `wimbledon-old-centrals`.
- Aldershot Town: new (founded spring 1992 after Aldershot F.C. collapsed; same Recreation Ground, staged ground `recreation-ground-aldershot` reused in notes only). `aldershot` gets a pointer note.
- Rotherham United: new (27 May 1925 merger of `rotherham-county` and `rotherham-town`); pointer notes on both.
- Peterborough United: new (1934, replaced Peterborough & Fletton United); `peterborough-city` (1909-10) is a different club, pointer note.
- Fleetwood Town: new; the page calls it the fourth incarnation (1997); it does not say the 1997 club continues Fleetwood Rangers, so `fleetwood-rangers` stays apart, pointer note.
- Burton Albion: page calls Burton United 'Albion's predecessor club' without detail; not merged into `burton-united`.
- New records, no predecessor id: Cambridge United (Abbey United 1912), Forest Green Rovers, Cheltenham Town, Crawley Town, Morecambe, Salford City, Harrogate Town, Sutton United, Barnet, Dagenham & Redbridge, Hereford United (wound up 2014), Macclesfield Town (wound up 2020), Stevenage, Yeovil Town, York City.
- 24 English clubs written (with their grounds, en + es histories). No English club of the list is left without an id.

## (b) cup finalists
Written (22): Airbus UK Broughton, Cefn Druids, Ballinamallard United (staged under `ireland`), Inhulets Petrove, AFC Eskilstuna, Évian Thonon Gaillard (the page is Thonon Evian Grand Genève, one chain of names 1909-2020), Avangard Kursk, FC Vestsjælland, Follo, Hødd, Javor Ivanjica, Les Herbiers, MFK Skalica, Mezőkövesd, Mladost Lučani, Oțelul Galați, SKN St. Pölten, Puskás Akadémia, SFC Opava, Lechia Gdańsk, Wacker Innsbruck (the 2002 club), and FC Pasching = FC Juniors OÖ (2013 Austrian Cup winners).
- OB = `odense-boldklub` (already staged); no new record.
- Cefn Druids vs `druids`: the page says the club CLAIMS descent from Druids FC, whose own page says it ceased after the First World War on merging with Rhosymedre; Cefn's name list runs Rhosymedre Druids, Druids United 1927, Cefn Druids 1992. Kept as its own id with pointer notes both ways; unsure.
- Wacker Innsbruck: the finals-era club is the 2002 FC Wacker Innsbruck (founded 21 June 2002 as FC Wacker Tirol, renamed 2007), 'spiritual continuation' of FC Tirol Innsbruck and the original Wacker (1915, dissolved 20 May 1999). Three clubs, not merged (`fc-tirol-innsbruck` and `fc-swarovski-tirol` are staged).
- Page checks that differ from R-326's list: the Ballinamallard final was 2019 (Crusaders 3-0), not 2015; Cefn Druids' Welsh Cup final was 2012 (the page lists none in 2017); Évian's Coupe de France final was 2013 (lost 2-3 to Bordeaux; the page describes no 2016 final); Follo's final was 2010 (lost 0-2 to Strømsgodset), the page has no 2009 final; Hødd's Norwegian Cup is 2012 only. Left as the pages print them; the staged events were not edited.
- Not written: Varaždin (old club; page not a record), as in R-326.

## (c) Fehérvár / Vidi / Videoton
Read `Fehérvár_FC`: 'Videoton Football Club Fehérvár (Vidi)', founded 1941 as Vadásztölténygyári SK, one continuous list of names to 2025 (Videoton Sport Club 1968-90, Videoton-Waltham, Parmalat, Videoton FC Fehérvár, FC Fehérvár 2004-09, Videoton FC 2009-18, MOL Vidi FC 2018-19, MOL Fehérvár FC 2019-23, Fehérvár FC 2023-25, Videoton FC Fehérvár 2025-). Settled: all these strings = staged `videoton` (the page presents one club). `staging_corrections.json` adds the name list as nameHistory and a notes row (stadium, honours). Nothing else was written for it.

## Counts
`python tools/data/staging.py validate --incoming R-329`: 0 errors. `clubs.json` 46 new, `grounds.json` 51 new (ground ids only where a page prints a ground; capacities as printed; openings only where printed; no coordinates), `text/en/history.json` and `text/es/history.json` 46 each, `proposed/staging_corrections.json` 15 rows (nameHistory for clapton-orient, scunthorpe-united, videoton; notes for 12 clubs).

## Unsure and doubts
- Chesterfield (new id vs rename of `chesterfield-town`) and Cefn Druids (own id vs `druids`).
- Honours lists for MK Dons, AFC Wimbledon and many English clubs were cut off at 100,000 characters; honours given are those the text printed.
- Page-printed 2025-26 and 2026 events (relegations, York as National League champions, Harrogate relegated 2 May 2026, Morecambe suspension and takeover) are as printed; nothing was checked against a second source.
- Conflicting figures kept as printed in notes: Crawley capacity (5,567 v 5,996), Macclesfield (5,911 v 6,335), Cambridge (7,953/8,127/7,937), Salford move year (1978 v 1979), Harrogate foundation (1914/1919/1935).
- No nameHistory row for Port Vale (rename year not printed), Salford (late-1970s year not printed) or Leyton Orient's post-war name.

## Gaps (not staged)
The table clubs from R-326's Gaps list outside England (Nea Salamis, Doxa Katokopias, Botoșani, Spartak Subotica, Voždovac, Zemplín Michalovce, Botev Vratsa, Enosis Neon Paralimni, Gaz Metan Mediaș, Novi Pazar, Radnik Surdulica, Rheindorf Altach, WSG Tirol, Karviná, Concordia Chiajna, Podbrezová, Příbram, Radnički 1923, Dukla Banská Bystrica, Etar, Panetolikos, TSC, Bray Wanderers ...), Varaždin (old club), Bohemians 1905 and about 270 more strings; the list is rebuilt by the R-326 script. The two remaining Pasching-era strings are covered by `fc-juniors-oo`.

## Next
1. Table clubs by country, as in R-326 Next: Cyprus, Serbia, Romania, Slovakia, Czech Republic, Bulgaria.
2. Coordinates and openings for the 100 new grounds of R-326 and R-329.
3. Re-read the 100,000-character cut-offs where an honours list matters (MK Dons, AFC Wimbledon, Peterborough, Rotherham).

## Sources (fetch tool)
en.wikipedia club pages (URL in each record's `sources`).

## Fold (R-329, 2026-12-03)
- `incoming/R-329/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 51 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
