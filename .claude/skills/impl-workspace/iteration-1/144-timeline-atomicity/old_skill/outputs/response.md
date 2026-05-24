**What this is**: Strengthen the atomicity test in `TimelineViewModelTest` to collect *all* emissions up to the first non-loading one and assert that none of them expose loaded articles alongside an empty `readIds` — catching a transient stale state that the current test misses.

**What this is NOT**: Any change to `TimelineViewModel` production code, `FakeReadStateRepository`, `FakeArticleRepository`, or any other test.

**Files**: One file touched — `app/src/test/kotlin/com/hopescrolling/ui/screens/TimelineViewModelTest.kt`

**Assumptions**:
- The test to replace is `first non-loading emission includes pre-populated readIds` (the one added in #80 at line 216). I'm rewriting that test in-place rather than adding a second one alongside it, since two tests covering the same invariant at different granularities is noise.
- I'll collect emissions with `toList()` on a `take(n)` or use a `turbine`-style accumulation. The codebase doesn't use Turbine, so I'll use a coroutine-based collector: launch a coroutine that accumulates states into a list, then cancel it once the first non-loading state is seen, then assert over the full list.
- `UnconfinedTestDispatcher` (already set in `@Before`) means `combine()` propagates synchronously, so all intermediate emissions will be visible before the test's coroutine resumes — no scheduler advancement needed.

**Size**: Use impl as-is — 1 test file, no new abstractions, self-contained change.
