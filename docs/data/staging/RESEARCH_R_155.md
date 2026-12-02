# R-155: Africa and Asia 1888-1950 (Egypt, South Africa, India, Japan, Turkey, Mandatory Palestine/Israel)

Validated: `python tools/data/staging.py validate --incoming R-155` -> 0 errors (2 "not translated" warnings from message keys, as other batches).

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: Egypt Cup, Egyptian Premier League (first 100,000 of 185,580 characters), Egyptian Football Association, Cairo League, Currie Cup, South African Football Association, Football in South Africa, South Africa national soccer team, Durand Cup, IFA Shield, All India Football Federation, Mohun Bagan AC, Emperor's Cup, Japan Football Association, Istanbul Football League, Turkish Football Championship, Turkish National Division, Galatasaray, Fenerbahce and Besiktas (club pages, first 100,000 characters), Israel Football Association, Palestine League, Liga Alef, and the player pages of Hegazi, Sporel, Latif, Suzuki and Manna. Wikidata SPARQL (query.wikidata.org), two batches under 2000 characters.
Dead (404, not retried): en "Mandatory Palestine Football League".

## Counts (incoming/R-155)
events 22 (Egypt 5: EFA 3 Dec 1921, Egypt Cup finals 1922-35 and 1936-50, Cairo League champions 1923-48, the first Premier League season; South Africa 3: the 1906 South American tour, the associations 1892-1936, England 1-9 in Cape Town on 17 July 1920; India 6: Durand Cup winners 1892-1950, IFA Shield 1893-1910 and 1912-50, Mohun Bagan's 1911 Shield final (29 July), AIFF 23 June 1937; Japan 2: JFA 10 Sept 1921, Emperor's Cup 1921-50; Turkey 5: the first Istanbul season, Istanbul League champions 1905-23 and 1924-51, Turkish Championship 1924-51, National Division 1937-50; Palestine 2: the FA 14 Aug 1928, league champions 1928-47). Clubs 3 (Galatasaray, Fenerbahce, Besiktas) with en + es histories; people 5 (Hegazi, Sporel, Suzuki, Manna, Ali Sami Yen) with en + es bios; grounds 0.
Country policy: all slugs exist in core (`egypt`, `south-africa`, `india`, `japan`, `turkey`, `israel`, `palestine`). Mandatory Palestine is staged under `israel` + `palestine`; for schema proposal 8 a period country for Mandatory Palestine and British India (pre-1947 `india`/`pakistan`/`bangladesh`) is still missing. Staged clubs Al Ahly, Zamalek, Mohun Bagan are only referred to; the Olympic and 1934/1938 World Cup events were not touched. Mohamed Latif is already staged.

## Conflicts and unsure
- The Currie Cup page is rugby union only: nothing staged.
- South African FIFA entry: the SAFA page prints 1910, the staged event press-1909-south-africa-joins-fifa says 1909; not resolved. The 1906 tour is 11 or 12 matches on the pages.
- Durand Cup and IFA Shield pages print some rows with the winner blank or unclear (listed in the notes; 1930 and 1933 Durand unclear). Emperor's Cup runners-up are derived from a column; no scores printed.
- Istanbul 1923-24: the page prints Besiktas champion with Galatasaray second; the Besiktas page says the first championship of that season. Honour counts on the club pages differ slightly from the lists.
- Palestine League page prints 1928 (not 1928-29); the Israel FA page says "Palestine Football Association", the Palestine League page "Eretz Israel FA".
- Wikidata gave two birth dates for Hakki Yeten and three for Mahmoud Mokhtar El-Tetsh: not staged.
- Egyptian Premier League 1948-49: the page prints no runner-up or club count.

## Gaps
Egyptian Premier League tables; Sultan Hussein Cup finals; Cairo League runners-up; South African football cups and the 1920s-40s tours (only the 1920 England match is dated on a page read); Durand and IFA Shield finals as separate events; Emperor's Cup scores; Palestine Cup; all grounds (no capacities read: Taksim Stadium opened 1921, demolished 1940 per the Galatasaray page); XIs of internationals; no records yet for Tersana, Ittihad Alexandria, Al-Masry, Mohammedan, East Bengal, Maccabi/Hapoel Tel Aviv, Keio, Waseda.

## Next
Club pages of Tersana, Ittihad Alexandria, Mohammedan SC, East Bengal, Maccabi Tel Aviv, Hapoel Tel Aviv; Egypt and Turkey national-team early matches; Wikidata births for Egyptian, Turkish and Indian national-team men.
