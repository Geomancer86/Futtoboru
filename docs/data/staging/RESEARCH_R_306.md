# R-306: Rest of the world 2010-18 follow-up (partial)

Every page read through the fetch tool (en.wikipedia.org; es.wikipedia.org for two Liga MX tournaments); a small model summarised each page, long pages read with offsets. Model: Sonnet 5.5. Skipped already staged: Liga MX 2010-14, J/K/CSL 2010-14, A-League 2010-14, Israel 2014-18, AFC CL finals, MLS.

## Done
- `era/events.json`: 48 events. Tables are code-checked (3 x W + D, less printed deductions; games played checked); the points that differ are named in the event note.
- CAF Champions League finals 2015-18, both legs each, from the dedicated final articles: scorers, attendance, referee, XIs/subs/cards/managers for 2015, 2017, 2018 (2016: line-ups not printed on the page, read twice).
- CONCACAF Champions League finals 2014-15 to 2017-18 (8 legs) from the dedicated "Finals" articles with XIs, scorers, attendance and referees; 2018 final includes the shoot-out takers; semi-final ties as printed for 2014-15, 2015-16, 2016-17.
- Liga MX Apertura/Clausura 2014-15 to 2017-18: 8 regular-season tables with the full liguilla (both legs, aggregates, champions); Clausura 2017 table has 17 of 18 rows, Apertura 2016 has 17 of 18 rows (see gaps).
- J1 League 2015-18 (2015 and 2016 with first/second stage tables and the Championship matches), K League Classic/1 2015-18 (with relegation play-offs), Chinese Super League 2015-18.
- A-League 2014-15 to 2017-18 ladders with the finals series and the four Grand Finals with XIs, subs and cards.
- Israeli Premier League 2010-11 to 2013-14: regular season and play-off tables (deductions as printed).
- Clubs without an id: `queretaro-fc`, `shanghai-port` (Shanghai SIPG), `jiangsu-fc` (Jiangsu Suning), `hapoel-ironi-kiryat-shmona`, plus 3 grounds (Pudong Football Stadium, Nanjing Olympic Sports Centre, Kiryat Shmona Municipal Stadium) and Saputo Stadium; en + es histories for all five. The 2015 CONCACAF finalist Montreal Impact is the staged `montreal-impact-apsl` (the CF Montréal page presents it as the same club): the record is extended (founded 1992, names, grounds, honours), no second id.

## Gaps
- Liga MX: Apertura 2016 table prints the Tigres UANL row (3rd) as all zeros, so it is not staged; Clausura 2017 table is cut off at Puebla (18th), not staged; es.wikipedia pages for both were cut off before the table. End dates of the regular season are printed only for Apertura 2014, Clausura 2015, Apertura 2017 (and 25 Dec 2016); the others are placed at the table's "updated to" date with dateCertainty season. Liguilla dates, venues and scorers are not printed on the season pages; Liga MX finals have no XIs.
- CAF 2016: no XIs; CAF 2018 aggregate (4-3) is the sum of the printed leg scores. CONCACAF 2014-15 final semi-final legs do not reconcile (4-4 aggregate vs 2-0, 2-4 as printed); 2016-17 semi-final leg scores differ between two reads of the page (staged as aggregate only for Dallas).
- CONCACAF 2016-17 final: the page's headings and manager lines disagree between the legs; blocks assigned by the men's clubs (noted in the events). 2018 CONCACAF semi-finals not read.
- J1 2015: the page does not label which Championship match was the semi-final and which the final. J1 2017/2018 last matchday and relegation play-off (2018) results not read. K League 2018 post-split Final A/B tables not printed. CSL deductions: none printed.
- A-League 2016-17 and 2017-18: regular-season end dates not printed (events placed at the first finals date); 2017 Grand Final goals are listed without a side (assigned by the XIs, said in the note).
- Israel: 2012-13 and 2013-14 end dates are the season end dates; 2013-14 bottom play-off partly read (8 rows from two partial reads, positions not printed); 2010-11 bottom/relegation tables not printed; playoff points in 2010-11 are halved carry-overs (page says so for the middle play-off).
- Not done: Wikidata births for the finals' men (no men added; XIs are in event notes only), MLS-style club pages for the champions already staged, es.wikipedia reads (histories are translations of the en facts).

## Unsure
- Montreal Impact id: reused `montreal-impact-apsl` for the MLS club; the record differs from the staged one (fold keeps the top-level record and unions sources; the PM may take the incoming version).
- Querétaro stadium capacity: club page 35,575, staged ground record 34,130 (left as is).

## Next
1. Wikidata births for the CAF/CONCACAF/A-League final XIs; XI squads as people records.
2. Liga MX Apertura 2016 and Clausura 2017 missing rows; Liga MX finals match details from the dedicated final articles.
3. CONCACAF 2018 semi-finals; remaining finalists/champions club pages (Gyeongnam, Jiangsu done; Hapoel Be'er Sheva, Shandong etc. already staged).

## Fold (R-306, 2026-12-03)
- `incoming/R-306/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 48 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 4 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 4 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `montreal-impact-apsl` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `montreal-impact-apsl` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `montreal-impact-apsl` differs (the longer text kept, sources unioned)
