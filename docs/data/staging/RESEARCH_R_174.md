# R-174: Rest of the world 1958-62 (Mexico, USA, CCCF, Africa, Asia, Israel, Turkey, Ghana)

Validated: `python tools/data/staging.py validate --incoming R-174` -> 0 errors.

## Counts
- events 98 (all `press`, news-only): Mexico Primera Division tables 1958-59 to 1961-62 + Guadalajara's four-in-a-row note + Copa Mexico finals 1957-62; US Open Cup finals 1958-62, ASL champions 1958-63, International Soccer League 1960/61/62 (finals as printed, no dates); CCCF 1960 (10 matches + play-off + table) and 1961 (22 matches + table), NAFC/CCCF note (1963 CONCACAF not staged, 1957 NAFC page dead in R-168); AFCON 1959 (3 matches, table, squads) and 1962 (4 matches, result, squads); Egyptian Premier League tables 1958-59 to 1961-62; Ghana champions 1958-63; 1960 Asian Cup (6 matches, table, squads); 1962 Asian Games (16 matches, group tables, final standings); Emperor's Cup 1958-62; Japan Soccer League prehistory note; Israeli champions 1956-63; Turkey 1959 groups + two-leg final, Milli Lig tables 1959-60, 1960-61, 1961-62.
- clubs 7 (Zacatepec, Oro, Hapoel Tel Aviv, Al Masry, Asante Kotoko, Hearts of Oak, Furukawa Electric), people 9 (Wikidata births; en + es), en + es histories/bios for all.

## Checks done in code
- Every league table: W+D+L = P and 2W+D = Pts, total GF = total GA. CCCF 1960 and 1961 final round, AFCON 1959, 1960 Asian Cup and the 1962 Asian Games groups recomputed from the staged scores: all rows agree.
- Page errors left as printed and named in the event: Egypt 1959-60 (GF 242 v GA 243); Egypt 1961-62 (Tersana 12 wins 1 draw printed 22 points, 25 by the rule; the printed order also puts Tersana above El Qanah on 24); Turkey 1960-61 (GF 836 v GA 826, a row is wrong on the page or mis-read by the fetch summary).

## Sources read (fetch tool, no bot check)
en.wikipedia: the 1958-59 to 1961-62 Mexican Primera Division seasons, Copa Mexico, List of U.S. Open Cup finals, International Soccer League, American Soccer League (1933-1983), 1960 and 1961 CCCF Championships, 1959 and 1962 African Cup of Nations and their squads pages, Egyptian Premier League 1958-59 to 1961-62, Ghana Premier League, 1960 AFC Asian Cup and its squads page, Football at the 1962 Asian Games, Emperor's Cup, Japan Soccer League, List of Israeli football champions, 1959 and 1959-60 to 1961-62 Turkish National League, club pages (Zacatepec, Oro, Hapoel Tel Aviv, JEF United Chiba, Al Masry, Asante Kotoko, Hearts of Oak); Wikidata SPARQL (nine names, one query).
Dead (404): "1959 Turkish National Division" and "1959-60 Turkish Football Championship" (wrong titles, the right ones loaded).

## Conflicts and unsure
- US Open Cup: no dates; 1961 two-leg final prints no aggregate. ISL: no dates, groups or scores except the finals.
- 1959 AFCON: capacity 25,000 v 30,000 attendances. 1962 AFCON final: the 84' goal first credited to Worku, later to Luciano Vassallo (staged as Vassallo).
- Asian Games: Burma, Israel and Taiwan did not play; 1962 Group A has a three-way tie on four points, decided by the page's goal ratio and a draw of lots (Malaya over Indonesia).
- Hapoel Tel Aviv: Wikipedia lists champions under the 1933-34 Palestine League; the "first league title after independence" is 1956-57. Hearts of Oak: the club page lists 1956 as a title, the Ghana league page begins its list in 1958.
- Worku and Elma: Wikidata dates 1 January taken as year-only placeholders; Badawi Abdel Fattah had no Wikidata footballer match under that label, not staged.
- Hong Kong has no country slug: the Republic of China 1960 side (Hong Kong clubs) is scoped `taiwan`; Curacao/Netherlands Antilles `netherlands`; Malaya `malaysia`; UAR `egypt`; South Vietnam `vietnam`.
- Names in match notes are ASCII-folded where typed from the pages (Jimenez, Delices); a later accent pass can restore them.

## Gaps
- No XIs for any match (pages print none); squads are staged inside the tournament squads events as printed (AFCON 1959 and 1962, Asian Cup 1960). 1962 Asian Games and CCCF squads articles not read.
- Not staged: Mexican Segunda and Campeon de Campeones dates, Egypt Cup, Ghana tables, Turkish Baraj games, Israeli State Cup finals, Japan 1958-64 league-less football, Clubs Tampico, Irapuato, Ismaily, Kwangaku Club, Dukla Prague, Bangu 1960. No grounds, coordinates or capacities beyond what the event notes quote.

## Next
1. Squads articles: CCCF 1960/1961, 1962 Asian Games; XIs from match reports where a page prints them (RSSSF tournament pages).
2. Egypt Cup, Ghana FA Cup and Mexican Segunda 1958-62; clubs Tampico, Irapuato, Ismaily, Kwangaku, Hapoel Haifa, Maccabi Haifa.
3. 1962-64: Turkey 1962-63, Mexican title Oro 1962-63, AFCON 1963, first CONCACAF Championship 1963, Japan 1964 Olympics.

## Fold (R-174, 2026-12-02)
- `incoming/R-174/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 98 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
