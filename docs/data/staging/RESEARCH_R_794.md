# R-794: 1905-06 exact births (G2 42.5%)

Result: 4 refinements and 11 placeholder births written (`proposed/staging_corrections.json`, 23 rows: 15 `born` + 8 `confidence placeholder -> unverified`); `proposed/core_births_R-794.json` is `[]` (no core man among the targets). Exact births 314/739 (42.5%) -> 329/739 (44.5%) on a scratch count (every one of the 15 was not exact before; none was exact-by-fill).

Targets by script (staged 1905-06 squads of the 40 clubs, core + staging people): 739 men; 352 birth year-only / year-month / -01-01 (137 with an own Wikipedia article among their sources), 73 bare-1865 placeholders (3 with an own article in their sources). Method: Wikipedia intro extracts (action=query, 20 titles per request, 6 requests, one at a time) for the 125 own-article men; for the placeholders title lookups "Name" / "Name (footballer)" (7 requests), then the raw wikitext infobox (one request per man) to check the club and a year range covering 1905-06. No site was dead. No Wikidata.

## (1) Refinements written (full date printed, agrees with staged year/month)
Tommy Hynds (Ardwick) 1880 -> 1880-11-05; Harry Hadley (Aston Villa) 1877 -> 1877-10-26; Patrick Lavery (Hull) 1884 -> 1884-02-28; Fred Taylor (Gainsborough Trinity) 1884 -> 1884-01-03.

## Conflicts, not written (printed full date disagrees with the staged year/month; a second source decides, R-471)
| id | club | staged | printed |
|---|---|---|---|
| bill-bidmead-1865 | small-heath | 1882-12 | 29 Oct 1882 |
| george-anderson-1865-6 | small-heath | 1881 | 29 Nov 1879 |
| billy-davies-1865-2 | stoke | 1883 | 28 Feb 1881 |
| sam-wolstenholme-1865 | blackburn | 1878 | 16 Mar 1877 |
| tom-riley-1865 | aston-villa | 1882-03 | 27 Nov 1881 |
| archie-annan-1865-2 | bristol-city | 1879 | 23 Mar 1877 |
| frank-hilton-1865 | bristol-city | 1884 | 28 Mar 1882 |
| billy-bannister-1865 | leicester-fosse | 1879 | 26 Dec 1878 |
| thomas-drain-1865 | leeds-city | 1880 | 26 Jun 1879 |
| billy-green-1865 | burnley | 1882 | 13 Jan 1881 |
| jimmy-millar-1865 | bradford-city | 1877 | 4 May 1876 |
| tommy-wield-1865 | lincoln-city | 1886 | 20 Dec 1885 |
| harry-mountford-1865 | burslem-port-vale | 1886 | 17 May 1884 |
| sam-whittingham-1865 | burslem-port-vale | 1884 | 24 Feb 1882 |
All source: the man's own en.wikipedia.org article lead. Not counted (-01-01 printed): George Latham, Bob Balmer, George Harris (1 Jan), Dickie Morris (1 Jan 1879). Month-only, no day (staged agrees or not, nothing to write): Baverstock Jan 1883, Frank Booth Sep 1882, John Kearns Apr 1880, Roly Harper Apr 1881, Bob Evans Aug 1881, Harry Croxton Feb 1880, Greenhalgh Jul 1882, Gallimore Aug 1886, Arthur Bell Nov 1882, Moger Sep 1878, Bowden Aug 1880, Jefferson Jun 1882, Arkesden Jul 1878, Clem Beddow Oct 1885, George Lyons Apr 1884. The rest print the year only; Hemmingfield prints no date.

## (2) Placeholders resolved (own article, staged club with a year range covering 1905-06, name ties)
herbie-danson (Preston 1905-12) 21 Jun 1883; willie-banks (Man City 1905-07, staged Ardwick) 2 Nov 1880; francis-o-hara (Chelsea 1905-06) 31 Aug 1883; jacky-robertson-1865-2 = John Tait Robertson (Chelsea 1905-06; "Jacky Robertson" redirects to the article) 25 Feb 1877; andrew-raisbeck (Hull 1904-07) 10 Apr 1881; bill-martin (Hull 1905-06) 27 Apr 1883; peter-howe (Hull 1904-07) 18 Oct 1884; davy-gordon (Hull 1905-14) 29 Dec 1882. Each gets `born` plus `confidence placeholder -> unverified`.
Three more men had a bare 1865 birth but confidence `unverified` (R-90 notes: "birth not given, placeholder 1865"): fred-parnell (Leeds City 1905-08) 26 Sep 1883; harry-singleton (Leeds City 1905-07) 8 Sep 1877; jack-lavery (Leeds City 1905-08) 1 Mar 1882. Treated as placeholders (pack_gate counts bare 1865 as placeholder); `born` only, no confidence row. If the PM reads them as conflicts instead, drop those three rows.
Read and not written: Rowland Codling (article: Clapton Orient in 1905-06, not Aston Villa; 22 Feb 1880); Rab Howell (article is Rab, 1867, Sheffield United to 1898, Liverpool; not 1905-06); Billy Humphreys (Bury, 1884, no day); Bob McEwan, Willie McOustra, James Whittaker, Billy Shearman, Fred Hargrave, Arthur Hull, Bob Crewdson, Thomas Bate, Alfred Hall, Arthur Shelley, Hugh Walley, Billy Dorrell (no full date); the rest have no article or only disambiguation / other men (Tommy Miller, James Fletcher, John Davis, Walter Balmer, Willie Banks (athlete), Ben Frost, Frank Wolff, George Cook, Michael Carney, Tommy McDermott, Willie Porter, Tom Jones, Harry Hall, Bill Martin (other), Jacky Smith...). Initial-only names not searched.
Also noted: Codling's staged Aston Villa 1905-06 entry looks wrong (article says Clapton Orient 1905-06; Aston Villa from 1906).

## Fold (R-794, 2026-12-05)
- `incoming/R-794/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_births_R-794.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
