#!/usr/bin/env bats

SCRIPT="$BATS_TEST_DIRNAME/auto-rebase.sh"
WORKFLOW="$BATS_TEST_DIRNAME/../workflows/auto-rebase.yml"

# Helper: single automerge PR as JSON
one_pr() {
  echo '[{"number": 123, "headRefName": "issue-123-branch", "autoMergeRequest": {"mergeMethod": "rebase"}}]'
}

# Helper: two automerge PRs as JSON
two_prs() {
  echo '[
    {"number": 123, "headRefName": "issue-123-branch", "autoMergeRequest": {"mergeMethod": "rebase"}},
    {"number": 456, "headRefName": "issue-456-branch", "autoMergeRequest": {"mergeMethod": "rebase"}}
  ]'
}

setup() {
  export STUB_BIN
  STUB_BIN="$(mktemp -d)"
  export PATH="$STUB_BIN:$PATH"
  export GH_TOKEN="test-token"

  cat > "$STUB_BIN/git" << 'EOF'
#!/bin/bash
echo "git $*" >> "${STUB_BIN}/git-calls.log"
echo "git $*" >> "${STUB_BIN}/calls.log"
case "$1" in
  config|fetch|push|reset) exit 0 ;;
  checkout) exit 0 ;;
  rebase)
    [[ "$2" == "--abort" ]] && exit 0
    COUNT_FILE="${STUB_BIN}/rebase-count"
    n=$(cat "$COUNT_FILE" 2>/dev/null || echo 0)
    n=$((n + 1))
    echo "$n" > "$COUNT_FILE"
    [[ "$n" -le "${GIT_REBASE_FAIL_COUNT:-0}" ]] && exit 1
    exit 0
    ;;
  *) exit 0 ;;
esac
EOF
  chmod +x "$STUB_BIN/git"

  cat > "$STUB_BIN/gh" << 'EOF'
