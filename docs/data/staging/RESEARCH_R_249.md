# R-249: the 2002 World Cup (Korea/Japan)

Validated: `python tools/data/staging.py validate --incoming R-249` -> 0 errors.

## Sources read (fetch tool, no bot check met)
en.wikipedia: "2002 FIFA World Cup" (to character 300,000), Groups A to H, "2002 FIFA World Cup knockout stage" (to 200,000; semi-finals, third place and final read from offset 190,000), "2002 FIFA World Cup squads" (the rendered page was cut at about 100,000 after Slovenia; the rest read through the page wikitext `index.php?title=...&action=raw`), "Saipan incident", the stadium pages (Daegu Stadium, Busan Asiad Main, Incheon Munhak, Gwangju, Jeonju, Daejeon, Shizuoka ECOPA, Nagai, Miyagi, Oita, Denka Big Swan, Kashima), "2002 FIFA World Cup qualification" pages (UEFA to character 190,000, CONMEBOL to 250,000, AFC, CAF, CONCACAF, OFC and the OFC-CONMEBOL play-off page), results pages of Wales (2000-2019), Northern Ireland (2000-2019), Scotland (2000-2019) and Republic of Ireland (2000-2009, read twice); RSSSF `eng-intres00.html` (England XIs of the eight qualifiers). Every page was summarised by a small model, so XIs, minutes, cards and attendances are `unverified`; contradictions are flagged in the event notes.
Dead (404): "Republic of Ireland at the 2002 FIFA World Cup", "Scotland national football team results (2000-2009)", "Republic of Ireland ... results (2000-2019)".

## Counts (incoming/R-249)
- events 171: all 64 finals matches (referees and assistants, fourth officials, crowds, scorers, cards, substitutions, both XIs by shirt number with managers; shoot-outs kick by kick as printed; the South Korea v Italy and Spain v South Korea refereeing disputes, the Frings handball claim and Ballack's suspension each in one neutral line as printed; the final Brazil 2-0 Germany, 30 June 2002, Yokohama, with XIs); the final result and awards (Ronaldo top scorer, 8), host selection (31 May 1996), the draw (1 December 2001, Busan) with the qualified list, the Saipan row (Roy Keane, 22-23 May 2002) as the Saipan page prints it; qualifiers: England 8 (RSSSF XIs incl. Germany 1-5 England, Munich, 1 September 2001, and the old Wembley's last match 7 October 2000), Scotland 8, Wales 10, Northern Ireland 10, Republic of Ireland 12 (incl. both play-off legs v Iran, 10 and 15 November 2001), 9 UEFA group events (tables and every result, undated), the UEFA second-round play-offs, AFC first round (10 groups), second round (2 groups) and third round, CAF first round and five second-round groups, CONCACAF early rounds, semi-final groups and final round, CONMEBOL 18 dated matchdays (90 matches with scorers and attendances), OFC 10 dated group matchdays, group tables, second round and both legs of the Australia-Uruguay play-off with XIs.
- grounds 12 new (Daegu Stadium, Busan Asiad Main Stadium, Incheon Munhak Stadium, Gwangju, Jeonju, Daejeon, Shizuoka ECOPA, Nagai, Miyagi, Oita, Denka Big Swan, Kashima Soccer Stadium); `proposed/staging_corrections.json`: the 2002 match lists added to the notes of the 8 staged venue grounds (Seoul, Ulsan, Suwon, Jeju, Sapporo Dome, Noevir Kobe, Saitama 2002, Nissan Yokohama) and a note row on the old Wembley closure event pointing at the staged England v Germany match. All 20 venues carry their 2002 matches in the ground description or note.
- people 463 new (736 squad entries of 32 teams; 273 men matched to staged men by birth date + name and reused); `seasons/2002/squads.json`: 216 club rows, 642 men placed under their printed club (early-name ids `newton-heath`, `ardwick`, `royal-arsenal`, `madrid-fc`, `leicester-fosse`, `palestra-italia-sao-paulo`, `curcc` for Peñarol; core club ids for Everton, Aston Villa, Bolton, Blackburn, Crewe, Derby and others).
- No new clubs; no text.

