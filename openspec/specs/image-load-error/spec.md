# image-load-error Specification

## Purpose
TBD - created by archiving change fix-svg-image-rendering. Update Purpose after archive.
## Requirements
### Requirement: Failed image loads show a visible placeholder
When an image in the article reader fails to load for any reason (network error, 404, unsupported format, decode failure), the reader SHALL display a visible placeholder in place of the image. The reader SHALL NOT show a blank gap.

#### Scenario: Image fails to load and has alt text
- **WHEN** an image fails to load
- **AND** the image has a non-empty `altText`
- **THEN** the reader displays the alt text as styled text inside a placeholder container

#### Scenario: Image fails to load and has no alt text
- **WHEN** an image fails to load
- **AND** the image has no `altText`
- **THEN** the reader displays a generic broken-image indicator (icon or text such as "Image unavailable") inside a placeholder container

#### Scenario: Image loads successfully
- **WHEN** an image loads successfully
- **THEN** no placeholder or error indicator is shown

