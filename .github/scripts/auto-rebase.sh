#!/bin/bash
set -euo pipefail

git config user.email "github-actions[bot]@users.noreply.github.com"
git config user.name "github-actions[bot]"

PR_LIST=$(gh pr list --state open --base main \
  --json number,headRefName,autoMergeRequest \
  --jq '[.[] | select(.autoMergeRequest != null and .autoMergeRequest.mergeMethod == "rebase")] | sort_by(.number) | .[] | [.number, .headRefName] | @tsv')

if [ -z "$PR_LIST" ]; then
  echo "No open PRs with automerge enabled to rebase."
  exit 0
fi

REBASED=0
while IFS=$'\t' read -r NUMBER BRANCH; do
  echo "Rebasing PR #$NUMBER ($BRANCH) onto main"
  git fetch origin "$BRANCH"
  git checkout "$BRANCH"
  if git rebase origin/main; then
    STALE_ID=$(gh api --paginate "repos/{owner}/{repo}/issues/$NUMBER/comments" \
      --jq '[.[] | select(.body | startswith("<!-- auto-rebase -->"))] | first | .id // empty')
    if [ -n "$STALE_ID" ]; then
      gh api "repos/{owner}/{repo}/issues/comments/$STALE_ID" -X DELETE
    fi
    git push origin "$BRANCH" --force-with-lease
    echo "Successfully rebased PR #$NUMBER"
    REBASED=1
    # Rebase one PR at a time. The force-push will trigger CI; when that PR
    # merges into main, the push:main trigger fires this workflow again for
    # the next PR in the queue.
    break
  else
    git rebase --abort
    git checkout origin/main --detach
    echo "Conflict — skipping PR #$NUMBER"
    COMMENT_BODY=$'<!-- auto-rebase -->\nAuto-rebase failed: this PR has a conflict with `main` and needs to be resolved manually.'
    COMMENT_ID=$(gh api --paginate "repos/{owner}/{repo}/issues/$NUMBER/comments" \
      --jq '[.[] | select(.body | startswith("<!-- auto-rebase -->"))] | first | .id // empty')
    if [ -n "$COMMENT_ID" ]; then
      gh api "repos/{owner}/{repo}/issues/comments/$COMMENT_ID" \
        -X PATCH --field body="$COMMENT_BODY"
    else
      gh pr comment "$NUMBER" --body "$COMMENT_BODY"
    fi
  fi
done <<< "$PR_LIST"

if [ "$REBASED" -eq 0 ]; then
  echo "All open PRs have conflicts — nothing rebased."
fi
