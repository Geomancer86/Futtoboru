# R-10: Wales 1888-92 (research notes)

## Sources
Wikipedia (1888-89 Welsh Cup, List of Welsh Cup finals, club pages for Chirk, Druids, Newtown, Bangor, Westminster Rovers, Shrewsbury Town,
Oswestry 1875, Rhyl, Aberystwyth, Wrexham, FAW, Kenrick, Hawley Edwards, player pages); RSSSF Wales 1889/90 to 1891/92 season pages (all Welsh
Cup rounds); Welsh Soccer Archive `international_details.php?id=31..42` (full Wales line-ups with clubs, referees, attendances; id = Wikipedia
match number); Vision of Britain mirror (Bangor USD 1891 = 9,892). Pages were read through a summarising fetch; the MediaWiki API for coordinates.

## Done
- `clubs.json` 16 (Chirk, Druids, Newtown, Bangor, Oswestry, Westminster Rovers, Shrewsbury Town, Aberystwyth, Rhyl, Ruthin, Mold, Holywell,
  Rhostyllen Victoria, Rhos, Davenham, Brymbo Institute); `grounds.json` 8; `places.json` 14 (lat/lon; Bangor 1891 census); `people.json` 33
  (Welsh internationals 1888-92 at Welsh clubs, Kenrick, Hawley Edwards, Whittaker); `era/events.json` 9 (the four finals with all semi-finals,
  Crewe's withdrawal, Wales v Ireland at Shrewsbury, Senior League, Combination, Druids merger); `text/en/history.json` 9 clubs + 2 people;
  `seasons/1889-90, 1890-91, 1891-92/squads.json` (partial squads from the Wales line-ups: Wrexham, Chirk, Bangor, Druids, Shrewsbury Town,
  Oswestry, Ruthin); `proposed/officials.json` 4 rows (Kenrick chairman/hon. secretary 1876-84, Hawley Edwards treasurer, Kenrick Druids captain 1879, Whittaker Oswestry secretary).
- Welsh Cup results (all rounds) are in the RSSSF pages named above; round tables are not stored (no competitions.json entry here).
- Existing ids reused: James Trainer, Di Jones, Bob Roberts (Bolton), Robert Roberts (Preston/WBA), Seth Powell, Caesar Jenkyns, Mills-Roberts,
  Sam Gillam, Joe Davies 1864, Jack Doughty, George Owen, Jack Owen, Billy Lewis, Walter Evans, Charlie Parry, Job Wilding, Bowdler, Hallam, Wilcock,
  Alfred Davies, William Turner (staged men; not duplicated).

## Welsh Cup finals 1889-92 (from RSSSF/Wikipedia)
1889 Bangor 2-1 Northwich Victoria (22 Apr, Racecourse, 4,000; ref Mitchell, Blackburn); 1890 Chirk 1-0 Wrexham (19 Apr, Racecourse, 3,500);
1891 Shrewsbury Town 5-2 Wrexham (30 Mar, Oswestry, 3,000); 1892 Chirk 2-1 Westminster Rovers (18 Apr, Racecourse, 4,000).
Wikipedia's finals list gives the same winners; the Chirk page lists the wins as 1886-87, 1887-88, 1889-90, 1891-92 and 1893-94 (matches).

## Wales line-ups with clubs (archive ids; Wales scores first)
- 23 Feb 1889 (id 31; Wikipedia table says 28 Feb) Eng 4-1: Trainer (Preston), W. P. Jones (Druids), Di Jones (Bolton), E. P. W. Hughes (Bangor), H. Jones (E. Stirlingshire), R. Roberts (Bolton), J. Hallam (Oswestry), R. O. Jones (Bangor), W. Lewis (Bangor), A. Lea (Wrexham), B. Owen (Chirk).
- 15 Apr 1889 (32) Sco 0-0: Pugh (Rhostyllen), Dr A. O. Davies (Wrexham), Di Jones, R. Roberts, Joe Davies (Newton Heath), H. Jones, Jos. Davies (Everton), B. Owen, J. Doughty (NH), G. A. Owen (NH), W. Lewis (Bangor); sub Gillam (Wrexham).
- 27 Apr 1889 (33) Ire 3-1: Gillam (Wrexham), W. P. Jones, Di Jones, Hughes, T. McCarthy (Wrexham), Leary (Bangor), Jos. Davies, B. Owen, G. A. Owen, Jarrett (Ruthin), W. Lewis.
- 8 Feb 1890 (34) Ire 5-2, Shrewsbury: Gillam, R. L. Roberts (Chester), W. P. Jones, Griffiths (Chirk), Hayes (Wrexham), H. Jones, D. M. Lewis (Bangor), Pryce-Jones (Cambridge U), B. Owen, A. R. Wilcock (Oswestry), Bowdler (Shrewsbury).
- 15 Mar 1890 (35) Eng 1-3: Gillam, Dr A. O. Davies (Crewe), Di Jones, Joe Davies (NH), H. Jones, W. G. Evans (Bootle), Challen (Wellingborough G.S.), R. O. Jones (Bangor), Doughty, E. G. Howell (Builth), W. Lewis (Crewe).
- 22 Mar 1890 (36) Sco 0-5: Trainer, W. P. Jones (Wynnstay), S. Jones (Chester), Griffiths, H. Jones, R. Roberts, D. M. Lewis, O. Davies (Wrexham), B. Owen, Jarrett, W. H. Turner (Wrexham).
- 7 Feb 1891 (37) Ire 2-7: R. E. Turner (Wrexham), R. Roberts (Rhos), R. A. Lloyd (Ruthin), Griffiths, Mates (Chirk), Lea, Jos. Davies (Chirk), B. Owen, A. T. Davies (Shrewsbury), B. Lewis (Chester), Bowdler.
- 7 Mar 1891 (38) Eng 1-4: R. E. Turner, W. G. Evans (Aston Villa), Powell (Oswestry), W. Hughes (Bootle), H. Jones (Queen's Park), Parry (Everton), Jos. Davies (Ardwick), B. Owen, W. H. Turner, Howell (Builth), W. Lewis (Crewe).
- 21 Mar 1891 (39) Sco 3-4: Trainer, Powell, Di Jones, Lea, H. Jones, Parry, Jos. Davies (Ardwick), B. Owen, W. H. Turner, Bowdler, W. Lewis.
- 27 Feb 1892 (40) Ire 1-1: Trainer, Arridge (Bootle), Di Jones, W. Hughes (Bootle), Jenkyns (Small Heath), R. Roberts (Bolton), R. Davies (Wrexham), Bastock (Shrewsbury), W. Lewis (Crewe), Bowdler, B. Lewis (Wrexham).
- 5 Mar 1892 (41) Eng 0-2: Mills-Roberts (Llanberis), W. G. Evans (Aston Villa), Powell (Oswestry), Jos. Davies (Wolves), Jenkyns, J. Owen (NH), B. Owen, J. H. Turner (Wrexham), B. Lewis (Wrexham), R. Davies, W. Lewis.
- 26 Mar 1892 (42) Sco 1-6: Trainer, Arridge, Powell (WBA), W. Hughes, Jenkyns, R. Roberts (Preston), Wilding (Wrexham), B. Owen, W. Lewis, Egan (Chirk), B. Lewis.
Sources conflict: Wikipedia's results table gives Bowdler/Albert Davies/Lewis etc. as scorers differently from the archive; attendances differ (Wrexham 15 Mar 1890: 3,000 v 5,000 on 11v11); 1889 England match date 23 v 28 Feb; 1890 Scotland attendance 5,000 v 7,500.
The staged Welsh Cup finals have no line-ups: none found (Wikipedia pages name only scorers; newspapers not read).

## Gaps
- No Welsh Cup final line-ups; no officials for Wrexham, Chirk, Bangor, Newtown, Druids (a president or secretary list for 1888-92) beyond Kenrick/Edwards/Whittaker; FAW officers after 1884 (secretary, president) not found, nor FAW decisions of 1888-92.
- 1889-90 and 1891-92 Wikipedia Welsh Cup pages 404; RSSSF used instead.
- Llanidloes, Llangollen, Corwen, St Asaph, Porthmadoc, Gresford, Denbigh, Builth, Chester clubs not recorded (no source beyond cup results; Holywell/Mold/Ruthin kept as table-only).
- Census 1891: only Bangor read; Rhyl, Newtown, Aberystwyth, Shrewsbury, Ruabon, Rhos, Mold, Ruthin, Holywell need Vision of Britain unit ids (R-06 method).
- 25 men have the 1865 placeholder: birth years were not on a page read.
- Ruthin/Mold/Holywell have no area proof beyond county; Rhyl and Mold are in Flintshire (wales-other), Brymbo/Rhos/Rhostyllen/Johnstown/Ruabon in Denbighshire.

## Unsure id pairs
- `joe-davies-1864` = "Joseph Davies" of Chirk (1891) and Ardwick (1891): assumed one man; Joseph Davies (Everton) is `joe-davies-1870`; Joseph Davies (Wolves, 1892) unplaced.
- "E. P. W. Hughes" of Bangor vs "E. P. Whitley-Hughes", scorer of the 1889 final winner: probably one man, not merged.
- "Joseph H Turner" (Wrexham, 1892) vs `william-turner-1866`; "A. R. Wilcock" (Oswestry, 1890) vs `dick-wilcock-1865` (Small Heath, born 1867); Dick Wilcock not put in an Oswestry squad.
- William Lewis of Bangor (1889) and Crewe (1890-92) = `billy-lewis-1864` (not re-created); Jack Hallam of Oswestry = `jack-hallam-1865`.
- Bowdler is at Wolves in the staged 1891-92 squads and at Shrewsbury in the archive line-up (27 Feb 1892).

## Next
1. Welsh newspapers online (newspapers.library.wales) for the four cup-final line-ups and FAW committee reports 1888-92 (check terms of use).
2. Vision of Britain 1891 units for the Welsh places (R-06 method) and Welsh Senior League 1890-91 table.
3. Welsh internationals 1888-92 with births from their Wikipedia pages (placeholders: Oswald Davies, Pugh, Ben and D. M. Lewis, Lloyd, Hughes, W. P. Jones, S. Jones, A. T. Davies, Egan).

## Fold (R-10, 2026-12-01)
- `incoming/R-10/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/officials.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
