## 1. ContentItem.Paragraph carries annotated text runs

- [x] 1.1 `ContentItem.Paragraph` holds a list of `TextRun(text: String, url: String?)` instead of a plain `String`
- [x] 1.2 A plain paragraph with no `<a>` elements produces a single run with a null URL
- [x] 1.3 A paragraph with one inline `<a href="...">` produces three runs: prefix, link, suffix, with the middle run carrying the href
- [x] 1.4 A `<li>` containing an inline link produces a run with the link's href
- [x] 1.5 Adjacent `<a>` elements in one paragraph each produce their own run with their respective hrefs
- [x] 1.6 An `<a>` element with no `href` (or a blank `href`) is treated as a plain run with a null URL

## 2. Article reader renders inline links as tappable spans

- [x] 2.1 A paragraph with a URL-bearing run renders the link text as a tappable span
- [x] 2.2 Tapping a link span opens the URL in the external browser
- [x] 2.3 Plain (null-URL) runs within the same paragraph are not tappable

## 3. Existing tests updated for new Paragraph type

- [x] 3.1 All tests that construct `ContentItem.Paragraph` with a plain string are updated to the new `TextRun` list form
- [x] 3.2 All tests that assert on paragraph content are updated to match the new structure
