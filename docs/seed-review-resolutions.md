# Seed-review resolutions (plan Appendix A findings)

Resolutions applied during the manual pass over the 59-entry seed
(work-breakdown step 3 of `opentmf-errors-plan.md`). Wire values — `code` and
HTTP status — are byte-identical to the extraction in every entry; only display
texts were touched.

## Finding 1 — deliberately shared codes: RESOLVED

`400.422-98` (`AGGREGATE_API_VALIDATION` + `API_VALIDATION`) and `400.422-99`
(`AGGREGATE_BUSINESS_VALIDATION` + `BUSINESS_VALIDATION`) are modeled as two
enum entries each with the same `code()` value, keyed by semantic name.
`CommonErrorCodeTest.onlyTheDeliberatelySharedCodesAppearTwice` pins exactly
these two pairs as the only shared codes; the governance rule reads "no two
UNRELATED meanings per code".

## Finding 2 — `500.522-98`/`500.522-99` HTTP 400 vs code 500: SEEDED FAITHFULLY, DECISION OPEN

Both entries are seeded with **HTTP 400**, mirroring the source catalog, and
flagged in the enum javadoc and README. **Open question for Hüdai:** keep the
mismatch (wire compatibility) or fix it. Per the append-only rule, a fix does
NOT change these entries — it mints new variants (e.g. `500.522-98` stays 400
forever; a corrected sibling would get a new code) — so deciding later costs
nothing on the wire.

## Finding 3 — source text defects: NORMALIZED

Applied at seed time (display text only, not wire contract):

- All `${placeholder}` templates became `{name}` args; the wrong-delimiter
  `$(apiValidatorName)` in `500.522-98` became `{apiValidatorName}`.
- `500.502-999`: "Depedent" typo fixed; trailing `\n` removed.
- Double spaces collapsed in `400.406-1`, `400.406-2`, `400.406-3`,
  `400.422-9`, `400.428`, `500.522-98`; trailing whitespace trimmed in
  `400.422-16`, `400.422-24`; space-before-punctuation fixed in `400.406-3`
  ("Current Value :") and `500.001` ("{attribute} ,");
  missing space added in `400.422-3` ("{attribute}.MinValue").
- Empty reasons filled: `400.406` ("Not Acceptable. Operation condition
  failed."), `400.422-20` ("… Blank Mandatory Fields: {attributes}", parallel
  to `400.422-2`), `400.422-22` ("… Mandatory Fields must be either null or
  non-blank: {attributes}"), `400.999` ("Bad Request. The request cannot be
  processed due to a client error not covered by a more specific error
  code.").
- Empty remedy filled: `500.502-001` ("Dependent Web Service Problem.
  Dependent Web Service Response Validation Failed. Please contact System
  Admin.", parallel to its siblings).
- `500.522-98`/`500.522-99`: "Detail {x}" became "Detail: {x}", parallel to
  `400.422-98`/`400.422-99`.
- Two copy-paste residues beyond the flagged list, same defect class:
  `500.200-504` remedy said "Database Message Streaming Platform Problem"
  (now "Message Streaming Platform Timeout Problem"); `500.522-98` remedy said
  "Business Validation Rule Execution Failed" on the API-validation entry (now
  "Api Validation Rule Execution Failed").
- `400.999` remedy: "Request URI and or payload data" became "and/or".

`CommonErrorCodeTest.noLegacyDollarPlaceholdersSurviveInAnyText` and
`noTextIsEmptyOrCarriesWhitespaceDefects` enforce the normalized state.

## Finding 4 — `200.200-99` success code: KEPT AND DOCUMENTED

`DRY_RUN_SUCCESS` stays in the catalog and renders as a body with HTTP 200.
Documented in the enum javadoc and README: consumers must not treat
presence-of-code as failure.
