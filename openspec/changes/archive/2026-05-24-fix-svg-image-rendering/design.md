## Context

The article reader uses `AsyncImage` from `coil3.compose` to display images parsed from article HTML. The current Coil3 setup uses only the `coil-compose` artifact with no custom `ImageLoader` — Coil uses its default singleton. SVG decoding is not included in the default Coil3 configuration; SVG files are fetched but silently fail to decode, leaving a blank gap. The same blank gap appears for any other load failure (404, network timeout).

`HopescrollingApplication` exists but currently does nothing. It is the natural place to configure a custom `SingletonImageLoader`.

## Goals / Non-Goals

**Goals:**
- SVG images from network URLs decode and render in the article reader
- Any image load failure (SVG decode, 404, network error) shows a visible placeholder rather than a blank gap
- Placeholder shows the image's alt text when available; a generic indicator otherwise

**Non-Goals:**
- Rendering inline `<svg>` markup embedded in HTML
- Caching strategy changes
- Supporting SVG in any context outside the article reader's `AsyncImage` usage

## Decisions

### Add `coil-svg` and configure it via a custom `SingletonImageLoader`

Coil3 provides `io.coil-kt.coil3:coil-svg` which ships `SvgDecoder.Factory`. Registering it in the `ImageLoader` is the only supported way to enable SVG decoding. The decoder is registered in `HopescrollingApplication` by implementing `SingletonImageLoader.Factory` — this is Coil3's preferred extension point for app-level loader configuration.

**Alternative considered**: Configure the decoder per-`AsyncImage` call site via a custom `ImageRequest`. Rejected because it requires touching every call site and the decoder should apply globally.

### Error placeholder: `AsyncImage` `error` composable slot

`AsyncImage` accepts an `error` parameter of type `Painter`. For a text-based placeholder (alt text), we instead use the three-slot overload: `content`, `error`, and `placeholder`. The `error` slot is a `@Composable () -> Unit` that renders when loading fails.

Logic:
- If `altText != null`: show the alt text as `Text` inside a lightly styled `Box` (e.g., thin border, muted color)
- If `altText == null`: show a generic "Image unavailable" text or icon in the same container

This requires no new `ContentItem` fields — `altText` is already captured by the parser.

**Alternative considered**: Return a `ColorPainter` as the `error` painter (simple colored rectangle). Rejected because a rectangle with no text gives the reader no signal about what's missing.

## Risks / Trade-offs

- [SVG files can be arbitrarily complex] → Coil3's SVG decoder uses Android's `Picture` canvas for rendering, which handles most web SVGs correctly. Edge cases (filters, animations) may render imperfectly but won't crash.
- [Placeholder adds visual noise for intentionally decorative images] → Decorative images rarely appear in technical article feeds; acceptable trade-off.
