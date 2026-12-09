# R-168: Rest of the world 1950-58 (Mexico, USA, CCCF, CAF/Africa Cup of Nations, Egypt, AFC, Asian Games, Asian Cup, Japan, Israel, Turkey)

Validated: `python tools/data/staging.py validate --incoming R-168` -> 0 errors (4 warnings: two single-name men, two "not translated" keys).

## Counts
- events 110 (all `press`, news-only): Mexico 8 Primera Division tables 1950-51 to 1957-58 with the 1955-56 play-off and the 1954-55 promotion tournament, Copa Mexico finals (one aggregate); USA US Open Cup finals 1951-58 and ASL champions 1950-58 (aggregates); CCCF 1951 (table + 6 matches), CCCF 1953 (table + 21 matches), CCCF 1955/1957 and the NAFC/CONCACAF note; CAF founding (8 Feb 1957), South Africa's exclusion (one line), Africa Cup of Nations 1957 semi-final and final with squads as printed; Egyptian Premier League tables 1949-50, 1950-51, 1952-53, 1953-54, 1955-56, 1956-57, 1957-58 (two groups) plus a note for 1951-52 and 1954-55; Ghana league note; AFC founding (8 May 1954); Asian Games 1951 (7 matches), 1954 (16), 1958 (22); the 1956 Asian Cup (6 matches + table); Emperor's Cup 1951-58, Israeli champions 1949-58, Turkish championship 1950-51 and the Milli Lig founding (21 Feb 1959).
- clubs 6 (Atlas, Toluca, Marte, Tersana, Maccabi Tel Aviv, Hapoel Petah Tikva) with en + es histories; people 7 (Ad-Diba, Raafat Attia, Hanafy Bastan, Nahum Stelmach, Toshio Iwatani, Ramang, Pansanttom Venkatesh), births from Wikidata, en + es bios. Sung Nak-woon was already staged (reused, untouched). Grounds 0, squads 0.

## Checks done in code
- CCCF 1951 and 1953 and the 1956 Asian Cup: tables recomputed from the staged match scores, all rows agree.
- Mexican and Egyptian tables: W+D+L = P, points = 2W+D (3W+D for Egypt 1957-58, where the printed points fit three for a win), total GF = total GA. Page errors left as printed and named in the event: Mexico 1955-56 (GF 568 v GA 567); Egypt 1949-50 (Younan 10 points v 14, the page notes an unconfirmed 4-point deduction); Egypt 1955-56 (Al Masry 22 matches by W+D+L v 20 played and 20 points v 22; Olympic 16 points v 13; goals 328 v 319).

## Sources read (fetch tool; no bot check or refusal)
en.wikipedia: the 1950-51 to 1957-58 Mexican Primera Division seasons, Copa Mexico, List of U.S. Open Cup finals, American Soccer League (1933-1983), CCCF Championship, 1951 and 1953 CCCF Championships, NAFC Championship, 1957 Africa Cup of Nations and its squads page, Confederation of African Football, the Egyptian Premier League seasons 1948-49 to 1957-58 and the main page, Ghana Premier League, Asian Football Confederation, Football at the 1951, 1954 and 1958 Asian Games, 1956 AFC Asian Cup, Emperor's Cup, List of Israeli football champions, Turkish Football Championship, Super Lig, 1959 Turkish National League, and the club pages of Atlas, Toluca, Marte, Tampico Madero, Tersana, Maccabi Tel Aviv and Hapoel Petah Tikva. Wikidata SPARQL: one batch of 12 labels (under 1000 characters). The pages were read through the fetch tool's summary; everything with a check was checked in code.
Dead (404): 1957 NAFC Championship, List of Egyptian football champions, 1951-52 and 1954-55 Egyptian Premier League season pages, Zacatepec (football club). The Tampico Madero page covers only the 1982 club (nothing staged for the 1950s Tampico).

## Conflicts and unsure
- US Open Cup: the finals list prints two-match rows whose score columns could not be read reliably; only winners, runners-up and venues are staged (1958 score is clear).
- 1955-56 Mexican play-off 25 March 1956 (season page) v the Copa Mexico final 27 May 1956 (Toluca page): different matches, both staged.
- Marte: the page says dissolved "three years later" (1956) after the 1953 move, against a Primera Division stay to 1955 and the 1954-55 table's relegation.
- Egypt 1950-51: Al Ahly and Zamalek level on 25 points, page does not say how decided. The 1957-58 page lists Suez in group 1 and "El Suez" in group 2.
- Africa Cup of Nations page: infobox 7 goals v the text "2 goals scored in 7 matches"; the squads give no birth dates or clubs in several rows. Squads are staged inside the match events as printed, not as club squads; the pages print no XI for any match.
- Hanafy Bastan / Ad-Diba / Raafat Attia clubs come from the squads page; birth dates from Wikidata without a club check on his own article.
- Hapoel Petah Tikva: page says founded 1926, infobox 1934 (staged 1934). Atlas relegation season not printed (the 1953-54 table has Atlas last).
- Hong Kong, Curacao: no country slug in core; Hong Kong left out of event scopes, Curacao scoped to `netherlands`. Republic of China is `taiwan`, Burma `myanmar`, Malaya `malaysia`, South Vietnam `vietnam`.
- Wikidata gave Mateo de la Tijera only a 2000 birth (a different man): not staged.

## Gaps
- No XIs anywhere (CCCF, Asian Games, Asian Cup, AFCON pages print none); the 1951 and 1953 CCCF squads articles and the 1951 Asian Games squads article were not read.
- Sub-year coverage thin: USFA/US Open Cup scores and dates, ASL tables, Mexican Segunda, Copa Mexico dates, Egypt Cup and Sultan Hussein Cup finals, Egypt runners-up in the lists, Emperor's Cup scores, Israeli State Cup finals, Turkish Federation Cup / amateur championship 1952-58, Ghana 1957. Clubs not staged: Zacatepec (404), Tampico, Guadalajara/Atlante/Leon already staged; Al Masry, Ismaily, Philadelphia Nationals, Harmarville Hurricanes, Keio BRB, Hapoel Tel Aviv. No grounds, coordinates or capacities for the 1950s (the pages give only current stadiums).

## Next
1. The CCCF 1951/1953 and 1951 Asian Games squads articles, the 1954 and 1958 Asian Games squads, and the AFCON 1959 and 1962 (UAR, Ethiopia) editions with the 1960 Olympics Africa/Asia context.
2. Egypt Cup and Sultan Hussein Cup finals 1950-58; Ismaily, Al Masry, Zamalek 1950s club pages (some Zamalek already staged); Hapoel Tel Aviv and the Israeli State Cup finals.
3. Asian Games and Asian Cup 1960s (1962 Jakarta, 1960 Asian Cup in Seoul) plus Wikidata births for the Asian Cup scorers (Choi Chung-min, Woo Sang-kwon, Chu Wing Wah).

## Fold (R-168, 2026-12-02)
- `incoming/R-168/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 110 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
