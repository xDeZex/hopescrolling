**What this is**: Hoist `AppContainer` from `remember {}` in `AppNavigation` to an `Application` subclass so the Room database connection (and all other resources) survive Activity recreation.

**What this is NOT**: No changes to `AppContainer`'s internal structure, no new repositories, no navigation changes, no ViewModel changes.

**Files**:
- `app/src/main/kotlin/com/hopescrolling/HopescrollingApplication.kt` — new file, `Application` subclass that owns the `AppContainer`
- `app/src/main/kotlin/com/hopescrolling/ui/navigation/AppNavigation.kt` — replace `remember { AppContainer(context) }` with `(context.applicationContext as HopescrollingApplication).container`
- `app/src/main/AndroidManifest.xml` — add `android:name=".HopescrollingApplication"` to `<application>`

**Assumptions**:
- I'm going with Option A (Application subclass) as specified in the issue — no ViewModel holder needed.
- The `HopescrollingApp.kt` and `MainActivity.kt` files stay untouched; the fix is entirely in `AppNavigation` and the new `Application` class.
- The existing `NavigationTest` tests that call `HopescrollingApp()` directly run under Robolectric, which will need the custom application registered. I'm treating the test `AndroidManifest.xml` as already picking this up via the main manifest merge — if tests fail I'll add it there too.

**Size**: Use impl as-is — 3 files (2 modified + 1 new), no new interfaces or abstractions, self-contained wiring change.

Good to go?
