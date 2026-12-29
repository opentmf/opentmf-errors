# Changelog

All notable changes to this project will be documented in this file.

## [1.1.0] - 2026-12-29

### Added

- `opentmf-errors-spring`: an optional counter of a service's error answers,
  `opentmf.errors.answers`, by the HTTP status that was sent (`status`) and the
  error code in the body (`code`). It is off unless
  `opentmf.errors.metrics.enabled=true` and needs a Micrometer registry. In a
  Spring MVC service every `ProblemDetail` and `TmfError` answer is counted
  without a call; `ErrorAnswerMeter.count(status, code)` is for answers written
  elsewhere. The number of codes used as a label is limited by
  `opentmf.errors.metrics.max-codes` (80 by default); see the README.

  A consumer that sets nothing sees no change: no bean, no meter. The new
  dependencies (`micrometer-core`, `spring-webmvc`,
  `spring-boot-autoconfigure`) are optional and are not passed on;
  `spring-web` stays the only mandatory Spring dependency.

### Changed

- Built against Spring Boot 4.2.1 (Spring Framework 7.1.1), before 4.1.0. The
  build requires Maven 3.10.2 or a later 3.10.x.

### Fixed

- The OAS fragment, the Javadoc and the README described every code as
  `NNN.NNN-VV`. The last part is optional and has one to three digits. No code
  changed.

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
