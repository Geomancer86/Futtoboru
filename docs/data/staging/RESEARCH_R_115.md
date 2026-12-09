# R-115: Germany 1926-33 (German finals 1927-33, regional champions, the Schalke affair, Wiesbaden 1932, internationals)

Validated: `python tools/data/staging.py validate --incoming R-115` -> 0 errors.
Counts: clubs 2, grounds 7, places 3, people 127 (108 with Wikidata births, 3 from English Wikipedia pages (Heidkamp, Hanke, Nerz), 16 placeholders at 1865), events 50 (7 finals, 7 regional-champion summaries, 2 authority events, 3 ground openings, 31 Germany internationals 1927-10-02 to 1933-01-01 with XIs), squads 14 (the XIs of the seven finals), en + es histories for 2 clubs and 4 men.

Ids reused: all clubs and men already staged (1-fc-nuernberg, hertha-bsc, hamburger-sv, spvgg-fuerth, fc-bayern-muenchen, fc-schalke-04, eintracht-frankfurt, holstein-kiel, fred-spiksley-1870, max-breunig-1888 and the 49 R-109 men).

## Sources
English Wikipedia: the seven championship pages 1927-33, Southern/Western/Northern/Central/South-Eastern German and Baltic football championship pages, Brandenburg football championship, Germany national football team results (1908-1929), Hertha BSC, FC Schalke 04, Fortuna Düsseldorf, Flinger Broich, Stadion am Gesundbrunnen, TSV 1860 Munich, Max-Morlock-Stadion, Volksparkstadion, RheinEnergieStadion, Otto Nerz, Fritz Szepan, Conny Heidkamp, Richard Hanke, Kaliningrad, Bytom, Szczecin, Football at the 1928 Summer Olympics. de.wikipedia: the German championship pages 1926/27 to 1932/33 (XIs, referees, attendances), Liste der Länderspiele (dates, venues, scores 1929-33), FC Schalke 04 (the 1930 affair), Glückauf-Kampfbahn, Deutscher Fußball-Bund. bpb.de "Der lange Weg zum Profi" (1930 and 1932). fussballdaten.de match pages (Germany XIs for the internationals 1927-33; they print a squad of 11 with no formation, plus goal minutes, and no venue, attendance or referee). Wikidata SPARQL (births, exact German label, footballer occupation, birth 1871-1915; Q ids in each man's sources).

## Conflicts and unsure
- 1927 final: Träg sent off at 80 (English) or 75 (German). South-East champion Sportfreunde Breslau (English) or Vereinigte Breslauer Sportfreunde (German).
- 1928 final: attendance 50,000 (English) or 42,000 (German); the two pages name different Hertha XIs (Gehlhaar, Fischer, E. Müller, Völker vs Götze, Fischer, Tewes, E. Müller); the staged squad follows the German page.
- 1929 final: the Fürth scorer printed "Heinrich Auer" is staged as a new man (heinrich-auer-1909) rather than karl-auer-1898 (unsure); two men named Krauß (Hans, Konrad).
- 1930 final: the English page has no venue, scorers or XIs; the German page supplies them but its goal blocks are not labelled by team (assigned from the 5-4 score). Southern 1930: the Southern page says Eintracht Frankfurt champion, the German-championship page says Fürth; Western 1930: the Western page says Schalke, the German-championship page says VfL Benrath. Baltic 1930 runner-up: VfB Stettin or Titania Stettin.
- 1931 final: the German page does not say which XI belongs to which club (assigned by the names Sobek/Kirsei/Gehlhaar for Hertha and Oeldenberger/Lachner for 1860); the logo order would reverse them.
- 1933 final: the English prose has Schalke scoring first at 10 minutes, its goal table and the German page have Zwolanowski (Fortuna); English referee blank, German page Birlem; Körner as Heinz/Heinrich; the English qualifier table lists Fortuna as Western champion and Schalke as Northern runner-up, the Western page says Schalke champion (1-0 v Fortuna); Southern 1933: FSV Frankfurt champion (Southern page) or TSV 1860 (German-championship page).
- Internationals: 23 June 1929 opponent Denmark (English results page) or Sweden (German list and fussballdaten.de; Sweden followed, the fussballdaten.de Denmark URL gave 404). Goal minutes differ between the English results page and fussballdaten.de (1927 Denmark Kießling 10 or 44; 1927 Norway Pöttinger's third and Hochgesang's second at 88). Hanke is really Walter. "Karl Schulz" (1929 Finland) stays the unresolved placeholder; "Josef Müller" (1928 Switzerland) is taken to be josef-muller-1893.
- Schalke 1930: the English page says only that the club was sanctioned for exceeding salary levels and banned for nearly half a year; de.wikipedia dates it to 25 August 1930, names the Westdeutscher Spielverband, fourteen players, Tibulski, Szepan, Kuzorra, and the pardon of 1 June 1931 (70,000 at the first match against Fortuna). bpb.de agrees on August 1930 and the 14 players but names the WSV only. The 14 names are not on any page read.
- Wiesbaden Bundestag, October 1932: bpb.de says the DFB assembly gave "green light" to legalising professional football in principle with the final vote set for May 1933; de.wikipedia (DFB page) says Linnemann's 1932 "Reichsliga" plan was rejected by the regional associations. Both are staged side by side in `press-1932-10-dfb-bundestag-wiesbaden-professionalism`; the day is not known (month precision); the hfv-online.de page 404.
- Plumpe: opened 1923 (Hertha page, already staged) or 1924 (stadium page); the ground record uses 1924 and notes the conflict.
- Wikidata duplicate birth dates (Stahr, Rohr, Mehl, Kobierski, Weber, Wenz, Straßburger, F. Müller, Malik, Oehm): the first date listed is used and the others are in each man's notes.

## Gaps (source ceiling)
- Germany internationals: no venues attendances or referees for 1930-33 (fussballdaten.de does not print them; the English results page for 1930-39 returned 404); no substitutes beyond those fussballdaten.de marks; positions not recorded. The two 1928 Olympic matches already exist (press-1928-0528 and 0603); their XIs were not on any page read.
- Final XIs from the German pages are listed by lines (keeper, defence, half-backs, forwards) without positions for 1930-33.
- Regional champions: runners-up and finals scores are not on the Northern and Southern pages; the Berlin page of de.wikipedia is 404, so the English Brandenburg page was used; the Western, Central and South-Eastern pages were read in full only for the tables.
- Births: 16 placeholders (Bornefeld, Hahn, Radecke, Fritze, Lechler, Oeldenberger, Lagerquist, Zimmermann, Baasch, Ohm, Lübke, Riemke, Stock, Thalmeier, H. Schmid, A. Huber). A second SPARQL query timed out (30 s) and was not repeated. Birthplaces are in notes only. Coaches other than Nerz (Agte, Girulatis, Popovich, Dombi, Osswald, Körner, Otto, Heinlein, Sauerwein) are named in event notes only, no person records.
- The 14 banned Schalke players are not named on the pages read; no person records for Willy Nier.
- Clubs not staged (only in events/squads notes): Tennis Borussia Berlin, Dresdner SC, VfB Königsberg, Beuthener SuSV 09, Breslauer SC 08, Titania/Preußen Stettin, Prussia-Samland, Hindenburg Allenstein, Minerva 93, Viktoria 89 (staged already), Meidericher SV, Benrath, Sülz 07, Arminia Hannover.

## 1933 political note (one line)
The 1933 German final (11 June 1933) was the last championship of the regional-association system; the DFB's September 1933 amateur rules and the Gauligen follow and are outside this batch.

## Next
1. Germany 1933-45 is out of scope; the staged men could instead get births for the 16 placeholders and club ids for Tennis Borussia, Dresdner SC, VfB Königsberg, Beuthener SuSV 09, Breslauer SC 08 with grounds.
2. Germany internationals 1930-33 venues, attendances and referees from the DFB Datencenter or another source that fetches, and the XIs of the 1928 Olympic matches.
3. Quarter- and semi-final XIs of 1927-33 and Schalke 04 / Hertha BSC / Bayern histories 1926-33 with Szepan and Kuzorra's Schalker Kreisel.

## Fold (R-115, 2026-12-02)
- `incoming/R-115/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 50 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 127 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926-27/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930-31/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931-32/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932-33/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
