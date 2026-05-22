# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Superpowers

Always use the Superpowers skills. Use the `superpowers:using-superpowers` skill to understand what skills are available and when to invoke them.

## General rules

Never `git push` unless explicitly told to.

Before starting any work, run `git fetch origin && git rebase origin/main` to ensure the branch is up to date.

Each PR must have exactly one commit and must target `main`. All fixes and follow-ups go into the same commit via `git commit --amend`, not as new commits. If the branch contains multiple unrelated commits, first fetch and check whether any earlier PRs have already merged into `main` (`git fetch origin && git log origin/main..HEAD`) — the branch may look clean once main is up to date. Only if genuinely unrelated commits remain should you create a separate PR for each by cherry-picking onto a fresh branch from `main`.

When asked to "automerge": fetch origin, check `git log origin/main..HEAD` and open PRs (`gh pr list`) to understand the current state, then create a PR for the latest commit and enable automerge (`gh pr merge --auto --rebase`).

After every commit, launch a subagent to review it (`git show HEAD`) and report findings before proceeding. If the commit touches any amended files, re-run the review on the amended commit before considering the work done.

Every finding raised by the reviewer must be either fixed (in the current commit via amend) or tracked as a GitHub issue. Do not silently ignore reviewer findings. If the finding was introduced by this commit, fix it directly via amend. If it is pre-existing, fix it now only if the change is small and safe — otherwise file an issue for later.

## TDD

Always implement with strict TDD — one behavior at a time, test before code:

1. Write one failing test for the next behavior (RED) — run it and confirm it fails
2. Write the minimal code to make it pass (GREEN)
3. Repeat for the next behavior

Never write all tests first then all implementation (horizontal slicing). Each test must respond to what you learned from the previous cycle.

Tests verify behavior through public interfaces only — not implementation details, not private methods. A test that breaks when you rename an internal function is testing the wrong thing.

When working with OpenSpec, use the `spec-driven-custom` schema (not `spec-driven`) so tasks are generated with [RED]/[GREEN] pairs already structured correctly.

## Commands

`gradlew` is patched to fall back to Android Studio's JDK when `JAVA_HOME` is not set — no `JAVA_HOME` export needed locally. `org.gradle.java.home` is intentionally absent from `gradle.properties` so CI can use its own JDK.

```bash
./gradlew :app:assembleDebug                    # build debug APK
./gradlew :app:testDebugUnitTest                # JVM unit tests
./gradlew :app:connectedDebugAndroidTest        # instrumented tests (requires emulator/device)
./gradlew :app:testDebugUnitTest --tests "com.hopescrolling.ThemeColorTest"  # single test class
./gradlew :app:testDebugUnitTest -Pscreenshots --tests "com.hopescrolling.ScreenshotTest"  # screenshot tests (excluded from normal runs)
```

After writing or changing any Compose UI code, run screenshot tests and visually compare the output against the golden images:

1. Run: `./gradlew :app:testDebugUnitTest -Pscreenshots --tests "com.hopescrolling.ScreenshotTest"`
2. Use the Read tool to open each PNG in `screenshots/` alongside its counterpart in `app/src/test/golden/` and confirm the app looks correct.
3. If the change was intentional, bless the new screenshots as the new goldens: `Copy-Item screenshots\*.png app\src\test\golden\` then commit the updated goldens.

Emulator: `Pixel_7a` (Android 15). Launch app after installing:
```bash
./gradlew :app:installDebug
/c/Users/ollib/AppData/Local/Android/Sdk/platform-tools/adb shell am start -n com.hopescrolling/.MainActivity
```

## Architecture

Single-module Android app (`com.hopescrolling`), Kotlin + Jetpack Compose, MVVM.

**Entry point**: `MainActivity` → `HopescrollingApp()` → `HopescrollingTheme` → `AppNavigation()`

**Layers**:
- `data/` — repositories and data sources. Each domain area (articles, feeds, read state, updates) has a repository interface and a default implementation. Persistence uses Room and DataStore; remote data comes from HTTP fetchers.
- `ui/` — Compose screens and ViewModels. Each screen has its own ViewModel. AppContainer wires everything together with manual dependency injection — no DI framework.

**Data flow**: Repositories expose `Flow<T>`. ViewModels combine flows via `.combine()` and `.stateIn()` into a single `uiState: StateFlow<UiState>`. Screens subscribe with `collectAsState()` — one source of truth per screen.

**Navigation** (`ui/navigation/AppNavigation.kt`): `NavHost` inside a `Scaffold`. Routes are strings; URL parameters are encoded. AppNavigation instantiates the AppContainer and passes repositories to ViewModels via factory lambdas.

**Theme** (`ui/theme/`): Single OLED dark theme only — `#000000` background (`OledBlack`), no light mode, no dynamic color. All palette values live in `Color.kt`; `Theme.kt` assembles them into a `darkColorScheme`. Spacing tokens live in `Spacing.kt`.

**Testing**: All tests run on the JVM via Robolectric. Three tiers:

1. **Unit tests** — one class under test, all dependencies replaced with Fakes (e.g. `FakeArticleRepository`). No mocking frameworks. Covers: parsers, formatters, repositories, ViewModels.
2. **Integration tests** — multiple real classes wired together; only the outermost I/O boundary (network, disk) is faked. Covers navigation flows and multi-component behavior (e.g. ViewModel + real Repository + FakeRssFetcher). `NavigationTest` is the model for this tier.
3. **Screenshot tests** — full screen render via Robolectric native graphics + `createComposeRule()`. Run with `-Pscreenshots`. After the run, use the Read tool to compare each PNG in `screenshots/` against its golden in `app/src/test/golden/` and confirm nothing looks wrong. Goldens are checked into git; update them with `Copy-Item screenshots\*.png app\src\test\golden\` when a visual change is intentional.

Test tags are the contract between UI and tests — don't remove them. ViewModel tests use `runTest {}` with a `TestDispatcher` for coroutine control.
