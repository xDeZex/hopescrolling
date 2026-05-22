## Context

`ArticleCard` was already refactored to accept `onOpen: (String) -> Unit`, but `TimelineScreen` retained a nullable `onOpen: ((String) -> Unit)?` with a dead-code fallback that creates an `Intent(ACTION_VIEW)` and calls `context.startActivity()`. This fallback is never reached in production — `AppNavigation` always supplies `onOpen`. The platform code in the Compose layer adds noise, prevents the import list from staying clean, and makes the test surface unclear (tests that omit `onOpen` silently skip the fallback path).

## Goals / Non-Goals

**Goals:**
- Make `TimelineScreen.onOpen` non-nullable, removing the need for `LocalContext` and intent imports
- Establish `ArticleCard`'s callback contract as a tested, standalone invariant
- Zero production behavior change

**Non-Goals:**
- Moving browser-launch logic into `TimelineViewModel` (production callers already handle this in `AppNavigation`)
- Changing the `ArticleCard` signature beyond making `onOpen` required at the `TimelineScreen` call site
- Covering the `ActivityNotFoundException` branch (it lives in `AppNavigation`, which already handles both article-reader navigation and the open-in-browser button — that's a separate scope)

## Decisions

**Make `onOpen` non-nullable on `TimelineScreen`.**
The nullable default was a stepping-stone; every production call site already provides the argument. Keeping the nullable default implies the fallback is intended behavior, which it isn't. Non-nullable makes the contract explicit and removes dead code.

*Alternative considered:* Extract `launchBrowser` to a top-level helper and keep the default. Rejected — it preserves dead code and doesn't improve testability.

**Add `ArticleCardTest` as a focused JVM Compose test.**
`ArticleCard` is already a public composable with a clear callback contract. Testing it via `TimelineScreenTest` (through the full ViewModel + list stack) is over-specified. A small, direct test using `createComposeRule()` with a lambda capture is faster, simpler, and more meaningful as a spec.

*Alternative considered:* Extend `TimelineScreenTest` with more ArticleCard-specific cases. Rejected — it keeps coupling `ArticleCard` behavior tests to the full screen setup.

## Risks / Trade-offs

- [Test breakage] `TimelineScreenTest` calls `TimelineScreen(viewModel = viewModel)` without `onOpen` in several places → Mitigation: update those call sites to pass `{}` as part of this change; the compiler enforces completeness.
- [Scope creep] `AppNavigation` has its own `context.startActivity()` for the top-bar "open in browser" button → Out of scope; that code is in a button handler, not a composable argument default, and is covered separately.

## Migration Plan

1. Change `TimelineScreen` signature: `onOpen: ((String) -> Unit)? = null` → `onOpen: (String) -> Unit`
2. Remove `LocalContext.current`, `launchBrowser` val, and the `android.content.*` / `android.net.Uri` imports from `TimelineScreen.kt`
3. Update all `TimelineScreenTest` call sites that omit `onOpen` to pass `{}`
4. Add `ArticleCardTest.kt` with focused callback-contract tests
5. Run `./gradlew :app:testDebugUnitTest` — no test should fail after the update

Rollback: revert the signature change and restore the `launchBrowser` fallback; no data migration needed.
