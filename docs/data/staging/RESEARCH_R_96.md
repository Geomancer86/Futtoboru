# R-96: Netherlands + Belgium 1889-1914 (champions, formats, first internationals)

Validated: `python tools/data/staging.py validate --incoming R-96` -> 0 errors.
Counts: events 89 (all `press`, news-only; scopes netherlands/belgium/france/england...), clubs 20 (12 Dutch, 8 Belgian; 11 of them minimal), grounds 12, places 13, people 57 (all with sourced births), en + es histories for 10 clubs, one partial squad file (1903-04, five Belgian clubs, the men of the 1 May 1904 XI), 6 corrections (HVV, FC Liégeois, FC Brugeois, Racing founding years; Laveleye born 1854-10-22).

Sources (English Wikipedia normal fetch, no bot checks or refusals): List of Dutch football champions, the 25 season pages "YYYY-YY Netherlands Football League Championship" (1890-91 to 1913-14), Belgian First Division A and the season pages 1896-97 to 1913-14, HVV Den Haag, HBS Craeyenhout, Quick Den Haag, Go Ahead Eagles, AFC Ajax, Feyenoord, Sparta Rotterdam, Racing Club de Bruxelles, Royale Union Saint-Gilloise, Daring Club de Bruxelles, Cercle Brugge, Club Brugge, Standard Liège, RFC Liège, Beerschot AC, Stade du Vivier d'Oie, "Belgium vs Netherlands Cups" (every match 1905-1914), the Belgium and Netherlands national team pages, fr Wikipedia "Équipe de Belgique de football en 1904...1914" and "Équipe de France de football en 1904" (the XI of 1 May 1904). Births: Wikidata SPARQL (query.wikidata.org, normal fetch), cited by the player's Wikipedia article. Dead (404): the en results pages of the three national teams, nl Wikipedia match lists and per-year pages, fr 1904 match page, RSSSF Dutch champions pages other than the R-13 1889/90 page. RSSSF was not otherwise reached.

## Formats (for later competitions.json entries)
**Netherlands (NVB, from 1895 KNVB split from the athletics union; see R-13 for the NVAB founding 8 Dec 1889)**
- 1889-90: unofficial; six Eerste Klasse clubs chosen 9 Feb 1890; table 26 Apr 1890 HFC 11, RAP 10, HVV 9 (R-13, RSSSF).
- 1890-91 to 1896-97: one western district competition (Amsterdam, The Hague, Haarlem, Rotterdam, later Wageningen) treated as the national championship: 5 clubs/8 matches (1890-91), 6/9-10, 5 (1892-93, unofficial, unequal matches), 6/10, 6/10, 7/12 (1895-96, 1896-97), 2 points a win. 1890-91 is called the first official title (equal matches).
- 1897-98 to 1901-02: East and West divisions (10, 12, 13, 15, 15 clubs), the two winners meet over two legs (1898-99 RAP 3-2, 2-1 PW; 1899-1900 and 1900-01 need a decider after one win each; 1901-02 HVV 5-3 on aggregate over Victoria Wageningen).
- 1902-03 and 1903-04: three divisions (East, West-A, West-B), final round of the three winners (HVV 8 points; HBS 5 points). From 1904-05 back to East + West (the west of 12, then 10-11 clubs); two-legged final: 1904-05 HVV 8-3 PW, 1905-06 HBS 7-4 PW, 1906-07 HVV 9-4 PW, 1907-08 Quick (replay 4-1 U.D.), 1908-09 Sparta 10-3 Wilhelmina, 1909-10 HVV 5-2 Quick Nijmegen, 1910-11 Sparta 6-1 GVC, 1911-12 Sparta 8-1 GVC, 1912-13 Sparta 4-2 Vitesse.
- 1913-14: East (8), South (6, new), West (10): final round of three, 4 matches each, HVV and Vitesse level on 6, HVV ahead on goal difference. 2 points a win throughout.
- Champions: HFC 1890 (unofficial), HVV 1891, RAP 1892, HFC 1893, RAP 1894, HFC 1895, HVV 1896, RAP 1897-99, HVV 1900-03, HBS 1904, HVV 1905, HBS 1906, HVV 1907, Quick 1908, Sparta 1909, HVV 1910, Sparta 1911-13, HVV 1914 (end-of-season years; HVV 10, RAP 5, Sparta 4, HFC 3, HBS 2, Quick 1).

**Belgium (UBSSA, founded 1 Sept 1895; renamed UBSFA 1912)**
- 1895-96: 7 clubs, double round robin (R-13). 1896-97: 6 clubs, 10 matches (Sporting withdrew). 1897-98: 5 clubs, 8 matches. 1898-99 and 1899-1900: two groups (A of 5-6 clubs, B of 4-5 clubs, B results unrecorded) and a two-legged national final (Liège 6-3 FC Brugeois; Racing 11-1 FC Brugeois, after a group play-off v Antwerp 1-0). 1900-01: one league of 9. 1901-02 to 1903-04: two groups (Cup A and Cup B) plus a final round (1901-02 test match Racing 4-3 Léopold; 1903-04 Union 12 points of 12). 1904-05: one league of 11, last season without promotion and relegation. 1905-06 and 1906-07: 10 clubs, 18 matches, bottom clubs go down (1906-07 FC Liégeois and CS Verviétois). 1907-08: 10 clubs, no relegation, growing to 12. 1908-09 to 1913-14: 12 clubs, 22 matches; test matches decide the bottom places (La Gantoise v Standard 1913-14); 1909-10 and 1912-13 title play-offs (Union 1-0 FC Brugeois, Union 2-0 Daring); two up and two down from 1911-12.
- Champions: FC Liégeois 1896, 1898, 1899; Racing 1897, 1900-03, 1908; Union SG 1904-07, 1909, 1910, 1913; CS Brugeois (Cercle) 1911; Daring 1912, 1914 (end-of-season years). 1895-96 was staged in R-13.

