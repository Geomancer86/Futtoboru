# Playtest 2026-12-01, sitting 1 (producer)

Builds: `4fdd58f6` (first try), `90dcd712` (re-test after PT1-01..03). Script: [PLAYTEST.md](../PLAYTEST.md) sitting 1.
The sitting stopped twice on UI bugs, so the clock (first kick-off) and the "why" questions were not filled in yet.

## Round 1 (build 4fdd58f6), fixed in 90dcd712
| Id | Screen | Finding | State |
|---|---|---|---|
| PT1-01 | New Career | Date of birth is free text, not checked; wants select boxes in the locale's order | fixed (`DateOfBirthSelectBox`) |
| PT1-02 | New Career | Argentina + Córdoba: horizontal scrollbar, "Your career" panel off screen | fixed (`FitSelectBox`, `FlowGrid`) |
| PT1-03 | Main game screen | Maximized: does not fill the window, goes past the edges; unplayable | fixed (`UiScale.fitToWindow`, top bar shrinks, refit) |

## Round 2 (build 90dcd712)
| Id | Screen | Finding (producer's words, shortened) | Class | Plan |
|---|---|---|---|---|
| PT1-04 | Candidates | The trainer's text is good, but bold the key values or give stars / 0-10, depending on who scouts | QoL | fix lane (words stay default; precision follows the observer, R-04) |
| PT1-05 | Match preview | Leave the preview and there is no way back; only Continue, so pre-match actions are lost | bug | fix lane |
| PT1-06 | Settings | What does "Show figures" do? Every option needs contextual help. Should engine options be here? Engine needs a push before the break | QoL + decision | help text: fix lane; engine: producer decision |
| PT1-07 | Any screen | Mouse back button = Back. Pre-match should match at least FM 2005/2006; with the beta engine the formation button leaves no way back | QoL + bug | mouse Back: fix lane; pre-match: design (MD-01) |
| PT1-08 | Cup draw | The Draw button stays beside Continue; easy to miss Continue and keep pressing Draw. Should be the same single button as always | bug | fix lane |
| PT1-09 | Retained list | Needs a recommendation (trainer or committee) with reasons, by historical design; design it properly | design | design lane (RET-02) |
| PT1-10 | Retained list | Offer, retain, release, summer pay: nothing works. Design it properly with PT1-09 | bug, by design | design lane (RET-02), then code |
| PT1-11 | Match result | "Skip to the report" does nothing | bug (regression, CMP-01) | fix lane |
| PT1-12 | Watched match (beta engine) | Shows the whole match: wants key events / extended / full; hard to tell teams apart; wants possession, shots, on target, passes and %, tackles, fouls; assistant, captain and fan comments. Design under the vision | design | design lane (MD-01) |

## Round 3 (build d2509a4f re-test)
Producer: the star rating and words of PT1-04 are well done and become the rating base for the whole game (D46).
Human testing then paused until the playtest on Fri 4 Dec.
| Id | Screen | Finding | Class | Plan |
|---|---|---|---|---|
| PT1-13 | Any (Continue) | Some Continues have no loading indicator and the game hangs | bug | fix lane `ws/PT1-13-busy` |
| PT1-14 | Friendly v Chatham Town | A red square shows on the venue | bug | fix lane `ws/PT1-14-venue` |
