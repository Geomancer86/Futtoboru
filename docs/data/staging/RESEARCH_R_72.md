# R-72 research: governing bodies, FIFA 1904-1914 (2026-12-01)

Validated: `validate_staging.py --incoming R-72` -> 0 errors.
Counts: events 26 (all authority/press, newsOnly), people 52 (10 with sourced births, rest 1865 placeholders), officials 65.

Sources (English Wikipedia only, normal fetch, no bot checks): FIFA, History of FIFA, List of presidents of FIFA, Robert Guerin, D. B. Woolfall, Louis Muhlinghaus, C. A. W. Hirschman, John Bentley (football manager), John McKenna, Harry Lockett, and the pages of the Austrian, Italian, Hungarian, German, Scottish, Welsh, Irish, Finnish, Norwegian, Argentine, Uruguayan, Brazilian, South African and U.S. federations.

## Findings
- FIFA founded 21 May 1904, Paris; first congress 23 May (Guerin page text says 24 May, president list 22 May). Guerin to 4 Jun 1906, Woolfall 4 Jun 1906 to 24 Oct 1918. Secretary/treasurer Muhlinghaus 1904-06, Hirschman secretary general 1906-31. Statutes in force 1 Sep 1905. England joined 14 Apr 1905.
- Joining years: Germany 1904 (telegram), Austria and Italy 1905, Hungary 1907, Finland and Norway 1908, South Africa 1909 (or 1910), Scotland/Wales 1910, Ireland 1911, Argentina 1 Jul 1912, Chile 1913 (or 1912), Canada 1913, USA provisional Aug 1913, full Oslo June 1914. Year-only dates use certainty `year`.
- Football League: McGregor and Lockett (secretary 1888-1902) already staged (R-05). Bentley president 1894-1910 (Wikipedia). McKenna: his page says president elected 1917; the usual 1910 start is NOT confirmed, so 1910-17 is a gap.

## Conflicts / unsure
- Chile 1912 vs 1913; South Africa 1909 vs 1910; USA dates (2 vs 15 Aug 1913; 24 vs 27 Jun 1914); Guerin election day.
- Vicary/Vicarj, Hirschman/Hirschmann spellings. `cornelis-hirschman-1877` is taken to be the man the History page calls Carl Anton Wilhelm Hirschmann (vice-president 1904); his own page does not mention a vice-presidency.
- Uruguay's 1901 league president William Poole is taken as `william-leslie-poole-1866` (staged note: president 1901). Argentine and Uruguayan rows for 1893-1905 / 1900 / 1902 already exist (R-16/R-17/R-24); only the missing years were added (AFA 1906-14, AUF 1901, 1903-14).

## Gaps (source ceiling)
- SFA presidents/treasurers, FAW presidents/treasurers 1888-1914, IFA secretaries/treasurers, Football League management committee 1892-1914, Charnley (secretary from 1902), League treasurers: not on any readable page (Charnley and several list pages 404; Football League page's presidents section truncated). Brazil before 1914: none; FBS founded 8 Jun 1914, president Zamith from 1915.
- FIFA treasurers after 1906, Congress places other than Paris (1904) and Oslo (1914), and presidents of the Belgian, Danish, Dutch, Swedish, Swiss, French, Spanish associations: not fetched.
- FA secretary Frederick Wall (1895-1934) not fetched.

## Next
1. SFA/FAW/IFA officers from Welsh Football Data Archive / Scottish sporting history pages.
2. FIFA Congresses 1905-1914 (Berne 1906, Vienna 1907, London 1908, Budapest 1909, Brussels 1910, Dublin 1911, Stockholm 1912, Copenhagen 1913, Oslo 1914) and the Olympic football tournaments 1908/1912.
3. Football League management committee 1892-1914 from club/board histories; Frederick Wall, Charnley.

## Fold (R-72, 2026-12-01)
- `incoming/R-72/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 52 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/officials.json`: 65 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
