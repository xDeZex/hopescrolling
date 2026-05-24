## Why

The auto-rebase workflow embeds ~50 lines of bash directly in the YAML step, making it untestable and hard to read. Extracting the logic to a standalone script enables unit testing and keeps the workflow as pure orchestration.

## What Changes

- Extract the rebase loop from `.github/workflows/auto-rebase.yml` into `.github/scripts/auto-rebase.sh`
- The workflow `run:` block is replaced with a single `bash .github/scripts/auto-rebase.sh` call
- Add a BATS test suite at `.github/scripts/auto-rebase.bats` that exercises the script against mocked `git` and `gh` commands
- Add a new `test-auto-rebase` GitHub Actions workflow that runs the BATS suite on push

## Capabilities

### New Capabilities

- `auto-rebase-script`: Standalone bash script containing the full rebase loop, conflict-comment, and stale-comment-cleanup logic — callable directly and testable in isolation

### Modified Capabilities

<!-- No existing spec-level requirements are changing; the observable CI behaviour is identical -->

## Impact

- `.github/workflows/auto-rebase.yml` — step body becomes a single script invocation
- `.github/scripts/auto-rebase.sh` — new file (extracted logic)
- `.github/scripts/auto-rebase.bats` — new BATS test file
- `.github/workflows/test-auto-rebase.yml` — new workflow running the BATS suite
- No application code, Android build, or existing specs are affected
