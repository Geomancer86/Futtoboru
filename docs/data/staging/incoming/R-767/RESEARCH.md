# R-767: 1896-97 and 1897-98 short clubs (D67)

Branch ws/R-R-767. Method as R-731/R-724: Wikipedia API CirrusSearch regex over the infobox rows (`years = a-b ... clubs = [[Club`, a <= season start, b >= season end; single-year and open-ended rows not used) for each short club, `rvsection=0` of every hit; lead name and birth as printed; short vs long form not merged on name. Counted on a folded scratch copy with `pack_ready.season_report`.

Before -> after (sourced men; 11 needed). 1896-97: sheffield-wednesday 10 -> 17, bolton 8 -> 17, bury 9 -> 17, wolves 8 -> 17, sunderland 5 -> 19, newton-heath 10 -> 14, grimsby 6 -> 14, leicester-fosse 5 -> 8, royal-arsenal 7 -> 10, darwen 4 -> 9, walsall 10 -> 15, loughborough 4 -> 5, burton-swifts 5 -> 7, burton-wanderers 4 -> 5. Clubs under 11: 14 -> 6 (leicester-fosse, royal-arsenal, darwen, loughborough, burton-swifts, burton-wanderers among the batch's clubs).
1897-98: sunderland 5 -> 12, sheffield-wednesday 6 -> 13, notts-county 9 -> 15, bury 6 -> 19, royal-arsenal 5 -> 10, leicester-fosse 5 -> 10, gainsborough 8 -> 10, walsall 5 -> 12, grimsby 5 -> 13, burton-swifts 4 -> 9, lincoln 9 -> 10, darwen 3 -> 7, loughborough 2 -> 3. Clubs under 11: 13 -> 7.

New men 63 (unverified, Wikipedia article as source, England as the staged default nationality); men with no printed birth carry year 1865 as a placeholder. Existing staged ids reused only when exact name plus the printed birth (full date, or year plus club/page tie) tie them. One placeholder corrected (johnny-darroch-1865, Bury, born 1871-01-28; 2 rows).
Not done: Lincoln placeholders with no printed birth (James Cairns, Joe Simpson, Thomas Eyre, Archibald McFarlane, William Wilkinson) stay placeholders; same-man candidates not merged (e.g. walter-bull-notts-county-1865 / Walter Bull 1871-12-19; staged short forms vs new long forms).
Sites live: en.wikipedia.org API only. No other site used; the dead list was not touched.
