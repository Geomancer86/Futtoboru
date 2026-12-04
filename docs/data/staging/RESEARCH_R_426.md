# R-426 club officials of the 1888-93 League clubs (D57)

Output: `proposed/club_officials_1888-93.json` (32 rows: club, seasons, role, person, name as printed, from/until only where printed,
sources, notes) and `people.json` (16 new men). Surname-only and initial-only mentions are kept below, never as people.
Shape of a row follows R-04's `officials.json`, plus `namePrinted` and `seasons`.

Method: Wikipedia season-page infoboxes (chairman/secretary fields exist only on some pages), club history pages, person pages,
toffeeweb Everton chairmen list, Blue Correspondent May 1890/May 1891, the Woolwich Arsenal history blog. 100,000 characters of
long pages were read (fetch tool limit), so the last ~10 percent of several club pages is unread. No site was bypassed;
playupliverpool, 11v11 and web.archive.org not used. Web-search summaries were used only to find URLs.

## Per club (found / not found)
- Everton: Houlding president 1890 and 1891 (Blue Correspondent) and chairman c.1884-Jan 1892; William Jackson chairman Jan-May 1892;
  George Mahon chairman May 1892-Jun 1895 (toffeeweb, Wikipedia). Not found: committee, full names for treasurer.
  Blue Correspondent 15 May 1891 AGM, surname/initial only: Molyneux read the secretary's report; R. Wilson elected treasurer
  (presented the League Cup 9 May 1891); W. Jackson assistant treasurer (defeated candidate for treasurer); A. T. Coates, J. Williams,
  Woodcock on the platform; Nisbet (also Nisbitt/Nesbit) elected to the committee in place of Brookes who had gone to Grimsby;
  vice-chairman, vice-presidents, hon. treasurer re-elected unnamed; Tom Haworth took the chair at the 1890 dinner (not an office).
  Athletic News: Nisbet 'the late secretary' vs Blue Review 2 May calling Molyneux secretary: the pages disagree on the change date.
- Aston Villa: McGregor president (1887-88 section), Rinder committee man, financial secretary 1892, led the committee of five in Feb 1893.
  Not found: chairman, treasurer. John Devey and Howard Spencer are committee men only after retiring (later era).
- Sheffield United: Michael Ellison chairman, Wostinholm secretary 1889-99, Clegg president and chairman at formation (22 Mar 1889).
  1891-92 page unread. Not found: treasurer, committee.
- Sheffield Wednesday: Charles Clegg chairman 'mid-1880s', John Holmes president 1886-87, William Clegg president (no dates). Staged R-04 row for Arthur Dickinson stays.
- West Bromwich Albion: chairmen Henry Jackson / Edward W. Heelis / George Salter (infoboxes cite Matthews); Louis Ford already staged.
- Burnley: Wyatt Granger chairman 1888-92 (infoboxes). Harry Bradshaw (committee 1887) and Waddington (secretary dated 1882, outside) already known. 1892-93 page not found.
- Small Heath: Walter W. Hart chairman, Alfred Jones hon secretary then paid secretary 1892, William Starling subscriber and League Management Committee 1892.
- Newton Heath: Albut secretary. Not found: chairman, committee.
- Royal Arsenal: Elijah 'George' Watkins (duties of secretary, dates and story contested), Jack Humble director by 1893. Blog: 'no chairman'.
- Nottingham Forest: Radford secretary from Aug 1889. Not found: committee (a 1870 steward, Lymberry, irrelevant).
- Lincoln City: Jack Strawson hon secretary 1892-93. Sunderland: James Allan founder to 1888 (organised 1879); Tom Watson staged. Burslem Port Vale: Enoch Hood founder, Joey Law trainer c.1888.
- Stoke: infobox chairman 'Mr S. Barker' on the 1888-89, 1890-91, 1891-92 and 1892-93 pages (initial only, not a person); Lockett staged.
- Notts County: only C. L. Rothera, 'an early club secretary', undated (initials). The 1893 resignation of 'the chairman and four directors' is unnamed.
- Derby County: William Morley proposed the football club in 1884 (no office on the Wikipedia pages). A search snippet (not a fetched page; the source returned 403) said Morley senior was first chairman and Sam Richardson secretary: a lead only, unstaged.
- Crewe: 'J.G. Hall' secretary (helped found Combination and Alliance, no dates); Charles Bowen Cooke 'club president', undated and not placeable in 1888-93: both not staged.
- Bootle: Blue Correspondent (Aug 1890 via search result) 'Mr. W. Roche, 138 Beacon Lane, Everton' secretary, still 'secretary' June 1892; initial only.
- Grimsby: 1893 press item (search result, not fetched): J. Shepherd new secretary Sept 1893, Mr Patmore the late hon. sec. now a director; outside window and surnames.
- Darwen: J. J. Bentley a lifelong friend; the page names nobody. Accrington, Preston, Blackburn, Bolton, Wolves, Walsall, Ardwick, Northwich, Burton, Birmingham-era: nothing new beyond R-04 (Sudell, Mitchell, Bentley, Addenbrooke, Smallwood/Burton, Furniss). Blackburn: John Lewis and Arthur Constantine organised the 1875 founding (outside).

## Conflicts / proposals (for the PM)
- Albut: staged `a-h-albut-1865` says secretary from 1889; his Wikipedia page and the 1892-93 infobox say 1892-1900, born 1849
  Bromsgrove (full name Alfred Hubert Albut). Proposed: id `alfred-hubert-albut-1849`, `from` 1892.
- `henry-jackson-1865` (WBA secretary-manager 1892-94) reused for the 1888-91 chairman Henry Jackson on name + club + era; no page says they are one man.
- Jackson at Everton (William Jackson, chairman 1892) and the 1891 'W. Jackson' are not merged.
- Mahon's birth day: 27 July 1853 on the page read; a search snippet of another Wikipedia version gave 7 July.
- Everton firsts: Wikipedia calls Houlding first president and Mahon first chairman; toffeeweb lists Houlding as chairman from c.1884.

## Next
1. Tony Onslow, Forgotten Rivals (Bootle) and club-history sites per club (Wolves complete history, Blades, Villa) are free where web pages; try `wolvescompletehistory.co.uk` person pages (one was down).
2. Wikipedia season pages' infobox for the other clubs and years exist only for some titles; Sheffield United 1891-92 and Burnley 1892-93 left.
3. League AGM reports and Football League committee 1888-93 members (Starling 1892 found).

## Fold (R-426, 2026-12-03)
- `incoming/R-426/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/club_officials_1888-93.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
