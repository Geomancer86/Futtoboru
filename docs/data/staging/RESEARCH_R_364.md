# R-364: 2025-26 international tournaments outside the World Cup (news-only press events)

Validated with `python tools/data/staging.py validate --incoming R-364`.

## Sources read (fetch tool only, no bot check met)
en.wikipedia pages, each read through the fetch tool (a small model summarises each window, so every figure is unverified; long pages were read in 100,000-character windows):
- AFCON 2025: "2025 Africa Cup of Nations" (windows 0, 100,000, 200,000 and two later windows that only reached the goalscorers list), "... Group A" to "... Group F" (XIs, cards, substitutions), "... knockout stage" (windows 0, 100,000, 190,000), "... final".
- Arab Cup 2025: "2025 FIFA Arab Cup" (windows 0 and 100,000), "... Group A", "... Group B", "... Group C" (first 100,000 characters), "... Group D", "... knockout stage" (windows 0 and 90,000), "... final".
- Nations League Finals: "2025 UEFA Nations League Finals" (first 100,000 characters).
- Asian Cup qualification: "2027 AFC Asian Cup qualification - third round" (windows 0, 95,000, 170,000).
- Grounds: Adrar Stadium, Prince Moulay Abdellah Stadium, Moulay Hassan Stadium, Rabat Olympic Stadium, Al Medina Stadium, Ibn Batouta Stadium (Tangier Grand Stadium), MHPArena.
- Looked at and not staged: "2026 OFC Nations Cup" (404), "2026 AFC U-23 Asian Cup" (page exists, first window read: 20 group matches, held 6-24 Jan 2026 in Saudi Arabia, Japan beat China in the final; an age-group event, not staged).

## Counts (incoming/R-364)
- `era/events.json` 96 press events (newsOnly, confidence unverified):
  - AFCON 2025 (54): all 36 group matches (XIs by shirt number and name as printed, substitutions, cards, referees, crowds, scorers; Group A XIs are surnames only on the page), all 8 round of 16 matches, 4 quarter-finals, 2 semi-finals, the third-place play-off and the final, each with both XIs, substitutions, cards, managers, referees and attendance; the final also with every official, man of the match (Pape Gueye), statistics and the incidents; the final aftermath event (CAF Disciplinary Board 28 Jan 2026, CAF Appeal Board 17 Mar 2026, CAS 24 Nov 2026 as the final page prints them); one group-tables event (six tables, third-placed ranking, totals, venues).
  - Arab Cup 2025 (33): all 24 group matches, the 4 quarter-finals, 2 semi-finals, the abandoned third-place play-off (Saudi Arabia 0-0 UAE, declared a draw by FIFA, joint third) and the final (Jordan 2-3 Morocco after extra time), plus one awards, tables and venues event. Groups A, B, D and the knockout stage have XIs with shirt numbers, substitutions, cards, officials and man of the match; Group C XIs are names without numbers and without substitutions (the group page window ended inside the last match).
  - UEFA Nations League 2024-25 Finals (3): the two semi-finals and the third-place play-off with XIs by shirt number (the final was staged earlier in R-317).
  - 2027 Asian Cup qualification, third round (6): Groups A to F as group events with every match (date, kick-off with UTC offset, ground, attendance, referee, scorers) and the final tables.
