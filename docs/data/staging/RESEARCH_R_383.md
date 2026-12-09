# R-383: calendar-year leagues and cups 2026 (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org; no bot check or refusal met); text on fetched pages treated as data. Pages came through the fetch tool's small summariser (windows of 100,000 characters via `offset`), so every figure is `unverified`. Events only (`incoming/R-383/era/events.json`, 24 `press` news events, effects empty); no people, clubs or squads. League tables typed into scratch files (`.scratch/`, untracked) and checked in code: P = W+D+L, 3W+D less printed deductions = points, points in order, GF sum = GA sum and wins = losses on full leagues; Veikkausliiga and Besta deild round tables: the first three checks, plus the two rounds' GF sums against their GA sums. Every checked table came out equal (no exception, no deductions printed anywhere). Nothing of these 2026 seasons was staged before (grep of `era/events.json`); Sweden's 2025-26 Svenska Cupen final was already staged (`press-20260514-sweden-svenska-cupen-final-2025-26-mjallby-hammarby`), skipped.

## Staged
- Leagues (champion, full tables, Europe, relegation, play-offs as printed): Allsvenskan, Veikkausliiga (regular season, championship round, relegation round, play-off), Besta deild karla (regular season and both rounds), League of Ireland Premier and First Division (plus one play-off event), A Lyga (plus Toplyga play-off event), Virslīga (plus relegation play-off event), Meistriliiga (plus play-off event), Belarusian Premier League, Kazakhstan Premier League.
- Eliteserien 2026 is **unfinished**: every club 28 of 30, table updated to 30 November 2026, no champion declared (Bodø/Glimt lead); staged as an unfinished-leaders event with the table as printed.
- Cup finals: Norway 2025-26 (Bodø/Glimt 3-3 Brann aet, 4-2 pens; both XIs and benches with shirt numbers, tied to the clubs), Finland 2026 (Inter Turku 1-0 HJK), Iceland 2026 (winners Breiðablik only), FAI Cup 2026 (Derry City 1-0 Waterford, semi-finals), Lithuania 2026 (Kauno Žalgiris 3-0 Minija), Latvia 2026 (Auda 2-0 Riga FC), Estonia 2025-26 (Flora 5-1 Paide Linnameeskond), Belarus 2025-26 (BATE Borisov, 8-7 on penalties), Kazakhstan 2026 (Ordabasy 4-1 Kaisar).

## Defects left as printed
- Eliteserien: unfinished (see above); the relegation play-off of the 14th club has no date or result; the page says statistics are correct as of 7 September 2026 while the table is dated 30 November.
- Allsvenskan: the play-off round 2 (Örgryte IS v Varbergs BoIS, 3 and 6 December) is not played on the page.
- Veikkausliiga: top scorer conflict (infobox Karjalainen 7, scorers table Akinyemi 13); infobox date "correct as of 23 May 2026" against complete tables.
- League of Ireland: the Premier Division page dates the UCD v Drogheda play-off 7 November, the First Division page 6 November (and 7 October in its introduction); event dated 6 November. First Division page: infobox match and goal counts do not reconcile with the table; maintenance notice about possibly AI-generated text.
- A Lyga: FK Riteriai withdrew (row of zeros, not staged as a table row); end date 8 November precedes the play-off. Virslīga: RFS and Riga show 35 played, the other eight clubs 36 (as printed; both rows check). Maintenance notices (possibly AI-generated text) on the Lithuanian, Latvian and Kazakh pages. Virslīga page lives at `2026_Latvian_Higher_League` (`2026_Virslīga` is a 404).
- Belarus: relegation play-off (Arsenal Dzerzhinsk) with no result; promoted clubs not printed. Kazakhstan: no play-off results; the league page spells Jenis, the cup page Zhenis.
- Cups: the Finnish 2026 season page text read stops in the early rounds, so only the finals-list row (date, score, venue, attendance) and the infobox are staged; the Icelandic 2026 final has no page (red link), only the winner is printed, event dated at year level (2026-12-31 placeholder); Lithuanian 2026 final date not printed (year-level placeholder dated 2026-11-30); Estonian, Belarusian and Latvian goals/shoot-out lists carry no club labels (given as printed, the Belarus shoot-out lists unattributed). XIs are printed only for Norway.
- Dead names (404): `2026_Virslīga`, `2026_Icelandic_Men%27s_Football_Cup`, `2026_Icelandic_Cup`, `2026_Icelandic_Football_Cup`, `2026_Mjólkurbikar_karla`, `2026_Finnish_Cup_final`, `2026_Lithuanian_Football_Cup`, `2026_Lithuanian_Cup`, `2026_Latvian_Football_Cup`, `2026_Latvian_Cup`, is.wikipedia `Mjólkurbikar_karla`.

