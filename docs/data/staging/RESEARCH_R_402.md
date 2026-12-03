# R-402: global club-gap scan, events 2010-2025 outside Europe and South America (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. en.wikipedia pages read through the fetch tool's small summariser (first 100,000 characters of long pages), so every figure is a page summary and every record is `unverified`. Page titles were taken from link targets on the events' own source pages (league season tables of the J.League, K League, Chinese Super League, Saudi Pro League, A-League, Liga MX, Kazakhstan Premier League, CAF Champions League 2012, Club World Cup 2010 and 2014), never guessed. No new matches or people. Country = where the club is based; every club has a game slug (Saudi Arabia is `saudi-arabia`, which `countries.json` files under continent `africa`; the scan counts it as target region, which it is).

## Name check (1)
Script (`.scratch`, not committed; a generalisation of `tools/data/remaining_clubs.py`): the 1,668 staged events dated 2010-01-01 to 2025-12-31 whose `scope.countries` holds at least one country of Asia, Africa, North America or Oceania (core `countries.json` continents). Club strings parsed from the `notes` text with six patterns (table rows `pos Club W-D-L`, `Club n pts`, `Club P W D L`, scores `A n-n B` also after extra time, `champions / runners-up / relegated / promoted X`, `X won / beat / lost / finished ...`); then stripped: national-team names (core country names, their single words, and old names), months, round and table words, rank numbers, dates, stat tails, "Group B" tails. Matched accent-insensitively (ASCII folding) against id, name, fullName and nameHistory of staging + core `clubs.json`, core `aliases.json` clubs, `proposed/dedupe.json` drops, `incoming/*/clubs.json` and the pushed `ws/R-R-401` branch (`ws/R-R-403` was not pushed yet).
Result: 858 raw strings, 233 without an id; after reading the pages: **47 club records written**, about 85 names mapped to staged ids (below), and the rest are fragments of national teams or European/South American clubs that appear in mixed-scope events (Real Madrid, Palmeiras, Riga ...). Events listed as "printed as" are distinct events whose notes contain the name; they are not summed across variants. The parser reads English note text, so a club printed only inside prose is not counted.

## Ranked list: names with no id before this batch, most events first (all now written)
1. atletico-san-luis (16 events; printed as Atlético San Luis)
2. daegu-fc (14 events; printed as Daegu FC)
3. sagan-tosu (13 events; printed as Sagan Tosu)
4. vegalta-sendai (13 events; printed as Vegalta Sendai)
5. shenzhen-fc (10 events; printed as Shenzhen Ruby, Shenzhen P, Shenzhen )
6. chongqing-liangjiang-athletic (8 events; printed as Chongqing Dangdai Lifan, Chongqing Lifan, Chongqing Liangjiang)
7. damac-fc (8 events; printed as Damac)
8. gyeongnam-fc (8 events; printed as Gyeongnam FC)
9. omiya-ardija (8 events; printed as Omiya Ardija, Ōmiya Ardija)
10. western-united-fc (8 events; printed as Western United)
11. suwon-fc (7 events; printed as Suwon FC)
12. beijing-chengfeng (6 events; printed as Guizhou Renhe, Beijing Renhe, Shaanxi Chanba)
13. cangzhou-mighty-lions (6 events; printed as Cangzhou Mighty Lions, Shijiazhuang Ever Bright)
14. macarthur-fc (6 events; printed as Macarthur FC)
15. shanghai-shenxin (6 events; printed as Shanghai Shenxin, Nanchang Hengyuan)
16. ventforet-kofu (6 events; printed as Ventforet Kofu)
17. al-batin-fc (4 events; printed as Al-Batin)
18. al-faisaly-harmah (4 events; printed as Al-Faisaly)
19. al-hazem-fc (4 events; printed as Al-Hazem)
20. meizhou-hakka (4 events; printed as Meizhou Hakka)
21. montedio-yamagata (4 events; printed as Montedio Yamagata)
22. oita-trinita (4 events; printed as Oita Trinita)
23. wuhan-yangtze-river (4 events; printed as Wuhan Zall, Wuhan Yangtze River)
24. yokohama-fc (4 events; printed as Yokohama FC)
25. dorados-de-sinaloa (3 events; printed as Sinaloa)
26. guizhou-fc (3 events; printed as Guizhou Hengfeng, Guizhou Moutai)
27. al-adalah-fc (2 events; printed as Al-Adalah)
28. al-okhdood-club (2 events; printed as Al-Okhdood)
29. al-riyadh-sc (2 events; printed as Al-Riyadh)
30. chengdu-tiancheng (2 events; printed as Chengdu Blades)
31. leones-negros-udeg (2 events; printed as U. de G)
32. matsumoto-yamaga (2 events; printed as Matsumoto Yamaga)
33. nantong-zhiyun (2 events; printed as Nantong Zhiyun)
34. north-queensland-fury (2 events; printed as North Queensland Fury)
35. tokushima-vortis (2 events; printed as Tokushima Vortis)
36. yanbian-funde (2 events; printed as Yanbian Funde)
37. al-orobah-fc (1 events; printed as Al-Orobah)
38. fagiano-okayama (1 events; printed as Fagiano Okayama)
39. hekari-united (1 events; printed as Hekari)
40. indios-de-ciudad-juarez (1 events; printed as Ciudad Juárez)
41. moghreb-tetouan (1 events; printed as Moghreb Tétouan)
42. ohod-club (1 events; printed as Ohod)
43. sc-sagamihara (1 events; printed as SC Sagamihara)
44. shaoxing-keqiao-yuejia (1 events; printed as Harbin Yiteng)
45. sunshine-stars-fc (1 events; printed as Sunshine Stars)
46. v-varen-nagasaki (1 events; printed as V-Varen Nagasaki)
47. fc-turan (1 events; printed as Turan)

