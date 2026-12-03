# R-315 research: Wales, Northern Ireland and Republic of Ireland internationals 2010-22, A-League 2018-19 to 2021-22 (lane, 2026-12-03, partial)

Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (national-team results lists, qualifying group pages, play-off pages, Euro 2020 group A and knockout pages, A-League season and Grand Final pages), query.wikidata.org (births, 9 batches of 4-7 exact English labels, footballer, full club statements `p:P54/ps:P54`). Every page was summarised by a small model: scores, scorers, minutes and attendances are unverified. Pages over 100000 characters were read in parts.

## Counts
- `era/events.json` 162: 154 international matches (one press event each, date, venue, attendance, referee where the group page prints it, scorers) and 8 A-League events.
  - Wales (Aug 2010 to Jun 2022): Euro 2012 and 2014 World Cup qualifiers (those not already in group events), friendlies, 2018 World Cup qualifiers, 2018-19 Nations League, Euro 2020 qualifiers, 2020-21 Nations League, 2022 World Cup qualifiers (the 2021-22 qualifiers and the play-offs v Austria and Ukraine are already in R-310 group-level events and were skipped), Euro 2020 v Switzerland, Turkey, Italy, Denmark with both Wales XIs and the substitutes, and Denmark's XI.
  - Northern Ireland (Aug 2010 to Jun 2022): Euro 2012 qualifiers, 2018 World Cup qualifiers and the play-off v Switzerland (both legs), Nations League 2018-19, Euro 2020 qualifiers, the Euro 2020 play-offs (v Bosnia and Herzegovina with the shoot-out, v Slovakia), 2020-21 and 2022-23 Nations League, friendlies.
  - Republic of Ireland: 2016 Euro play-off v Bosnia and Herzegovina (both legs), friendlies and qualifiers Aug 2016 to Nov 2019, 2018 World Cup play-off first leg, 2018-19 Nations League, Euro 2020 qualifiers, the Euro 2020 play-off v Slovakia (shoot-out), 2020-22 Nations League and friendlies, v Scotland 11 Jun 2022.
  - A-League: four ladders (regular season, code-checked: P = W+D+L, Pts = 3W+D, GD = GF-GA, order, wins = losses, GF = GA: all four pass) with the finals series and pandemic notes as printed, and four Grand Finals 2019-22 with both XIs and benches.
- `people.json` 60: 20 men with Wikidata births (2 Wales men, 18 A-League men), 40 placeholders (1865): the Wikidata row for the exact name carried no row with the page's club (or none returned, or two men of the name). Not queried: the bench men of the Grand Final pages who were not in an XI-list batch (Tando Velaphi, Alex Cisak, Daniel De Silva, Thomas Heward-Belle's namesakes, Chris Zuvela, Luke Ivanovic, Joe Gauci, Matt Sutton, Kerrin Stokes, Taras Gomulka, Raphael Borges Rodrigues, Adam Pavlesic, Patrick Flottmann, Callum Talbot, Tsubasa Endoh, Jordan Bos, Ryan Scott, Ben Collins, Nicolas Milanovic), and the other-side men of the Euro 2020 matches (Switzerland, Turkey, Denmark, Italy): named in the event notes only.
- Existing men reused by name and birth year (not re-created): Danny Ward 1993, Connor Roberts 1995, Joe Rodon, Ben Davies 1993, Chris Mepham, Joe Morrell, Joe Allen 1990, Aaron Ramsey, Daniel James 1997, Kieffer Moore, Gareth Bale, Ethan Ampadu, Harry Wilson 1997, Neco Williams, Chris Gunter, Dylan Levitt, Matthew Spiranovic, Ivan Franjic, Jason Davidson, Andrew Redmayne, Alex Wilkinson, Milos Ninkovic, Ghoochannejhad, Ryan McGowan, Joel King, Curtis Good, Nathaniel Atkinson, Jamie Maclaren, Marco Tilio, Andrew Nabbout, Carl Jenkinson, Mathew Leckie, Josh Risdon, Prijovic. No squads staged (the XIs are in event notes).

