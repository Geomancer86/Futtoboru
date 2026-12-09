# WORKSTATION handover, 2026-12-03 (weekly Claude limit at 99%)

The WORKSTATION PM session is stopping at the weekly usage limit. Resume here after the reset (subscription renews on the 15th, weekly window resets sooner). BOOK3PRO claims are untouched.

## Unmerged lanes (pushed to origin, resume these first)
| Branch | State | Next step |
|---|---|---|
| `ws/FIN-OD` | WIP commit, lane was live at handover (overdraft + Bank Rate, ERA_ECONOMY_MONEY §7 a) | Re-read the card on the board, finish, own tests, merge to develop |
| `ws/PIN-FIX` | +1 commit (RetainedAdviceTests.theSplitChangesNoOutcome hash, suspect IQ-ATTR-2 ContractTerms.ability) | Check the commit is the full fix, run that test only, merge |

## Merged, claim can be released on the board
ENG-SHOT, CAL-SHOT, VIEW-DIVE, IQ-ATTR-2, STARS-FIX, ENG-MEN1, CAL-MEN1, ENG-MEN2, CAL-MEN2, VIEW-DRAWCALLS, AI-S2, AI-S3, ENG-TEAM1, ENG-TEAM2, ENG-VOICES, VIEW-PATCHES, CAL-C, MED-01.

## Claims with no local branch (check origin/develop log before re-claiming)
SEASON-DEC-plan, SET-DESIGN (+ DSN-*), R-CLUBS-founders, PT-FIX-SQUASH, PT-FIX-RECRUIT, PT-FIX-STATS, PT-FIX-MENU-GOALS, DELEG-DESIGN, QOL-PLAYERLINK, QOL-CANDIDATES. Most are probably merged and deleted at merge (D49). Grep `git log origin/develop --oneline | grep <ID>` and release or restart each one.

## Standing tracks to restart
- D42 research: 3 Sonnet lanes from `docs/data/staging/PLAN.md` (Resume section first).
- FUT-03 engine: wave order in `consejo/FUT-03/DECISIONS.md` (private repo); E-06 ECS default flip is the producer's call after soaks.
- Playtest Fri 4 Dec: no playtest jars before then (producer, 2 Dec). Before calling it playable, the PM runs the jar.

## Housekeeping
- The main checkout `G:/git/futtoboru` is on a stale local `develop` (3612 behind origin). Run `git pull` before working there.
- About 30 stale `.claude/worktrees/agent-*` worktrees plus many `worktree-agent-*` branches. Prune the merged ones (`git worktree prune`, delete merged branches), leaving the locked ones until their owner sessions are gone.
