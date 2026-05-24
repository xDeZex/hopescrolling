**What this is**: Strengthen the existing atomicity test so it collects all emissions up to the first non-loading one and asserts that none of them contain loaded articles alongside empty readIds — detecting transient stale state that the current single-emission check misses.

**What this is NOT**: Any change to `TimelineViewModel`, `FakeReadStateRepository`, `FakeArticleRepository`, or any production code. This is a test-only fix.

**Files**: `app/src/test/kotlin/com/hopescrolling/ui/screens/TimelineViewModelTest.kt` — one test method replaced.

**Assumptions**: The replacement test uses `buildList` + a coroutine `collect` cancelled after capturing the first non-loading emission, which is idiomatic with `kotlinx-coroutines-test` (the only collection library in the project — no Turbine). The existing test name `first non-loading emission includes pre-populated readIds` is kept because the issue references it by behavior, not by name; if a rename reads more clearly I'll do it inline.

**Size**: Use Haiku — one test file, one method rewritten, no new abstractions.

Ready to switch to Haiku and proceed when you give the go-ahead.
