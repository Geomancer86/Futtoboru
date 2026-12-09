# R-250: Europe 1994-2002 national cup finals + clubs (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-250`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. English Wikipedia season pages read through the fetch tool's small summariser, so every figure is `unverified`. A page that carried instructions inside its text was treated as data.

## Counts (incoming/R-250)
- `era/events.json` 137, all `press`, news-only, one per final (two-leg finals and replays are one event dated on the deciding match; the notes list both matches). Cup finals 1994-95 to 2001-02 for: Netherlands, Portugal, Belgium 1998-99 to 2001-02 (1994-98 staged by R-236); Greece, Turkey, Switzerland, Austria, Denmark, Norway, Czech Republic, Croatia, Romania, FR Yugoslavia (`serbia`), Hungary, Bulgaria, Russia, Ukraine, Poland 1994-95 to 2001-02 (8 each); Sweden 5 of 8.
- XIs where the page printed them: Austria 2002 (GAK-Sturm), Russia 1995 to 2001 (7 finals), Ukraine 1998, Netherlands 1999 (Ajax-Fortuna Sittard, line-up blocks printed under swapped headings, assigned by the scorer). Everywhere else the pages print no line-ups or managers.
- `clubs.json` 26 new, `grounds.json` 18 new, `text/en/history.json` and `text/es/history.json` 26 each.
- Clubs: Halmstads BK, Hammarby IF, Herfolge BK, FK Obilic, RTS Widzew Lodz, LKS Lodz, FC Slovan Liberec, Shakhtar Donetsk (`ukraine`), FC Spartak Vladikavkaz (Spartak-Alania/Alania, one id), NK Zagreb, FC Tirol Innsbruck (1993; a different club from the staged `fc-swarovski-tirol`), Zenit, Rotor Volgograd, FC Utrecht, NEC, Fortuna Sittard, Campomaiorense, SC Braga, KVC Westerlo, Panionios, Ionikos, Genclerbirligi, Yverdon-Sport, Grazer AK, LASK, SV Ried. Champions of Sweden, Denmark, Serbia, Poland (2), Czech Republic, Ukraine, Russia, Croatia, Austria first; then cup winners and runners-up. No coordinates; grounds with capacity (and opening where printed) only; where a page names only the present ground the notes say so.

## Gaps and doubts
- Sweden 1998-99, 1999-2000 and 2001-02 finals: the English pages 404 (and sv.wikipedia titles tried); the list page only names AIK-IFK Goteborg, Orgryte-AIK and Djurgarden-AIK with no date or score, so not staged. Greece 1999-2000 to 2001-02, Austria 1998-99 to 2000-01: the summariser read only the first 100,000 characters, so scorers, venues and referees are missing (partial events say so). Greece 2001-02: date and winners only, no score.
- Poland: no season pages; the list page prints no dates, so the eight events carry a year-certainty placeholder date (30 June) and the leg order of the two-leg finals is the printed order of the scores.
- Ukraine 1995-96: no date printed (year placeholder). Russia 1999-2000: the lead says 1-0 after extra time, the match box 3-2 (staged as the match box). Croatia 1999-2000: the Final text says Zagreb won 2-1 on aggregate against the infobox (Hajduk). Austria 1996-97: three scorers against a 1-2 score.
- Clubs not yet written: about 330 distinct name strings of R-246's table events have no staged or core id (369 strings, roughly 35 of them spelling variants of ids that exist or that this batch added). Matched by name or alias to an existing id (no new record): Austria Wien `fk-austria-wien`, Rapid Wien `sk-rapid-wien`, Porto `futebol-clube-do-porto`, Sporting CP `sporting-clube-de-portugal`, Legia `legia-warszawa`, Polonia `polonia-warszawa`, Ferencvaros `ferencvarosi-tc`, MTK `mtk-budapest`, Grasshopper `grasshopper-club-zurich`, Zurich `fc-zuerich`, Xamax `neuchatel-xamax`, Lillestrom `lillestrom-sk`, Tromso `tromso-il`, Litex/Lovech `pfc-litex-lovech`, OFK Beograd `ofk-belgrade`, Buducnost `fk-buducnost-podgorica` (country montenegro), Croatia Zagreb `dinamo-zagreb` (R-245), Dukla `dukla-prague`. `fc-swarovski-tirol` is the pre-1992 club; the 1993 club is the new `fc-tirol-innsbruck`.
- Not staged though the name looks alike: Den Bosch (FC Den Bosch of 1965 is not the staged BVV), NK Zagreb vs Dinamo, Lyngby FC.

## Not done (time)
Club pages for the other cup winners and finalists: Dnipro, CSKA Kyiv, Karpaty, Kryvbas, Nyva Vinnytsia, Lommel, Odd, Molde, Viking, Brann, Bodo/Glimt, Valerenga, Stabaek, Stroemsgodset, Bryne, Anzhi, Gloria Bistrita, Rocar, Vojvodina, Napredak, Sartid, Debrecen, Kispest Honved, BVSC, Vac, Tatabanya, Haladas, Botev Plovdiv, Neftochimic, Velbazhd, Hradec Kralove, Jablonec, Drnovice, Sigma Olomouc, Varteks, Cibalia, Amica Wronki, GKS Katowice, GKS Belchatow, Ikast, Viborg, AB, then the league tables' other clubs.

## Next
1. Club records for the finalists above (about 45) with en + es histories.
2. Sweden 1999, 2000, 2002 finals from a readable source; the cut-off Greece and Austria final sections (offset reads).
3. The other table clubs (about 280), a country at a time, starting with the champions' countries.

## Sources (fetch tool)
en.wikipedia season cup pages and club pages (URLs in each record's `sources`).

## Fold (R-250, 2026-12-02)
- `incoming/R-250/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 137 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 16 new, 0 identical, 2 differing, 0 squads unioned
- `text/en/history.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - grounds.json: `orjans-vall-halmstad` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `merkur-arena-graz` differs from the top-level record (top-level kept, sources/notes merged)
