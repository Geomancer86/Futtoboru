# R-51: Argentina 10 (grounds 1893-1914, FAF/AFA tables 1912-14, births)

## Sources
Worked: es/en Wikipedia pages (clubs, stadiums, season pages) via the fetch tool and the MediaWiki API (coordinates, category members, page extracts).
Not worked: rsssf.org arg1912/1913/1914 pages (404, not retried); no ground-specific history sites were tried beyond Wikipedia.

## Counts
- grounds 16 new (Racing 2, Boca 4, Independiente 2, Estudiantes LP 2, Kimberley 1, Alumni 2, San Isidro 1, Porteño 2); no new record for Belgrano Athletic, Lomas, Quilmes or Gimnasia y Esgrima (staged grounds exist; source detail added by correction).
- `proposed/staging_corrections.json`: 18 entries (12 club notes linking each club to its grounds, 4 ground notes, 2 for Guillermo Dannaher: born 1890, confidence unverified).
- Places and coordinates are written in each ground's notes (grounds.json has no lat/lon fields): Avellaneda -34.6625,-58.3678; La Boca -34.6356,-58.3647; Wilde -34.7000,-58.3167; La Plata -34.9333,-57.9500; Hirschi stadium -34.9120,-57.9389; Palermo -34.5889,-58.4306; San Isidro -34.4667,-58.5167; Quilmes -34.7167,-58.2667 (all es Wikipedia API). Crucecita and Coghlan have no article; Chacarita/Boedo/Núñez have no coordinates in es Wikipedia.

## Grounds: what the sources give and do not give
- Opened/capacity are entered only where a page states them: Alsina y Colón 1906 (construction start), Estadio Crucecita 1911 (4,000 built), Estudiantes 1 y 57 25 Dec 1907, Boca Ministro Brin y Sengüel 1916. No landlord/rent amount for any ground; railway ownership only for Racing (Ferrocarril del Sud) and provincial ownership for Estudiantes' site.
- Conflicts kept in notes: Boca's return to La Boca 1915 (staged club note) v 1916 (es page); Estudiantes first match 5 Nov 1905 v Wanderers Nacional (es club page) v 7 Nov v Nacional Juniors at 19 and 53 (staged note); Estadio GEBA infobox 1916 v national-team use from 1910.
- Isla Demarchi: en "La Bombonera" names it as a Boca ground, the es stadium article does not describe Boca playing there (only a possible later site). The 1912 ground is the Observatorio Naval site (avenida España 2000).
- Belgrano Athletic, Lomas Athletic: es pages give no 1893-1914 ground; Belgrano's only named ground is the "Old Polo Ground" (1900 Tie Cup final); Lomas has the staged field, and the club's later calle Arenales headquarters and Longchamps field are 20th-century later.
- Not found: any capacity for Dársena Sur, Wilde, Crucecita-rented, Kimberley, Porteño, San Isidro fields; Wilde dates; Kimberley's later grounds; Racing's 1910-14 stadium work.

## FAF and AFA league tables 1912-14 (en Wikipedia season pages; tables tagged "citation needed"; AFA 1912-14 cross-checked with es Wikipedia, which agrees)
2 points a win, 1 a draw (implied by the rows). W/D/L from the pages.

### 1912 AFA, Copa Campeonato (champion Quilmes)
10 clubs entered (14 Apr - 11 Nov 1912, 30 matches in all); Estudiantes (LP), Gimnasia y Esgrima (BA) and Porteño left for the FAF (their matches annulled), Alumni lost its affiliation in the third round for not appearing. Six clubs finished; no relegation; Estudiantes (LP) promoted.
| Pos | Club | P | W | D | L | GF | GA | Pts |
|---|---|---|---|---|---|---|---|---|
| 1 | Quilmes | 10 | 7 | 1 | 2 | 24 | 8 | 15 |
| 2 | San Isidro | 9 | 5 | 1 | 3 | 16 | 22 | 11 |
| 3 | Racing | 10 | 4 | 2 | 4 | 24 | 16 | 10 |
| 4 | Estudiantes (BA) | 9 | 4 | 0 | 5 | 15 | 18 | 8 |
| 5 | Belgrano AC | 10 | 3 | 1 | 6 | 20 | 20 | 7 |
| 6 | River Plate | 10 | 3 | 1 | 6 | 8 | 23 | 7 |
Oddity: played counts sum to 58 (29 matches); no explanation on the page.

