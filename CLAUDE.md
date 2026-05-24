# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

See [CONTEXT.md](CONTEXT.md) for the living domain model, terminology decisions, and ADRs.

## General rules

Never `git push` unless explicitly told to.

Before starting any work, run `git fetch origin && git rebase origin/main` to ensure the branch is up to date.

Before committing, do a quick self-review of `git diff HEAD`. Catch surface-level issues yourself so the reviewer only sees substantive ones.

**Every commit and every amend must be followed by a `code-review` skill run before anything else happens.** Invoke it with `git show HEAD` immediately after `git commit` or `git commit --amend`. Do not respond to the user, start the next task, or take any other action until the review is complete and all findings are resolved. The only exception: an amend whose entire diff is pure style or naming (import order, test rename, comment wording) — skip the re-review only in that case. When in doubt, run it.

For each reviewer finding, fix it — via amend if introduced by this commit, inline otherwise. Only file a GitHub issue when the fix is too large or too risky to do now. Default to fixing, not filing.

Each PR must have exactly one commit and must target `main`. All fixes and follow-ups go into the same commit via `git commit --amend`, not as new commits. If the branch contains multiple unrelated commits, first fetch and check whether any earlier PRs have already merged into `main` (`git fetch origin && git log origin/main..HEAD`) — the branch may look clean once main is up to date. Only if genuinely unrelated commits remain should you create a separate PR for each by cherry-picking onto a fresh branch from `main`.

When asked to "automerge": fetch origin, check `git log origin/main..HEAD` and open PRs (`gh pr list`) to understand the current state. If the commit implements an OpenSpec change, archive it first (`/opsx:archive`) and amend the commit to include the archived change. Then create a PR for the latest commit and enable automerge (`gh pr merge --auto --rebase`).

## TDD

Always implement one behavior at a time, test before code: write a failing test (RED), write minimal code to pass (GREEN), refactor, then review. Tests verify behavior through public interfaces only — not private methods or implementation details.

When using OpenSpec, the `spec-driven-custom` schema enforces this cycle via the apply instruction.

**Testing**: All tests run on the JVM via Robolectric. Three tiers:

1. **Unit tests** — one class under test, all dependencies replaced with Fakes (e.g. `FakeArticleRepository`). No mocking frameworks. Covers: parsers, formatters, repositories, ViewModels.
2. **Integration tests** — multiple real classes wired together; only the outermost I/O boundary (network, disk) is faked. Covers navigation flows and multi-component behavior (e.g. ViewModel + real Repository + FakeRssFetcher). `NavigationTest` is the model for this tier.
3. **Screenshot tests** — full screen render via Robolectric native graphics + `createComposeRule()`. Run with `-Pscreenshots`. After the run, use the Read tool to compare each PNG in `screenshots/` against its golden in `app/src/test/golden/` and confirm nothing looks wrong. Goldens are checked into git; update them with `Copy-Item screenshots\*.png app\src\test\golden\` when a visual change is intentional.

Test tags are the contract between UI and tests — don't remove them. ViewModel tests use `runTest {}` with a `TestDispatcher` for coroutine control.

## Commands

`gradlew` is patched to fall back to Android Studio's JDK when `JAVA_HOME` is not set — no `JAVA_HOME` export needed locally. `org.gradle.java.home` is intentionally absent from `gradle.properties` so CI can use its own JDK.

```bash
./gradlew :app:assembleDebug                    # build debug APK
./gradlew :app:testDebugUnitTest                # JVM unit tests
./gradlew :app:connectedDebugAndroidTest        # instrumented tests (requires emulator/device)
./gradlew :app:testDebugUnitTest --tests "com.hopescrolling.ThemeColorTest"  # single test class
./gradlew :app:testDebugUnitTest -Pscreenshots --tests "com.hopescrolling.ScreenshotTest"  # screenshot tests (excluded from normal runs)
```

**Any change to Compose UI code requires screenshot tests before committing.** This is not optional — do not commit UI changes without completing this step:

1. Run: `./gradlew :app:testDebugUnitTest -Pscreenshots --tests "com.hopescrolling.ScreenshotTest"`
2. Use the Read tool to open each PNG in `screenshots/` alongside its counterpart in `app/src/test/golden/` and confirm the app looks correct.
3. If the change was intentional, bless the new screenshots as the new goldens: `Copy-Item screenshots\*.png app\src\test\golden\` then include the updated goldens in the commit.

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