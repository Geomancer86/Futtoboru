# R-239: the 1998 World Cup (France)

Validated: `python tools/data/staging.py validate --incoming R-239` -> 0 errors.

## Sources read (fetch tool, no bot check met)
en.wikipedia: "1998 FIFA World Cup" (to character 300,000), Groups A to H, "1998 FIFA World Cup knockout stage" (to 264,000), "1998 FIFA World Cup squads" (rendered page cut at about 300,000 after FR Yugoslavia; the rest read through the page wikitext `index.php?title=...&action=raw`), stadium pages (Stade de France, Gerland, Beaujoire, Toulouse, Geoffroy-Guichard, Mosson), "1998 FIFA World Cup qualification" pages (UEFA, AFC, OFC, CONMEBOL, AFC-OFC play-off), results pages of Scotland (1980-1999), Wales (1980-1999), Republic of Ireland (1990-1999); RSSSF `eng-intres95.html` (England XIs of the eight qualifiers). Every page was summarised by a small model, so XIs, minutes, cards and attendances are `unverified`; contradictions are flagged in the event notes.
Dead (404): Scotland / Wales / Northern Ireland "(1990-1999)" results pages, de.wikipedia squad pages; RSSSF `eng-intres90.html` covers 1990-94 only.

## Counts (incoming/R-239)
- events 188: all 64 finals matches (referees and assistants, crowds, scorers, cards, substitutions, both XIs by shirt number with managers; shoot-outs kick by kick as printed; Beckham's red card at 47' and the Ronaldo team-sheet line on the final each in one neutral line as printed), the final result and awards, host selection (2 Jul 1992), qualification draw (12 Dec 1995), seeds (3 Dec 1997); qualifiers: England 8 (RSSSF XIs), Scotland 10, Wales 8, Republic of Ireland 10 + 2 play-off legs, 9 UEFA group matrices + play-offs/qualified list, AFC tables, Iran 2-3 Japan (16 Nov 1997), Iran v Australia both legs with XIs (22 and 29 Nov 1997), OFC 22 matches + tables, CONMEBOL 44 dated matches + final table.
- grounds 6 new (Stade de France, Gerland, Beaujoire, Stadium de Toulouse, Geoffroy-Guichard, Mosson); `proposed/staging_corrections.json`: 1998 match lists added to the notes of 4 staged grounds (Velodrome, Bollaert, Parc des Princes, Chaban-Delmas) and 3 placeholder births replaced (Barrera, West, Berti).
- people 414 new (703 squad entries of 32 teams, 291 men matched to staged/core men by birth date + name and reused); `seasons/1998/squads.json`: 169 club rows for squad men whose club is a staged club (early-name ids `newton-heath`, `royal-arsenal`, `madrid-fc`, `athletic-club-de-madrid`, `palestra-italia-sao-paulo`, `leicester-fosse`).
- No new clubs; no text.

## Conflicts and unsure
- Stadium pages v group pages: Netherlands-Belgium 75,000 v 77,000; FR Yugoslavia-Iran 36,000 v 30,600; Paraguay-Bulgaria 27,650 v 29,800 (staged as the group pages print).
- Ronaldo born 1976-09-22 on the squads page, staged `ronaldo-1976` 1976-09-18 (1994 squads page); Thomas Dooley 1961-12-05 v staged 1961-05-12; Al-Khilaiwi, Yankov, Borimirov, Santa differ by a day or a month (ids reused, dates not changed).
- The second reading of the tournament page said the Netherlands won the semi-final shoot-out; the knockout page says Brazil 4-2 (staged).
- Italy-France shoot-out: Albertini and Di Biagio marked as misses (Italy 3-4); consistent with the printed score.
- Hungary v FR Yugoslavia: the printed aggregate 1-12 does not equal the leg scores 1-7 and 5-0 (staged as printed).
- Wales Group 7 table GA (21) does not reconcile with the printed results.
- South Africa squad page lists 23 men (22 and 23 starred; the star is not explained on the page read).
- Group C match 3 red cards (Phiri, Molnar, Wieghorst) and Group G Romania-England substitution minutes are as the summary read them.
- The Ireland results page also lists Wales 0-0 Ireland (11 Feb 1997, Cardiff) which is a friendly, not staged.

## Gaps
- Northern Ireland's ten Group 9 matches have no dates (the NI results page read ended before 1996): only the Group 9 matrix is staged. Scotland/Wales/Ireland results pages print no referees or XIs. The CAF qualifiers, CONCACAF qualifiers, AFC second-round matches, UEFA matches of other nations and CONMEBOL matchdays 11 (rest) to 18 are not staged (page cut or no dates). Spanish/Portuguese/French text: none added.
- Squad clubs not staged under any id (116 club names, e.g. Persepolis, Lyon, Galatasaray, Juventus is mapped but Parma/Sampdoria/Monaco/Paris Saint-Germain were not in the printed lists) have no squad row.
- No officials staged (referees and managers are in the event notes only).

## Next
1. CAF and CONCACAF 1998 qualifiers, AFC second round, remaining CONMEBOL matchdays and the Northern Ireland Group 9 dates (RSSSF).
2. 1998-99 English Premier League and 1998 domestic seasons for the 116 unmapped squad clubs.
3. Euro 2000 qualifiers.

## Fold (R-239, 2026-12-02)
- `incoming/R-239/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 188 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 403 new, 0 identical, 11 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1998/squads.json`: 166 new, 0 identical, 3 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `mobi-oparaku-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `celestine-babayaro-1978` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `garba-lawal-1974` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tijani-babangida-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wilson-oruma-1976` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `eddie-pope-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-ayala-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `claudio-lopez-1974` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `pablo-paz-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `pablo-cavallero-1974` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marcelo-delgado-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1998/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1998/squads.json: `vasco-da-gama` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1998/squads.json: `barcelona-sc` differs from the top-level record (top-level kept, sources/notes merged)