### 1912 FAF (champion Porteño after a playoff)
8 clubs, double round of 14 matches (start 14 Jul or 11 Jul, two dates on the page). Independiente and Porteño tied on 20 points; Independiente led on goal average, the playoff on 23 Dec 1912 at Estadio GEBA was suspended at 87 minutes at 1-1 when Independiente walked off over a disallowed goal, and the title went to Porteño. Argentino (Q), Atlanta, Independiente and Kimberley promoted.
| Pos | Club | P | W | D | L | GF | GA | Pts |
|---|---|---|---|---|---|---|---|---|
| 1 | Independiente | 14 | 9 | 2 | 3 | 33 | 12 | 20 |
| 2 | Porteño (C) | 14 | 8 | 4 | 2 | 24 | 10 | 20 |
| 3 | Estudiantes (LP) | 14 | 8 | 3 | 3 | 23 | 14 | 19 |
| 4 | Gimnasia y Esgrima (BA) | 14 | 7 | 4 | 3 | 26 | 18 | 18 |
| 5 | Argentino (Q) | 14 | 7 | 3 | 4 | 34 | 27 | 17 |
| 6 | Atlanta | 14 | 6 | 0 | 8 | 24 | 28 | 12 |
| 7 | Kimberley | 14 | 2 | 2 | 10 | 17 | 48 | 6 |
| 8 | Sociedad Sportiva Argentina | 14 | 0 | 0 | 14 | 6 | 30 | 0 |

### 1913 AFA (champion Racing; 15 clubs, 13 Apr - 28 Dec)
Format (es Wikipedia): a first round of 14 matches for all 15; then the top 11 split into Group A and B for the title, the bottom four (Group C) played for relegation, first-round points carried over. Belgrano AC and Quilmes withdrew at the start of the second round (their group matches awarded as losses). Group A tiebreaker Racing 3-0 River Plate 21 Dec (Estudiantes BA ground); final Racing 2-0 San Isidro 28 Dec at Alsina y Colón. Olivos and Riachuelo relegated; Huracán promoted. Top scorer Alberto Ohaco, 20.
First-round table:
| Pos | Club | P | W | D | L | GF | GA | Pts |
|---|---|---|---|---|---|---|---|---|
| 1 | Racing | 14 | 12 | 0 | 2 | 41 | 5 | 24 |
| 2 | San Isidro | 14 | 11 | 2 | 1 | 44 | 8 | 24 |
| 3 | River Plate | 14 | 10 | 4 | 0 | 30 | 7 | 24 |
| 4 | Belgrano AC | 14 | 8 | 2 | 4 | 34 | 16 | 18 |
| 5 | Boca Juniors | 14 | 8 | 2 | 4 | 29 | 16 | 18 |
| 6 | Platense | 14 | 8 | 2 | 4 | 36 | 25 | 18 |
| 7 | Quilmes | 14 | 8 | 2 | 4 | 29 | 21 | 18 |
| 8 | Estudiantes (BA) | 14 | 6 | 1 | 7 | 26 | 23 | 13 |
| 9 | Estudiantil Porteño | 14 | 5 | 3 | 6 | 32 | 33 | 13 |
| 10 | Banfield | 14 | 5 | 3 | 6 | 23 | 31 | 13 |
| 11 | Comercio | 14 | 4 | 2 | 8 | 26 | 34 | 10 |
| 12 | Ferro Carril Oeste | 14 | 1 | 4 | 9 | 16 | 31 | 6 |
| 13 | Ferrocarril Sud (Gran Sud) | 14 | 1 | 2 | 11 | 17 | 51 | 4 |
| 14 | Olivos | 14 | 1 | 2 | 11 | 10 | 49 | 4 |
| 15 | Riachuelo | 14 | 0 | 3 | 11 | 8 | 51 | 3 |
Second round (es): Group A Racing 31 (18 played) and River Plate 31, Platense 21, Belgrano* 18, Banfield 16; Group B San Isidro 32 (19), Boca Juniors 27, Quilmes* 18, Estudiantes (BA) 17, Estudiantil Porteño 17, Comercio 15; Group C Ferro Carril Oeste 9, Ferrocarril Gran Sud 8, Olivos 7, Riachuelo 5.

