## 1. SVG image rendering

- [x] 1.1 `coil-svg` dependency is declared in `libs.versions.toml` and `app/build.gradle.kts`
- [x] 1.2 `HopescrollingApplication` implements `SingletonImageLoader.Factory` and registers `SvgDecoder.Factory` in the built `ImageLoader`
- [x] 1.3 An SVG image URL in the article reader renders without error (verified via screenshot test or manual smoke test)

## 2. Image load error placeholder

- [x] 2.1 When an image fails to load and has alt text, the reader shows the alt text in a styled placeholder instead of a blank gap
- [x] 2.2 When an image fails to load and has no alt text, the reader shows a generic "Image unavailable" indicator instead of a blank gap
- [x] 2.3 When an image loads successfully, no placeholder or error indicator is shown
