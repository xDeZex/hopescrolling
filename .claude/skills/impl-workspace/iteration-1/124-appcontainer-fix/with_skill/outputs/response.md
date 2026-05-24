**What this is**: Hoist `AppContainer` from a `remember {}` block in `AppNavigation` into an `Application` subclass so it survives Activity recreation and the Room database connection is not leaked.

**What this is NOT**: Any change to `AppContainer` itself, to repositories, ViewModels, screens, or navigation logic. No new abstractions, no data-layer changes.

**Files**:
- `app/src/main/kotlin/com/hopescrolling/HopescrollingApplication.kt` — new `Application` subclass (holds the single `AppContainer` instance)
- `app/src/main/AndroidManifest.xml` — add `android:name=".HopescrollingApplication"` to `<application>`
- `app/src/main/kotlin/com/hopescrolling/ui/navigation/AppNavigation.kt` — replace `remember { AppContainer(context) }` with `(context.applicationContext as HopescrollingApplication).container`

**Assumptions**:
- I'm going with Option A (Application subclass) exactly as the issue recommends — it's the idiomatic fit for this codebase, which uses no DI framework and already does manual wiring.
- `AppContainer` continues to take a `Context`; I'll pass `applicationContext` from inside `HopescrollingApplication.onCreate()` to keep the existing signature intact and avoid passing Activity context into long-lived objects.
- `NavigationTest` calls `HopescrollingApp()` directly via `createComposeRule()` without a custom `Application`; Robolectric provides a default `Application`, so the cast will fail at test time. I'll update `NavigationTest` (and any other test that exercises the full stack via `HopescrollingApp()`) to use a test-scoped `AppNavigation(updateAvailable = …)` override, or register a test `Application` in the test manifest — whichever matches the existing test pattern. Looking at the tests: `timelineScreen_isShownOnLaunch`, `manageFeedsButton_navigatesToSettings`, `backFromSettings_returnsToTimeline` all call `HopescrollingApp()`, which will hit the cast. I'll register `HopescrollingApplication` in the test `AndroidManifest.xml` so Robolectric instantiates it — the same way the production manifest does.

**Size**: medium — 3 files touched (1 new), no new abstractions, self-contained. Using impl as-is.

Ready to proceed?