### 1913 FAF (champion Estudiantes de La Plata, first title; 10 clubs, 1 May - 21 Dec, 18 matches each, no relegation)
| Pos | Club | P | W | D | L | GF | GA | Pts |
|---|---|---|---|---|---|---|---|---|
| 1 | Estudiantes (LP) | 18 | 14 | 3 | 1 | 64 | 16 | 31 |
| 2 | Gimnasia y Esgrima (BA) | 18 | 11 | 6 | 1 | 49 | 19 | 28 |
| 3 | Argentino (Q) | 18 | 12 | 3 | 3 | 38 | 21 | 27 |
| 4 | Kimberley | 18 | 9 | 3 | 6 | 34 | 31 | 21 |
| 5 | Independiente | 18 | 7 | 5 | 6 | 39 | 33 | 19 |
| 6 | Hispano Argentino | 18 | 8 | 1 | 9 | 21 | 40 | 17 |
| 7 | Tigre | 18 | 6 | 3 | 9 | 23 | 38 | 15 |
| 8 | Porteño | 18 | 4 | 4 | 10 | 26 | 32 | 12 |
| 9 | Atlanta | 18 | 3 | 2 | 13 | 33 | 57 | 8 |
| 10 | Sociedad Sportiva Argentina | 18 | 0 | 2 | 16 | 15 | 52 | 2 |
Top scorer Guillermo Dannaher, 16 (Argentino de Quilmes). The en page's second-place and top-scorer lines are as printed there.

### 1914 AFA (champion Racing, second title; single round, 13 clubs finished, 29 Mar - 8 Nov)
Ferrocarril Gran Sud dissolved after seven rounds (matches annulled, 14 entered). Huracán promoted (Primera debut). No relegation. Top scorer Ohaco (20). The page's GF/GA columns do not sum to equal totals (251 v 247), so goal columns are flagged. Racing played Rosario Central (Copa Nicasio Vila holder) for the Copa Ibarguren.
| Pos | Club | P | W | D | L | GF | GA | Pts |
|---|---|---|---|---|---|---|---|---|
| 1 | Racing | 12 | 11 | 1 | 0 | 42 | 7 | 23 |
| 2 | Estudiantes (BA) | 12 | 10 | 1 | 1 | 34 | 12 | 21 |
| 3 | Boca Juniors | 12 | 5 | 5 | 2 | 19 | 11 | 15 |
| 4 | Banfield | 12 | 7 | 1 | 4 | 16 | 17 | 15 |
| 5 | River Plate | 12 | 6 | 2 | 4 | 15 | 12 | 14 |
| 6 | Huracán | 12 | 4 | 3 | 5 | 25 | 22 | 11 |
| 7 | Platense | 12 | 4 | 2 | 6 | 14 | 17 | 10 |
| 8 | San Isidro | 12 | 2 | 6 | 4 | 10 | 16 | 10 |
| 9 | Estudiantil Porteño | 12 | 3 | 4 | 5 | 14 | 23 | 10 |
| 10 | Quilmes | 12 | 4 | 2 | 6 | 14 | 24 | 10 |
| 11 | Belgrano AC | 12 | 1 | 6 | 5 | 14 | 20 | 8 |
| 12 | Ferro Carril Oeste | 12 | 2 | 2 | 8 | 17 | 30 | 6 |
| 13 | Comercio | 12 | 0 | 3 | 9 | 13 | 36 | 3 |

