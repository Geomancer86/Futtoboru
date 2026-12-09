# R-283: squads 1910-11 to 1929-30, part 2 (own-language pages)

Validated: `python tools/data/staging.py validate --incoming R-283` -> 0 errors. Every page read through the fetch tool (a small model's read of each page; no site refused, no bot check met). Births: Wikidata SPARQL (query.wikidata.org through the fetch tool), label match (en label), footballer, birth 1860-1915, full club statements `p:P54/ps:P54`; a birth is used only when the man's club list holds a club the page places him at, with a plausible age (15-45). Men with two different birth years on one Wikidata item (Poelmans, Goetinck, Hebdin, Révész, Sebestyén, Nyúl, Manglitz, Putzendopler, Vaník), with only a national team or another club, or with an implausible age (Achille Meyskens 1900, János Varga 1899) are placeholders. Items with several dates of one year (or a 1 January) are staged as the year only. Reused ids: a man is reused only if he is already a staged man of the same name in a staged squad of the same club, or if the same name + birth id already exists (15 Belgian/Austrian/Hungarian/Czech men). One placeholder (`ferdinand-hajny-1865`) gets its birth by a correction (1899-02-03, Q12001942, Sparta).

## Count (script `python tools/data/squad_thin_report.py [--incoming R-283]`)
Squad rows per starting year (the report labels all Czech clubs `czech-republic`; its `czechoslovakia` target column stays 0).

### Before (develop at start)
Squad rows per starting year (calendar-year and split-season folders merged)

| Country | Rows | 10 | 11 | 12 | 13 | 14 | 15 | 16 | 17 | 18 | 19 | 20 | 21 | 22 | 23 | 24 | 25 | 26 | 27 | 28 | 29 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| argentina | 128 | 5 | 8 | 12 | 14 | 6 | 0 | 7 | 7 | 0 | 6 | 5 | 8 | 7 | 6 | 6 | 4 | 5 | 8 | 6 | 8 |
| scotland | 100 | 19 | 18 | 18 | 20 | 3 | 3 | 3 | 3 | 3 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 |
| england | 73 | 10 | 9 | 8 | 8 | 8 | 0 | 0 | 0 | 0 | 2 | 3 | 4 | 4 | 3 | 2 | 3 | 2 | 2 | 3 | 2 |
| spain | 59 | 4 | 2 | 2 | 4 | 2 | 2 | 2 | 2 | 2 | 2 | 6 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 13 |
| france | 47 | 0 | 8 | 0 | 15 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 | 0 | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| italy | 35 | 1 | 1 | 1 | 1 | 2 | 1 | 0 | 0 | 0 | 1 | 10 | 1 | 1 | 10 | 1 | 2 | 0 | 1 | 1 | 0 |
| uruguay | 31 | 4 | 3 | 1 | 1 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 2 | 3 | 7 | 2 | 0 | 0 | 5 | 0 |
| germany | 30 | 2 | 2 | 2 | 2 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| brazil | 20 | 5 | 2 | 3 | 2 | 8 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| austria | 16 | 0 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 | 1 |
| hungary | 15 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 |
| wales | 12 | 0 | 0 | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| bolivia | 7 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 3 | 4 | 0 | 0 |
| portugal | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 1 | 2 | 1 | 0 | 0 | 0 |
| ireland | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| czech-republic | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| all | 582 | 50 | 53 | 47 | 67 | 32 | 7 | 14 | 16 | 9 | 18 | 31 | 25 | 21 | 33 | 26 | 24 | 22 | 28 | 27 | 32 |

### After (with incoming/R-283)

Squad rows per starting year (calendar-year and split-season folders merged)

| Country | Rows | 10 | 11 | 12 | 13 | 14 | 15 | 16 | 17 | 18 | 19 | 20 | 21 | 22 | 23 | 24 | 25 | 26 | 27 | 28 | 29 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| argentina | 128 | 5 | 8 | 12 | 14 | 6 | 0 | 7 | 7 | 0 | 6 | 5 | 8 | 7 | 6 | 6 | 4 | 5 | 8 | 6 | 8 |
| scotland | 100 | 19 | 18 | 18 | 20 | 3 | 3 | 3 | 3 | 3 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 |
| england | 73 | 10 | 9 | 8 | 8 | 8 | 0 | 0 | 0 | 0 | 2 | 3 | 4 | 4 | 3 | 2 | 3 | 2 | 2 | 3 | 2 |
| spain | 59 | 4 | 2 | 2 | 4 | 2 | 2 | 2 | 2 | 2 | 2 | 6 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 13 |
| france | 47 | 0 | 8 | 0 | 15 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 | 0 | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| italy | 35 | 1 | 1 | 1 | 1 | 2 | 1 | 0 | 0 | 0 | 1 | 10 | 1 | 1 | 10 | 1 | 2 | 0 | 1 | 1 | 0 |
| uruguay | 31 | 4 | 3 | 1 | 1 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 2 | 3 | 7 | 2 | 0 | 0 | 5 | 0 |
| germany | 30 | 2 | 2 | 2 | 2 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| hungary | 23 | 2 | 2 | 2 | 2 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 |
| brazil | 20 | 5 | 2 | 3 | 2 | 8 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| austria | 20 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 | 1 |
| wales | 12 | 0 | 0 | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| netherlands | 11 | 0 | 0 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 1 | 2 | 2 | 0 | 2 |
| switzerland | 10 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 |
| belgium | 8 | 0 | 2 | 2 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 0 | 0 |
| czech-republic | 7 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 3 | 1 | 1 |
| bolivia | 7 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 3 | 4 | 0 | 0 |
| portugal | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 1 | 2 | 1 | 0 | 0 | 0 |
| ireland | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| all | 629 | 52 | 58 | 54 | 72 | 33 | 7 | 14 | 16 | 9 | 18 | 31 | 25 | 21 | 33 | 28 | 29 | 28 | 34 | 30 | 37 |

Zero cells after (target countries): Netherlands 1910-11, 1913-23 and 1928; Belgium 1910, 1914-25, 1927-29; Switzerland 1910-24; Czech clubs 1910-24 and 1926; Austria 1910; Hungary 1914-15; England 1915-18 and Spanish regional champions not staged.

## Done (47 squad rows, 458 new people of whom 105 with a Wikidata birth, 11 new clubs, 1 correction)
- Netherlands (nl.wikipedia KNVB Beker pages, "Opstellingen"/final line-up section): finals 1913 (Koninklijke HFC 4-1 DFC, full names), 1925 (ZFC 5-1 Xerxes), 1926 (LONGA only; the page prints no names for De Spartaan), 1927 (VUC 3-1 Vitesse, surnames), 1928 (RCH 2-0 PEC), 1930 (Feijenoord 1-0 Excelsior, initials + surnames): 11 rows. The pages of the 1911, 1912, 1914-18, 1920, 1921 finals print no line-up.
- Belgium (fr.wikipedia Coupe de Belgique, "Titulaires"): finals 1911-12 (Racing CB v RC de Gand), 1912-13 (Union St-Gilloise 3-2 CS Brugeois a.e.t.), 1913-14 (Union 4-1 FC Brugeois), 1926-27 (R. CS Brugeois 2-1 Tubantia): 8 rows. The 1911-12 page contradicts itself on the date (Whit Monday 1912 in the text, 1 June 1913 printed) and prints the 1913-14 and 1926-27 lists unlabelled (attributed by goalscorers, said in the notes).
- Switzerland (de.wikipedia Schweizer Cup 1925/26 to 1929/30, Final section): 5 finals, 10 rows (GC, FC Bern, Young Fellows, Servette, Urania Genève Sport, Young Boys, Aarau). Mostly surnames only; the Aarau 1930 names (Relchhardt, O. Lutliy, Yaccani) look like typos on the page and are staged as read.
- Austria (de.wikipedia Österreichische Fußballmeisterschaft, "Die Meistermannschaft"): Rapid 1911/12 and 1912/13, Wiener AF 1913/14, Wiener AC 1914/15 (the 1910-11 page 404). 1915-16 on was already staged (R-132).
- Hungary (hu.wikipedia season pages, the "játékosai" paragraphs with the "also played" clause): champions and runners-up FTC and MTK 1910-11 to 1913-14 (8 rows). No 1914-15 / 1915-16 league page exists.
- Czechoslovakia (cs.wikipedia "Soupiska"/"Soupisky mužstev"): Slavia 1925 (Asociační liga), Sparta 1925/26, Sparta 1927 (qualification competition), Viktoria Žižkov 1927/28, Slavia 1928/29 and 1929/30: 6 rows, with coaches in the notes.

## Not done / gaps (source ceilings)
- Netherlands: nl champion pages (Nederlands landskampioenschap voetbal 1910/11 to 1928/29, six read) print tables only, no squads; Sparta Rotterdam's page prints no squads. Cup finals that print no line-up are listed above.
- Belgium: fr/nl championship pages (Cercle 1910-11 read) name only the top scorer; no cup finals 1914-26 (not played); 1927-28 on pages not found.
- Switzerland: Serie A champion pages 1910/11 etc. (1910/11 read) print no squads; no Swiss Cup before 1925/26.
- Spain: es.wikipedia regional championships (Cataluña, Centro, Vizcaya, Guipúzcoa, Centro 1916-17 read) print tables only or red links; nothing staged.
- England wartime regional leagues 1915-19: no en.wikipedia page lists squads (Aston Villa 1915-16, Blackpool 1918-19 season pages read: none); nothing staged. Needs another source (club heritage sites).
- Austria 1910-11 and Hungary 1914-16 have no page. Czech pre-1925 (Mistrovství Čech) not reached.
- Wikidata: surname-only men (most Dutch, Swiss and Belgian rows) have no birth.

## Unsure pairs
- `Karel Pešek` (Sparta 1925/26, Wikidata Q1379263) and `Karel Pešek-Káďa` (Sparta 1927, placeholder): probably one man, not merged.
- `Josef Sedláček I` (Q12026594, 1893) taken for Sparta 1925/26; Q12026593 (1912) is the other Sedláček.
- `Franz Schlosser` WAC 1914/15 (b.1888, Q123741429) is not the Rapid man b.1898.
- Nico Bouvij: Wikidata lists FC Dordrecht, the page DFC (same club's later name).
- Hendriks x2 in VUC 1926-27 and the Weiler I/II, Jäggi III/IV, Abegglen II/III brothers are printed without first names or with numerals.
- `Trello Abegglen III` / `Xam Abegglen II` have no Wikidata match under those labels; Max Abegglen (Q671033, b.1902) is taken for GC 1925-26.

## Next
1. Wikidata second pass for the placeholders by the national football databases (eu-football.info, worldfootball) if a lane may use them; Austria 1910-11 (Rapid or WAF) and Hungary 1914-16 pages.
2. Dutch and Belgian champions' squads from club history sites (Sparta, HVV, Union SG, Cercle); Spanish regional champions through club pages (FC Barcelona, Español, Athletic, Real Unión season pages).
3. England wartime regional leagues from a club heritage site; Swiss Serie A champions 1910-24 from fr/de club pages.

## Fold (R-283, 2026-12-02)
- `incoming/R-283/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 458 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910-11/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911-12/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912-13/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913-14/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914-15/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924-25/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926-27/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
