# R-278: Europe's smaller federations (Iceland, Finland, Luxembourg, Cyprus, Malta, Albania, Estonia, Latvia, Lithuania, Faroe Islands)

Validated: `python tools/data/staging.py validate --incoming R-278` -> 0 errors. Every page read through the fetch tool (a small model's read of each en.wikipedia page, usually the first 100,000 characters); names, scores and dates as printed. Events carry year-end dates (`dateCertainty: year`) unless the page prints a day.

## Done (49 events, 19 clubs en + es, 3 grounds)
- Iceland: league founded 1912, KSÍ 26 Mar 1947, cup founded 1960; champions 1912-2002 (champion only), cup finals 1960-2002 (runner-up from the lost-finals table, no scores); clubs KR (founded 16 Feb 1899), Valur (11 May 1911), Fram (1 May 1908).
- Finland (deepened; HJK, HIFK, TPS were staged by R-149): champions with runners-up and third place for 1951-66 and 1979-2002 (1930-50 and 1967-78 were already staged), Finnish Cup founded 1955 and every final to 2002 with scores, HJK first title and grounds as the HJK page prints them.
- Luxembourg: FLF 22 Nov 1908 (FIFA 1910), championship from 1909-10 with champion and runner-up to 2001-02, Luxembourg Cup 1921-22 to 2001-02 with scores; club Jeunesse Esch (13 Aug 1907).
- Cyprus: CFA formed September 1934, First Division champions and runners-up 1934-35 to 2001-02, Cypriot Cup finals with scores; clubs APOEL (8 Nov 1926), Omonia (4 Jun 1948), Anorthosis (30 Jan 1911); grounds GSP Stadium Nicosia, Antonis Papadopoulos Stadium Larnaca.
- Malta: MFA founded 1900, league from 1909-10 (champions to 2001-02, no runners-up printed), FA Trophy founded 1933 with every final 1934-35 to 2001-02 with scores; clubs Floriana (1894), Sliema Wanderers (3 Nov 1909), Valletta (1943 merger; Valletta United 1903).
- Albania: FSHF 6 Jun 1930 (FIFA 1932), championship from 1930 with champions and runners-up to 2001-02 including the not-played and not-recognised seasons, cup from 1938-39 with scores; clubs KF Tirana (15 Aug 1920), Partizani (4 Feb 1946), Dinamo Tirana (3 Mar 1950), Vllaznia (16 Feb 1919); ground Loro Boriçi Stadium.
- Estonia: championship 1921 (league from 1929), champions 1921-44, Meistriliiga from 1992 with runners-up to 2002, cup 1938 and 1992-2002 finals; clubs Flora Tallinn (10 Mar 1990), Tallinna Kalev (1909 as Meteor).
- Latvia: LFF 19 Jun 1921, Virslīga from 1927 and every champion to 2002 (Soviet years included as printed), cup founded 1937 with every final to 2002; clubs Skonto Riga (15 Dec 1991), FK Liepājas Metalurgs (traced to 1945).
- Lithuania: first tournament 1922, LFF 1922, champions 1922-44 with runners-up, independent league champions 1991-2002, interwar cups and every cup final 1947-2002; club FBK Kaunas (Banga 1960); Žalgiris Vilnius was staged by R-274.
- Faroe Islands (no core country slug `faroe-islands`; events carry an empty country scope and say so): league 1942, FSF 13 Jan 1979, cup 1955, champions 1942-2002 with runners-up, cup finals 1955-2002.

## Not staged: Faroese clubs (no country slug), facts as printed
- HB Tórshavn: Havnar Bóltfelag, founded October 1904 in Tórshavn by port workers; first board elected 14 Nov 1904 (Mads Andrias Winther first chairman, Joan Pauli Joensen, Jakup Mouritsen); first match 2-2 with TB Tvøroyri on 23 May 1909; champions 1955 (also the first cup, beating KÍ), 1960, 1963-65, 1971, 1973-75, 1978, 1981-82, 1988, 1990, 1998, 2002; Gundadalur, 5,000.
- B36 Tórshavn: founded 28 Mar 1936 (matches since 1935) by young players with no chance at HB, first chairman Niels Ejdesgaard; champions 1946, 1948, 1950, 1959, 1962, 1997, 2001; first cup 1965; Gundadalur shared equally with HB after the mayor's ruling.
- KÍ Klaksvík: Klaksvíkar Ítróttarfelag, founded 24 Aug 1904; champions 1942 (first), 1945, 1952-54, 1956-58, 1961, 1966-70, 1972, 1991, 1999; first European tie 1992 (lost 6-1 to Skonto Riga); Við Djúpumýrar 2,600.
Sources: https://en.wikipedia.org/wiki/HB_T%C3%B3rshavn, https://en.wikipedia.org/wiki/B36_T%C3%B3rshavn, https://en.wikipedia.org/wiki/K%C3%8D_Klaksv%C3%ADk. Needs `faroe-islands` in core countries (see STAGING_SCHEMA_PROPOSALS.md section 8); Cyprus, Albania, Iceland, Malta, Luxembourg, Estonia, Latvia and Lithuania all have slugs in core `countries.json` today, so the section 8 note about Cyprus and Albania is out of date.

## Gaps
- Pages were read to about 100,000 characters: club honours sections of APOEL, Omonia, Anorthosis, KF Tirana, Partizani, Dinamo, Vllaznia and the Maltese and Luxembourg pages' tails not read.
- Iceland: league runners-up and scores, cup scores, founders of Valur, Fram (one named), KSÍ founding place; Valur and Fram ground capacities and openings. Icelandic pages use ÍA, ÍBV, Víkingur, Keflavík, KA and Fylkir without club pages staged.
- Luxembourg: organiser of the first league, FLF place and founders; clubs other than Jeunesse Esch (Spora, Stade Dudelange, Red Boys Differdange, Union, Avenir Beggen, Progrès Niederkorn, Fola Esch, F91 Dudelange) not staged; the cup's founding year differs on the page (1921 vs 1922).
- Cyprus: the cup list prints "not printed" rows (1942-44, 1956-58, 1960-61) that may be reading gaps; 1958-59 and 1963-64 league seasons not held or abandoned; Trust, AEL Limassol, EPA Larnaca, Olympiakos Nicosia, Apollon Limassol not staged; the early 1932 island-wide league is only in the APOEL note.
- Malta: league runners-up, tables and reasons for missing seasons (1910-11, 1915-16, 1940-44) not printed; Hibernians, Ħamrun Spartans, Birkirkara, Rabat Ajax not staged; the older Maltese cups (Cassar Cup, Cousis Shield) listed only in club honours, not staged.
- Albania: 1949 and 1962 conflict between table and note, 1967 missing, 1939/1940/1942 unrecognised; cup years not held or not printed; Flamurtari, Besa, Teuta, Elbasani, Skënderbeu not staged.
- Estonia: runners-up 1921-44 not printed; Soviet-era Estonian SSR championship 1945-91 (printed on the Meistriliiga page) not staged; EJL founding date, Sport Tallinn, TJK, Estonia Tallinn, Norma, Levadia, TVMK not staged; the cup page's 1938 and 1939 organisers not printed.
- Latvia: runners-up not printed on the league page; RFK, ASK, Olimpija Liepāja (interwar) have no page here: the FK Liepājas Metalurgs page does not list the interwar titles, so no continuity is staged; Daugava Rīga, VEF, RAF Jelgava not staged.
- Lithuania: Lithuanian SSR champions 1945-90 not staged; the interwar cup page lists tournaments, not a single cup; interwar clubs (LFLS Kaunas, Kovas, KSS Klaipėda, Makabi) not staged; FBK Kaunas's infobox gives 1960 and 1993 and the page says the club played as FBK from 1993.
- Finland: HJK page's cup count differs (lead 14, list 15); no clubs added (Haka, KuPS, Kuusysi, Reipas, KTP not staged).
- Coordinates, census and places: none read for any ground; no places staged.

## Next
1. Club pages for the champion clubs named above that have no page yet (Luxembourg, Cyprus, Malta, Albania runners-up; Estonia Norma/Levadia/TVMK; Lithuania Kovas/Ekranas/Inkaras; Finland Haka/KuPS/Kuusysi), plus Faroe clubs once the slug exists.
2. Soviet-era republic championships (Estonian, Latvian and Lithuanian SSR) and the Baltic League; runners-up and cup lists for the Maltese older cups.
3. Federations: Estonian Football Association, Football Association of Finland deepening, KSÍ and FLF founders from the federations' own pages if fetchable.

## Fold (R-278, 2026-12-02)
- `incoming/R-278/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
