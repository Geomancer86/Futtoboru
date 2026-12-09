#!/bin/bash
# Removes leftover sub-agent worktrees (.claude/worktrees/agent-*) that are clean (no changes, no untracked files) and
# whose branch is already in origin/develop, then deletes local branches merged into origin/develop.
# Never touches other worktrees (a live session may own them), dirty ones, or unmerged branches.
# Run from the main checkout:  bash tools/dev/cleanup_worktrees.sh        (add --dry-run to only list)
set -u
DRY=${1:-}
git fetch -q --prune origin
removed=0; kept=0
while IFS=$'\t' read -r path branch; do
  case "$path" in *agent-*) ;; *) continue ;; esac
  if [ ! -d "$path" ]; then continue; fi
  dirty=$(git -C "$path" status --porcelain 2>/dev/null | wc -l)
  if [ "$dirty" = 0 ] && git merge-base --is-ancestor "$branch" origin/develop 2>/dev/null; then
    if [ "$DRY" = --dry-run ]; then echo "would remove $path"; else git worktree remove "$path" && removed=$((removed+1)); fi
  else
    echo "keep $path (dirty=$dirty, $branch)"; kept=$((kept+1))
  fi
done < <(git worktree list --porcelain | awk '/^worktree /{p=substr($0,10)} /^branch /{print p"\t"substr($0,19)}')
git worktree prune
deleted=0
current=$(git branch --show-current)
for b in $(git branch --merged origin/develop --format='%(refname:short)'); do
  case "$b" in develop|main|"$current") continue ;; esac
  if [ "$DRY" = --dry-run ]; then echo "would delete branch $b"; else git branch -q -d "$b" 2>/dev/null && deleted=$((deleted+1)); fi
done
echo "worktrees removed: $removed, kept: $kept; local branches deleted: $deleted"
