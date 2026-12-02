# R-159: Central Europe 1950-54 (West Germany, DDR-Oberliga, Saarland, Austria, Switzerland)

Validated: `python tools/data/staging.py validate --incoming R-159` -> 0 errors.
Counts: clubs 3 (Preußen Münster, Rot-Weiss Essen, Alemannia Aachen, with en + es histories), people 143 (129 with Wikidata births, 14 placeholders at 1865; 46 men reused), events 54, squads 12 (XIs of the four German finals and the 1953 DFB-Pokal final, Rapid champion squads 1950-51 and 1953-54), one proposed correction (XIs added to the existing Switzerland v West Germany 1950 event).

Events: 4 German finals (1951 to 1954, both XIs) + 4 Oberliga-champions events (Nord, Süd, Südwest, West, Berlin); the DFB-Pokal final 1953 (Rot-Weiss Essen); 5 DDR-Oberliga champions 1949-50 to 1953-54 with full tables; Saarland FIFA line (12 June 1950) and the Saarland league champion 1951-52; 4 Staatsliga A champions with full tables; 23 Austria internationals with both XIs; 4 Nationalliga A champions with full tables; 5 Swiss Cup finals (1953 final and replay); 3 West Germany v Switzerland matches (1951, 1952, 1954).

## Sources
de.wikipedia: Deutsche Fußballmeisterschaft 1950/51 to 1953/54 (finals, XIs, coaches, referees, Oberliga champions), DFB-Pokal 1952/53, DDR-Fußball-Oberliga 1949/50 to 1953/54, Österreichische Fußballmeisterschaft 1950/51 to 1953/54, Schweizer Fussballmeisterschaft 1950/51 to 1953/54, Schweizer Cup (Fussball, Männer) 1950/51 to 1953/54 and the overview, Amateurliga Saarland 1951/52, Ehrenliga Saarland, Saarländische Fußballnationalmannschaft, Liste der Länderspiele der Schweizer Fussballnationalmannschaft. en.wikipedia: Saarland national football team (FIFA date), SC Preußen Münster, Rot-Weiss Essen, Alemannia Aachen. austriasoccer.at: `data/lsp/l1950_59.html` (list of Austria internationals 1950-59) and 23 match pages `data/spiele/<year>/...` (XIs with clubs, goals with minutes, crowd, referee, coaches). fussballdaten.de: `freundschaftsspiele/<year>/<home>-<away>/aufstellung/` for the four West Germany v Switzerland matches (no venue, referee or attendance). Wikidata SPARQL (query.wikidata.org, fetch tool, exact label @de, footballer occupation, birth 1896-1935; seven queries, each under 2000 characters, Q id in each man's sources).

## Checked in code
Every league table (DDR 5, Staatsliga 4, Nationalliga A 4) was keyed from the page, then checked before writing: W+D+L = games, 2W+D = points, goals for = goals against over the league, printed goal difference where the page has one (Austria 1951-52 and 1952-53, Switzerland all four), points for + against = 2 x games (DDR). The goals-against column of these pages prints a stray trailing zero (069:270 for 69-27); the check settled it, and the DDR season goal totals (668, 1,178, 1,233, 885) match the totals printed in the page texts. The Saarland table (Amateurliga 1951-52) does not balance as printed (goals for 761, against 752): at least one printed figure is wrong; staged as printed and noted.

## Conflicts and unsure
- Saarland: the page "Ehrenliga Saarland" says the Ehrenliga was the top division from 1948 to 1951 and continued in 1951-52 as the Amateurliga Saarland (third tier), so no Ehrenliga champion exists for 1951-52; the Amateurliga champion (Sportfreunde Saarbrücken) is staged with the explanation. The 1950-51 Ehrenliga champion is printed there as "1. FC Saarbrücken II". 1. FC Saarbrücken (staged as `fv-saarbruecken`) played the Oberliga Südwest in 1951-52, won it and lost the final. FIFA membership date 12 June 1950 is from en.wikipedia only; de.wikipedia gives no date. Neutral wording used ("autonomous", no view on status).
- Austria 1950-51: the page does not list the relegated clubs; the text implies places 11-13. 1951-52: the last-placed club is "Favoritner SK Blau-Weiß" in the table, "FC Blau-Weiß Wien" in the text.
- Austria 1954-10-03 (v Yugoslavia): the page prints twelve Yugoslav names (Herceg after Bobek, Mitic marked 76'); XI as listed. Austria v Norway 30 May 1954: the Norwegian starting XI is inferred (13 names less 2 substitutes) and the two coaches are not tied to a side. Several pages print a symbol after a name (captain, unexplained) and no positions; XIs are paired by printed row, not position. Substitutes' replaced men are not printed.
- Switzerland v West Germany 9 Nov 1952: fussballdaten.de prints only four Swiss names; XI incomplete. 1951-04-15: Swiss substitution lines are contradictory (Friedländer on at 82', Ballaman "not used").
- Wikidata: two items for "Hans Krämer" and "Werner Müller" (not told apart), "Erich Müller" not found; items printing two days keep the year (Karl Adam, Karl Koller, Richard Herrmann, Waldemar Philippi, Theodor Puff, Georges Stuber); Rudolf Röckl / Rückl is one man (Wikidata label Röckl); Rapid's `Josef Musil` born 1920 matched by label only.
- Reused ids: Lukas (Harry) Aurednik, Oliver (printed Olivier) Eggimann, Willi (printed Willy) Steffen, Fritz and Ottmar Walter, Werner Kohlmeyer, Werner Liebrich, Karl Decker, Max Morlock, Jakob Streitle, Karl Barufka and others found by exact name.

## Skipped (other lanes)
Every 1954 World Cup match; Austria's qualifiers v Portugal (27 Sep and 29 Nov 1953, page label "WM-Qualifikation Gruppe 5 1954"), Saarland's 1954 qualifiers; all matches v England, Scotland, Ireland, Wales, Italy and Spain (Austria 1950-04-02 Italy, 1950-12-13 and 1951-05-27 Scotland, 1951-11-28 and 1952-05-25 England, 1952-05-07 and 1953-03-25 Ireland, 1954-05-09 Wales; Switzerland v Scotland 1950, Wales 1951, Spain 1951, Italy 1951-52, England 1952).

## Gaps (source ceiling)
- Swiss internationals with XIs are only those v Austria (2) and v West Germany (4): no page that fetched prints XIs for the other 1950-54 Swiss friendlies (v Yugoslavia 1950 and 1951, Netherlands, Sweden, France, Turkey, Hungary, Czechoslovakia, Belgium, Denmark, Uruguay). The de.wikipedia list prints date, venue, opponent and score only.
- Oberliga tables (Nord, Süd, Südwest, West, Berlin) and the final-round groups; DDR clubs have no club records (events only); DFB-Pokal 1952-53 earlier rounds; West Germany internationals 1950-54 against the non-excluded opponents (Turkey, Luxembourg, Norway...).
- Staatsliga relegation details and Swiss 1951-52 to 1953-54 top scorers (pages silent); Swiss Cup XIs by surname only (no first names printed, no men staged); the champion squads of Austria Wien 1952-53 (page prints none); Nationalliga A coaches.
- 14 placeholders at 1865: Bruno Messarosch, Dieter Pflug, Erich Müller, Fernando Riva, Friedrich Zwazl, Fritz Cejka, Günther Baumann, Hans Krämer, Leopold Eineder, Rainer Hinesser, Robert Kaffka, Theodor Brinek, Werner Müller, Willy Neukom (no Wikidata item with the exact label, or two).
- Opponents' men (Hungary, Yugoslavia, Denmark, Belgium, France, Portugal, Norway, Sweden) are in the event notes only, not staged as people.

## Next
1. West Germany internationals 1950-54 v the non-excluded opponents (fussballdaten.de) and the Oberliga Süd/West/Nord/Südwest/Berlin tables 1950-54.
2. Austria's XIs v Hungary and Yugoslavia as men and squads (Hungary 1950-54 per-match XIs), and the Swiss 1950-54 friendlies from a page that prints XIs.
3. First names for the Swiss Cup XIs and Nationalliga A champion squads (Lausanne 1951, Grasshoppers 1952, Basel 1953, La Chaux-de-Fonds 1954).

## Fold (R-159, 2026-12-02)
- `incoming/R-159/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 54 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 143 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1950-51/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1951-52/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952-53/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953-54/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
