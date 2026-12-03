# R-274: Soviet and Yugoslav football before 1992

Validated: `python tools/data/staging.py validate --incoming R-274` -> 0 errors. Every page read through the fetch tool (a small model's read of each en.wikipedia page); numbers as printed. Tables checked in code (W+D+L = games, 2W+D = points, order, wins = losses, goals for = against); differences are listed in each event's notes.

## Already staged before this batch (not redone)
Soviet Top League 1936-50, 1954-82, 1991 and Yugoslav First League 1923-40 (one event), 1947-50, 1955-82, 1990-91; Soviet Cup 1936 and 1937-50 finals; Yugoslav Cup 1947-50 finals; the 1975 (Dynamo Kyiv), 1981 (Dinamo Tbilisi, XIs re-read here and identical) and 1986 (Dynamo Kyiv) Cup Winners' Cup finals with XIs. Clubs already staged: Dinamo Tbilisi, Dinamo Minsk, Dynamo Kyiv, Shakhtar, Dnipro, Chornomorets, Metalist, Karpaty, Zorya Luhansk, Budućnost, Hajduk, Rijeka, Osijek, Red Star, Partizan, Vojvodina etc.

## Done (30 events, 15 clubs en + es, 12 grounds)
- Soviet Top League tables 1951, 1952 (13 games, 14 clubs), 1953 (goal ratio) and 1983-1990 (1990: 13 clubs, Žalgiris withdrew, annulled) with champions, relegations, top scorers, season dates 1984-90 (1983, 1951-53 not printed). Soviet Top League is now complete 1936-91 except 1941-44 (cancelled, staged) .
- Yugoslav First League tables 1951, 1952-53, 1953-54, 1982-83 to 1989-90 and 1991-92 (Croatia/Slovenia gone, Bosnian clubs withdrawing, Željezničar 17 games; PKW/PKL shoot-out system 1988-91); 1952 as the three final-round groups the page prints (preliminary groups not read). Yugoslav First League is now complete 1946-47 to 1991-92.
- Soviet Cup finals 1951 to 1991-92 (3 events) and Yugoslav Cup finals 1951 to 1991-92 (3 events) as printed, with the missing values named.
- Clubs: Ararat Yerevan, Neftchi Baku, Torpedo Kutaisi, Žalgiris Vilnius, Pakhtakor Tashkent (1979 air disaster, as printed: 178 dead, 17 Pakhtakor), Kairat, Sarajevo, Željezničar, Velež Mostar, Vardar, Borac Banja Luka, Sloboda Tuzla, Radnički Niš, Olimpija Ljubljana (1945), Zimbru/Nistru Chișinău. Country slugs armenia, azerbaijan, lithuania, uzbekistan, kazakhstan, bosnia-and-herzegovina, north-macedonia, slovenia, moldova were accepted by the validator.
- Table differences left as printed: 1983-87 and 1988 points below 2W+D equal the draw-limit deductions the pages print (except Dynamo Kyiv 1984 -3, unexplained); 1988-89 Čelik 17 points vs 23 by 2W+D (unexplained); 1991-92 goals for 717 vs against 720 (withdrawn clubs' results).
- Disputed Yugoslav titles kept as the pages print them: 1985-86 (Partizan per the infobox, Red Star awarded then reversed), 1986-87 (Partizan, Vardar's six-point-deduction title overturned; the Vardar page says UEFA recognised Vardar).

## Gaps
- Soviet Cup: winners 1939 and 1947 and runners-up 1937, 1950, 1975, 1985-86, 1988-89 not printed (page text 100,000 of 115,601 characters read; dates and venues not printed). Yugoslav Cup scores marked with asterisks (extra time) and the 1986-87 shoot-out score not printed in full.
- Yugoslav 1952 preliminary groups; Soviet 1990 last 6,825 characters; Yugoslav champions' dates 1951-54 (not printed, season end used).
- Club pages: first 100,000 characters only (150k-300k pages). No colours for Ararat, Pakhtakor, Torpedo Kutaisi, Sloboda; Soviet-era grounds not printed for Neftchi and Ararat (Hrazdan stadium staged without capacity); Vardar's National Arena (33,011/36,011, modern) not staged; Zimbru Stadium (2006) not staged; no coordinates; capacities are today's.
- Not staged (no source read): Dinamo Vinkovci, Čelik Zenica, Priština, Sutjeska Nikšić, Rad, Radnički Belgrade, Spartak Subotica, Proleter Zrenjanin/Osijek, Pelister, Zemun, Galenika, Iskra Bugojno, Napredak, Rotor Volgograd, Pamir Dushanbe, Daugava Riga, Spartak Tbilisi, Kuban, Tavria, Fakel, Guria Lanchkhuti, SKA Rostov, Zenit (exists), Dinamo Yerevan.
- Dinamo Tbilisi page facts for a later deepen (nothing written, core/staging record untouched): 1964 title after a playoff v Torpedo Moscow in Tashkent 4-1; Soviet Cup 1976 3-0 v Ararat (Kipiani, Kanteladze, Chelebadze), 1979 beat Dynamo Moscow; last Soviet league match 27 Oct 1989 v Dynamo Kyiv; Georgia refused the 1990 Soviet championship; stadium completed 12 Oct 1935 (23,000), reopened 27 Jul 1962, capacity 54,202 (infobox) / 54,549. Dinamo Minsk: 1982 title coach Eduard Malofeyev (1978-83); Dinamo Stadium 22,000 / 22,246; 1982 squad not printed.
- Dnipro (1983 and 1988 champions), Chornomorets, Metalist, Zorya (1972 title) club deepening and all squad/people work not done.

## Next
1. Soviet and Yugoslav champions' squads (Dnipro 1983/1988, Dinamo Minsk 1982, Zenit 1984, Partizan 1983/86/87, Sarajevo 1985, Vojvodina 1989) from club/season pages.
2. Remaining clubs listed above and Soviet Cup / Yugoslav Cup final pages (runners-up, venues, dates); Soviet First League champions.
3. Dinamo Tbilisi, Dinamo Minsk, Dnipro deepen from the facts listed; Soviet Union and Yugoslavia period countries (STAGING_SCHEMA_PROPOSALS section 8).

## Fold (R-274, 2026-12-02)
- `incoming/R-274/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 30 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
