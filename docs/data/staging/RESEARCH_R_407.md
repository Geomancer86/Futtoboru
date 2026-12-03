# R-407 (PACK A, D56): Southern League 1894-98, Argentina 1893-97, Belgium/Switzerland, unofficial matches

Branch `ws/R-R-407`. Sources: English Wikipedia season, club and match pages read with the fetch tool
(sahistory.org.za timeline for the South African tours). No squads were staged (see gaps).

## Staged
- `era/events.json` (23 events)
  - Southern League tables 1894-95, 1895-96, 1896-97, 1897-98: both divisions, test matches, champions, football-league
    applications; checked in code (P = W+D+L, Pts = 2W+D, sum of wins = sum of losses, goals for = goals against,
    P = 2(n-1) per club). All four seasons pass. Expunged records (Windsor & Eton 1895-96, Royal Ordnance Factories
    1896-97) are left out of the sums and said so in the notes. The earlier one-line champion events
    (`press-189x-...-southern-league-champions`) are kept; these are new ids with the full tables.
  - Argentine league tables 1893-1897 (5 events, dated at the printed last day; 1897 at the third play-off).
    Checks pass; the 1893 page infobox (21 matches, 67 goals) is one above its own table (20 matches, 66 goals): said in the note.
    1895 prints no goals (no goals check).
  - Belgian First Division tables 1895-96, 1896-97, 1897-98 (season-placeholder dates like the earlier Belgian events).
    1895-96: printed GF sums 186, GA sums 185, one goal off on the page (staged as printed).
  - Switzerland 1897-98 championship results (9 matches, goals summed in code).
  - Unofficial matches with the press that reported them: "Football World Championship" Sunderland 4-2 Queen's Park (Apr 1893),
    Queen's Park 5-0 Wolves (Apr 1893), Aston Villa 3-2 Celtic (9 Apr 1894), Rangers 3-1 Notts County (1894), Notts County 1-0 Rangers (1895),
    Hearts 3-5 Sunderland (27 Apr 1895, Tynecastle, 15,000, scorers, Glasgow Herald / Sunderland Daily Echo / Scottish Referee);
    Denmark XI v Athens (12 Apr 1896, disputed at source); Danish FA selection 5-0 Hamburg-Altona selection (18 Apr 1897);
    the 1897 Corinthians South Africa tour detail (14 players, no matches printed) and the Orange Free State Bantu FC tour of England (year 1898 or 1899).
    Where a day is not printed the press date is used and the note says so.
- `grounds.json` 11 grounds (Uxbridge, Sheppey, Maidenhead, Gravesend, Northfleet, Wycombe, ROF, Freemantle, Bromley, Warmley, Old St Stephen's); only facts printed.
- `text/en/history.json`, `text/es/history.json`: 15 club histories (Ilford, ROF, Sheppey United, Old St Stephen's, Uxbridge, Bromley, Maidenhead,
  Wolverton LNWR, Gravesend United, Northfleet, Dartford, Wycombe Wanderers, Southall, Warmley, Freemantle).
- `proposed/southern_league_editions.json`: the four seasons' editions (`southern-league`, `southern-league-second`) in the `season.json` editions shape.
  The two competitions are not in competitions.json yet; league sizes 9/7, 10/9, 12/13, 12/12.

## Clubs: none needed
Every Southern League member and every Argentine/Belgian club of these tables already has a staged or core id (checked with `remaining_clubs.py --check`).
Mapped by hand: Chesham -> `chesham-town`, Old St.Stephen's -> `old-st-stephens`, "Quilmes Rovers" 1893 -> `quilmes-club`, 1895 -> `rovers-athletic-club-quilmes`
(R-30 split; the page does not say which of the two sides it means), Flores -> `flores-athletic`, English High School -> `buenos-aires-english-high-school`.
No record for Belgrano A.C. "B" (a reserve side, 1897), Villa Longchamp, Podilatikos Syllogos Athinon or the Hamburg-Altona selection (mentioned in notes only).

## Gaps and dead ends
- Squads: no page read prints Argentine or Southern League squads; none staged (no carry-over). Argentina 1895: English High School reappears although the 1894 page says it dissolved (not reconciled).
- Club histories not written (no page for the 1890s club, or the page is another club): Chesham (page is Chesham United of 1917), Windsor & Eton (page is the 2023 club),
  1st Scots Guards, 1st Coldstream Guards, Guildford, RETB Chatham (404), West Herts, Royal Artillery Portsmouth (the Portsmouth page read was not the club), St Albans (page is the 1908 club), Clapton, Chatham Town, New Brompton, etc. already have text.
- Grounds: pages print few; Ilford Sports Ground, Dartford's Summers Meadow (undated) and others have no opening year, so are not staged.
- Tours: Corinthian-Casuals, Corinthian F.C., Antwerp, Racing Club, Football in Denmark/Sweden pages print no 1893-98 tour or visit; Sweden 1896 national title has one printed line only (Svenska Mästerskapet 1896 page 404).
- Unofficial matches: day not printed for Queen's Park v Wolves, Rangers v Notts County (both) and the Sunderland 1893 match.

## Next
1. Scottish Football Alliance / Scottish Cup unofficial exhibitions and the Sunderland 1895 return games (Glasgow Herald 17 Sep 1895).
2. Southern League Division Two 1898-1900 and the clubs without text (1st Scots Guards, West Herts, Guildford, RETB Chatham) from club history sites.
3. Argentine 1893-97 squads from Spanish-language club histories (Lomas, Flores, Belgrano) if a page prints names.

## Fold (R-407, 2026-12-03)
- `incoming/R-407/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/southern_league_editions.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
