## Why

When `ArticleReaderScreen` fails to load an article, the only recovery option is "Open in browser" — leaving users with no way to retry after a transient failure (timeout, flaky network) without navigating away and re-tapping the article card.

## What Changes

- Add a "Retry" button next to "Open in browser" in the `ArticleReaderScreen` error state.
- Add a `retry()` method to `ArticleReaderViewModel` that resets state to `Loading` and re-fetches the article.

## Capabilities

### New Capabilities
- `article-reader-retry`: User can trigger a retry fetch from the article reader error state without navigating back.

### Modified Capabilities

## Impact

- `ArticleReaderScreen` — error state UI gains a second button.
- `ArticleReaderViewModel` — gains a `retry()` method; fetch logic must be extractable/repeatable.