## Conflicts and unsure
- Gwangju page prints the Spain v South Korea quarter-final on 21 June 2002; the knockout-stage page 22 June (staged 22 June). The Daegu page prints the third-place match without the opponent.
- Group stage details the small model summarised inconsistently are flagged in the event notes: Group A France v Uruguay and Senegal v Uruguay card minutes, Group B Paraguay v South Africa substitutes, Round of 16 Germany v Paraguay substitutions and the Spain v Ireland shoot-out order, the quarter-final Spain v South Korea substitutions, the Argentina v Sweden Caniggia red card and substitute line. The Slovenia manager is printed as Danilo Popivoda in one match and Srecko Katanec elsewhere.
- Stadium capacities differ between the tournament page and the stadium pages (staged: the stadium page figure as the ground capacity, the tournament figure in the description).
- Born dates: Helguera `ivan-helguera-1865` 1975-03-28 v squads page 1975-03-18; Friedel `brad-friedel-1971` 1971-05-18 v 1971-05-08; Abdulghani 1977-01-23 v 01-21; Al-Temyat 1976-06-26 v 06-28 (ids reused, dates not changed).
- Unsure id pairs (same name, a staged 1865 placeholder or a different country; not merged, new ids made): `claude-makelele-1973` ~ `claude-makelele-1865`; `zlatko-zahovic-1971` ~ `zlatko-zahovic-1865`; `enrique-romero-1971` ~ `enrique-romero-sevilla-1865`; `sergio-1976` ~ `sergio-palmeiras-1865`; `joaquin-1981` ~ `joaquin-sevilla-1865`; `marcos-1973` ~ `marcos-palmeiras-1865`; `ricardinho-1976` ~ `ricardinho-1865`; `junior-1973` ~ `junior-palmeiras-1865`; `luis-marin-1974` ~ `luis-marin-1865`; `joao-pinto-1971` ~ `joao-pinto-1865` / `joao-pinto-futebol-clube-do-porto-1865`; `geremi-1978` ~ `geremi-real-madrid-1865`; `claudio-husain-1974` ~ `claudio-husain-1865`; `luis-gomez-1972` ~ `luis-gomez-1865`; `juan-jose-rodriguez-1967` ~ `juan-jose-rodriguez-1937` (Argentine).
- UEFA group results: dates are not printed on the UEFA qualification page (they are staged per group, with the dated British and Irish matches staged separately from the national results pages). The page's second-round aggregates for Belgium v Czech Republic and Ukraine v Germany do not add up to the legs as read; the AFC third round (Iran v UAE) and a few CAF first-round aggregates likewise; all staged as printed.
- Roy Keane is in the Ireland squad list (shirt 6, starred) and is staged as a squad man with the Irish club Manchester United (`newton-heath`); he did not play in the finals.
- Players listed with a printed club that matches no staged club have no squad row (about 65 clubs, e.g. Monaco, Malaga, Perugia, Maribor, the Chinese, Korean and Saudi clubs, the US MLS clubs).

## Gaps
- Dates of the UEFA, AFC, CAF and CONCACAF qualifiers other than the British/Irish and England matches and the OFC/CONMEBOL ones; the Caribbean and CONCACAF first-round legs (the bracket layout was not readable); the second-round first-leg/second-leg dates of the UEFA play-offs; referees and XIs of every qualifier except England's eight and the Australia-Uruguay play-off.
- The Scottish, Welsh and Irish results pages print no referees or XIs.
- No officials staged (referees and managers are in the event notes only); no Spanish/Portuguese/French text added.

## Next
1. 2000-01 and 2001-02 domestic seasons (Premier League, La Liga, Serie A, Bundesliga, Ligue 1) for the squad clubs still unstaged (Monaco, Malaga, Perugia, Maribor, Sporting-era Portuguese minor clubs, Korean K-League, Saudi clubs, MLS) so the 2002 squad rows can be completed.
2. Dated UEFA qualifiers 2000-01 (per national results pages: Germany, Finland, Greece, Albania, Netherlands, Portugal, Denmark, Czech Republic, Sweden, Turkey, Poland, Ukraine) and the CAF/AFC dated matches.
3. 2002-03 European qualifiers for Euro 2004 and the 2002 aftermath (Keane's return 2004, McCarthy's dismissal on 5 November 2002).

## Fold (R-249, 2026-12-02)
- `incoming/R-249/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 171 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 449 new, 0 identical, 14 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2002/squads.json`: 214 new, 0 identical, 2 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `peter-lovenkrands-1980` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `carles-puyol-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `albert-luque-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `xavi-1980` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ricardinho-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `vampeta-1974` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tugay-kerimoglu-1970` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `geremi-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joel-epalle-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `nicolas-alnoudji-1979` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `patrick-suffo-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `carlos-kameni-1984` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `johan-mjallby-1971` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `henrik-larsson-1971` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2002/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2002/squads.json: `olimpia-asuncion` differs from the top-level record (top-level kept, sources/notes merged)
