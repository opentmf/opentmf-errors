# Changelog

All notable changes to this project will be documented in this file.

## [1.0.0] - 2026-07-29

### Added

- `opentmf-errors-core`: the registry contract — `ErrorCode` interface with
  `{name}` template formatting (positional and named), the `CommonErrorCode`
  seed catalog (59 entries, wire-value identical to the established dnext
  catalog, extracted 2026-07-28), the generated `error-codes.json`
  (test-enforced to agree with the enum), and the shared OAS 3.1 components
  fragment (`Error` + `ProblemDetail` schemas). Zero runtime dependencies.
- `opentmf-errors-spring`: optional renderers — `ProblemDetailRenderer`
  (`urn:dnext:error:<code>` type + `code` extension) and `TmfErrorRenderer`
  (TMF-style `Error` body with the single stored code value on both `code` and
  `status` wire fields). Depends on `spring-web` only.
- Seed-review normalization of the catalog's display texts (placeholder
  delimiters, typos, double spaces, empty reason/remedy texts) — see
  `docs/seed-review-resolutions.md`. Wire values (`code`, HTTP status) are
  untouched.
