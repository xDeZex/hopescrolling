## 1. Extract script

- [x] 1.1 `auto-rebase.sh` exists with the full rebase loop, and the workflow step invokes it via `bash .github/scripts/auto-rebase.sh`

## 2. No-open-PRs behaviour

- [x] 2.1 Script exits 0 and prints "No open PRs to rebase." when `gh pr list` returns empty

## 3. Successful rebase

- [x] 3.1 Script calls `git push --force-with-lease` for the first cleanly-rebased PR and exits 0
- [x] 3.2 Script deletes a stale auto-rebase comment on the PR before pushing when one exists

## 4. Conflict handling

- [x] 4.1 Script posts a new conflict comment on a PR when `git rebase` fails and no prior auto-rebase comment exists
- [x] 4.2 Script edits (PATCH) the existing auto-rebase comment instead of creating a duplicate when one already exists
- [x] 4.3 Script skips the first conflicting PR and rebases the second when the first fails but the second succeeds

## 5. All-conflicts case

- [x] 5.1 Script prints "All open PRs have conflicts — nothing rebased." when every PR has a conflict

## 6. CI test workflow

- [x] 6.1 `.github/workflows/test-auto-rebase.yml` installs BATS and runs the suite; job passes when all tests pass
