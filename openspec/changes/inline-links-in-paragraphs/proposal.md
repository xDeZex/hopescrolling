## Why

Links inside `<p>`, `<li>`, and other block containers are silently stripped of their URLs: the display text is kept but the link is not tappable and the href is lost entirely. This breaks the reading experience for articles that use inline links as their primary citation or navigation mechanism.

## What Changes

- **BREAKING**: `ContentItem.Paragraph` changes from a plain `String` to an annotated type that carries a list of text runs, each with an optional URL.
- `JsoupArticleContentFetcher` is updated to parse inline `<a>` elements within paragraphs and list items, preserving the href as a URL annotation on the surrounding text run.
- `ArticleReaderScreen` renders paragraphs using `AnnotatedString` + `ClickableText` (or `LinkAnnotation`) so inline links are tappable and open in the external browser.
- All tests that construct or assert on `ContentItem.Paragraph` are updated to the new type.

## Capabilities

### New Capabilities

- `paragraph-inline-links`: Paragraphs and list items carry annotated text runs with optional URL spans; tapping a link span opens the URL externally.

### Modified Capabilities

*(none — no existing spec covers paragraph rendering requirements)*

## Impact

- `ContentItem.kt` — sealed class member `Paragraph` changes its field type.
- `JsoupArticleContentFetcher.kt` — paragraph/list-item parsing logic.
- `ArticleReaderScreen.kt` — paragraph rendering composable.
- Any test that touches `ContentItem.Paragraph` directly (construction or assertions).
- No new dependencies required; `androidx.compose.ui.text.AnnotatedString` and `ClickableText`/`LinkAnnotation` are already available in the Compose BOM in use.