- `grounds.json` 7 new: Adrar Stadium, Prince Moulay Abdellah Stadium, Moulay El Hassan Stadium, Rabat Olympic Stadium, Al Medina Stadium, Tangier Grand Stadium, MHPArena (coordinates only where the page printed them: Rabat Olympic Stadium's were not).
- No people records, no squads.

## Already staged, skipped
- CONCACAF Gold Cup 2025: all 31 matches and the four group tables were already in era/events.json (R-319); not re-staged. No third-place match is part of the format as staged.
- UEFA Nations League 2024-25 final (Portugal v Spain): R-317.
- Venues already staged and reused by name: Stade Mohammed V (Casablanca, `stade-mohammed-v-casablanca`), Marrakesh Stadium, Fez Stadium (`fez-stadium-maghreb`), Allianz Arena, and the six Arab Cup grounds (Lusail, Al Bayt, Stadium 974, Ahmad bin Ali, Education City, Khalifa International).

## Gaps and conflicts (said exactly)
- AFCON 2025 awards (Best XI, player of the tournament), the discipline table and the final ranking were not readable: the main page's windows ended inside the goalscorers list. The group matches have no man of the match, assistants or VAR names on the group pages; only the final's officials are printed in full.
- Several AFCON group pages print team headings out of line with the XI lists; the readings attributed XIs by goalkeeper and manager. Group F is affected in every match; treat those XIs as unverified attributions. Group D match 1 prints shirt 10 twice for DR Congo (as printed). The Group F Gabon v Mozambique reading noted a 76' substitution arrow beside Bouanga that conflicts with his starting place.
- The final: the details table lists Idrissa Gueye and Achraf Hakimi as captains but the post-match text says the trophy went to Senegal captain Kalidou Koulibaly; the page does not reconcile them. The page also prints the tournament winner as Senegal after the CAS ruling of 24 Nov 2026 (the CAF Appeal Board had awarded Morocco a 3-0 win on 17 Mar 2026).
- AFCON Cameroon v Gabon: the main page's reading did not print the date; the date 24 Dec 2025 (21:00) and the Adrar Stadium come from the Group F page.
- Arab Cup: Egypt v Kuwait scorer printed 'Afsha' on the main page and 'Mohamed Magdy' on the group page (group page staged; flagged in the event). Group C: Jordan v UAE and Egypt v Kuwait do not name the UAE or Egypt manager in the reading; UAE v Kuwait has no Kuwait XI (the window was cut off). The knockout page's reading listed the Algeria v UAE shoot-out takers for both sides (staged as printed).
- Nations League Finals: scorers of the Spain v France semi-final and of the third-place play-off are surnames only as the reading printed them; the page prints Germany as a first-time finalist and host (as read, unverified).
- Asian Cup qualifying: Group C's final table came from an earlier window than the last six matches; Group A, E tables print W-D-L that do not all match the match lines (staged as printed, flagged); Malaysia's two matches (v Nepal, v Vietnam) were overturned to 0-3 defeats by the AFC on 17 March 2026 (footnote as printed). Nepal v Laos (31 Mar 2026) is in the text but Group F's 'qualified' column is only marked for the winner.
- Country scopes: only countries that exist as game slugs are listed in `scope.countries` (teams with no country record, such as Hong Kong, Chinese Taipei, Timor-Leste or Bahrain if missing, are named in the text only).

## Unmatched XI men (no people records created, per the brief)
Every XI man of the AFCON, Arab Cup and Nations League events is named in the event text only. Reuse of the 2026 World Cup squad men (R-330, `seasons/2026/squads.json`) is the natural match for a later people pass: AFCON squads overlap strongly with the 2026 World Cup squads of Morocco, Senegal, Egypt, Algeria, Nigeria, Ivory Coast, Cameroon, DR Congo, Tunisia and South Africa (match by name and full birth date, check eras). Arab Cup men of Jordan, Iraq, Syria, Palestine, Oman, Bahrain, Kuwait, Sudan and Comoros are mostly new.

## Next (ideas)
1. R-364B: AFCON 2025 squads (the squads section) and the awards, plus the Africa Cup of Nations qualification as group events; the Arab Cup squads and its qualifying matches.
2. Grounds for the Asian Cup qualifying venues and the Arab Cup venue opening years (not read here), and club records for the AFCON, Arab Cup and Asian Cup men through R-330's matching.
3. Women's and age-group events of 2025-26 (the 2026 AFC U-23 Asian Cup page exists; the 2025 AFC Women's Asian Cup, Africa Women's Cup of Nations 2024) if the producer wants them.

## Fold (R-364, 2026-12-03)
- `incoming/R-364/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 96 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
