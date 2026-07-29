# opentmf-errors

Open-source generic error-code registry + renderers for the opentmf family
(decided 2026-07-29, Gökhan + Hüdai). **The implementation plan is
`docs/opentmf-errors-plan.md` — read it first; it is the authoritative spec**,
including the full 59-code seed catalog and its review findings.

## Structure

Multi-module Maven repo, groupId `org.opentmf.errors`:

- `opentmf-errors-core` — ZERO runtime deps (optionally jackson-annotations):
  `ErrorCode` interface, `CommonErrorCode` enum, generated `error-codes.json`,
  shared OAS 3.1 fragment.
- `opentmf-errors-spring` — `spring-web` only: `ProblemDetail` renderer
  (`urn:dnext:error:<code>` type + `code` extension) and TMF `Error` renderer.

## Conventions

- **Java baseline: 17** — matches the sibling opentmf libraries
  (opentmf-commons, opentmf-json-patch, opentmf-mockserver all pin
  `<java.version>17</java.version>`). This is a public library; do NOT use the
  dnms-services Java 25 baseline here. Confirm with Gökhan if tempted to raise.
- Pom conventions (release profile, enforcer, jacoco, no Boot parent): follow
  the sibling repos in `~/prj/opentmf/` and the dnms combined standard at
  `~/prj/dnotify/analysis/to-be-resources/plan-rules/combined-rules.md`
  (§ Maven profiles). Release-only plugins live inside a `release` profile.
- Both modules get added to the `opentmf-versions` BOM on first release.
- Append-only catalog: a published code never changes meaning or HTTP status;
  corrections mint a new variant. Minor version = new codes, major = interface
  changes.

## Seed source

The 59-code catalog is extracted from `~/prj/rnd/common-exception` sources
(read-only reference — we NEVER depend on that artifact). The plan's Appendix A
is the verified extraction; treat it as the seed of record. Resolve the four
seed-review findings during the manual pass — in particular the
`500.522-98/-99` HTTP-400-vs-code-500 keep-or-fix question needs Hüdai.
Normalize the flagged text defects before the first release (the catalog
publishes openly).
