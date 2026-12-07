# RP-07c: 1965-66 Scotland squads by membership (Wikipedia club list pages), the clubs with no squad

Method as RP-05b: the club's Wikipedia list page prints each man's club years; he is in only when they cover 1965-66 (an open start year does not count) and his own article prints a full birth date and years covering 1965-66. Position only where the list prints GK/FW/FB/HB. No evidence rows. Reuse of an id only on exact name plus the same full birth date; no name+year matching (RP-07b rejection). A staged same-name record under 10 years apart: listed, not staged. No Wikidata. Country as printed on his article.

## Clubs done
- rangers: 13 men (0 new, 13 reused), 5 positions. Left out: Dave Provan b. 1941-03-11 (staged david-provan-1941 same surname and date, first name differs: listed, not staged). Left out: Davie Wilson (article born 10 Jan 1937 'some sources say 1939'), Sandy Jardine (infobox senior 1966-82, youth 1964-66), Jim Baxter (spell ends 1965). List prints DF/MF codes, not written. List cut off at 100000 chars (later rows start after 1965).
- motherwell: 10 men (7 new, 3 reused), 0 positions. Left out: Peter McCloy b. 1946-11-26 (same name as staged peter-mccloy-1946, under 10 years: listed, not staged). List prints no position column. Left out: Pat Delaney, Bobby McCallum (article prints no full birth date), Andy Weir (infobox shows no Motherwell years), Tommy Coakley (infobox years unreadable). List cut off at 100000 chars; the 1-24 appearances section was not seen.
- dundee-united: 10 men (8 new, 2 reused), 0 positions. Left out: Doug Smith b. 1937-03-09 (same name as staged doug-smith-1937, under 10 years: listed, not staged). List prints no position column. Alex Gordon (1961-65) left out, span ends 1965.
- falkirk: 5 men (2 new, 3 reused), 1 positions. Left out: John Lambie b. 1941-03-02 (same name as staged john-lambie-1941, under 10 years: listed, not staged). Positions: Baillie DF, Graham MF, Hunter DF, Lambie DF, Markie DF, Moran FW, Rae DF; only FW/GK/FB/HB codes are written, so Moran FW. Left out: Billy Fulton (list link is a New Zealand man b. 1977), Ian Hunter (article prints only c. 1940), Vic McKinney (article prints only c. 1945), Charlie Smith (red link), Willie Whigham (article infobox 1966-72, list 1960-67), Sammy Wilson (infobox 1963-65).
- hamilton-academical: 1 men (0 new, 1 reused), 0 positions. Left out: Stan Anderson b. 1939-06-22 (same name as staged stan-anderson-1933, under 10 years: listed, not staged). List prints no position column. The fetched text was cut off alphabetically after 'Sam Kelly' (the next 100000 chars held only international tables), so later surnames were not checked: thin squad, generated fill tops up.
- st-johnstone: 2 men (1 new, 1 reused), 0 positions.  Positions: Coburn DF, McKinven DF (not written). Left out: Kemp, McCarry, McPhee, Whitelaw (red links), George Miller (no article link).
- aberdeen: 8 men (3 new, 5 reused), 3 positions.  Clark, Shewan, Melrose were already staged (RP-07). Left out: Henning Boel (infobox 1969-72), Jim Hermiston (infobox 1966-75), Davie Robb (1966-77), Ian Burns (infobox 1957-65), Jim Smith b. 1947 (not fetched, time). Positions: Little FW, Wilson FW, Winchester FW; DF/MF not written. List cut off at 100000 chars.
- dumbarton: 3 men (3 new, 0 reused), 0 positions.  The list prints positions as words (Full back, Goalkeeper, Centre half), not codes: none written. Left out: Tommy Govan, Doug Robertson, Bobby Johnstone, Drew Nelson (articles print no full birth date), Andy Crawford (red link). List cut off at 100000 chars.
- queens-park: 7 men (7 new, 0 reused), 2 positions. Left out: John McLaughlin b. 1944-01-23 (same name as staged john-mclaughlin-1936, under 10 years: listed, not staged). Positions printed as codes: Gilmour FB, Mackay FW (Hopper FW/RH, Buchanan CF, McLaughlin WH, Neil CH/FB, Hay IR/OR, Hunter CH not written). Left out: Ian Robertson, Ian Campbell (no full birth date), Tommy Barr (article gives no Queen's Park years). List cut off at 100000 chars (later table rows).

## Not reached (time)
Zero men (generated fill stays): clyde, greenock-morton, partick-thistle, st-mirren, stirling-albion-fc, ayr-united, airdrieonians, queen-of-the-south, east-fife, raith-rovers, arbroath (list page 404, one URL each); third-lanark (list page prints one man covering 1965-66, Jim Little 1962-67, red link, no article).

Not reached (time): albion-rovers, alloa-athletic, montrose, cowdenbeath, berwick-rangers, stranraer-fc, brechin-city, east-stirlingshire, stenhousemuir, forfar-athletic.

Thin (list page truncated or few usable men): hamilton-academical (1 man), st-johnstone (2), dumbarton (3).

## Fold (RP-07c, 2026-12-07)
- `incoming/RP-07c/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 31 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_RP-07c.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965-66/squads.json`: 8 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1965-66/squads.json: `aberdeen` differs from the top-level record (top-level kept, sources/notes merged)
