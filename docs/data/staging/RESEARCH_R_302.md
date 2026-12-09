# R-302: Rest of the world 2014-18 (partial)

Every page read through the fetch tool (en.wikipedia.org only; a small model summarised each page, long pages read with offsets). Skipped by brief: 2018 World Cup qualifiers/matches, South American national-team matches, Turkey, Russia. Model: Sonnet 5.5, about 100 minutes.

## Done (205 events, 25 new people; known men reused)
- Rio 2016 Olympic men's football: all 32 matches (24 group, 4 QF, 2 SF, bronze, gold Brazil 1-1 Germany a.e.t., 5-4 on penalties with the shoot-out takers as printed), group tables and medals; Brazil and Germany squads with births and 2016 clubs as printed.
- AFCON 2015 (Equatorial Guinea) and 2017 (Gabon), AFC Asian Cup 2015, Gold Cups 2015 and 2017: every match with scorers, venue, attendance and referee where printed, plus group tables.
- AFC Champions League finals 2015-2018 (both legs, both XIs, subs, cards, managers).
- MLS 2015-18 conference tables (points checked in code) and the MLS Cups 2015-2018 with both XIs, subs, cards, managers (MLS 2014 table and Cup already staged by R-293).
- Israeli Premier League 2014-15 to 2017-18 tables and champions (Maccabi Tel Aviv; Hapoel Be'er Sheva x3), deductions as printed; table rows whose printed points differ from 3xW+D are named in the event note.

## Gaps
- Rio 2016 final XIs, substitutions and cards: not printed on the en tournament page (es page cut off before the final); squads staged instead.
- AFCON, Asian Cup and Gold Cup finals: line-ups and cards not printed in the sections read. AFCON 2017: scorer lists are not labelled by team on the page for most matches (staged in printed order). Gold Cup 2017 Honduras-French Guiana 3-0 was awarded (no scorers).
- Countries not in the scope list (French Guiana, Martinique, Curaçao) are named in the notes but left out of `scope.countries`.
- MLS 2015 playoff bracket figures are printed without leg labels (not staged); other MLS playoff dates not printed. MLS Cup 2015, 2017, 2018 XI headings misaligned/missing on the page; assigned by managers and match text.
- Israel 2014-15 and 2015-16 championship/relegation round tables only partly read (cut off); 2017-18 regular-season table not read.
- Not reached: CAF Champions League 2015-18 finals (the season pages are cut off before the knockouts; the separate final articles were not fetched), CONCACAF Champions League 2014-18, Liga MX 2014-15 to 2017-18, J.League, K League, Chinese Super League, A-League 2014-15 to 2017-18 grand finals, Israel 2010-11 to 2013-14, club pages en + es for new clubs, Wikidata births for the finals' men.

## Unsure
- Men reused by name + birth year with an existing id are not verified to be the same man.

## Next
1. CAF CL finals 2015-18 from the separate final articles; CONCACAF CL 2014-15 to 2017-18; Liga MX Apertura/Clausura 2014-15 to 2017-18 with finals.
2. J.League, K League, CSL 2014-18 tables; A-League 2014-15 to 2017-18 with grand finals; Israel 2010-14.
3. Wikidata births for the AFC CL / MLS Cup men; club pages en + es (Jeonbuk, Al-Ain, Urawa, Kashima, Guangzhou Evergrande, Atlanta United, Hapoel Be'er Sheva).

## Fold (R-302, 2026-12-03)
- `incoming/R-302/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 205 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 25 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
