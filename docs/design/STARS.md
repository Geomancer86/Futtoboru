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
| Match preview | side strength | word, no stars (true overall, other side too) | committee | later: stars from the eleven's views |
| Squad list / team sheet | condition, spirits | word, no stars | trainer | later |
| Squad list, player detail | fan love | tier number 0-5 | the crowd | later: tier word + stars |
| Player detail | last ratings sparkline | bar heights | everyone | later (a graph, not a figure) |
| Shortlist | club view summary | words, no stars | club consensus | later: `PerceptionCard.areas` |
| Training | trainer, trainer applicants | word, no stars | committee / secretary | later |
| Committee screen | confidence chip | word, no stars | the committee | later |
| My applications | match to the post | "73%" | the club's committee | later: word + stars |
| Job board, club browser | clubs (standing, strength) | none shown | the secretary, by hearsay | later |
| Grounds, referees and umpires, the press | ground, officials, press view | not in the UI yet | to set per feature | later (new features use the form from the start) |
