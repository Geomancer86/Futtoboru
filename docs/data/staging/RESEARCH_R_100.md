# R-100: France 1894-1914 (USFSA, rival bodies, Coupe Dewar, internationals)

Validated: `python tools/data/staging.py validate --incoming R-100` -> 0 errors.
Counts: events 97 (all `press`, news-only), clubs 34 (14 with en + es histories, 20 minimal), grounds 9, places 22, people 78 (69 with Wikidata births, 9 placeholders), squads 6 seasons (1904-05, 1906-07, 1908-09, 1909-10, 1911-12, 1913-14; capped men only).

Sources (fetch tool, no bot check or refusal): fr Wikipedia "Championnat de France de football USFSA" (palmares table and format text), "Coupe Dewar", "Comite francais interfederal", "Ligue de football association", "Championnat de France de football FGSPF", the per-year pages "Equipe de France de football en 1905 ... 1914", "Club francais", "Racing Club de France (football)", "Stade helvetique de Marseille", "Etoile des deux lacs", "Gallia Club (Paris)", "Olympique de Cette", "Cercle athletique de Paris", "Stade Bauer", "Stade de l'Huveaune", "Stade olympique Yves-du-Manoir"; en Wikipedia Le Havre AC, Racing Club de Roubaix, Red Star FC, Olympique de Marseille, Stade Rennais F.C., US Tourcoing, Olympique lillois, Parc des Princes, Racing Club de France, Cercle Athletique de Paris; Wikidata SPARQL (query.wikidata.org, normal fetch) for births, coordinates and 1901/1911 census values. Dead (404): en "USFSA football championship", fr "Trophée de France de football", fr "Football Club rouennais", en "Club français (football)". Gallia Club (disambiguation) gave the list only. The pages were read through the fetch tool's summariser, so scores and dates are as it reported them; two summaries of the same page disagreed on 1902 (see below).

Conventions as R-96: authority `press`, scope by country id (core id `france`), news-only events, men `unverified` with Wikidata ids as the cited source (no Wikipedia article was fetched per man), 1865 placeholders for men named without a found birth.

