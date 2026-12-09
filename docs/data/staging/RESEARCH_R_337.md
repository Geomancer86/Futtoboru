# R-337: Club World Cup 2025 groups, 2026 first-half stages, club records

Model: Sonnet 5.5. Every page read through the fetch tool (en/es.wikipedia.org; a small model summarised each page, so everything is `unverified`). Nothing from memory. Tables were parsed from the printed rows and checked in code (W+D+L = played, 3W+D = points, sum GF = sum GA, sum W = sum L; J1 with 2 points for a shoot-out win and 1 for a loss); each event note says the result. `python tools/data/staging.py validate --incoming R-337` -> 0 errors.

## Staged
1. FIFA Club World Cup 2025: the 8 group events (A-H, one event per group, six matches each with scores, scorers, attendance, referee, coaches and XIs where printed; group tables checked against the six scores), the quarter-final Real Madrid 3-2 Borussia Dortmund and the semi-final Paris Saint-Germain 4-0 Real Madrid (from the Real Madrid 2024-25 season page: scores, scorers, attendance, referee, no XIs).
2. 2026 first-half and other finished stages: Campeonato Paulista, Carioca, Mineiro and Gaúcho 2026 (finals, semi-finals, first-stage tables), Peru Liga 1 2026 Apertura (table), Venezuela Apertura 2026 (first stage, groups, final), Copa AUF Uruguay 2025 (final + semi-finals; the 29 Oct 2025 final is inside the window), J1 100 Year Vision League 2026 (tables, Vissel Kobe champion, play-off 5-2 on aggregate), Emperor's Cup 2025 (final, semi-finals, quarter-finals), Saudi King's Cup 2025-26 (winner only), Egyptian Premier League 2025-26 (Zamalek; three tables), Botola Pro 2025-26 (Maghreb Fez; table), South African Premiership 2025-26 (Orlando Pirates; table).
3. Clubs (en + es histories + grounds): Machida Zelvia, General Caballero JLM (Juan León Mallorquín), Auckland City, Maghreb Fez, RS Berkane, Raja CA, Ceramica Cleopatra; grounds Machida GION Stadium, Estadio Ka'arendy, Kiwitea Street, Fez Stadium, Berkane Municipal Stadium, Suez Canal Authority Stadium (Raja's Stade Mohammed V reuses the staged `stade-mohammed-v-casablanca`).

## Alias check (clubs reused, none added)
Al Ahly, Inter Miami, FC Porto `futebol-clube-do-porto`, Botafogo `botafogo-football-club`, Atlético Madrid `athletic-club-de-madrid`, Seattle `seattle-sounders-fc`, Benfica, Boca, Chelsea, Espérance, Flamengo, LAFC, Monterrey, River Plate, Urawa, Dortmund, Fluminense, Sundowns, Ulsan `ulsan-hyundai-horang-i`, Al Ain, Juventus, Wydad, Al Hilal `al-hilal-saudi-arabia`, Pachuca, Salzburg, PSG `paris-saint-germain-fc`, Palmeiras `palestra-italia-sao-paulo`, Peñarol `curcc`, Racing `racing-club-montevideo`, Novorizontino `furia-novorizontino`, Zamalek `zamalek-sc`, AS FAR `far-rabat`, and the other Brazilian, Peruvian, Venezuelan, Japanese, Egyptian and South African clubs, all matched to staged ids. The events carry no club ids (they are press events); the check shows which clubs have a record.

## Gaps
- **Club World Cup 2025**: the quarter-final Paris Saint-Germain v Bayern Munich and the semi-final Fluminense v Chelsea are not staged: the knockout-stage page text, the main tournament page (297,140 characters, knockout section not in the text), the es page, and the PSG, Chelsea and Bayern season pages (read to the end or to the Club World Cup heading) did not print them. The scores can be derived from the season-page records (PSG 5W 2L GF 16 GA 4; Chelsea 6W 1L GF 17 GA 5) but that is inference, so nothing is staged. Group matches with partial XIs: A Inter Miami v Porto (Inter Miami XI cut off), C Bayern v Boca (Bayern XI cut off), D LAFC v Espérance (LAFC XI partial), F Fluminense v Ulsan (Fluminense XI not attributable), G Manchester City v Al Ain (City XI partial), H Salzburg v Al Hilal (Salzburg XI cut off); group B matches 1-3 have no XIs in the text read. Substitutes and cards were not staged (only red cards and weather stoppages); they sit on the group pages. The R16 Dortmund v Monterrey XIs are now readable (Dortmund 2-1, Guirassy 14' and 24', Berterame 48', Mercedes-Benz Stadium, 31,442, referee Facundo Tello) but the event was staged by R-333, so it was skipped here.
- **Ecuador 2026**: the es page prints the 30-match first-stage table, but the last matchday was 14 September 2026 (outside the window; the first half to matchday 15 on 25 May has no table), so it is not staged. **Chile and Bolivia 2026**: no page title worked (404 on en and es titles tried). **Saudi King's Cup 2025-26**: only the winner (Al-Hilal) and runner-up (Al-Kholood) are printed on the list of champions; no final page found; staged with year certainty. **Copa Uruguay 2026**: 404; the 2025 edition (final 29 Oct 2025) is staged. The J1 2026 play-off legs have no printed dates, venues, scorers or XIs; the Emperor's Cup, state-championship and Copa Uruguay pages print no XIs.
- Source conflicts noted in the events: Copa Uruguay final goal minute of Eric Remedi (62 es, 84 en); Machida stadium capacity (15,489 vs 10,328); Auckland City titles (14 vs 13) and colours; RS Berkane rename year; Berkane and Kiwitea capacities.
- Clubs with no staged id and no record added: Pouso Alegre (Mineiro semi-finalist) and Al-Kholood (Saudi King's Cup finalist); not fetched for lack of time.
- Egyptian relegation play-off table: goals for and against do not balance on the page text (406 v 491), so the table is staged without goals.
- All pages were read to the first 100,000 characters unless a note says otherwise.

## Unsure
- Group B/E/F/H lineup blocks were printed under the other team's heading; assignment is by the printed manager and noted in each event. Group F Fluminense v Ulsan: the first XI block (Fábio, Guga, Thiago Silva...) had no manager, so it is not attributed.
- Real Madrid v Dortmund scorers are listed without team labels on the season page; sides are by club of the named men.

## Next
1. Paris Saint-Germain v Bayern Munich (quarter-final) and Fluminense v Chelsea (semi-final) from the Club World Cup knockout page by a different route (the Bayern season page from character 100,000; the Fluminense 2025 season page).
2. Copa de la Liga / Copa Venezuela / Copa Ecuador 2026, Chile and Bolivia 2026 first stages under their es titles (try `Campeonato_Nacional_2026` variants), the King's Cup 2025-26 final and the quarter-finals of the state championships.
3. People for the Club World Cup XIs staged here, then club records for Pouso Alegre and Al-Kholood.

## Fold (R-337, 2026-12-03)
- `incoming/R-337/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
