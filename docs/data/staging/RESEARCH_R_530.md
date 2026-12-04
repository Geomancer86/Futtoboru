# R-530 (PACK B, D56): new countries follow-up, 1898-1905

Branch `ws/R-R-530`, 2026-12-04. Sources (fetch tool only): en/de/fr/nl/da/hu/es Wikipedia (club articles, season pages, raw wikitext of the table pages for link targets), RSSSF (Belgium final tables and foundation list, Switzerland zwit1901/02/03/05, Hungary 1901-10 tables, Argentina arg1899/1902/1904, Czech champions and Czechoslovakia 1896-1917, Habsburg Challenge Cup, Uruguay derby list and history). No dead site touched. Web search used only to find page URLs, never as a source.

## 1. Club foundings (R-526's 30 placeholders) -> `proposed/staging_corrections.json`
50 rows (`applied: false`, `old` copied by script from clubs.json / events.json): `founded` and a `notes` append for the clubs where a page prints a year, `notes` only elsewhere; one `nameHistory` row (fc-st-gallen).
- Founded set: Skill Bruxelles 1896 (fr), Verviers FC 1896 (en, RSSSF), Olympia Bruxelles 1897 (fr, RSSSF), BSC Old Boys Basel 1894 (en), Blue Stars St. Gallen 1901 (de), Hercules 1882 (nl; the Utrecht club, football from 1889), Velocitas 1895 (nl; Breda), Quick 1890 1890 (nl; Amersfoort, 1 Oct lead v 17 Oct infobox), RKVV Wilhelmina 1897 ('s-Hertogenbosch), Ajax Sportman Combinatie 1892 (Leiden), U.D. 1875 (Deventer, 13 Oct), Magyar Uszo Egylet 1893 (football from 1898), Budapesti SC 1900 (hu), Fovarosi TC / Terezvarosi TC 1902 (hu), Osterbros Boldklub 1894 (da: 1 Sep 1894, Osterbro).
- DECIDED from pages: `vereinigte-fc-st-gallen` = `fc-st-gallen` (de: merger 1898 with FC Phoenix, renamed 22 Jun 1903); `teutonia-montevideo` = `deutscher-fussball-klub-montevideo` (en link + staged es nameHistory Sport Club Teutonia 1905-06); `fovarosi-tc` = `terezvarosi-tc`; `ajax-sportman-combinatie` is the Leiden club, NOT ajax-amsterdam (pages describe Leiden; the staged ajax-amsterdam note claiming the 1902-08 tables name it is corrected by a note row); quick-1890-nl (Amersfoort, 1890) and quick-den-haag (The Hague, 1896) stay separate. `american-wanderers-zuerich` is a successor of Anglo-American Club Zuerich (new team of former players for 1903-04), kept apart; `fc-neuchatel-ch` is NOT Neuchatel Xamax (FC Cantonal 1906), the en table link is anachronistic.
- Relations are in notes (staging has no club-merge tool): the PM merges ids if wanted. "Probable" ties (Velocitas, Quick 1890, U.D., Wilhelmina, Hercules) rest on the en table page's own wikilink plus the club article; the club articles name no divisions.
- No page found (red links in de season pages, 404 on en/de): Fire Flies Zuerich, Fortuna Basel, Excelsior Basel, International Zuerich, Kickers Zuerich, Weissenbuehl Bern, FC Genf, Boldklubben Dana; Floria Biel only as a club merged in 1907 into Vereinigter FK Biel (FC Biel-Bienne, 13 Nov 1896 is the merged club). RSSSF Belgian list has '1896 Skill FC Molenbeek [merged with Daring]': not tied to Skill Bruxelles.

## 2. Competitions as press events -> `era/events.json` (33)
- Bohemia (8): Bohemian finals of the Challenge Cup 21 Oct 1900 (Slavia 13-1 CAFC), 10 Apr 1904 (CAFC 4-4 Sparta) and replay 24 Apr 1904 (Sparta 4-0); Prague championship 1898-1902 (mini tables as RSSSF prints; 1903-05 none). Ids: slavia-prague, sparta-prague only; CAFC Vinohrady, AFK Karlin, AC Praha, Union Zizkov have no record.
- Austria (3): Tagblatt-Pokal (OeFU league) 1900-01, 1901-02, 1902-03 final tables (all checks pass); the Challenge Cup finals were already staged. No Vienna/Lower Austria championship exists on the pages read. Wiener FC 1898, Graphia, Hernalser, Deutscher SV no records (Wiener FC 1898 v 'FC 98' of RSSSF not tied).
- Berlin VBB 1898-99 to 1904-05 (7): final tables (groups for 1901-02 with the final), checks in code. 1900-01 fails goals for = against (219 v 221) as printed (quote column confirms the against figures): kept, flagged. Goals/points decoded from the tool's trailing-zero print (equal totals + 2W+D). Other Berlin bodies (DFuCB 1898-1902, MFB 1902-05): champions list only, one event.
- Hamburg-Altona (7): champions by class 1898-99 to 1904-05; no tables, finals or dates on any page read.
- Suddeutsche Meisterschaft (6): 1898-99 to 1904-05 rounds and finals (dates as printed), champions Freiburger FC, (disputed) 1899-1900, Karlsruher FV x4; regional rounds of 1902-03 summarised only.
- Gaps: DFuCB and Maerkische season pages, Hamburg tables, DFuCB Second Class; Vienna cup (Neues Wiener Tagblatt-Pokal 1900 per en football in Austria is this league); Hungarian tournament finals (16 Nov 1902 Ferencvaros 1-0 33 FC, 11 Apr 1905 MAC 3-0 MUE in the RSSSF Challenge Cup page) not staged.

## 3. RSSSF cross-check of the 10 failing tables (8 correction rows on events)
- Fixed (RSSSF passes the checks; the dated results agree): Argentina 1902 (Belgrano GF 7 not 17), Argentina 1904 (Belgrano W9 D1 L0), Belgium 1901-02 group B (Liege GF 13 not 16), Hungary 1902 (MUE GA 5 not 8), Switzerland 1900-01 West (Bern GA 12, Servette 10-14 counting the forfeit award, Neuchatel GA 10), 1901-02 Central (YB 28-10, Basel 17-9, Old Boys 22-6, Fortuna 12-26), 1902-03 West (Neuchatel D2 L0), 1904-05 final (Grasshopper 4-2).
- Not fixed: Belgium 1899-1900 group A (RSSSF prints the same 90 v 92); Argentina 1899 (RSSSF prints two versions that both balance, Belgrano 10-2 + Lanus 1-5, or Belgrano 8-2 + Lanus 1-3; Wikipedia mixed them: no page decides).

## 4. Uruguay 1903 play-off
28 Aug 1904: es Wikipedia ('se fijo para el 28 de agosto de 1904', Field del Albion, 3-2) and RSSSF Uruguayan derby list (28/08/1904, Montevideo, 'Uruguayan Championship (1903 final)') against en Wikipedia 29 Aug. The staged event (28 Aug) stays; no correction row. The staged event note's mention of the 29 Aug conflict can stand as a recorded slip of the en page.

## Next
1. DFuCB Bundesmeisterschaft 1898/99-1901/02 and Maerkische 1901/02-1904/05 season pages (de Wikipedia titles 'Bundesmeisterschaft des DFuCB 1898/99', 'Maerkische Fussballmeisterschaft 1901/02').
2. Hungarian and Bohemian Challenge Cup tournament finals as events; club records for CAFC Vinohrady, AFK Karlin, Wiener FC 1898, Graphia.
3. Swiss club pages in fr (Fire Flies, Fortuna Basel, Excelsior, International) and the RSSSF Belgium names list for Skill Molenbeek.

## Fold (R-530, 2026-12-04)
- `incoming/R-530/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 33 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 58 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
