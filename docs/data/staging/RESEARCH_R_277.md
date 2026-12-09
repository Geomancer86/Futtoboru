# R-277: Asia and the Middle East domestic football to 2002 (partial)

Validated: `python tools/data/staging.py validate --incoming R-277` -> 0 errors. Every page read through the fetch tool (a small model's read of each en.wikipedia page); numbers as printed, conflicts kept as printed. Pages longer than 100,000 characters were read only to that point. Dates not printed are year-end with `dateCertainty: year`. Where the fetch model filled a blank from a second table (Calcutta League repeated years) the event says so.

## Done (77 events, 20 clubs en + es, 11 grounds)
- India (1.0 era first): every Durand Cup final 1888-1913 and IFA Shield final 1893-1913 as its own event (finalists and scores as printed; 11 Durand rows print only one team with no winner/runner-up marker, kept that way, so the older 1892-1950 winners event reads some of them as winners); Durand 1914-1950 finalists and IFA Shield 1914-2002 finals in one event each (replays, void/abandoned years, joint winners, awards); Calcutta Football League founded 1898 and every champion to 2002; Sovabazar's 1892 Trades Cup; Mohammedan SC (22 Feb 1891) and East Bengal (1 Aug 1920) founding events; National Football League 1996 with champions to 2002-03. Clubs East Bengal, Mohammedan SC; grounds East Bengal Ground, Salt Lake Stadium, Mohammedan Sporting Ground. Mohun Bagan's 1911 Shield event and the club were already staged (R-155) and are not duplicated; Mohun Bagan's page read here has nothing after 1911.
- China: national champions 1951-2002 (all pre-1987 years as printed on "List of Chinese football champions"), 1951 national conference, 1987 Jia-A, 1994 professional league with champions and runners-up to 2002, 1987-93 runners-up; Hong Kong First Division from 1908-09 with champions and runners-up to 2002-03 (staged under country `china`, no hong-kong slug exists). Clubs Shanghai Shenhua, Shandong Taishan (Luneng), South China AA, Happy Valley AA; ground Shanghai Stadium.
- Iran: Takht Jamshid Cup 1973-78 (champions, runners-up, third), Qods League 1989, Azadegan League 1991-2001 with runners-up, Pro League 2001-03. Clubs Sepahan, Saipa; ground Shahid Dastgerdi. Persepolis, Esteghlal, PAS Tehran, Bahman were already staged; their staged histories were not changed.
- Saudi Arabia 1974-2003 champions and runners-up; Qatar 1963-2003 champions; UAE 1973-2003 champions with runners-up; Bahrain 1956-2003; Jordan 1944-2003; Syria 1966-2003; Lebanon 1933-2003; Thailand Kor Royal Cup 1916 and league 1996-2003 with runners-up; Malaysia: Malaya/Malaysia Cup every final 1921-2002 with venues; Singapore S.League 1996-2002 and Singapore Cup 1998-2002; Vietnam league 1980 and the North/South championships. Clubs Al Ain, Al-Shabab Riyadh, Al-Ahli (Saudi), Qatar SC, Al-Rayyan, Muharraq, Al-Faisaly, Al-Wehdat, Al-Jaish (Syria), Al-Karamah, Nejmeh, BEC Tero Sasana, Selangor FA, Singapore Armed Forces FC; grounds Sheikh Khalifa International, Al-Shabab Club, Suheim bin Hamad, Al Muharraq, Amman International, Al-Fayhaa, Stadium Merdeka, Shah Alam, Choa Chu Kang.
- Skipped on purpose: Japan (JSL), South Korea (K League 1983-2002) and the Asian Club Championship finals 1967-2002 (already staged: R-223 and the era events, checked by grep); Iraq, Kuwait, Indonesia, North Korea (R-272).

## Countries without a club in staging after this batch
Bahrain (now Muharraq), Jordan, Syria, Lebanon, Malaysia, Singapore, Vietnam have their first club here. Still no staged club: Oman has Oman Club only; Vietnam none (Cang Sai Gon, The Cong), Hong Kong has two. Country slugs: all used here exist in core countries.json (Hong Kong has none, so `china`).

## Gaps
- Iran: champions 1972-73 and 1978-79 to 1988-89 not printed on the pages read (the 1978-79 season was abandoned; 1979-88 Tehran/provincial leagues not read); Persepolis/Esteghlal/Taj histories not deepened.
- Saudi, Qatar, UAE, Bahrain, Jordan, Syria, Lebanon: runners-up not printed for most; club counts per season mostly not printed; Qatar 1974-75 no champion listed; Lebanon years absent from the table are not stated to be unplayed except 1975-87; Jordan and Syria cups not read. Al-Hilal, Al-Nassr, Al-Ittihad, Al-Ettifaq, Sharjah, Al-Wasl, Al-Nasr, Al-Wahda (UAE), Al-Gharafa, Al-Arabi (Qatar), Ansar, Homenetmen (404 on the guessed pages), Riffa, Al-Ahli (Bahrain) and Al-Sadd were not deepened or staged.
- Malaysia: league champions 1982-2003 (Malaysian League, Semi-Pro, Liga Perdana) not found (the Super League page lists only 2004 on); Singapore pre-1996 league (FAS Premier League, National Football League 1975), Singapore Cup before 1998 not found; Hong Kong Senior Shield and FA Cup not read.
- Vietnam: champions list not extracted; Thailand: Kor Royal Cup winners not read, Thai FA Cup history not read.
- China: no club pages for Dalian, Bayi, Liaoning deepening, Beijing; 1983 and gap years not explained on the page; the pages disagree on 1994 champion name. Chinese runners-up before 1987 not read.
- India: Mohun Bagan after 1911, Durand Cup after 1950, Federation Cup, Santosh Trophy, Trades Cup winners not read; Calcutta FC page read says the club merged in 1965 into Calcutta Cricket and Football Club (staged calcutta-fc not changed). Salt Lake and Mohammedan ground capacities conflict on the pages. Coordinates not read for any ground; no places staged.
- Grounds figures are the capacities printed today (club pages), not those of the years the clubs used them.

## Unsure id pairs
None added; no club name matched an existing staged or core id (checked by name against clubs.json). Al-Ahli Saudi is `al-ahli-saudi-fc`, separate from `shabab-al-ahli-dubai` and Al Ahly of Egypt.

## Next
1. Remaining Gulf and Levant club pages (Al-Hilal deepen, Al-Nassr deepen, Al-Sadd, Al-Arabi Qatar, Al-Gharafa, Sharjah, Al-Wahda, Riffa, Homenetmen, Ansar, Al-Ittihad Aleppo) and Iran 1979-88 leagues plus Takht Jamshid season pages.
2. Malaysia Premier League 1982-2003 season pages, Singapore FAS league 1975-95, Hong Kong Senior Shield/FA Cup, Vietnam champions by season, Thailand Kor Royal Cup winners.
3. India: Mohun Bagan 1912-2002 (Federation Cup, Santosh Trophy winners), Durand Cup 1951-2002, Trades Cup, Cooch Behar Cup.

## Fold (R-277, 2026-12-02)
- `incoming/R-277/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 77 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