## Skipped on purpose or as staged
- Matches v England (Wales 2011 x2, 2020; RoI 2013, 2015, 2020; NI), Scotland's already staged (NI 9 Feb 2011, 25 Mar 2015; Wales 25 May 2011; RoI 2011, 2014, 2015).
- 60 fixtures already carried by group-level or period events, skipped by code (date + both sides in the note of an earlier event): the R-289 2014 World Cup groups A, C, F (Wales, RoI, NI 2012-13), R-310 groups A, C, E and play-offs (2021-22 World Cup qualifiers), R-297/R-308 final-matchday events, R-301/R-264 aggregates (RoI 2010 to May 2016; Wales and NI Euro 2016 qualifying; Wales 2010-11 friendlies); Euro 2016 finals matches.
- 2022 World Cup matches themselves (not in range).

## Flags (as printed, not corrected)
- The fetch summaries order sides inconsistently (the Wales/NI/RoI results lists print "X first"): where the list put the national side first for an away match, the event says so ("The list prints Wales first: Wales 0-1 Montenegro").
- Wales v Australia 10 Aug 2011: three Australian scorers against a printed 1-2 and no Wales scorer. Wales 2012 World Cup qualifiers: the results list and the group page print different minutes for several goals (both given). Keogh 92' v Germany (RoI 12 Oct 2012) as printed. Chipolina own goal 26' vs 29' (RoI v Gibraltar). Euro 2020 play-off v Slovakia: the NI summary row prints the Slovakia goal minutes (17', 110') and a Skriniar own goal 88'.
- A-League 2019-20: the league page's bracket shows a Perth Glory 1-1 Sydney FC final entry that contradicts the semi-finals and the Grand Final page (Sydney 1-0 City after extra time); not used. The Italy XI at Euro 2020 Wales v Italy is partial (the page text began part-way through it). Wales v Switzerland, Turkey: XIs of the other side not read.
- A-League 2021-22: Adelaide v Melbourne City second leg printed only in a summary table (2-1 after extra time); details not read. Two Grand Final line-up headings are mixed on the pages; matched by manager.
- Birth ambiguities: Juande (1986-06-12 or 1986-08-12), Tyler Roberts (two men; the one with the Wales U21 row, 1999-01-12, taken), Chris Ikonomidis (4 or 5 May 1995), Scott Galloway (10 or 25 Apr 1995), Diego Castro (two men 1982, 1961), Bobo (1962 or 1985); the last four are placeholders.

## Gaps (not reached)
- Wales and Northern Ireland friendlies and non-qualifying fixtures Nov 2013 to Aug 2018 (the results list pages for 2013-2019 return 404 under every title tried: "(2010-2019)", "(2012-2019)", "(2013-2019)", "(2014-2019)", "(2012-present)"; the 2000-2019 pages stop in Aug 2013 and Jun 2012), Wales Euro 2016 qualifiers and NI Euro 2016 qualifiers (staged in R-301 aggregates), Wales and NI Nations League 2022 beyond what the 2020-present pages print. Republic of Ireland friendlies after 10 Jun 2019 until Sep 2020 (e.g. Nov 2019).
- XIs: only Wales at Euro 2020 (4 matches) and the four Grand Finals. The NI play-off XIs (Bosnia, Slovakia, Switzerland 2017), the RoI play-off XIs (Bosnia 2015, Denmark 2017, Slovakia 2020) and the Wales play-off XIs 2022 are not printed on the pages read; the individual match pages do not exist for most qualifiers.
- A-League: Grand Final bench men and the other-side men above; squads; finals series pages (the finals are in the ladder note only).

## Next batch ideas
1. Wales and NI friendlies 2013-18 and RoI 2019 friendlies from each side's per-year or qualifying-campaign pages (e.g. "Wales national football team 2014", Nations League group pages, friendly pages in the UEFA windows).
2. XIs for the NI Euro 2020 play-offs, the Wales WC 2022 play-offs and the RoI play-offs from a lineup source other than Wikipedia (no bot-checked sites).
3. Wikidata births for the 40 A-League placeholders by a per-man search on the two clubs' season pages (club list differences), and the bench men.

## Fold
Not folded: `incoming/R-315/` is for the PM (`python tools/data/staging.py fold R-315`).

## Fold (R-315, 2026-12-03)
- `incoming/R-315/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 162 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 60 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
