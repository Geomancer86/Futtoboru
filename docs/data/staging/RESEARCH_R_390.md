# R-390: club gap fill after R-383 (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org; no bot check or refusal). Pages came through the fetch tool's small summariser, so every fact is `unverified`. No people, matches or squads. Page titles were taken from the links on the 2026 league pages (A Lyga, Eliteserien, Veikkausliiga, Besta deild karla, Latvian Higher League, Meistriliiga, Kazakhstan Premier League, Belarusian Premier League, League of Ireland Premier Division), never guessed.

## (1) Alias check: decided from the link targets and the club pages
All twelve probable matches are the staged ids; none needs a new record.
- KFUM: league link `KFUM-Kameratene_Oslo` = staged `kfum-oslo` (full name KFUM-Kameratene Oslo, founded 1939).
- HJK: link `Helsingin_Jalkapalloklubi` (top-scorer table `HJK_Helsinki`) = `hjk-helsinki` (same article, full name Helsingin Jalkapalloklubi).
- KR: link `Knattspyrnufélag_Reykjavíkur` = `kr-reykjavik` (same source page).
- Žalgiris: league link `FK_Žalgiris` = `fk-zalgiris-vilnius` (same source page); Kauno Žalgiris is the separate `FK_Kauno_Žalgiris` = `fk-kauno-zalgiris`.
- Džiugas: `FC_Džiugas_Telšiai` (staged under `FK_Džiugas_Telšiai`, Telšiai) = `fk-dziugas-telsiai`.
- Šiauliai `FA_Šiauliai` = `fa-siauliai`; Riga `Riga_FC` = `riga-fc` (the intro links `FK_Riga`, not read); Tukums 2000 `FK_Tukums_2000` = `fk-tukums-2000`.
- Flora: link `FC_Flora`, a main article (not a redirect page) with infobox name FC Flora Tallinn, founded 10 March 1990 = `fc-flora-tallinn`.
- Astana `FC_Astana` = `fc-astana`; Zhenis / Jenis: link `FC_Zhenis`, article hatnote "Not to be confused with FC Astana", founded 1964 as Dinamo, Astana names 1997/2006/2010/2011, Zhenis again 2021 = `fc-zhenis` (staged under the title `FC_Jenis`, same club). Zhenis is **not** staged again; Astana 2009 is a different club.
- Dundalk: link `Dundalk_F.C.` = `dundalk-gnr` (same source page).
- Elimai: the page title is `FC_Elimai` (article name FC Yelimay) = `fc-yelimay`, already staged (R-352). So it was never a gap.
- Dnepr Mogilev: `FC_Dnepr_Mogilev` is a new club (Mogilev, founded 1960), not `fc-maxline-vitebsk`.
- Nõmme United is not `nomme-kalju-fc` (different article and club).

## (2) New records (15 clubs, 15 grounds, en + es histories)
Keflavík (`knattspyrnudeild-keflavik`), Þór Akureyri (`thor-akureyri`), TransINVEST (`fk-transinvest`), Ogre United (`ogre-united`), Nõmme United (`fc-nomme-united`), Baranovichi (`fc-baranovichi`), Belshina Bobruisk (`fc-belshina-bobruisk`), Dnepr Mogilev (`fc-dnepr-mogilev`), Caspiy (`fc-caspiy`, the league page also prints Kaspiy), Irtysh Pavlodar (`fc-irtysh-pavlodar`), Altai (`fc-altai`), Minija (`fk-minija-2017`), Valmiera (`valmiera-fc`), Viimsi (`viimsi-jk`), PK-35 (`pk-35`). One ground each, with the printed capacity (Keflavíkurvöllur "built 1968" and Viimsi 2015 as opened; all others opening not printed). No coordinates read.

## Gaps and notes
- Baranovichi's printed name list has gaps and overlaps, so it is in the club notes, not `nameHistory`. Dnyapro Mogilev (2019 merger) and the Viimsi merger are in notes.
- Keflavík: nicknames, name changes not printed. Þór: titles and opening year not printed. TransINVEST: colours, relegation year not printed. PK-35: Algeco Areena (previous ground) printed without capacity, no ground record; the 1999 FC Jokerit is in the notes only (no Jokerit club staged).
- Altai's page says it merged "Spartak Semey" (1964) and Vostok; whether that Spartak Semey is `fc-yelimay` (named Spartak 2008-2022) is not printed, left undecided.
- Caspiy page: promoted 2019 (intro) against returned 2020 (body), as printed. Irtysh page read to character 100,000 of 113,560.
- Colours were printed only for Baranovichi, Minija, PK-35, Keflavík.

## Next
1. Second-division and cup clubs of the same seasons, e.g. Kuressaare, Tallinna Kalev, Tartu Tammeka, Babrungas Plungė (check with `remaining_clubs.py` first).
2. Earlier names of Baranovichi and the Kazakh clubs from a second page, if one exists.

## Fold (R-390, 2026-12-03)
- `incoming/R-390/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
