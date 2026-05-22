## Why

`TimelineScreen` still embeds a `launchBrowser` fallback that calls `context.startActivity()` directly inside the composable when no `onOpen` is provided. The `ArticleCard` refactoring (callback-based `onOpen`) is already done, but the platform side-effect lives on as dead-code fallback in `TimelineScreen`. Production always provides `onOpen` via `AppNavigation`, so the fallback is unreachable — and untested.

## What Changes

- Remove the `launchBrowser` fallback (Intent creation, `startActivity`, `ActivityNotFoundException` catch) from `TimelineScreen`
- Change `onOpen: ((String) -> Unit)?` to `onOpen: (String) -> Unit` (non-nullable, required)
- Remove `LocalContext.current` and Android intent imports from `TimelineScreen`
- Add a dedicated `ArticleCardTest` that verifies the `onOpen` callback contract in isolation (no Robolectric Activity needed)
- Update `TimelineScreenTest` calls that omit `onOpen` to pass a no-op lambda

## Capabilities

### New Capabilities

- `article-card-open-link`: `ArticleCard` calls `onOpen` with the article URL on tap; this callback contract is tested in isolation via `ArticleCardTest`

### Modified Capabilities

*(none — no spec-level requirement changes to existing capabilities)*

## Impact

- `TimelineScreen.kt`: remove `LocalContext`, `launchBrowser`, Android intent imports; change `onOpen` to non-nullable
- `TimelineScreenTest.kt`: update callers that omit `onOpen` to pass `{}`
- New file: `ArticleCardTest.kt` (JVM Compose test, no Activity dependency)
- No changes to `AppNavigation.kt` — already passes `onOpen` correctly
