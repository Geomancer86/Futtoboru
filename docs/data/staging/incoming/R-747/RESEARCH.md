# R-747: corrections drift review (D31 data integrity)

Input: `proposed/corrections_drift_review.json` on origin/research (107 rows, 75 ids). Output:
`proposed/drift_decisions.json`, one row per input row: **78 restore, 29 superseded**, none left undecided.
The PM applies them: a restore sets the row's `applied` back to false so `staging.py corrections` reapplies it. Nothing in
people.json or staging_corrections.json was edited here.

## Method
- Every snapshot of `people.json` on origin/research (400 commits) was read for the 75 ids. That shows when each
  value appeared, when the record disappeared and when the id came back.
- For each id: the squad seasons and clubs it is in now, the current notes, the `proposed/dedupe.json` drop row that
  removed the first record, and the man the correction describes (its notes and sources). Where the club or years were not
  clear, the cited Wikipedia page was fetched (URL in `evidence`). Wikidata was not used.
- Restore only when the man the source describes played for the id's club in every season the id is in, aged 15-45.
  Otherwise the row is superseded.

## Root cause 1: dedupe drops free an id, and a later fold mints it again (100+ of 107 rows)
`staging.py dedupe` (`apply_dedupe`) removes the `drop` record. Corrections keyed to that id keep `applied: true`, and the
values left with the dropped record (the keep record mostly has them too). A later squad lane then gives the same name with
the 1865 placeholder the same id (`name-1865`). `fold_list` sees an unknown key and appends the new record, so the id
now holds a new placeholder record, often for the same man at a later club (a new duplicate of the keep id) and
sometimes for a different man (Kilmarnock 1938, Hibernian 1958, Sunderland 1930s).
Main drop commits: f9e1bab0c (R-187 merges, 23 rows), 3936d5386 (R-66), a3c2f72e2 (R-49), 5fe4b6d02 (R-190),
2f3d107da (R-85), e12e7971f (R-97), f16b43d41 (R-90), 49e4dde4d (R-445), a0935fe36 (R-553). Main re-mint commits:
R-503, R-539, R-542, R-545, R-549, R-554, R-571 folds, plus R-50/R-83/R-121/R-125/R-158/R-163/R-279 for the Scottish ids.
**Guard:** in `fold`, refuse (or rename to a fresh suffix) an incoming person whose id is the `drop` of an applied
dedupe row; check the same in `validate`. A lane that meets a dropped id should use the keep id. `ids.json` and
`retired` already say ids are never reused.

## Root cause 2: lane rows arriving with `"applied": true` (2 rows)
R-508 (fac3532b1) wrote its correction rows with `"applied": true`. The fold copied the flag, so `apply_corrections`
skipped them (joe-dorrington-1865, edward-threlfall-1865 confidence). **Guard:** `fold` drops `applied` from incoming
correction rows, or `validate --incoming` rejects such rows.

## Deliberate resets (superseded)
james-mcconnell-1865 and james-wright-1865: the PM split them in b6b539115 (R-351 had put the 2004 births of modern
namesakes on these ids). john-mcdonald-1865: the PM note in the R-553 fold (a0935fe36) moved the 1886 birth to another man.

## Follow-up for the PM
Each restored id that came back after a drop is again a duplicate of its keep id, which the reason names. Re-merging
these (a dedupe row drop=<id>, keep=<keep>) is the clean fix after the restore.
