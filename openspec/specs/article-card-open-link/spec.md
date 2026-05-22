## ADDED Requirements

### Requirement: ArticleCard calls onOpen with article URL on tap
`ArticleCard` SHALL call `onOpen` with the article's link URL whenever the card is tapped.

#### Scenario: Tapping card invokes onOpen with the correct URL
- **WHEN** the user taps an `ArticleCard` whose article has link `"https://example.com/post"`
- **THEN** `onOpen` is called exactly once with `"https://example.com/post"`

### Requirement: ArticleCard calls onRead before onOpen
`ArticleCard` SHALL call `onRead` before calling `onOpen` so the read state is recorded prior to navigation.

#### Scenario: onRead is invoked before onOpen on tap
- **WHEN** the user taps an `ArticleCard`
- **THEN** `onRead` is invoked before `onOpen`

### Requirement: TimelineScreen onOpen is non-nullable
`TimelineScreen` SHALL require `onOpen: (String) -> Unit` as a non-nullable parameter; it SHALL NOT provide a default fallback that creates platform Intents.

#### Scenario: Compile-time enforcement
- **WHEN** a caller constructs `TimelineScreen` without passing `onOpen`
- **THEN** compilation fails

#### Scenario: Provided onOpen is called on card tap
- **WHEN** `TimelineScreen` is rendered with a custom `onOpen` lambda and the user taps an article card
- **THEN** the provided lambda is invoked with the article's URL
