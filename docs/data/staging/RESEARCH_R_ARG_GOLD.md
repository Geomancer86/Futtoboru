# R-ARG-GOLD: paper-peso/gold premium and "amateurismo marron" (for ARG-PLAY-4)

## Gold premium: what was found
Source: J. H. Williams, *Argentine International Trade under Inconvertible Paper Money 1880-1900* (Harvard UP 1920), archive.org scan `argentineinterna00willuoft` (OCR; read through the fetch tool, columns of index tables are scrambled, so only prose and clean tables were used).
Measure printed: gold premium in per cent above par (287 for 1891 matches Wikipedia's 3.87 paper per gold; 125 for 1899 matches 2.25-2.27).

Years with a printed annual figure (economy_R-ARG-GOLD.json): 1885 (37 in Ch. X, 35 in Ch. I, both kept, they conflict), 1886 39, 1887 35, 1888 48, 1889 91, 1890 151, 1891 287, 1892 232, 1893 224, 1894 257, 1895 244, 1896 196, 1897 191, 1898 158, 1899 125, 1900 131.
Parity points (Wikipedia, Teseopress): 1884 par (1:1), 1891 3.87, 1899 2.27 (en Wikipedia says 2.25; Williams says 127.27 percent = 2.2727), 1914-1927 float average 2.70, 1927 parity 2.27 restored (Caja closed 1914-1927 and again Dec 1929; Banco Central 1935).

## Missing (not interpolated)
- 1884 as a premium percentage (only "par" printed), 1880-1883.
- 1901-1940 annual series. No free page found that prints annual values: Wikipedia and Teseopress give only parity, the 2.70 period average and charts (images). The NBER chart "Exchange Rate, Paper Pesos per Gold Peso versus Par, 1900-1940" and della Paolera and Ortiz tables were not reachable as text (PDF chart / no free table found). 1901-1913: at the 2.2727 parity by law (Caja), but no annual quote was printed on the pages read, so none is recorded.
- Williams appendix tables (monthly premium) not read; the fetch covered text to about char 500,000 of 674,562.
- Salama (cdi.mecon.gob.ar) refused the connection, the UBA PDF was unreadable.

## Amateurismo marron evidence (amateurismo_R-ARG-GOLD.json, 11 rows)
Only the 1920s have any printed money: Boca 100, Racing 80, River 75, San Lorenzo 70 pesos per Sunday (undated press interview in es Wikipedia). Everything else is qualitative (prize after the match, viaticos, kit, nominal jobs, material incentives, a gifted suitcase), mostly from Servera's 2017 UTDT thesis citing Frydenberg and El Grafico. No 1890s or 1900s case was found: sources say the practice is "pre-1920" / 1910s. No named player with a named employer was found. Uruguayan cases on es Wikipedia (Penarol 1907, 1914) were left out as not Argentine.

## What ARG-PLAY-4 can use
- Display currency m$n with the era rate: 1891-1899 a moving rate (table above), from 1899 fixed 2.2727 paper per gold, 1914-27 about 2.70, 1927-29 2.27 (the AAFL era 1893-1900 uses 1893 = premium 224 i.e. 3.24 paper per gold, 1895 = 3.44; arithmetic only, not a printed value).
- For the amateurismo lever: payment per match in the 1920s is 70-100 m$n; earlier eras have forms only (prizes, jobs, viaticos), no amounts, so keep placeholder numbers.

## Fold (R-ARG-GOLD, 2026-12-06)
- `incoming/R-ARG-GOLD/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/amateurismo_R-ARG-GOLD.json`: 7 new, 0 identical, 4 differing, 0 squads unioned
- `proposed/economy_R-ARG-GOLD.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/amateurismo_R-ARG-GOLD.json: `Argentine clubs generally` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/amateurismo_R-ARG-GOLD.json: `Racing Club` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/amateurismo_R-ARG-GOLD.json: `Argentine clubs generally` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/amateurismo_R-ARG-GOLD.json: `Argentine clubs generally` differs from the top-level record (top-level kept, sources/notes merged)