#!/bin/bash
echo "gh $*" >> "${STUB_BIN}/gh-calls.log"
echo "gh $*" >> "${STUB_BIN}/calls.log"
if [[ "$1" == "pr" && "$2" == "list" ]]; then
  # Extract --jq expression and run it against GH_PR_LIST_JSON so the real
  # jq filter in the script is exercised by all tests.
  jq_expr=""
  args=("$@")
  for ((i=0; i<${#args[@]}; i++)); do
    if [[ "${args[$i]}" == "--jq" ]]; then jq_expr="${args[$((i+1))]}"; fi
  done
  echo "${GH_PR_LIST_JSON:-[]}" | jq -r "$jq_expr"
  exit 0
fi
if [[ "$1" == "api" && "$*" == *"-X DELETE"* ]]; then exit 0; fi
if [[ "$1" == "api" && "$*" == *"-X PATCH"* ]]; then exit 0; fi
if [[ "$1" == "api" && "$*" == *"comments"* ]]; then
  # Returns a pre-filtered comment ID; --jq processing is a gh-level concern
  # and is intentionally bypassed here. Tests set GH_COMMENT_ID to the
  # value the script would receive after jq filtering (e.g. "99" or "").
  printf '%s\n' "${GH_COMMENT_ID:-}"
  exit 0
fi
if [[ "$1" == "pr" && "$2" == "comment" ]]; then exit 0; fi
exit 0
EOF
  chmod +x "$STUB_BIN/gh"
}

teardown() {
  rm -rf "$STUB_BIN"
}

# Task 1.1 ---------------------------------------------------------------

@test "workflow delegates to auto-rebase.sh" {
  grep -q "bash .github/scripts/auto-rebase.sh" "$WORKFLOW"
}

@test "workflow triggers on auto_merge_enabled pull_request event" {
  grep -q "auto_merge_enabled" "$WORKFLOW"
}

@test "auto-rebase.sh is a valid bash script" {
  bash -n "$SCRIPT"
}

# Task 2.1 ---------------------------------------------------------------

@test "exits 0 and prints message when no open PRs" {
  export GH_PR_LIST_JSON='[]'
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  echo "$output" | grep -q "No open PRs with automerge enabled to rebase."
}

# Task 3.1 ---------------------------------------------------------------

@test "calls git push --force-with-lease when rebase succeeds" {
  export GH_PR_LIST_JSON="$(one_pr)"
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  grep -q "push origin issue-123-branch --force-with-lease" "$STUB_BIN/git-calls.log"
}

# Task 3.2 ---------------------------------------------------------------

@test "does not delete comment when rebase fails" {
  export GH_PR_LIST_JSON="$(one_pr)"
  export GIT_REBASE_FAIL_COUNT=1
  export GH_COMMENT_ID="99"
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  ! grep -q "issues/comments/99 -X DELETE" "$STUB_BIN/gh-calls.log"
}

@test "deletes stale conflict comment before pushing when one exists" {
  export GH_PR_LIST_JSON="$(one_pr)"
  export GH_COMMENT_ID="99"
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  grep -q "issues/comments/99 -X DELETE" "$STUB_BIN/gh-calls.log"
  # Verify DELETE fires before push — stale comment cleared first, then push
  delete_line=$(grep -n "issues/comments/99 -X DELETE" "$STUB_BIN/calls.log" | cut -d: -f1)
  push_line=$(grep -n "push origin issue-123-branch" "$STUB_BIN/calls.log" | cut -d: -f1)
  [ "$delete_line" -lt "$push_line" ]
}

# Task 5.1 ---------------------------------------------------------------

@test "prints all-conflicts message when every PR has a conflict" {
  export GH_PR_LIST_JSON="$(two_prs)"
  export GIT_REBASE_FAIL_COUNT=999
  export GH_COMMENT_ID=""
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  echo "$output" | grep -q "All open PRs have conflicts — nothing rebased."
  [ -f "$STUB_BIN/calls.log" ]
  ! grep -q "push" "$STUB_BIN/git-calls.log"
}

# Task 4.3 ---------------------------------------------------------------

@test "skips first conflicting PR and rebases the second" {
  export GH_PR_LIST_JSON="$(two_prs)"
  export GIT_REBASE_FAIL_COUNT=1
  export GH_COMMENT_ID=""
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  grep -q "push origin issue-456-branch --force-with-lease" "$STUB_BIN/git-calls.log"
  ! grep -q "push origin issue-123-branch" "$STUB_BIN/git-calls.log"
}

# Task 4.2 ---------------------------------------------------------------

@test "patches existing conflict comment instead of creating a new one" {
  export GH_PR_LIST_JSON="$(one_pr)"
  export GIT_REBASE_FAIL_COUNT=1
  export GH_COMMENT_ID="77"
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  grep -q "issues/comments/77 -X PATCH" "$STUB_BIN/gh-calls.log"
  ! grep -q "pr comment 123 --body" "$STUB_BIN/gh-calls.log"
}

# Task 4.1 ---------------------------------------------------------------

@test "posts new conflict comment when rebase fails and no prior comment exists" {
  export GH_PR_LIST_JSON="$(one_pr)"
  export GIT_REBASE_FAIL_COUNT=1
  export GH_COMMENT_ID=""
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  grep -q "pr comment 123 --body" "$STUB_BIN/gh-calls.log"
  grep -q "Auto-rebase failed" "$STUB_BIN/gh-calls.log"
}

# autoMergeRequest filter -------------------------------------------------------

@test "only rebases PRs with automerge enabled, skips PRs without it" {
  export GH_PR_LIST_JSON='[
    {"number": 100, "headRefName": "no-automerge-branch", "autoMergeRequest": null},
    {"number": 101, "headRefName": "automerge-branch", "autoMergeRequest": {"mergeMethod": "rebase"}}
  ]'
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  grep -q "push origin automerge-branch --force-with-lease" "$STUB_BIN/git-calls.log"
  ! grep -q "push origin no-automerge-branch" "$STUB_BIN/git-calls.log"
}

@test "skips PRs with automerge enabled but non-rebase merge method" {
  export GH_PR_LIST_JSON='[
    {"number": 300, "headRefName": "squash-branch", "autoMergeRequest": {"mergeMethod": "squash"}}
  ]'
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  echo "$output" | grep -q "No open PRs with automerge enabled to rebase."
  [ -f "$STUB_BIN/calls.log" ]
  ! grep -q "push" "$STUB_BIN/git-calls.log"
}

@test "prints no-op message when all open PRs lack automerge" {
  export GH_PR_LIST_JSON='[
    {"number": 200, "headRefName": "manual-branch", "autoMergeRequest": null}
  ]'
  run bash "$SCRIPT"
  [ "$status" -eq 0 ]
  echo "$output" | grep -q "No open PRs with automerge enabled to rebase."
  [ -f "$STUB_BIN/calls.log" ]
  ! grep -q "push" "$STUB_BIN/git-calls.log"
}