## Formats (for later competitions.json entries)
**USFSA championship (Union des societes francaises de sports athletiques, formed Nov 1890)**
- 1894: knockout of four to six Paris clubs (en R-13: four; fr page: six); final 2-2, replay Standard AC 2-0 White Rovers at Courbevoie, 6 May 1894 (staged in R-13). 1895: a donated trophy (James Gordon Bennett cup), Standard AC 3-1 White Rovers.
- 1896: league of nine Paris clubs, each pair once on neutral ground, January to April, Club francais eight wins from eight. 1897 and 1898: Paris championship decided by a play-off (Standard AC 3-2 White Rovers; Standard AC 3-2 Club francais).
- 1899: opened to the provinces: regional champions meet in knockout rounds at season's end. Three invited (Club francais, Iris Club lillois for the Nord, Le Havre AC for Normandy, which had no committee). Planned 15 April 1899 at the Parc des Princes; Lille forfeited (ball lost, match moved to Amiens, illness), Club francais refused to meet Le Havre: title awarded without a match.
- 1900-1901: three clubs (Paris, Nord, Normandy). 1902: four. 1903: nine. 1905: thirteen. 1908: eighteen. Finals mostly Nord champion v Paris champion until 1908; Roubaix five titles, Paris won 1905 (Gallia) and 1907 (RC France). 1909-1914: Marseille/Cote d'Azur/South-West clubs reach the final (Stade helvetique 1909, 1911, 1913; Stade raphaelois 1912; Olympique de Cette lost 1914); about 25 entrants (the infobox says 3 to 26). Extra time from 1902; replays after draws (1901, 1903).
- 1908-1913: the USFSA quit FIFA (7 June 1908) in solidarity with the English amateur body; the CFI represented France; USFSA men could not play for the national side. 1913: USFSA asked to join the CFI and entered its champion in the Trophee de France (1913 forfeited by Stade helvetique, replaced by FC rouennais; 1914 Olympique lillois won).
- Final league/regional feeder rules (Ouest, Sud-Ouest, Sud-Est, Littoral, Nord, Normandie, Cote d'Azur committees) were not in the text read.

**Coupe Dewar** (Paris knockout, announced Aug 1898, open to all clubs including foreigners excluded from official USFSA/FSAF cups): played Feb-Apr/May after the Paris championship; up to 14 clubs (1910); trophy kept after three wins in a row or four in all (the page also says five); Standard AC won the first trophy (fourth win, 1904), RC France the second (1905-07), a third was never awarded; from 1909 reserves and withdrawals; the LFA clubs left in 1910; wartime editions 1915-16 (1915 first reserves tournament; last final 24 Sept 1916).

**FGSPF** (patronages, Federation gymnastique et sportive des patronages de France): championship from 1905 on the table read (another page says 1901 and 64 teams by 1906); league-style until 1921 then a cup; no round format on the page. **CFI** founded 23 March 1907 (Charles Simon); Trophee de France 1907-1914. **LFA** (27 Aug 1910; Paris and suburbs; 1913-14 three series of 12, 20 and 36 clubs; winner to the Trophee de France); winners read only for 1911 and 1913 CA Paris and 1912 Red Star (from the club pages); the 1910 and 1914 LFA winners, and a fr "Championnat de France de football LFA" page, were not reached.

## Champions and finals (USFSA)
1894 Standard AC (2-0 White Rovers, replay); 1895 Standard AC 3-1 White Rovers; 1896 Club francais; 1897 Standard AC 3-2 White Rovers; 1898 Standard AC 3-2 Club francais; 1899 Le Havre AC (forfeit); 1900 Le Havre AC 1-0 Club francais (6 May, Courbevoie); 1901 Standard AC 6-1 Le Havre AC (after 1-1); 1902 RC Roubaix 4-3 a.e.t. RC France; 1903 RC Roubaix 3-1 RC France (after 2-2); 1904 RC Roubaix 4-2 United SC; 1905 Gallia Club 1-0 a.e.t. RC Roubaix (16 Apr, Parc des Princes); 1906 RC Roubaix 4-1 CA Paris; 1907 RC France 3-2 RC Roubaix; 1908 RC Roubaix 2-1 RC France; 1909 Stade helvetique 3-2 CA Paris; 1910 US tourquennoise 7-2 Stade helvetique (1 May, Parc des Princes); 1911 Stade helvetique 3-2 RC France (Marseille); 1912 Stade raphaelois 2-1 a.e.t. AS francaise; 1913 Stade helvetique 1-0 a.e.t. FC rouennais (Rouen); 1914 Olympique lillois 3-0 Olympique de Cette (Paris).

## Internationals
- France's first match, Belgium 3-3 France, 1 May 1904, and every match v Belgium 1905-14, and Italy v France 15 May 1910 / 29 Mar 1914, are already staged (R-96 and earlier batches); R-100 adds the 23 other matches 1905-1914: Switzerland 1905, 1908, 1911, 1912, 1913, 1914; England amateurs 1906, 1908, 1909, 1910, 1911, 1913; Netherlands 1908; Denmark 1908 (Olympic quarter and semi-final); Hungary 1911, 1914; Italy 1911, 1912, 1913; Luxembourg 1911, 1913, 1914. France played 36 matches 1904-14 by my count of the pages: 10 wins, 4 draws, 22 defeats (check when promoted).
- XIs found: only 12 Feb 1905, 7 May 1905 (the page prints two XIs) and 21 Apr 1907; the other pages give a year-squad with clubs but not who played which match (hence the six capped-men squad entries). 1906's photo caption names nine men without clubs.
- Capped men: 69 with Wikidata births; staged earlier (R-96): Guichard, Canelle, Verlet, G. Bilot, Davy, C. Bilot, Mesnier, Royet, Garnier, Cypres, Filez.

## Conflicts and unsure
- 1902 final: fr table 4-3 a.e.t.; another reading of the same page 3-3 settled in a third extra period. 1900 Coupe Dewar winner disputed (United SC credited elsewhere). 1907 Dewar final 2-0 or 4-0. 1901 final first-match and replay dates (14 April 1901 appears for both). 1894 clubs (4 v 6).
- Founding years: Le Havre AC 1884 (the club claimed 1872), US Tourcoing 1898 v 1902, Red Star Amical Club 1904 v 1907 (merger), CA Paris 1892/1896/1903/1905/1906, OM 1892 v 1899, Gallia Club 1896/1900. Stade Bauer opened 24 Oct 1909 (fr) v 25 Oct (en Red Star).
- Births: Sartorius (two Wikidata dates), Paul Romano (two values on one item), Henri Mouton (12 v 20 April 1881), Francis Vial (a 1850-01-01 placeholder value ignored), two items for Albert Eloy (Q2831147 b. 1892 used). Jan-1 values kept as year only (Crozier 1882, Jourde 1890, Sellier 1889). Victor Sergent b. England; Georges Bon no birthplace.
- Club mapping: 1904 and 1905 pages print FC Paris and CA Paris for the same club (mapped to `cercle-athletique-de-paris`); "RC Paris" = `racing-club-de-france`; "US tourquennoise" = `us-tourcoing`; "AS Bons Gars Bordeaux" and "Bons Gars Bordeaux" assumed one club (FGSPF champion 1909); "SM Puteaux"/"CS Maison-Laffitte" named in events only.
- Place `kind` and census: 1901/1911 figures exist on Wikidata only for Marseille and Saint-Ouen; Rouen has 1896 only; no other commune had a 1896-1914 population statement. Used 1911 (Marseille, Saint-Ouen) and 1896 (Rouen).
- 1913 England amateurs match: venue not on the page; 1911 Belgium 7-1 lists six scorers (not restaged here).

## Gaps (source ceiling)
- Season runner-ups/tables of the Paris, Nord, Normandie and Littoral championships; USFSA semi-finals and early rounds; Paris championship tables.
- FGSPF 1901-04 winners and a round format; LFA winners 1910 and 1914; CFI championships other than the Trophee de France; FCAF and FSAPF professional championship (1907 final: Club athletique du Sud 2-0 FC de Paris, as one summary said, unconfirmed; not staged).
- Grounds: Parc Jean Dubrule (Roubaix), Stade de Sanvic, Becon-les-Bruyeres (Courbevoie), Stade des Bruyeres (Rouen), Stade Brancion (Vanves), Standard AC and White Rovers grounds; capacities of most.
- Club founders of Standard AC (names), Gallia, Etoile des Deux Lacs beyond Biron/Simon/Delaunay. No Wikipedia pages fetched for the capped men (births from Wikidata only), no English-language pages for the fr-only clubs.
- No squads of any club for a season beyond the capped men; Tessier and D. Mercier (no first names), Union athletique intergadzarique, "Cercle des sports athletiques" not staged.

## Next
1. France 1914-1925 (Coupe Nationale, Coupe de France 1917-18, the FFF of 7 April 1919, 1920 Olympics, the 1919 USFSA final Le Havre AC 4-1 OM) plus the LFA 1910/1914 and FGSPF 1901-04 winners.
2. France's national-team XIs 1908-14 (match-by-match line-ups from the Equipe de France per-match pages, if a source gives them) and Rimet/Simon/Delaunay/Guerin as officials (first LFA, CFI and FIFA presidencies).
3. Regional championships (Nord, Normandie, Littoral, Bretagne) and early provincial clubs (Iris Club lillois, FC rouennais, Saint-Servan, Stade bordelais).

## Fold (R-100, 2026-12-02)
- `incoming/R-100/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 34 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 97 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 78 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1904-05/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1906-07/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908-09/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909-10/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911-12/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913-14/squads.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
