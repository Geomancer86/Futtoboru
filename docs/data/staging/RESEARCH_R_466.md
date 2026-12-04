# R-466 research: cup-final line-ups 1889-93 (lane, 2026-12-03)

`proposed/cup_final_lineups_1888-93.json` (shape of `international_caps_1888-93.json`): 24 matches, 382 rows (286 player, 6 captain, 78 scorer, 12 referee). No new people.

## Matches covered
- FA Cup finals 1889, 1890, 1891, 1892, 1893: both XIs, scorers, referee (Wikipedia "<year> FA Cup final"). Minutes printed for 1889, 1890, 1893 only. Umpires printed on no page.
- Scottish Cup finals: 1889 (void 2 Feb + replay 9 Feb, same XIs), 1890 (15 Feb draw + 22 Feb replay, same XIs), 1891, 1892 (replay 9 Apr XIs), 1893 (void 25 Feb + replay 11 Mar, McFarlane for Robertson).
- Welsh Cup finals 1889-93 and Irish Cup finals 1889-93 (1890 also the drawn first match): result, scorers (surnames as printed), referee where printed. **No XI is printed by any fetched page**: all 11 matches carry `missingXI: ["both sides"]`.
- Welsh/Irish people: scorer rows only, `personId: null` (surnames; never matched by surname). `gordon-highlanders` and `ymca` have no club record: `clubId` null, `clubAsPrinted` kept.

## Missing XIs and not found
- Welsh Cup 1889-93 and Irish Cup 1889-93 XIs (Wikipedia season pages and the list print none; Welsh Soccer Archive pages `welsh-cup/the-finals` and `year-by-year` fetched as navigation only, no match data; Wikipedia pages for 1889-90, 1891-92, 1892-93 Welsh Cup do not exist (404)). Welsh Newspapers Online is dead. Not tried (budget): NI football blogs, londonhearts has no Irish/Welsh cup finals.
- Void first Scottish final 12 Mar 1892 (Celtic 1-0, Campbell 60'): no XI on the page.
- FA Cup semi-finals 1889-93: Wikipedia season pages print dates, venues and scores only; no scorers or XIs (not extracted into rows; dates seen: 1889 Preston 1-0 WBA 16 Mar Bramall Lane, Wolves 1-1 Blackburn 16 Mar Crewe, replay 23 Mar 3-1 Wolves; 1893 four ties 4/16/20 Mar).
- Referees: Scottish 1890 final and all Welsh finals but 1889 and all Irish finals: not printed. Umpires: none printed anywhere.

## Conflicts with staged events
- Wikipedia's FA Cup final pages mis-label the line-up blocks in 1889 (Preston under "W. Wanderers"), 1890 (both XIs in one block under The Wednesday), 1891 (swapped), 1892/1893 (ambiguous). Clubs were assigned from the scorers and the men's known clubs; checked against the staged squads. 1893 equals the XI already in the staged event note (R-105).
- Staged `press-1891-irish-cup-linfield` says the scorer names were not printed; the Wikipedia 1890-91 Irish Cup page now prints Hill, Torrans, Gaffiken, Flanelly (own goal), Tierney, McIlvenny (the page's "Flanelly" entry carries "o.g.").
- Irish Cup 1890 replay: season page 3-0 (Swan 2, Beveridge), the Irish Cup list says 3-1 (already in the staged note). Gordon Highlanders final: staged event date is the replay (12 Apr) while the first match was 8 Mar.
- Welsh 1892-93 final: the staged event is `dateCertainty: season` at 30 Apr 1893; nothing found to fix the day. Welsh 1889-90 and 1891-92 venues as staged (Racecourse Wrexham); list page agrees.
- Staged 1892 Scottish note refers to the first match; this lane's rows use the replay XIs of the page's Teams section, which itself says Gallacher replaced Madden and John Lambie replaced Smellie in the replay and doubts the Queen's Park 11th man: the printed XI may be the void match's. Treat the 9 Apr XIs as "as printed".
- FA Cup 1892: goal times in the narrative (4', 27', 55') are not attributed to scorers, so no minutes were stored. Scorers printed as surnames on 1890 (Scottish), 1891, 1892 pages were completed to the full name of the man of that surname in that club's XI.

## personId decisions (name + club + season squad)
- 8 men with `personId: null`: Alex Brady (Celtic 1892; `alec-brady-1865` born 1870 and `alex-brady-1865` born 1865-04-02 both in the 1891-92 squad), Tom Robertson (Queen's Park; `thomas-robertson-1863` v placeholder `tom-robertson-1865-3`), David Stewart (Queen's Park; `david-stewart-1865` v `allan-stewart-1865` confusion in the squads) — pairs for the dedupe pass.
- Base id used where one man has duplicates: `dennis-hodgetts-1863` (= -1865), `robert-holmes-1867` (= bob-holmes-1867), `joe-cullen-1868` (= joseph-cullen-1865), `robert-smellie-1867` (= bob-smellie-1865), `thomas-waddell-1870` (= tom-waddell-1865), `coombe-hall-1871` (= combe-hall-1865, 1890-91 squad), `jimmy-cowan-1868`, `jimmy-oswald-1868`.
- `john-madden-1865` for the page's "Jake Madden" (Celtic): first name differs from the squad record; same club, season and surname; flag if the dedupe pass disagrees.
- `john-murray-vale-of-leven-1865` (R-432's man) for John Murray, Vale of Leven 1890.

## Sources
Worked: en.wikipedia.org FA Cup final pages 1889-93, Scottish Cup final pages 1889, 1891-93 and season pages 1888-89..1892-93, Welsh Cup 1888-89/1890-91 and List of Welsh Cup finals, Irish Cup season pages 1888-89..1892-93, FA Cup season pages 1888-89 and 1892-93. Dead/empty: welshsoccerarchive.co.uk pages (no table text via the fetch tool).

## Next
1. NI football blogs / Belfast newspapers on free archives for Irish Cup finals XIs (Linfield 1891-93, Cliftonville, Distillery).
2. Welsh Cup 1889-93 XIs (Bangor, Chirk, Wrexham, Westminster Rovers, Shrewsbury) from club history sites.
3. FA Cup semi-final XIs and Scottish Cup semi-finals from londonhearts match pages (Hearts ties).

## Fold (R-466, 2026-12-03)
- `incoming/R-466/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/cup_final_lineups_1888-93.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
