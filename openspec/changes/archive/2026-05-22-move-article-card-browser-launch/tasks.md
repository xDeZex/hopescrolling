## 1. ArticleCard callback contract tests

- [x] 1.1 [RED] Create `ArticleCardTest.kt` with a test that tapping the card calls `onOpen` with the article URL — run and confirm compilation succeeds but test is absent/fails
- [x] 1.2 [GREEN] Confirm the test passes (behavior already exists in `ArticleCard`) — run `./gradlew :app:testDebugUnitTest --tests "com.hopescrolling.ui.screens.ArticleCardTest"`
- [x] 1.3 [RED] Add test asserting `onRead` is called before `onOpen` on tap — run and confirm it fails if ordering is wrong, passes if correct
- [x] 1.4 [GREEN] Confirm ordering test passes (existing `onClick = { onRead(); onOpen(article.link) }` satisfies it)

## 2. Remove platform side-effect from TimelineScreen

- [x] 2.1 [RED] Change `TimelineScreen` signature to `onOpen: (String) -> Unit` (non-nullable, no default) — run `./gradlew :app:testDebugUnitTest` and confirm compile errors in `TimelineScreenTest`
- [x] 2.2 [GREEN] Update all `TimelineScreenTest` callers that omit `onOpen` to pass `{}` — confirm all tests compile and pass
- [x] 2.3 Remove the `launchBrowser` local val, `LocalContext.current`, and the `android.content.*` / `android.net.Uri` imports from `TimelineScreen.kt`
- [x] 2.4 Run `./gradlew :app:testDebugUnitTest` — confirm all tests pass with no regressions
