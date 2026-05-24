**What this is**: Consolidate `SettingsViewModel`'s three separate `StateFlow`s (`feeds`, `updateState`, `isDownloading`) into a single `StateFlow<SettingsUiState>` using `combine()` + `stateIn()`, matching the pattern already established by `TimelineViewModel`.

**What this is NOT**: No changes to routing, navigation, repository interfaces, Room entities, or any other screen. `AppUpdateSection` stays as a private composable — it just receives values from `uiState` instead of three separate flows. The `startDownload`, `addFeed`, `deleteFeed`, and `renameFeed` actions on the ViewModel are unchanged.

**Files**:
- `app/src/main/kotlin/com/hopescrolling/ui/screens/SettingsViewModel.kt` — add `SettingsUiState` data class, replace three separate flows with `combine()` into a single `uiState: StateFlow<SettingsUiState>`
- `app/src/main/kotlin/com/hopescrolling/ui/screens/SettingsScreen.kt` — collect `uiState` once and destructure `feeds`, `updateState`, `isDownloading` from it
- `app/src/test/kotlin/com/hopescrolling/ui/screens/SettingsViewModelTest.kt` — update assertions to read through `uiState` (e.g. `viewModel.uiState.value.feeds`, `viewModel.uiState.first { it.updateState != UpdateState.Loading }`)
- `app/src/test/kotlin/com/hopescrolling/ui/screens/SettingsScreenTest.kt` — no structural changes needed; the screen-level tests drive behavior through the UI and won't reference VM flows directly

**Assumptions**:
- `SettingsUiState` goes in `SettingsViewModel.kt` (same file as the class that owns it), following the `TimelineUiState`/`TimelineViewModel` co-location pattern.
- Initial value for the combined state is `SettingsUiState(feeds = emptyList(), updateState = UpdateState.Loading, isDownloading = false)` — matching current behavior.
- `renameFeed` currently reads `feeds.value` directly off the old flow; it will read `uiState.value.feeds` instead.

**Size**: Use impl as-is — 3-4 files, no new abstractions beyond a data class, self-contained change.
