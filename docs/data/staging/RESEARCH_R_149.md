# R-149: Scandinavia 1900-50 (Sweden, Denmark, Norway, Finland)

Validated: `python tools/data/staging.py validate --incoming R-149` -> 0 errors.

## Counts
- events 41 (all `press`, news-only): Allsvenskan founding (13 Jan 1924); Svenska Mästerskapet champions and runners-up 1896-1925; 26 Allsvenskan seasons 1924-25 to 1949-50 with full tables; Råsunda opening; the 1949 Nordahl/Gren/Liedholm move to Milan (Gre-No-Li); KBU 1903; Danish champions 1912-13 to 1949-50 with runners-up and formats; Idrætsparken opening; Norwegian Cup finals 1902-50 as one list plus the 1945 three-match final; Norgesserien 1937-48; the 1940-45 sports strike (one neutral event); Ullevaal opening and the first international there (Norway 0-1 Denmark, 1927); Finnish champions 1908-29 (cup finals with scores) and 1930-50 (league).
- clubs 12 (GAIS, Örgryte IS, Hälsingborgs IF, IFK Göteborg, Degerfors IF, B 93, Fremad Amager, Skeid, Sarpsborg, HJK, HIFK, TPS), en + es histories for all; grounds 4 (Råsunda, Ullevaal, Idrætsparken, Stora Valla; coordinates only where the page prints them, in the notes); people 16 (13 with Wikidata births, 3 placeholders), 2 person histories (Gunnar and Bertil Nordahl, en + es).
- All 26 Allsvenskan tables checked in code (every row: W+D+L = 22 played, 2W+D = points): 24 of 26 also have goals for = goals against and wins = losses. Page errors left as printed and said so in the events: 1946-47 wins 105 v losses 104 (draws sum to an odd 55); 1948-49 goals for 473 v against 480. 1933-34: Malmö FF was disqualified after 13 rounds, its printed 5-0-8 row is left out.
- Reused staged ids: Carl-Erik Holmberg, Sven Jonasson, Harry Lundahl, Harry Andersson (1913), Sven Jacobsson, Erik Persson (1909), Knut Nordahl, Ingvar Rydell appear in event notes but are not re-staged. Clubs already staged (Malmö FF, IFK Norrköping, IF Elfsborg, AIK, Sleipner, Landskrona, Fredrikstad, Lyn, Odd, Mjøndalen) were not re-added.

## Sources read (fetch tool, no bot check or refusal)
en Wikipedia: 26 Allsvenskan season pages, Allsvenskan, Svenska Mästerskapet, List of Danish football champions, Norwegian Football Cup, Norgesserien, List of Finnish football champions, Mestaruussarja, Gre-No-Li, Gunnar/Knut/Bertil Nordahl, Råsunda Stadium, Ullevaal Stadion, Idrætsparken and the club pages above; no.wikipedia Idrettsstreiken; Wikidata SPARQL (two batches, under 2000 characters each).
Dead (404): en Danish_Football_Championship, Norwegian_sports_strike(_(1940-1945)), 1937-38 Norwegian Football League, the national team results pages for Sweden, Norway, Denmark and Finland.

## Conflicts and unsure
- Råsunda opening: 18 April 1937 (page text) v 17 May 1937 (infobox). Sarpsborg founding 8 May v 8 August 1903; B 93 football start 1895 v 1896; Ullevaal and Idrætsparken capacities differ between infobox and text (all kept in notes).
- Finnish 1942 champion: HT (Mestaruussarja page) v Toverit (list); both are Toverit Helsinki.
- 1927-28 Allsvenskan top scorer Carl-Erik Holmberg: infobox says Hälsingborgs IF, scorers table says Örgryte IS.
- Leif Larsson (1921, IFK Göteborg) taken from two Wikidata items on name and occupation; John Nilsson (GAIS, 1930-31 top scorer) has four footballer items, so he is a placeholder; Zetherlund and Lindgren have no item.
- Country on new people is the country of their club career.

## Gaps
- No XIs for any international: no results page for the four nations was found, and the pages read print none; no Sweden/Norway/Denmark/Finland internationals were added beyond Norway v Denmark 1927 (no line-up).
- Denmark: the page says nothing on amateurism, so none staged; no DBU officers after 1911, no Frem/AB/KB club pages, no Danish national team.
- Norway: no Norgesserien group tables or play-off results; no league seasons 1948-50; no Odd/Lyn/Fredrikstad updates.
- Finland: no cup-final venues; HPS, VPS, ÅIFK, KIF and Sudet not staged as clubs.
- Sweden: no Svenska Mästerskapet finals scores; no Allsvenskan squads or managers; Gren and Liedholm have no history text (their own pages were not read).

## Next
1. Internationals of the four nations 1908-50 with XIs (RSSSF or national FA archives, if reachable) and the 1938 and 1950 World Cup squads of Sweden/Norway.
2. Norgesserien group tables and play-offs 1937-48, Danish Championship League seasons 1929-40 with tables, Finnish Mestaruussarja tables 1930-50.
3. Missing clubs: Frem, AB (history), Ørn, Brann, Viking, Freidig, HPS, VPS, ÅIFK, KIF; Svenska Cupen finals from 1941.

## Fold (R-149, 2026-12-02)
- `incoming/R-149/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 41 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
