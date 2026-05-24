**What this is**: Consolidate `SettingsViewModel`'s three independent `StateFlow`s (`feeds`, `updateState`, `isDownloading`) into a single `StateFlow<SettingsUiState>` using `combine()` + `stateIn()`, matching the architecture pattern already used by `TimelineViewModel`.

**What this is NOT**: No changes to repositories, navigation, the `AppUpdateSection` composable's internal logic, or any other screen. The `startDownload()` / `addFeed()` / `deleteFeed()` / `renameFeed()` action methods stay unchanged.

**Files**:
- `app/src/main/kotlin/com/hopescrolling/ui/screens/SettingsViewModel.kt` — define `SettingsUiState` data class, replace the three separate flows with a single `uiState: StateFlow<SettingsUiState>` via `combine()`
- `app/src/main/kotlin/com/hopescrolling/ui/screens/SettingsScreen.kt` — collect `uiState` once, destructure `feeds`, `updateState`, `isDownloading` from it
- `app/src/test/kotlin/com/hopescrolling/ui/screens/SettingsViewModelTest.kt` — update all assertions to read through `viewModel.uiState` (e.g. `viewModel.uiState.value.feeds`, `.updateState`, `.isDownloading`)

**Assumptions**:
- `SettingsUiState` is defined in `SettingsViewModel.kt` (same file as `TimelineUiState` lives alongside `TimelineViewModel`), not in a separate file.
- Initial value of `SettingsUiState` defaults to `feeds = emptyList()`, `updateState = UpdateState.Loading`, `isDownloading = false` — matching the current per-flow initializers.
- The `renameFeed` implementation currently reads from `feeds.value`; after the refactor it will read from `uiState.value.feeds` to keep the same lookup logic.

**Size**: medium — 3 files, no new abstractions, self-contained change. Proceeding with impl as-is.
