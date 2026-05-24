## ADDED Requirements

### Requirement: Script is extractable and callable independently
The auto-rebase logic SHALL live in `.github/scripts/auto-rebase.sh` and be executable as a standalone bash script, receiving `GH_TOKEN` via environment variable. The workflow YAML SHALL invoke it with a single `bash .github/scripts/auto-rebase.sh` call.

#### Scenario: Workflow delegates to script
- **WHEN** the auto-rebase workflow runs
- **THEN** the rebase step executes `.github/scripts/auto-rebase.sh` rather than inline bash

#### Scenario: Script runs outside CI
- **WHEN** a developer runs `bash .github/scripts/auto-rebase.sh` locally with `GH_TOKEN` and `git`/`gh` in PATH
- **THEN** the script behaves identically to the previous inline step

### Requirement: Script behaviour is covered by BATS tests
The script's logic SHALL be exercised by a BATS test suite at `.github/scripts/auto-rebase.bats`. Tests MUST use stub `git` and `gh` functions to avoid real network or repo access.

#### Scenario: No open PRs
- **WHEN** `gh pr list` returns empty output
- **THEN** the script exits 0 and prints "No open PRs to rebase."

#### Scenario: Successful rebase of oldest PR
- **WHEN** `gh pr list` returns one PR and `git rebase` succeeds
- **THEN** the script calls `git push` for that branch, deletes any stale auto-rebase comment, and exits 0

#### Scenario: Conflict on first PR, clean rebase on second
- **WHEN** `gh pr list` returns two PRs and `git rebase` fails on the first but succeeds on the second
- **THEN** the script posts/updates a conflict comment on the first PR, rebases and pushes the second, and exits 0

#### Scenario: All PRs have conflicts
- **WHEN** `gh pr list` returns PRs and `git rebase` fails on every one
- **THEN** the script posts/updates a conflict comment on each, prints "All open PRs have conflicts — nothing rebased.", and exits 0

#### Scenario: Stale conflict comment cleared on success
- **WHEN** a PR previously received a conflict comment and is now rebased successfully
- **THEN** the script deletes the stale comment before pushing

### Requirement: BATS suite runs in CI
A GitHub Actions workflow at `.github/workflows/test-auto-rebase.yml` SHALL install BATS and run the test suite on every push.

#### Scenario: Tests pass in CI
- **WHEN** a push event triggers the test workflow
- **THEN** BATS runs `.github/scripts/auto-rebase.bats` and the job succeeds if all tests pass
