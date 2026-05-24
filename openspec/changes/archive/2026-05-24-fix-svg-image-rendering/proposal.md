## Why

When an article contains SVG images, Coil3 silently fails to render them because the default `coil-compose` dependency has no SVG decoder. Any other image load failure (404, network error, unsupported format) is also invisible — the reader sees a blank gap with no indication that content is missing.

## What Changes

- Add `io.coil-kt.coil3:coil-svg` dependency and register `SvgDecoder.Factory` in a custom `SingletonImageLoader` so SVG images render correctly.
- Show a styled error placeholder when any image fails to load, using the image's alt text if available, or a generic broken-image indicator otherwise.

## Capabilities

### New Capabilities

- `svg-image-rendering`: Coil3 can decode and display SVG images loaded from network URLs.
- `image-load-error`: When an image fails to load for any reason, the reader shows a visible placeholder (alt text or broken-image indicator) instead of a blank gap.

### Modified Capabilities

<!-- none -->

## Impact

- `gradle/libs.versions.toml`: new `coil-svg` library entry
- `app/build.gradle.kts`: add `coil-svg` implementation dependency
- `HopescrollingApplication.kt`: configure `SingletonImageLoader` with `SvgDecoder.Factory`
- `ArticleReaderScreen.kt`: wire `AsyncImage` `error` slot to show alt text or placeholder
