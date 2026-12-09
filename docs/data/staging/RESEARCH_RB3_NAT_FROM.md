# RB3-NAT-FROM: first official international of the 28 sides

Output: `proposed/sides_from_RB3-NAT-FROM.json` (28 entries: side, from, opponent, venue, quote1/source1, quote2/source2, status, note, alternative).
No Wikidata. Every quote is from a page fetched in this lane; search-result summaries were used only to find URLs.

## Counts
- confirmed 25, differs 3 (Soviet Union, Mexico, North Korea), single-read 0.
- "confirmed" means two reads print the same date. Read pairs:
  - RSSSF + Wikipedia (independent): Ireland, Argentina, Uruguay, West Germany, Hungary, Brazil, Czechoslovakia, Bulgaria, Peru, Morocco, Israel.
  - Wikipedia team article + Wikipedia "List of first association football internationals per country: 1872-1940" (two articles, one site, so weaker): England, Scotland, Wales, Portugal, Italy, Spain, France, Chile, Switzerland, Republic of Ireland, Belgium, Romania, Sweden, El Salvador. For these a non-Wikipedia read (RSSSF national lists, federation pages) is still wanted.
- `from` differs from the placeholder in core for 9 sides (19 placeholders were right):
  - Argentina, Uruguay: 1901-05-16 -> 1902-07-20 (both RSSSF and Wikipedia print 20 July 1902 as the first; the 1901 match was an Albion FC fixture, not official).
  - Brazil: 1914-07-21 (Exeter City, unofficial per RSSSF) -> 1914-09-20 Argentina, Buenos Aires.
  - Czechoslovakia: 1920-04-05 -> 1920-08-28 Yugoslavia, Antwerp (Olympics). Predecessor Bohemia: 1903-04-05 Budapest.
  - El Salvador: 1921-09-15 -> 1921-09-14.
  - Morocco: 1956-03-02 -> 1957-10-19 Iraq, Beirut (Arab Games).
  - Soviet Union, Mexico, North Korea: see below.

## The three "differs"
- **Soviet Union**: two Wikipedia reads print 16 Nov 1924, Moscow, v Turkey. RSSSF's 1952-59 file begins 15 Jul 1952 (Kotka, v Bulgaria, Olympics) but numbers it match #11, so there are earlier matches. Whether the 1924 games count as official (before FIFA membership, 1946) is a producer call. Proposed 1924-11-16, alternative 1952-07-15.
- **Mexico**: RSSSF and the Mexico infobox: 9 Dec 1923, v Guatemala, Parque Espana, Mexico City, but RSSSF flags all three December games "Not recognized as A-match by FIFA". The Wikipedia first-internationals list prints 1 Jan 1923, Guatemala City (not in RSSSF's file). Placeholder 1923-10-12 matches nothing.
- **North Korea**: one Wikipedia article prints both 7 Oct 1956 (Beijing, v China, infobox) and 22 Mar 1964 (Rangoon, v Burma, "first official match"); RSSSF's A-team list starts 22 Mar 1964 (plus untracked GANEFO results), and its communist-tournaments page has 7 Oct 1956 without a status. Proposed 1964-03-22.

## Notes that affect the data
- West Germany: the 1908 date is the DFB team's first match (v Switzerland, Basel). RSSSF marks 22 Nov 1950, Stuttgart v Switzerland, "first match Germany after World War II"; use it if the side must begin with West Germany.
- Republic of Ireland: 28 May 1924 (Olympics, v Bulgaria) is the first match; Wikipedia's article says 21 Mar 1926 v Italy is "widely regarded" as the first official game.
- Israel: 26 Sep 1948 v US Olympic team; RSSSF notes FIFA does not recognise it as official. First FIFA-recognised match not read.
- Venue conflicts kept: Ireland 1882 (Bloomfield vs Knock Ground), Peru date (1 Nov 1927 in RSSSF and infobox, 11 Nov in the Wikipedia list), Wales 1876 (introduction 18 March vs table 25 March), Spain 1920 (Forest vs La Butte), Sweden 1908 (Balders Hage vs Idrottsplatsen).

## Sources
rsssf.org: tablesa/argurures, tablesd/duizwires, tableso/oost-intres, tablesb/braz-intres191422, tablesm/mex-intres2039, tables/27safull, tablesj/joeg-intres20, tablesn/nkor-intres, tablesa/asiancommtourn, tablesa/arabgam57, tablesi/isra-intres50, tablesu/ussr-intres5259, tablese/eng-intres1872. Wikipedia: each team's article and the list above.

## Gaps
- RSSSF Hungary and Bulgaria list pages fetched returned only 2026 fixtures (dynamic); the Austria list was used for both.
- No federation pages were read; Spain, Portugal, Italy, France, Switzerland, Belgium, Romania, Sweden, Chile, El Salvador, Scotland and Wales have no non-Wikipedia read.
- Pre-independence Morocco and Mandatory Palestine sides not researched.

## Next
1. RSSSF/federation reads for the 14 Wikipedia-pair sides.
2. Producer rule: FIFA-recognised vs first-played (Soviet Union, Mexico, Israel, Republic of Ireland, North Korea).
3. Core fixes (`from` for 9 sides) after the rule is chosen.

## Fold (RB3-NAT-FROM, 2026-12-09)
- `incoming/RB3-NAT-FROM/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/sides_from_RB3-NAT-FROM.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
  - proposed/sides_from_RB3-NAT-FROM.json: an incoming record has no id (appended unchanged)
