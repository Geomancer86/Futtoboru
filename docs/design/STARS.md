# Words and stars (D46)

Everything the game judges shows a quality word plus 1-5 stars (`PerceptionStars` + `StarRating`, one widget). How
spread the stars are depends on who observes (`PerceptionStars.of(range)`): narrow = exact stars, wide = sure stars
plus faint doubtful ones, never seen = "no opinion". Figures appear only with "Show figures" on (debug).
Helpers: `PerceptionCard.verdict(word, rating, figure, strong)` (word + stars), `starsWithWord` (dense rows: stars,
word on hover), `PerceptionStars.exact(attr)` (our own men, R-04), `PerceptionStars.onScale(value, cuts)` (other
scales: four cuts between five words; the middle of a word's band is its whole star).

| Screen | What is judged | Before STARS-01 | Who observes | Status |
|---|---|---|---|---|
| Squad list | 13 attributes per man | decimals "13.4", change "+1.5" | club (own men, exact) | **done**: stars, word on hover; change shows only its sign |
| Player detail (own man) | 33 attributes | integer + bar | club (exact) | **done**: band word + stars |
| Player detail | season mark, match log marks | "6.8" | everyone at the ground (exact) | **done**: Great/Good/Fair/Poor + stars |
| Match preview | each man of both elevens | slot rating "12.3", the other side's true figure too (a leak) | ours exact; theirs `ClubJudges.quality` | **done** (fixes the leak) |
| Match result | player ratings | "Name (6.8)" | everyone (exact) | **done**: name, word, stars |
| Personal details | reputation; committee confidence | "57 / 100"; "Satisfied (57)" | the football world; the committee (exact) | **done**: new words `pd_reputation_1..5` |
| Opposition card, candidates, retained list, trainer's note | men | word + stars | observer's range | done before (PT1-04, MD-01b, RET-02c) |
| Match preview | side strength | word from the true overall (a leak), no stars | ours exact; theirs our judges (`ClubJudges.quality` per man, unseen men widen it) | **done** (STARS-02): `MatchPreviewData.sideView`, five words + stars; the committee's "stronger side" compares the views too ("too little seen" when unseen) |
| Squad list / team sheet, player detail | condition, spirits | word, no stars | trainer (own men, exact) | **done** (STARS-02): word + stars (`ConditionWords.STAR_CUTS`, `SpiritsWords.STAR_CUTS`) |
| Squad list, player detail | fan love | tier number 0-5 | the crowd (exact) | **done** (STARS-02): one star a tier, tier word on hover (list) or beside (detail); unknown = no stars |
| Player detail | last ratings sparkline | bar heights | everyone | **done** (STARS-02): each bar's word + stars on hover, a caption "Good on average (Holding steady)" |
| Shortlist | club view summary | words, no stars | club consensus | **done** (STARS-02): `PerceptionCard.areas`, the summary on hover; ranges with the toggle |
| Training | trainer, trainer applicants, squad condition | word, no stars | committee (trainer, exact) / secretary (applicant by letter, +-3 points, placeholder) | **done** (STARS-02) |
| Committee screen | confidence chip | word, no stars | the committee (exact) | **done** (STARS-02): chip + stars |
| My applications | match to the post | "73%" | the club's committee (exact) | **done** (STARS-02): fit words `jobs_fit_1..5` + stars; the % only with "Show figures" |
| Job board, club browser | clubs (standing) | none shown | the secretary, by hearsay (our club's contact) | **done** (STARS-03): `engine/jobs/ClubHearsay`, a pure function of the league place and recent results, the founding year, the ground's size, the gates the paper reported and how often we met them (each match narrows the spread); no hidden value behind it. Five words `club_standing_1..5` + stars, the sources on hover, the figure only with "Show figures"; weights placeholder (D30). D31: no AI system weighs another club's standing yet (AI clubs appoint from their pools, AI men do not choose posts); one that does reads `ClubHearsay` |
| Player detail | fan meter (towards the next tier) | bar + "37% of the way to..." | the crowd (exact) | **done** (STARS-03): words `player_fan_meter_1..5` ("halfway to Crowd idol") + stars; the % only with "Show figures" |
| Club Info / Club Detail ground card, club front page, match result, ground panel | ground capacity, pitch, accommodation | capacity figure 10,000 | the secretary by report; each visit narrows (engine/grounds/GroundView), own ground exact | **done** (STARS-04): five words ground_size_1..5 + stars; the figure only with Show figures. Pitch and accommodation are stored nowhere: 
ot known, no stars, no number (the day a ground record carries one, GroundView.Facts takes it). Cuts and widths placeholder (D30) |
| Referees and umpires | the officials of a fixture (strictness, eye) | none before REF-01 | the secretary, by hearsay; each match the man stood at for the club narrows the spread, the club's own umpire exact | **done** (REF-01): `engine/officials/MatchOfficials`, a pure function of the fixture (no save field, no draw; AI fixtures alike): a referee from the pool, each club's umpire a committee man (not president/treasurer) for the season, else from the pool. Manner word `official_manner_1..5` from strictness, eye word `official_eye_1..5` + stars from the eye ("Firm ★★★★☆, misses little"). Shown on the match preview (`OfficialsCard`), the result facts, the ticker (kick-off, appeals) and the report. Pool `resources/officials/officials.json` (invented names, traits placeholder, D30). No effect on results yet; the ECS `Officials` takes no names or traits |
| The press | newspaper reliability | no screen shows one | to set per feature | later: Newspaper has no reliability value; the paper view (NewspaperView) is another lane's, so a press rating hooks there when data exists |
