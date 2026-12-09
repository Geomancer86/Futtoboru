# R-240: club gap fill 2 (R-237 list first, then R-233's missing list)

Validated: `python tools/data/staging.py validate --incoming R-240`. No new matches or people.

## Method
- Each name on both missing lists was re-checked by normalised name, fullName, id and aliases against staged `clubs.json` and core `clubs.json`. R-233's list was rebuilt from the notes of `people.json` (men whose 1990/1994 note prints a club and who sit in no row of that season); the men and strings are in the squads rows.
- Club pages: English Wikipedia through the fetch tool (a small model summarises each page, so every record is a page summary; a fetched 404 = no record). Records print only what the page printed: founded year, ground and capacity as printed, no coordinates, no opening year unless printed. Country slugs are the core `countries.json` slugs (Czechoslovak clubs `czech-republic` / `slovakia` by present location, Soviet and Yugoslav clubs `belarus` / `montenegro`, per STAGING_SCHEMA_PROPOSALS section 8).
- Squad rows add only men already in `people.json` who were in no row of that season; no man was moved.

## Counts (incoming/R-240)
- clubs 74 new (en + es histories for all, pt for Beira-Mar and Farense), grounds 66 new.
- `seasons/1990/squads.json`: 37 rows, 43 men; `seasons/1994/squads.json`: 28 rows, 30 men.
- R-237 list: 19 of the 20 new (Urawa, Cerezo, Kashiwa, Vissel, Kyoto, Avispa, Consadole, JEF, Bellmare, Verdy, Toros Neza, Pachuca, Celaya, Morelia, Veracruz, Suwon, Persepolis, Al-Nassr, Dalian); Ilhwa is the staged `seongnam-fc` (name Ilhwa Chunma).
- Used staged ids, no second id: `as-cannes` (the 1990 man is Johnny Ekstrom, Cannes printed with France; the club page is the French league club), `olympic-club-alexandria` (its page's external link is "Official El-Olympi site" and the ca/de/cs interlanguage titles are "El-Olympi"; the page itself never prints the name), `fc-liegeois` (RFC Liege's page: FC Liegeois 1895, RFC Liege by the 1950s; staged record cites that page), `go-ahead-deventer` (Go Ahead Eagles page), `guabira`, and the new `cd-veracruz` for both "Veracruz" strings.

## Unsure
- `al-shabab-al-arabi-dubai`: the 1990 squads page prints "Al Shabab" with UAE; matched by country and the page's 1989-90 league title, not by an explicit link. `al-shaab-csc` likewise ("Al Shaab", UAE, the Sharjah club).
- `la-roche-vendee-football` (La Roche VF page: the present club, founded 1947) and `fc-brasov-1936` (a page covering three clubs; Marian Ivan's page prints "FC Brasov (1936)" for 1991-94): the page does not say they are the 1990 / 1994 squads' club exactly.
- `baltimore-blast`: the page prints the original Blast 1980-92 and a present club founded 1992; infobox and lead disagree on the founding year.
- `portland-timbers-wsl` is the 1985-90 F.C. Portland, not the NASL club `portland-timbers-nasl`.
- `msv-duisburg` (Rachid Azzouzi's page prints MSV Duisburg 1989-95) and `cp-merida` (Iliyan Kiryakov's page prints CP Merida 1993-94) were matched through the men's pages; "Mulhouse" via Georgi Georgiev's page ("French club FC Mulhouse"). `yokohama-f-marinos` is the Nissan club (the Flugels stay `yokohama-flugels`).
- Conflicts inside pages are in the notes (Vitkovice, Baník and the Mestsky stadion; Pirin 1922 vs 2008; Trier 1905 vs 1948; Kortrijk 1901 vs 1971; Persepolis 1963 vs 1967; Suwon and others).

## Gaps: names with no record (list)
- Not clubs (no record): "United States Soccer Federation" (11 men, 1994), "Unattached" (2), "club not visible in the read" (1); college teams Virginia Cavaliers, UCLA Bruins, Wake Forest Demon Deacons, Konkuk University, Korea University, Kyung Hee University (not clubs; their pages were not read).
- Club page not found or empty (fetch 404 or a disambiguation, not retried): Olympic Mvolye (2 men, 1994), Prevoyance Yaounde (1), CO Casablanca (Club Olympique de Casablanca, 404; Racing de Casablanca is another club), Municipal Puntarenas (404 under two titles; 1 man), Al Khaleej Club (UAE; the page read lists three clubs of that name with no facts; 3 men, 1990).
- Printed without a country, not inferred: "Al-Ahli" (1994, 1 man).
- Clubs still without a record: 6 names (Olympic Mvolye, Prevoyance Yaounde, CO Casablanca, Municipal Puntarenas, Al Khaleej Club, Al-Ahli; 9 men). Not clubs: 6 college teams, the USSF, Unattached and the unreadable entry (20 men). All 29 men stay without a row.

## Next
1. Spanish/French/Cameroonian and Gulf-club pages by other sources (es/fr Wikipedia) for Olympic Mvolye, Prevoyance, CO Casablanca, Municipal Puntarenas, Al Khaleej Club; Al-Ahli (Saudi) once a page prints the country.
2. Grounds: coordinates and opening years for the 66 grounds; the Mestsky stadion / Bazaly question for Banik Ostrava.
3. 1990/1994 squads: men with no printed club (R-233 next 2).