## NOT reached
Eliteserien relegation play-off and the last two rounds; Allsvenskan play-off round 2; Finland, Iceland, Lithuania, Latvia, Estonia, Belarus, Kazakhstan cup XIs and goal scorers; the Icelandic cup runner-up, score and date; Finnish cup line-ups; the pages' text after character 100,000 (Allsvenskan, Eliteserien, Veikkausliiga, Besta deild, Premier/First Division after 100,000 not read except as noted).

## Club names (alias check: `tools/data/remaining_clubs.py`, name, fullName, nameHistory, staged + core)
Matched exactly one staged or core id (not listed): 118 names, including Odds Ballklubb (`odds-ballklubb`, written "Odd" on the page), Sarpsborg 08 (`sarpsborg-08-ff`), Bodø/Glimt (`fk-bodo-glimt`), Inter Turku (`fc-inter-turku`), KuPS (`kuopion-palloseura`), Breiðablik (`breidablik-ubk`), BATE Borisov (`fc-bate-borisov`), Ordabasy (`fc-ordabasy`).

Contains-match only, ids probably right (by country, not confirmed): KFUM (`kfum-oslo`), HJK (`hjk-helsinki`), KR (`kr-reykjavik`), Žalgiris (`fk-zalgiris-vilnius`, not `fk-kauno-zalgiris`), Džiugas (`fk-dziugas-telsiai`), Šiauliai (`fa-siauliai`), Riga (`riga-fc`, not `skonto-riga`), Tukums 2000 (`fk-tukums-2000`), Flora (`fc-flora-tallinn`), Astana (`fc-astana`; `fc-zhenis` also carries the name Astana in its history, not the same club), Zhenis / Jenis (`fc-zhenis`, spelling variant, not confirmed), Dundalk (`dundalk-gnr`, as in R-350, not confirmed). Dnepr Mogilev is not `fc-maxline-vitebsk` (that club's "Dnepr" names are Rogachev and Vitebsk lineage).

No staged id (16): Keflavík (Iceland), Þór Akureyri (Iceland), TransINVEST (Lithuania), Ogre United (Latvia), Nõmme United (Estonia), Baranovichi, Belshina Bobruisk, Dnepr Mogilev (Belarus), Elimai, Jenis (see above), Kaspiy, Irtysh, Altai (Kazakhstan), Minija (Lithuania cup finalist), Valmiera (Latvia), Viimsi (Estonia), PK-35 (Finland, Ykkösliiga). Also cup-only: none else.

## Next
1. R-383b: the missing cup finals' details (Finland 2026 line-ups, Iceland 2026 runner-up/score/date via another page, Lithuania final date), Eliteserien final rounds + relegation play-off once played, Allsvenskan play-off round 2, Belarus relegation play-off, Kazakhstan First Division/play-offs.
2. Club records for the 16 unmatched clubs above and the champions of 2026 (Inter Turku and Ordabasy exist; check Cork City, UCD, FCI Levadia).
3. Second divisions 2026 of the same countries (Norway OBOS-ligaen, Superettan, Ykkösliiga, Lengjudeild, I Lyga, Esiliiga, Latvian First League).

## Fold (R-383, 2026-12-03)
- `incoming/R-383/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
