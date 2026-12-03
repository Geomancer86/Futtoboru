# R-303: national cup finals 2014-15 to 2017-18, remainder (lane, 2026-12-03)

Fetch tool only (en.wikipedia.org; no bot check or refusal met). Dedicated final pages ("2016 KNVB Cup Final", "2017 Taca de Portugal Final", "2016 Russian Cup Final", Belgian Cup finals, "2016 Norwegian Football Cup Final") and season pages read with `offset` (the tool returns 100,000-character windows, so a final near the end of a 200,000-character page needs offset about total minus 80,000). Pages are summarised by a small model, so every figure is `unverified`; text on pages treated as data.

## Counts (incoming/R-303/era/events.json): 51 events, all `press`, news-only, effects empty
Finals staged, one event per final (all are single matches; none two-legged):
- Netherlands 2016, 2017, 2018; Portugal 2016, 2017, 2018; Belgium 2016, 2017, 2018; Russia 2016, 2017, 2018 (+2015)
- Greece 2016, 2017, 2018 (+2015); Turkey 2016, 2017, 2018 (+2015); Ukraine 2016, 2017, 2018 (+2015); Czech Republic 2016, 2017, 2018
- Slovakia 2016, 2017, 2018 (+2015); Croatia 2016, 2017, 2018; Serbia 2016, 2017, 2018; Romania 2016, 2017, 2018
- Hungary 2016, 2017, 2018; Bulgaria 2016, 2017, 2018; Cyprus 2016, 2017, 2018; Norway 2016.
Together with R-300 every national cup final of the 15 countries from 2014-15 to 2017-18 is now staged except Sweden (see gaps).

## Page defects and ambiguities left as printed
- Line-ups: the XI blocks on many final pages carry club headings that do not match the players or managers (KNVB 2017 and 2018, Taca 2016, Russia 2017, Belgium 2016 and 2018). XIs are staged only where the summary tied them to a club by manager and printed scorers (Netherlands 2016, Portugal 2018, Russia 2016, Belgium 2017, Cyprus 2017, Norway 2016); elsewhere the note says why none is staged. No XI was filled from inference.
- Scorers without club labels (kept as printed, not assigned): Greece 2018, Ukraine 2016 and 2018, Czech 2018, Slovakia 2015 and 2018, Serbia 2016 and 2018, Romania 2016 and 2017 and 2018, Hungary 2017 and 2018.
- Shoot-outs printed as two unlabelled lists with the winner not named: Slovakia 2015 (printed 3-2), Ukraine 2015, Romania 2016 (printed 4-5), Bulgaria 2018 (printed 4-2), Turkey 2017 (Konyaspor 4-1 is printed).
- Slovakia 2017-18: printed as after extra time but the printed goal minutes (25, 48, 58, 60) show no extra-time goal; left as printed.
- Cyprus 2016-17: the page prints a Vinicius in both XIs; the scorer's club follows the score line.
- Russia 2017: page carries an accuracy-dispute banner; the 108' substitution suggests extra time but the page does not say so.
- Attendance not printed: Turkey 2017 and 2018.

## Gaps
- Sweden (Svenska Cupen) not retried (English season pages 404 in earlier lanes).
- Half-time scores mostly not printed on the pages.

## Club records (part 2): 9 clubs, 9 grounds, en + es histories
Winners of the staged 2014-18 finals and champions (R-300 tables) were checked by name, id and alias against staged and core clubs; most already had ids (APOEL = `apoel-nicosia`, Ferencvaros, Trencin's rivals, Slovan, Red Star, Spartak Trnava, CFR Cluj, Steaua, Ludogorets and so on). Added from club pages read (en.wikipedia.org): `apollon-limassol`, `aek-larnaca`, `as-trencin`, `astra-giurgiu`, `viitorul-constanta`, `fc-voluntari`, `fc-tosno`, `cd-aves`, `akhisarspor`, each with its ground. `apollon-smyrnis` (Greece) is a different club. Founded year left out where the page conflicts (Trencin 1990/1992, Tosno 2008/2013); capacities with two printed figures are noted in the ground description (first figure staged). Colours/founders only where printed.

## Not done
- Champions and cup winners 2010-14 of the 15 countries: not checked (no pages read for those seasons); champions of 2014-18 whose R-300 note did not print the winner in the first row (Poland 2016-17 and 2017-18, Denmark and Serbia are covered by existing ids) were not individually verified; Piast Gliwice, Opava, Javor, Mladost Lucani, Podbrezova (finalists/runners-up, not winners) skipped.
- Sweden Svenska Cupen finals.

## Next
1. Champions and cup winners 2010-14 of these countries from the league and cup season pages; Svenska Cupen from a readable source.
2. 2014-15 to 2017-18 cup finals for Scotland, Wales, Ireland, Israel, Belarus, Poland second tier are out of scope; consider Greek/Turkish/Russian league champions' grounds.

## Fold (R-303, 2026-12-03)
- `incoming/R-303/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 51 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
