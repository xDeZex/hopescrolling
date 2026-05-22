## ADDED Requirements

### Requirement: Paragraph carries annotated text runs
`ContentItem.Paragraph` SHALL represent its content as an ordered list of text runs. Each run SHALL carry a plain-text string and an optional URL. A paragraph with no inline links is represented as a single run with a null URL.

#### Scenario: Plain paragraph with no links
- **WHEN** the parser processes `<p>Some plain text.</p>`
- **THEN** `ContentItem.Paragraph` contains one run with text `"Some plain text."` and a null URL

#### Scenario: Paragraph with one inline link
- **WHEN** the parser processes `<p>Read <a href="https://example.com">this article</a> for details.</p>`
- **THEN** `ContentItem.Paragraph` contains three runs: `"Read "` (null URL), `"this article"` (`https://example.com`), `" for details."` (null URL)

#### Scenario: List item with one inline link
- **WHEN** the parser processes `<li>See <a href="https://example.com/ref">reference</a> here.</li>`
- **THEN** the corresponding list-item paragraph contains a run with text `"reference"` and URL `https://example.com/ref`

#### Scenario: Adjacent links in the same paragraph
- **WHEN** a paragraph contains two consecutive `<a>` elements with different hrefs
- **THEN** each link produces a separate run with its own URL; any text between them is its own run with a null URL

#### Scenario: Space text node between adjacent links is preserved
- **WHEN** a paragraph contains `<a href="A">X</a> <a href="B">Y</a>` (a single-space text node between two links)
- **THEN** the space is preserved as a plain run with a null URL, so the rendered text reads "X Y" not "XY"

### Requirement: Inline links are rendered as tappable spans
The article reader screen SHALL render each URL-bearing run as a tappable link. Tapping a link run SHALL open the URL in the device's default external browser (same behavior as the existing "Open in browser" action).

#### Scenario: Tapping an inline link opens the URL
- **WHEN** the user taps a link-annotated text run in a paragraph
- **THEN** the system opens the URL in the external browser

#### Scenario: Non-link runs are not tappable
- **WHEN** the user taps plain text within a paragraph
- **THEN** no navigation occurs

### Requirement: Links with empty or missing hrefs are treated as plain text
The parser SHALL treat `<a>` elements whose `href` attribute is absent or blank as plain text runs with a null URL.

#### Scenario: Anchor without href
- **WHEN** the parser encounters `<a>Name only</a>` (no href) inside a paragraph
- **THEN** it produces a plain run with text `"Name only"` and a null URL
