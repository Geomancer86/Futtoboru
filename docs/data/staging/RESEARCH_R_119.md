# R-119 research: England 1932-33 to 1934-35 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-119`: 0 errors (72 new warnings, the usual no-position / squad-size kinds). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (League season pages 1932-33, 1933-34, 1934-35; FA Cup final pages 1933-35; FA Charity Shield pages 1927-35; Arsenal 1932-33, 1933-34, 1934-35 season pages; Herbert Chapman; Aldershot F.C.; Newport County) and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool: births by exact en label + club in P54, country for sport P1532, birthplace P19). No curl. Dead sites untouched. 404: the George Allison article (url tried `George_Allison_(football_manager)`), so no birth/appointment date for him.

## Counts
- era/events.json 27: 12 champion events (First, Second, Third North, Third South for the three seasons), each with the FULL table; all 12 checked in code (22 rows, W+D+L = 42, 2W+D = points, goals for = goals against, wins = losses, points descending) before the file was written; 3 FA Cup finals 1933-35 with both XIs, routes, scorers, numbered shirts (1933), Swift fainting (1934); 9 Charity Shield events 1927-35 with scores, scorers, venues, attendances and the line-ups the pages give; Chapman's death (6 Jan 1934); George Allison full-time manager (summer 1934, season-level date); Newport County back in the League (1932).
- people.json 37 new (36 with a Wikidata birth, 1 placeholder: Portsmouth's Billy Smith `billy-smith-1865-3`). Reused: dixie-dean-1907, jimmy-dunn-1900, tommy-johnson-1901, sam-cowan-1901, jock-gilfillan-1898, alec-mackie-1903, jimmy-nichol-1903, david-thackeray-1865 and jack-weddle-1865 (placeholders, 1929 Portsmouth), jack-smith-1898, joe-nibloe-1903, and the 1931 West Bromwich Albion men.
- seasons squads: 1932-33 Everton, Manchester City (as `ardwick`, 10 of 11); 1933-34 Manchester City, Portsmouth; 1934-35 Sheffield Wednesday, West Bromwich Albion. All XIs only (marked), all with `ground`.
- clubs.json 1 (Aldershot), grounds.json 1 (Recreation Ground, no coordinates/capacity read).

## Flags
- 1933 final: the page lists City's XI as shirts 12-22 including "Jimmy McMullan" (13). The staged `jimmy-mcmullan-1895` left City in 1929, so this is almost certainly a page error (Jimmy McLuckie is the 1934 Shield inside-right); not linked, City's 1933 squad has 10 men. Everton's list sits under City's heading: assigned by the text (shirts 1-11, Dean captain).
- 1934 final: headings mismatched, assigned by the players. Rutherford's goal 28 or 26 (the page says both).
- 1935 final: headings misplaced; managers (Billy Walker for Wednesday) ambiguous on the page.
- Charity Shield 1929 was Professionals v Amateurs at The Den, not League v Cup winners. 1933 attendance 20,000 vs 40,000 on the page; 1933 and 1932 pages name only two scorers for three goals; headings swapped on 1931, 1932, 1933, 1935 pages (1935 lists not copied). The 1935 Shield is outside 1932-35 but in the 1927-35 request. The Shield has no competition id in core, so those events carry country scope only.
- Arsenal season pages 1932-35 have no squad tables (nor does Arsenal 1932-33 list signings): no Arsenal squads; Arsenal men appear only in Shield line-ups as text.
- Arsenal's 1933 clinch date (22 April 1933, 3-1 at Chelsea) is from the season page; other title dates are month only. 1934-35 Second Division table is unsourced on its page; parts of the 1933-34 Second and Third tables are marked citation-needed.
- Newport County and Aldershot: the League season page summary said both "joined"; Aldershot is new (replacing Thames, already staged in R-116), Newport was re-admitted after missing 1931-32. No election date or vote count is on any page read.
- Wikidata: Fred Tilson has two birth statements (19 April 1903 and 1904): 1903 used. Surtees (1 July), Rimmer (2 Jan) possibly year-only. Nationality by Wikidata country for sport where printed (Cresswell, Britton, Brook, Swift, Worrall, Easson, Sagar, Busby, Murphy, Rutherford, Brown), otherwise by birthplace (Scottish: Thomson, Stein, Herd, Sharp; Ireland: Cook).

## Gaps
- Squads (full seasons): none found for Arsenal, Everton, City, Portsmouth, Wednesday, West Brom 1932-35 from a source read; club-heritage sites not tried.
- Not sourced: Football League AGM dates and votes 1932-35; Wembley coordinates; capacities and rents of the Recreation Ground; Allison's birth and appointment date; Third Division top scorers' birth records.

## Next batch ideas
1. England 1935-36 to 1937-38: Arsenal's 1936 Cup (Allison), Sunderland 1936-37, Charity Shield 1936-38, Aldershot and the Third Division tables.
2. Full-season squads for Arsenal 1932-35, Everton 1932-33, Manchester City 1933-34 from club-heritage pages or Wikipedia player-season pages.
3. Wembley internationals 1932-35 (England v Italy "Battle of Highbury", 14 Nov 1934).

## Fold (R-119, 2026-12-02)
- `incoming/R-119/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 27 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 37 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932-33/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933-34/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934-35/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
