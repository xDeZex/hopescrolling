## ADDED Requirements

### Requirement: Error state shows retry button
The `ArticleReaderScreen` error state SHALL display a "Retry" button that, when tapped, resets the UI state to `Loading` and re-fetches the article.

#### Scenario: Retry button appears on error
- **WHEN** the article fetch fails and the screen is in the `Error` state
- **THEN** a button with test tag `reader_retry` SHALL be visible

#### Scenario: Tapping retry triggers re-fetch
- **WHEN** the user taps the "Retry" button
- **THEN** the UI state SHALL transition to `Loading` and a new fetch SHALL be initiated

#### Scenario: Retry recovers from transient failure
- **WHEN** the first fetch fails and the user taps "Retry"
- **THEN** if the second fetch succeeds, the UI state SHALL transition to `Success`

### Requirement: Error state shows open-in-browser button
The `ArticleReaderScreen` error state SHALL display an "Open in browser" button that opens the article URL in the device browser.

#### Scenario: Open in browser button appears on error
- **WHEN** the article fetch fails and the screen is in the `Error` state
- **THEN** a button with test tag `reader_open_in_browser` SHALL be visible

#### Scenario: Tapping open in browser opens the URL
- **WHEN** the user taps the "Open in browser" button
- **THEN** the article URL SHALL be opened in the device's default browser
