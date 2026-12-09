# R-221 duplicate review 2

Method: a script (scratch, not committed) read people.json, every seasons/*/squads.json and era events; for each pair it tested first names, the placeholder's squad seasons against the dated man's clubs, and age 15-45 from his birth year. About 45 Wikipedia pages (career infobox) settled the close cases. No new records, no new squads. Pairs that already have a row in `proposed/dedupe.json` are not repeated.

## (a) dup_candidates_2026-12-02b.txt: 19 groups
- 9 skipped (the R-187 `none` groups: Maley, McKeown, Clugston, Brown, Aeby, Gomez, Villalba, Agurto, Insfran; the tenth, Hampton, is not in this file).
- Philip and Mendoza already have rows (R-66/R-85/R-187), no new row. Note: R-190 found the two Mendoza records are two men (the 1945 squads page lists José Luis and Luis Antonio separately), so the existing `probable` row luis-antonio / jose-luis should not be applied.
- New rows: certain 4, probable 0; none 4; already rowed 2; skipped 9 (= 19).
- certain: pastoriza (same birth, Independiente 1966-72, Wikipedia); cmikiewicz ("Lesaw" is a misprint, Legia, Wikipedia b. 25 Aug 1948); belanov (Ihor/Igor, Dynamo Kyiv, Q311410); casagrande (Corinthians in the 1986 WC squad, then Porto 1986-87, Q1378124).
- none: Capkovic (Jozef and Ján are twins, Wikipedia), Kremers (Erwin and Helmut, twin brothers, Schalke), van de Kerkhof (René and Willy, twins, PSV, shirts 10 and 11), Vujovic (Zoran and Zlatko, brothers, shirts 9 and 11).

## (b) dup_placeholder_candidates_2026-12-02.txt: 289 placeholders, 344 placeholder/dated pairs
- New rows: certain 46, probable 25 (file total with (a): 50 certain + 25 probable = 75). Already rowed, not repeated: 15 pairs (joe-bache, willie-wallace, fernando-bello, avendano, barrios, Ecuador 1939 four, arancibia, viana, v. morales, lele, romo). none: about 254 pairs.
- none, by test: 54 placeholders have no squad entry (events only); most of the rest fail on era (a placeholder season before the dated man was 15 or after he was 45, e.g. john-white-1865 Rangers 1890-91 vs b. 1937, george-brown, john-smith, tom-wilson, willie-davies 1975 vs b. 1900), or on clubs (same season at another club: Davie Russell, James Fraser; Henfrey: page names only Cambridge University and Corinthians; Sammy Wilson b. 1931: page has no Glenavon; Smellie: page not found; Raymondi: placeholder 1945 vs b. 1937).
- certain (keep the dated id): first names equal or a variant, every placeholder season inside his career at the same club(s) with age 15-45, and a page or Wikidata confirms the club.
  - Wikipedia career infobox covers the placeholder's club and seasons: tente-sanchez (Barcelona 1976-86), lothar-matthaus (Gladbach 1979-84), zavarov (Dynamo 1983-88), juan-senor (Zaragoza 1981-90), yakovenko (Dynamo 1982-93; Pavlo/Pavel), dani (Athletic 1972-86), masnik (Nacional 1971-74), mario-soto (Cobreloa 1978-85), julio-morales (Nacional 1965-72), jorge-da-silva (Atlético Madrid 1985-87), miguel-angel (Real Madrid 1967-86), maurice-pryce-parry (Partick Thistle 1909-10), joe-leiper (Hull City 1904), james-conlin (Airdrieonians 1912-13), kneeshaw (Bradford City 1907-09), jack-cock (Huddersfield 1914-19), manga-1865-2 (Nacional 1969-74; manga-1865 Santos 1959 is not him), onega (River 1957-68, Peñarol 1969-71), orlando-1865 and -2 (Boca 1961-65, Santos 1965-69), raul-savoy (Independiente 1963-68), jorge-solari (River 1964-69, Estudiantes 1970), archie-robertson (Clyde 1947-61), pedro-ochoa (Racing 1916-31), urruzmendi (Nacional 1964-68), mujica (Nacional 1967-71), andy-gray (Dundee United 1973-75).
  - Page lists the club without years (club confirmed, ages fit): chicao (São Paulo), nelson-diaz (Peñarol = curcc; both records curcc 1966), luis-ramos (Nacional).
  - The dated record's Wikidata club list holds the placeholder's club: Independiente six (ferreiro, maldonado, bernao, rodriguez, prospitti, mori) and six Steaua men (bumbescu, barbulescu, balan, majearu, iovan, stoica).
  - Same Wikidata item prints the dated birth: roberto-figueroa (Q2357471), lino-nessi (Q2697476), modesto-denis (Q2479930); the placeholders carry no club.
  - george-stewart-1865-4 (Dundee, 1973 League Cup final, age 26): the two Wikidata Dundee George Stewarts are b. 1927 (46, out) and b. 1947 (Q5544854).
- probable (25): fits, but no page confirms: mart-watkins x2 (page: Stoke 1900-03, Villa 1903-04, Sunderland 1904-05, Stoke 1907-08; two placeholder seasons fall outside), joe-baker, john-dick (page b. 1876, record 1877; the Queens Park 1906-07 entry in the same season is another man), single-season Brazilian/Chilean/Paraguayan entries of the 1930s-70s, Brazilian 1937-38 mononyms, george-stewart-1865-3 (1967, age 20 or 40), billy-williamson-1865, nikola-radovic, 10 Portuguese 1986 WC names (the squads page was too long for the fetch tool; no club printed).
- For the PM when folding: the Mart Watkins placeholders carry squad entries that belong to other clubs (Stoke 1903-05, Villa 1904-05).

## Next
- Portuguese 1986 WC names once the squads page can be read in pieces (would make up to 10 certain).
- A squad-entry split pass for placeholders whose seasons straddle two men (Watkins).

## Fold (R-221, 2026-12-02)
- `incoming/R-221/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 75 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
