# R-228: Rest of the world 1990-94

Validated: `python tools/data/staging.py validate --incoming R-228` -> 0 errors.

## Counts
- events 200 (all `press`, news-only):
  - 1992 Barcelona Olympic football: all 32 matches plus a final-standings event (4 group tables recomputed from the staged scores); the gold-medal match carries both XIs, substitutes and managers.
  - Japan: JSL Division 1 1990-91 and 1991-92 tables; J.League founding (1 Nov 1991 as the infobox prints, 1992 in the text), the first matchday note, Suntory and NICOS Series tables with the annual table and top scorers, both Suntory Championship legs, awards; Emperor's Cup finals 1990-94; the 1992 AFC Asian Cup (all 16 matches, tables, standings).
  - Africa: AFCON 1992 (20 matches + standings) and 1994 (20 matches + standings); African Champions Cup, Cup Winners' Cup and CAF Cup finals 1991-94 (legs).
  - Mexico Primera 1990-91 to 1993-94: group tables, finals (dates and scorers where printed), the 1993-94 liguilla.
  - USA: APSL 1991-94 tables, playoffs, finals; MLS founded (17 Dec 1993 as the page's infobox prints); U.S. Open Cup finals 1991-94.
  - CONCACAF Gold Cup 1991 (16 matches, the third-place XIs) and 1993 (16 matches), with standings.
  - Asian Club Championship 1990-91 to 1993-94 semi-finals, third place, finals; Turkish 1.Lig and Israeli Liga Leumit tables 1990-91 to 1993-94.
- clubs 29 (en + es histories): Esteghlal, Al-Hilal (Saudi Arabia), PAS Tehran, Thai Farmers Bank, Oman Club, Club Africain, Wydad AC, Esperance de Tunis, Power Dynamos, six J.League founders (Kashima, Shimizu, Gamba, Flugels, Sanfrecce, Nagoya), APSL clubs (Colorado Foxes, Montreal Impact, Vancouver 86ers, Los Angeles Salsa, Seattle Sounders), Tecos, Santos Laguna, Shooting Stars, Stella d'Adjame, Bendel Insurance, DC Motema Pembe, Kocaelispor, Sariyer, Samsunspor. Reused: `nissan-fc` (Marinos), `yomiuri-fc` (Verdy), `liaoning-fc`, `puebla-fc`, `atlante-mexico-city`, `club-leon`, `zamalek-sc`, `al-ahly`, `asante-kotoko-sc`.
- people 52: the 40 men of the Spain and Poland Olympic squads (births and clubs from the squads page; Spain's squad includes both final XIs), plus Jean Harbor, Alon Mizrahi, Tanju Colak, Aykut Kocaman, Kazuyoshi Miura (Wikidata birth, club list holds a club a page places him at); Ramon Diaz reused (`ramon-diaz-1959`); seven placeholders (Yekini, Zague, Galindo, Hermosillo, Alcindo, Paulinho, Paul Wright) where no qualifying club row exists.

## Checks done in code
- Olympic, Asian Cup, AFCON, Gold Cup group tables recomputed from the staged scores (2 points a win; 3 for AFCON 1994): every printed table agrees in points and goals.
- Mexico 1990-94: W+D+L = 38, 2W+D = Pts for every row; total GF = GA in each season (964, 931, 1010, 1029).
- JSL, Turkey, Israel: W+D+L = P, 3W+D = Pts, GF = GA for every season (all rows pass). J.League stages: W+L = 18 and GF = GA (259, 273). APSL: W+L = GP and the normal/extra/shoot-out splits add up for every row; 1991 conferences do not balance (GF 271, GA 268, quoted as printed).

## Sources read (fetch tool)
en.wikipedia pages (1992 Olympics main + squads, 1992 Asian Cup, AFCON 1992/1994, African Cup of Champions Clubs/Cup Winners' Cup/CAF Cup season pages, Mexican Primera season pages, Gold Cup 1991/1993, APSL 1991-94, MLS, U.S. Open Cup finals list, Asian Club Championship 1990-91 to 1993-94, 1.Lig and Liga Leumit 1990-94, JSL 1990-91/1991-92, J.League, 1993 J.League, Suntory Championship, Emperor's Cup) and ja.wikipedia (1993 J.League, Emperor's Cup list); query.wikidata.org SPARQL (two batches under 2000 characters). No bot checks. 404: `1990-91_1._Lig` (the page is `1.Lig`).

## Conflicts and unsure
- The fetch tool returns a model's read of each page; scorers, dates and venues may carry small misreads.
- Olympic final: the page's line-up blocks are unlabelled and were assigned by player names; Spain's XI lists "Toni" (13), the squads page's Toni Jimenez.
- 1993 J.League first match (Verdy Kawasaki v Yokohama Marinos, 15 May 1993, 59,626 at the National Stadium): the English page's header and listing disagree (1-1 and 1-2), so the score is not staged. The stage tables come from the Japanese page (the English tables were beyond the fetch window).
- J.League founding date: infobox 1 November 1991, text 1992. MLS: infobox 17 December 1993 (incorporated 1995).
- AFCON 1992 final shoot-out lists Baffoe twice in the Ghana sequence; 1992 semi-final Cameroon-Ivory Coast penalties printed "1-3". Gold Cup 1991 final shoot-out lists eight kicks for each side (five Honduras misses and four US misses) and is not reconcilable. The 1991 third-place line-up headers are mismatched on the page and were assigned by names.
- 1993-94 Mexico semi-final Santos Laguna v Toluca: the page's label (1-2 aggregate) disagrees with the leg scores.
- 1994 African Champions Cup final second leg lists four scorer names for three Esperance goals.
- Emperor's Cup: the English 1990 page prints the shoot-out 3-4 with Nissan first; the Japanese list gives Matsushita 4-3. Dates not printed (staged with season certainty, 1 January of the next year, "traditionally" as the page says).
- Africa/US finals without printed dates use a placeholder date with year or season certainty. Martinique is staged under `france`; Zaire as `democratic-republic-of-the-congo`.
- Mexico 1990-93 liguilla quarter/semi-finals are garbled on the pages and not staged;
## Gaps
- Not staged: JSL Cup, Asian Cup Winners' Cup, Turkish Cup and Israeli State Cup finals, the Spain/Poland match-level squads for the group games, XIs of every match except the Olympic final and the 1991 Gold Cup third-place game, births for the 1992 Asian Cup, AFCON and Gold Cup squads, coordinates and capacities (the J.League 1993 clubs' stadium capacities appear only in club notes), US Open Cup scorers and dates, 1994 APSL regular-season matches.
- Wikidata births only for six men (club check); all others are placeholders or from squads pages.

## Next
1. J.League 1993 first-season match results and XIs (Japanese page match listing beyond the fetch window); Emperor's Cup finals with dates.
2. AFC Asian Cup 1992, AFCON 1992/1994 and Gold Cup squads pages for births (squads pages), then Wikidata for the finalists' men.
3. Turkish Cup, Israeli State Cup, Asian Cup Winners' Cup 1990-94, Mexico Copa and liguilla legs from a Spanish or RSSSF page.

## Fold (R-228, 2026-12-02)
- `incoming/R-228/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 200 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 51 new, 0 identical, 1 differing, 0 squads unioned
- `text/en/history.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `albert-ferrer-1970` differs from the top-level record (top-level kept, sources/notes merged)
