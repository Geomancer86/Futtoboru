# R-572 (PACK D, D56): new countries and competitions 1915-25

Branch `ws/R-R-572`, 2026-12-04. Fetch tool only; English and Spanish Wikipedia pages (national-team results pages, Olympic football 1920/1924, champion lists and season pages). Pages were read by a small summarising model, so every event is `unverified`. No dead site touched; web search not used. Staged events were listed per country by script before writing; a match is skipped when an event with the same effective date and the same pair of countries exists (6 skipped: SCS-Austria 1924, Estonia-Ireland 1924, three Finland matches with Austria/Hungary, Austria-Finland 1923).

## Staged: `era/events.json` (165 press events, no clubs, no people)
- Olympic football 1920 (9 matches missing before: first round Czechoslovakia-SCS, Norway-Great Britain, Netherlands-Luxembourg, France-Switzerland awarded 2-0, Sweden-Greece; quarter-finals Netherlands-Sweden, Czechoslovakia-Norway; semi Belgium-Netherlands; the Egypt-SCS match of 3 Sep) and 1924 (13 missing incl. replays: first/second round, quarter-finals, semi Switzerland-Sweden, bronze match and replay, Switzerland-Czechoslovakia and its replay). With the events already staged every 1920 and 1924 match is now dated.
- Internationals of new national sides (date, teams, score, venue and attendance as printed, no scorers or line-ups), counted as events whose scope names the country, Olympic matches and competition events included: Czechoslovakia 17, Yugoslavia/SCS 16 (scope serbia), Romania 18, Poland 19, Estonia 20, Latvia 10, Lithuania 7, Turkey 11, Bulgaria 4, Egypt 7, Japan 8 (Far Eastern Games 1917-25 vs China/Philippines), Finland 25 (1919-24 matches not yet staged).
- Competitions: USA National Challenge Cup finals 1914-15 to 1924-25 (11, season-level: the finals table prints no day); Yugoslav Championship 1923-25 (quarters and semi 1923 with days, 1924 final 12 Oct, 1925 final); Polish championship 1921/22/23/25 (and 1920 not played); Romanian championship 1914-15, 1915-16, 1919-20 to 1924-25 (8); Bulgarian State Championship founded 1924, 1925 champion; Greek regional championships 1920-25 and the 1923 play-off (6); Chile Santiago association 1916-25 (10); Peru Liga Peruana 1916-21 (6); Colombia Medellin FC 1918/1920 claims (2); Mexico Liga Mexicana 1915-16 to 1919-20 (5) and Liga Nacional 1920-22; Egypt Cup finals 1921-22 to 1924-25 (4).
- Scope slugs follow the staged ones: Czechoslovakia `czech-republic`, Kingdom of SCS `serbia` (`croatia` too on Yugoslav club events), Soviet Union `russia`, Great Britain `england`.

## Printed mismatches kept and noted
- Czechoslovakia page prints the semi-final v France on 29 Aug 1920; the Olympics page and the staged event 31 Aug (not re-staged). Czechoslovakia 4-1 Romania: Czechoslovakia page 31 Aug 1923 (under the 1924 heading), Romania page 31 Aug 1924 (used). SCS-Czechoslovakia 28 Jun 1922 attendance 6,000 v 8,000; Romania-SCS 1923 10,000 v 15,000; Estonia-Turkey 1924 5,500 v 4,800.
- Estonia v Poland 1923: Poland page 30 Sep, Estonia page 25 Sep, while Estonia v Finland is 30 Sep on two pages: staged at month certainty only.
- Egypt-SCS 3 Sep 1920: "exhibition" on the Olympics page, "consolation first round" on the Yugoslavia page (one event, both stated).
- Yugoslav 1923 final legs printed "30 September/1 October": year-level date.
- Chile: the dates beside table rows belong to the cited sources, not the tournaments; not used.

## Per country: found / staged / gaps
- Czechoslovakia: results page 1920-38 read; the page starts at the 1920 Olympic tie, so the side's first match before it (if any) is not printed here. Domestic Czechoslovak league 1925 already staged; no Czech/Bohemian cup or pre-1925 championship page read.
- Yugoslavia: results page 1920-41 read; Yugoslav championship 1923-25 staged; pre-1923 regional (Zagreb/Belgrade) championships not read.
- Romania: results and championship pages read; no final dates printed; the 1916-19 gap is war.
- Poland: results and champions list read; no final dates, scores or venues printed; 1926 onward out of range.
- Estonia, Latvia, Lithuania: results pages read; domestic championships (Estonia 1921, Lithuania 1922) already staged; no dated finals.
- Turkey: results page 1923-60 read; Istanbul league already staged to 1923; no Turkish domestic competition after 1923 read.
- Egypt: no results page exists (red link); Egypt matches come from Olympic, Lithuania and Austria pages. Egypt Cup finals have no dates.
- Japan: results page covers only the Far Eastern Games before 1925; the page prints no attendances; the opponents' other matches are staged by China/Philippines only here.
- USA: the National Challenge Cup finals table prints no day; the US men's national team results page title was not found (404 on three titles), so the 1916 Sweden/Norway matches stay the only US internationals 1915-24 (plus Olympic/Poland/Ireland already staged). ASL staged earlier.
- Mexico: league 1922-25 not on the page (merged into Primera Fuerza, staged); Mexico national team results page not found (404).
- Peru 1922-25: the list shows no championship (organisation disputes), not staged. Colombia: nothing dated before 1948 printed. Greece: no Greek national side page read (Greece's first match, the 1920 Olympics, staged). Bulgaria: first official match 21 May 1924 already staged via Austria; Soviet Union results page not found (404).
- South American Championships 1916-25: every match already staged before this batch (checked by script); nothing added.
- Club ids: none linked or created (no page ties name, town and era to staged records; the pages are tables).

## Next
1. Scorers and line-ups for the 1920/1924 Olympic matches from the official reports (not read), and club ids for the champions staged here (Chinezul Timisoara, SK Jugoslavija, Gradjanski, Pogon Lwow, Cracovia, Bethlehem Steel, Fall River Rovers, Magallanes...).
2. Pages in the country's language (cs/pl/sr/ro/tr/ja Wikipedia, RSSSF) for dated finals and cups: Polish 1921-25 final dates, Romanian finals, Czech/Czechoslovak cups, Turkish and Egyptian national-team lists, the US national team 1916-25 results, Chile Copa Chile/Copa Republica.
3. Mexico national team and Latin American sides' other friendlies 1915-25 (Chile, Peru, Bolivia, Colombia, Venezuela) once a results page title is found.

## Fold (R-572, 2026-12-04)
- `incoming/R-572/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 165 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