## Names mapped to staged ids (no new record; read from the link targets or the staged nameHistory)
- Tijuana = `xolos-de-tijuana`; UNAM and Pumas = `pumas-unam`; UANL = `tigres-uanl`; Juárez = `fc-juarez` (not Ciudad Juárez, below); Chiapas = `jaguares-de-chiapas`; Morelia / Monarcas Morelia = `atletico-morelia`; Estudiantes Tecos = `tecos-uag`; BUAP = `lobos-buap`; Los Angeles Galaxy = `la-galaxy`; Houston Dynamo FC = `houston-dynamo`; Chicago Fire FC = `chicago-fire-mls`; Columbus Crew SC = `columbus-crew`; CF Montréal = `montreal-impact-apsl` (R-306 note).
- Ulsan Hyundai / Ulsan HD = `ulsan-hyundai-horang-i`; Nagoya Grampus = `nagoya-grampus-eight`; Sangju / Gwangju Sangmu = `gimcheon-sangmu`; Seongnam Ilhwa Chunma = `seongnam-fc`; Jeju SK = `jeju-united`.
- Chinese Super League names that the season tables link to staged pages: Guangzhou Evergrande (Taobao) = `guangzhou-fc`; Guangzhou R&F = `guangzhou-city-fc`; Shandong Luneng (Taishan) = `shandong-taishan`; Shanghai SIPG and Shanghai Dongya (2013-14 tables link Shanghai Port F.C.) = `shanghai-port`; Shanghai Greenland Shenhua = `shanghai-shenhua`; Hebei China Fortune = `hebei-fc`; Jiangsu Sainty / Guoxin-Sainty / Suning = `jiangsu-fc`; Tianjin TEDA = `tianjin-jinmen-tiger`; Tianjin Quanjian = `tianjin-tianhai-fc`; Liaoning Whowin = `liaoning-fc`; Dalian Aerbin / Yifang / Pro = `dalian-professional-fc`; Beijing Sinobo Guoan = `beijing-guoan`; Hangzhou Greentown = `zhejiang-professional-fc`; Qingdao Jonoon = `qingdao-hainiu`.
- Melbourne Heart = `melbourne-city-fc` (the 2010-11 A-League page links Melbourne Heart FC and Melbourne City FC for the same club); Elimai / Yelimay = `fc-yelimay`; Jenis = `fc-zhenis` (the page link FC Jenis); Al-Tai = `al-taee-fc`; Espérance ST = `esperance-de-tunis`; ES Sétif = `entente-de-setif`; Raja Casablanca = `raja-ca`; Wydad Casablanca = `wydad-ac`; Vita Club = `as-vita-club`; Mazembe = `tp-mazembe`; Sfaxien = `cs-sfaxien`.
- Shenzhen (2019, 2023 tables) and Shenzhen Ruby (2010-11) = the new `shenzhen-fc`, not `shenzhen-peng-city` (the 2017 club, ex Sichuan Jiuniu). Wuhan Zall = `wuhan-yangtze-river` (the page prints Wuhan Zall 2012-2020), not `wuhan-three-towns`. Nanchang Hengyuan = `shanghai-shenxin`. Shaanxi Chanba, Guizhou Renhe, Beijing Renhe = `beijing-chengfeng`. Harbin Yiteng = `shaoxing-keqiao-yuejia`. Shijiazhuang Ever Bright = `cangzhou-mighty-lions`. Chongqing (Dangdai) Lifan = `chongqing-liangjiang-athletic`. Chengdu Blades = `chengdu-tiancheng`. Guizhou Hengfeng (Zhicheng) = `guizhou-fc`. North Queensland Fury = Northern Fury (one page). Sinaloa = `dorados-de-sinaloa`. U. de G. = `leones-negros-udeg`. Ciudad Juárez (2010) = `indios-de-ciudad-juarez`, a different club from `fc-juarez` (2015).
- Kept apart on purpose: Al-Faisaly (Harmah, Saudi) v `al-faisaly-amman` (the page says so); Atlético San Luis (2013, Veracruz franchise) v `san-luis-de-potosi` (the page calls it essentially a resurrection of San Luis Fútbol Club but descended from the Veracruz franchise; unsure pair, no link between the pages); Guizhou FC v `beijing-chengfeng` (the page prints a Guizhou Renhe Moutai name only for the latter; a 2012 event note's "Guizhou Moutai" is the latter); Shenzhen v Peng City; Turan (Kazakhstan) v `turan-tovuz-pfk` (Azerbaijan).
- Not a club or not the target region: Bayern Munich, Palmeiras, Porto, Riga, Tukums (Europe or South America in mixed-scope events); Caicos Islands, Turks, U.S. Virgin Islands, Gibraltar (national teams); AEST (a time zone); EDT de (a fragment); Western (fragment of Western United). Changsha Ginde: the 2010 CSL page's club table links Guangzhou City F.C. but its results table links Changsha_Ginde; no page was read for it, so no alias is written (unsure).

## Counts
`python tools/data/staging.py validate --incoming R-402`: 0 errors.
- `clubs.json` 47 new, `grounds.json` 45 new (capacities as printed; `opened` only where the page prints an opening year: Yurtec Stadium Sendai 1997, JFE Harenokuni Stadium 2003, Peace Stadium Nagasaki 2024, Estadio Libertad Financiera 1999; no coordinates), `text/en/history.json` and `text/es/history.json` 47 each. No `proposed/` files.
- Grounds already staged and reused (no new record): `estadio-jalisco-guadalajara` (Leones Negros UdeG), `estadio-olimpico-benito-juarez` (Indios de Ciudad Juárez, opened October 1980, capacity 19,765 v 23,500).
- Not staged although printed: Damac Club Stadium, Khamis Mushait (capacity 5,000, the club's second ground).

## Unsure and doubts
- Conflicting figures kept as printed in notes: Vegalta capacity 19,694 v 19,134; Shanghai Shenxin / Western United / Macarthur capacities (17,500 v 20,000); Omiya 1968 v 1969 founding; V-Varen 2004 v 1985; Hekari/Chengdu/Beijing Chengfeng names; Macarthur 2018 name (South West United v South West Sydney); Meizhou names (club statement v CFA records); Cangzhou, Guizhou and Wuhan dissolution dates.
- Western United: the fetched page prints events of August 2026 (licence terminated, club defunct); recorded as printed. Meizhou Hakka: the infobox lists a 2026 relegation. Daegu, Suwon FC and Yokohama FC pages print 2025-26 events.
- Pages read only to 100,000 characters carry that remark where honours might lie after the cut-off (Montedio Yamagata honours not printed; Omiya J2 title year not printed).
- Saudi pages print no name changes except Al-Riyadh (Ahli Al-Riyadh 1953, later Al-Yamama, years not printed), so no `nameHistory` beyond that.

## Names left (no record)
None of the 233 strings is left with a club page unread except: Changsha Ginde (unsure), and the national-team and European/South American strings above. Lower-ranked one-event names below the parser's patterns (clubs named only in prose, line-ups or scorers text) were not looked for.

## Next
1. R-402B: scan the 2010-2025 events whose scope is Europe or South America for names the parser misses in prose (line-ups, scorers), and for CONCACAF / AFC / CAF cup events outside the league pages (Gold Cup clubs, AFC Champions League qualifiers).
2. Coordinates for the 45 grounds (no page printed them in the read part).
3. Pairs for a PM decision: Atlético San Luis v `san-luis-de-potosi`; Changsha Ginde v `guangzhou-city-fc`; `shenzhen-fc` as a new id v the 2019-2023 Shenzhen of `shenzhen-peng-city` (kept apart: the Peng City page says it was founded as Sichuan Jiuniu in 2017).

## Fold (R-402, 2026-12-03)
- `incoming/R-402/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 46 new, 0 identical, 1 differing, 0 squads unioned
- `grounds.json`: 45 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 46 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 46 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `leones-negros-udeg` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `leones-negros-udeg` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `leones-negros-udeg` differs (the longer text kept, sources unioned)
