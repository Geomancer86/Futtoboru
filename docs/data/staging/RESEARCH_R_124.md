# R-124: clubs for the 1934/1936 men, Italy's Divisione Nazionale 1926-29 and Serie A 1929-35

Validated: `python tools/data/staging.py validate --incoming R-124` -> 0 errors.

## Counts (incoming/R-124)
clubs 16 (Roma, Fiorentina, Napoli, Ripensia Timisoara, Zamalek, Al Ahly, Lyn, Odd, Pogon Lwow, Legia, Polonia Warszawa, Wisla Krakow, Cracovia, Warta Poznan, Ruch Chorzow, Sport Boys); grounds 6 (Campo Testaccio, Arenaccia, Polonia Konwiktorska, Polish Army Stadium, Ruch stadium, Pogon park); people 3 (Piola, Carcano, Arpad Weisz, births from Wikidata SPARQL + en.wikipedia); events 12 (Napoli, Fiorentina and Roma founding; the champions of 1927 (Torino, revoked) to 1935 with full tables); squads 1934: 8 clubs (Roma 3, Fiorentina 1, Napoli 1, Ripensia 8, Zamalek 7, Al Ahly 5, Sochaux 2, Servette 5), 1936: 13 clubs; en + es histories for 16 clubs and 5 people (Piola, Carcano, Weisz, Meazza, Combi). Squads use only men R-120 already staged (ids reused); Sochaux and Servette ids come from R-123. Lazio, Juventus, Inter and Bologna already existed; Lazio's 1934 squad was R-120's.

## Sources (fetch tool, no blocks)
en.wikipedia: 1934 FIFA World Cup squads, 1936 Olympics men's team squads, club pages (AS Roma, Campo Testaccio, ACF Fiorentina, SSC Napoli, Ripensia, Zamalek, Al Ahly, Lyn, Odd, Pogon Lwow, Polonia, Wisla, Cracovia, Legia, Warta, Ruch, Sport Boys, Juventus), season pages 1926-27, 1927-28, 1928-29 Divisione Nazionale and 1929-30 to 1934-35 Serie A, Carcano, Weisz, Piola, Meazza, Combi; query.wikidata.org SPARQL for Piola, Carcano, Weisz (exact English label, matching Wikipedia). No dead sites hit.

## Tables checked in code
Every row checked: W+D+L = P and 2W+D = Pts (14 tables, 1926-35); points descending. Page defects staged as printed and noted in the events: 1928-29 Group A goals for 886 / against 899 and wins 187 / losses 186, Group B wins 195 / losses 197; Fiumana 15 after a 1-point deduction (footnote); 1929-30 goals for 969 / against 985. The 1928-29 final round is described from the page's "National finals" row only (3-1, 0-1, tie-break 1-0 in Rome; no dates/venues on the page).

## Conflicts and unsure
- Roma founding: infobox 7 June 1927, text "spring 1927" (staged as day, noted). Fiorentina: infobox 29 Aug 1926 vs "autumn 1926". The Fiorentina page text said relegated "the following year", but the 1932-33 table has them 5th; not staged.
- Carcano: the user brief says Juventus' five titles were under Carcano; his page gives 1930-34/35 and says he was removed in December 1934, so the 1934-35 event says so.
- Volk 29 (table) vs 28 (infobox) 1930-31; Borel 31 vs 32 in 1933-34; 1926-27 title revoked "during the following season" (no date, no recipient, "not awarded").
- Possible same men, left as separate ids (not merged): `giampiero-combi-1902` (R-107, 20 Dec 1902) and `gianpiero-combi-1902` (20 Nov 1902, en.wikipedia confirms 20 Nov) are one man; Al Ahly's `labib-mahmoud-1865` (1934) and the 1936 page's Labib Mahmoud (25 Aug 1907); `mahmoud-mokhtar-1907` (1934, 23 Dec 1907) and the 1936 Mokhtar El-Tetsh (12 Oct 1905). The 1936 Al Ahly squad therefore has only Mustafa Mansour.
- Meazza already staged (`giuseppe-meazza-1910`, Wikidata Q192131); no new person. Combi already staged.

## Gaps
- 1934 clubs still without a record: all Argentine (Sportivo Buenos Aires, Estudiantil Porteno...), the Romanian CAO Oradea, Crisana, Venus, Juventus Bucuresti, Rapid, CA Timisoara, ILSA, RGM, Universitatea Cluj, Hungarian Bocskai, Kispest, the Swedish, Swiss (Bern, Lugano, Basel, Nordstern, Lucerne...), US and Egyptian (Al-Ittihad, Al-Masry, Al-Olympi, Cairo Shourta) clubs, most German, Dutch and Brazilian ones.
- 1936: Norwegian Hardy, Fram, Vålerenga, Viking, Lillestrom, Frigg, Fredrikstad; Polish Dab Katowice, Slask, LKS, HCP, Naprzod Lipiny, AKS; Fiorentina's and others' stand-bys not in people.json; Sport Boys stand-bys (8 men) and Kristian Henriksen, Madejski, Sitko, Fontowicz, Sakr, Shafi, Shendi, Helmy, El-Kashef are not staged as men (R-120 did not stage them), so no squad entry.
- Hermann Felsner (Bologna 1928-29) and the 1926-27 to 1928-29 title-winning XIs not read; Coppa dei Campioni-style playoffs; Italy 1926-29 clubs without a record (Alessandria exists; Brescia, Modena, Casale, Livorno etc. not checked here).
- Coordinates, capacities of Napoli's Arenaccia and Roma's Appio not on the pages read.

## Next
1. 1938 World Cup (France) with the same method, plus Serie A 1935-36 to 1938-39 champions (Bologna, Inter).
2. The clubs of the 1934 Romanian, Swiss and Hungarian men (Bocskai, Lugano, CAO Oradea, Universitatea Cluj) and the Egyptian Al-Masry/Al-Ittihad.
3. 1936 Olympic early-round line-ups via Polish/Norwegian Wikipedia pages (R-120's list).

## Fold (R-124, 2026-12-02)
- `incoming/R-124/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936/squads.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