### 1914 FAF (champion Porteño, second title; 8 clubs, 5 Apr - 29 Nov, double round of 14)
Tigre was ejected after 14 matches and Argentino de Quilmes disaffiliated after 7 (neither in the table). Floresta promoted and stayed in the Primera although the rules had it relegated, because the two leagues reunified. Top scorer Ernesto Colla (Independiente), 12.
| Pos | Club | P | W | D | L | GF | GA | Pts |
|---|---|---|---|---|---|---|---|---|
| 1 | Porteño | 14 | 10 | 4 | 0 | 46 | 18 | 24 |
| 2 | Estudiantes (LP) | 14 | 9 | 3 | 2 | 31 | 16 | 21 |
| 3 | Independiente | 14 | 7 | 5 | 2 | 27 | 16 | 19 |
| 4 | Kimberley | 14 | 5 | 2 | 7 | 21 | 39 | 12 |
| 5 | Gimnasia y Esgrima (BA) | 14 | 4 | 3 | 7 | 19 | 20 | 11 |
| 6 | Hispano Argentino | 14 | 4 | 3 | 7 | 25 | 29 | 11 |
| 7 | Atlanta | 14 | 4 | 2 | 8 | 21 | 33 | 10 |
| 8 | Floresta | 14 | 1 | 2 | 11 | 11 | 33 | 4 |
FAF 1912-14 tables are from the en pages only (es pages for the FAF editions were not read). Champions already staged: Quilmes (AFA 1912), Porteño (FAF 1912, 1914), Racing (AFA 1913, 1914), Estudiantes LP (FAF 1913).

## Births (R-44 method on es/pl Wikipedia)
The es subcategories by decade only list a handful of 1910s men: Racing 1910s (15 pages: Arduino, Canavery, Croce, Hospital, Buruca Laforia, Marcovecchio, Ochoa, Ohaco, Olázar, the Perinettis, Reyes, Minondo, Vivaldo, Zabaleta), Boca 1900s/1910s, Estudiantes (only Hirschi), Independiente and Huracán (long category lists, nothing new for the staged placeholders), Alumni and Porteño es categories hold only modern men. Of the ~40 placeholders checked by name on es, pl and en Wikipedia, only one gave a sourced year: Guillermo Dannaher born 1890, died 1927 (es, en; correction proposed). Hospital's 1893 was already staged (es, en; pl says 1895). Pages with "?" births: Ricardo Pepe, Ricardo Naón, Gerónimo Badaracco, Carlos Guidi (pl); Francisco Taggino (es: siglo XIX); Francisco Crespo and Antonio Bruno (page exists, no birth). Missing on all three wikis: Muttoni, Sande, Lazcano, Bernasconi, Lamas, Leonardi, Polimeni, Johnston, Sayanes, Molfino, Reparaz, Piaggio, Apraiz, Gallardo, Rithner, Aldea, Molina, Povey, Morroni, Bello, Gil, Gallino, Rossi, Olivari, Burgos.
Jorge Luis Hirschi (born 7 Nov 1889 in La Plata, Estudiantes de La Plata, later president and the namesake of its stadium) is not staged as a man (es Wikipedia); a new people record would be a next step.

## Gaps and unsure
- No landlord/rent figures anywhere; Isla Demarchi grounds of Boca 1908-12 not sourced individually; Belgrano Athletic's grounds 1896-1914 (Pampa y Melián, Virrey del Pino land from 1902 per the staged note) have no es source.
- The 1912 AFA table is odd (played counts); the FAF 1912-14 tables lack a second source.

## Next
1. Boca grounds 1908-12 and Wilde dates from a Boca history site; Belgrano Athletic Virrey del Pino ground (club-history sites, CIHF bulletins).
2. Stage Jorge Luis Hirschi and the Racing/Boca 1910s men with pages (Arduino, Croce, Ochoa, Olázar, Perinetti brothers, Reyes, Vivaldo, Zabaleta, Bellocq, Benincasa, Brichetto, Busso, Calomino, Colla, Elli, Garasini, Tesoriere) and their births.
3. FAF 1912-14 es pages to give a second source for the three FAF tables.

## Fold (R-51, 2026-12-01)
- `incoming/R-51/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `grounds.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