## Internationals
- Belgium v France 1 May 1904 (3-3, Vivier d'Oie, Uccle): both XIs staged in the event note, 22 men with births (11 Belgians, 11 French) as people; the five Belgian clubs' squad entries use the XI.
- Belgium v Netherlands: all 20 matches 1905-1914 (Coupe Vanden Abeele in Antwerp from 30 Apr 1905, Rotterdamsch Nieuwsblad Beker in the Netherlands from 14 May 1905) as events; scorers and referees; no XI is online for any of them. Of the 20: Netherlands 14 wins, Belgium 5, 1 draw (1905-1914). The 1901 and 1904 "Coupe Vanden Abeele" matches (8-0 Belgium on 28 Apr 1901, 6-4 on 3 Jan 1904) are unofficial (English players fielded) and not staged as official.
- Other Belgium matches 1904-1914: 26 further events (France, England amateurs, Sweden, Germany, Switzerland, Italy), scorers only.
- Not staged: the Netherlands' own other matches 1905-1914 (England amateurs 1907 12-2 at Darlington, Olympic 1908 and 1912 are in R-73), Belgium's unofficial matches (Westphalia, Corinthians, Southampton, London selection, Arsenal), France's other internationals.

## Conflicts and unsure
- 14 May 1905 scorers: en cups page Hesselink/de Neve/Lutjens (4-0); fr Belgium 1905 page de Korver/de Neve/Lutjens/Kessler. Both kept in the event note. Referee of 13 May 1906: König (en) v Willing (fr). The 30 Apr 1905 own goal minute 86 v 87. Frank (en) v Franz (fr) König.
- Poelmans birth 1883-07-13 v 1884-01-01 (Wikidata, two items); Goetinck 1886 v 1887; Verlet is "Jules" on en Wikipedia, "Joseph" on the fr page; Tobias "Maurice" (fr) v "Max" (Wikidata) assumed one man; "Stom" own goal assigned to Ben Stom by assumption.
- Jan-1 births (Wigand 1880, Vanden Eynde 1884, Six 1890) kept as year only.
- 1912-13 Belgian title: en league page says Union won on goal difference, the season page says a play-off 2-0, while the table GD favours Daring (+70 v +63); play-off used.
- 1913-14 Belgian relegation: Standard 13 points in the table against "level on points" in the text.
- Racing founding 1891 (athletics) v 1894 (football); Dutch 1908-09 title listed as 1909 by the Sparta page.
- HBS: the page says "founded 1 Oct 1894 with HVV Football", unclear; the 7 Oct 1893 date used.
- Cambier's club: Club Brugge (fr 1904 XI table, KV Brugge) v FC Brugeois (fr Belgium 1904 page): both are `fc-brugeois`.
- The brief's "FC Liégeois ... Antwerp ... Club Brugge" champions: Antwerp and Club Brugge (FC Brugeois) won no league title before 1914 on the pages read (runners-up in 1896 and 1910-11).

## Gaps (source ceiling)
- No line-ups of any Belgium v Netherlands match (en/fr/nl pages carry scorers only); no Dutch championship final XIs; only the XI of 1 May 1904.
- Grounds: HVV, HBS, Ajax, Standard and Club Brugge only partly; Sparta's opening year; Union's Parc Duden (not on the page read); Racing/Daring/Union capacities; Antwerp's Beerschot-Kiel pre-1914 details; RAP, HFC (De Hout) grounds.
- Founders and founding dates: Ajax, Feyenoord founders; the 11 minimal Dutch/Belgian clubs; Dutch Eerste Klasse before 1897 beyond the champions; Dutch 1889-90 (R-13).
- Runners-up of Dutch seasons 1889-1890 and middle tables; Belgian Group B tables 1898-1900; Antwerp, Beerschot, Léopold, FC Brugeois season squads (no source names a club's men for a season except the capped XI).
- Netherlands national-team births: de Neve, Lutjens, Kessler, Haak, Westra, Ruffelse, Van Gogh, Hesselink, Muller, Van der Vinne, J. Francken; Belgian Theunen (Wikidata 1850-01-01 is wrong), Bouttiau (two men), Van Houtte, Suetens, Van Staceghem, Dessain: scorers without a usable birth are only in event notes (no people records).
- Not tried: Dutch and Belgian-language Wikipedia club pages, RSSSF Dutch/Belgian yearly pages, KNVB/RBFA archives.

## Next
1. Netherlands/Belgium 1914-1920 (Antwerp 1920 Olympics are in R-87 for Spain; Belgian gold squad and the Dutch 1920 bronze), plus Antwerp FC and Beerschot's first titles (1920s).
2. Netherlands deepening: nl Wikipedia/RSSSF for the Dutch final line-ups, De Neve/Lutjens/Kessler births, Dutch ground list (Sparta, RAP, HFC Haarlem), Denmark's Fodboldturneringen (R-13 next).
3. Switzerland/Austria/France (USFSA champions, Racing Club de France, Red Star, the 1904 FIFA founders' national leagues) or Belgium's Coupe de Belgique 1912-14 and the Coupe Ponthoz.

## Fold (R-96, 2026-12-02)
- `incoming/R-96/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 89 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 57 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1903-04/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
