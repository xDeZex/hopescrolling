# svg-image-rendering Specification

## Purpose
TBD - created by archiving change fix-svg-image-rendering. Update Purpose after archive.
## Requirements
### Requirement: SVG images are rendered in the article reader
The app SHALL render SVG images loaded from network URLs in the article reader. The image loading pipeline SHALL register an SVG decoder so that `.svg` files are decoded and displayed identically to other image formats.

#### Scenario: SVG image in article body is displayed
- **WHEN** an article contains an `<img>` element whose `src` resolves to a URL ending in `.svg`
- **THEN** the image is rendered in the reader at its natural aspect ratio

