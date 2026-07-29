# Implementation plan — `opentmf-errors` (`opentmf-errors-core` + `opentmf-errors-spring`)

**Status:** recommendation accepted in direction (Gökhan, 2026-07-28); implementation
pending. This file moves into the new repo's `docs/` when the repo is scaffolded.
**Hosting/naming: DECIDED 2026-07-29 (Gökhan + Hüdai) — open-source, new repo
`opentmf-errors` in the opentmf org** (plural, matching the `opentmf-versions`/
`opentmf-commons`/`opentmf-http-clients` family convention; final name settled
same day), modules `opentmf-errors-core` + `opentmf-errors-spring`, BOM-managed
by `opentmf-versions` (§1 stands as written).
Consequence of going public: the seeded catalog (codes + reason/remedy texts)
publishes openly — so the seed-review text normalization (Appendix A findings #3)
is worth doing thoroughly before the first release. DNMS consumes the artifact
once it is implemented and released (until then, §12 of combined-rules names it
as the target, not a wave-1 build dependency).

**Decision context.** Hüdai asked that DNMS reflect the HTTP error codes/statuses of
`~/prj/rnd/common-exception`. We will NOT depend on that artifact (checked
`OrbitantException extends Exception`, 57/61 package-private classes behind an
`ExceptionFactory`, Spring `HttpStatus`/`ResponseEntity` inside the contract,
Jackson-2 `@ControllerAdvice`, Spring-Boot-application pom). We honor the **code
catalog as a wire contract** (`NNN.NNN-VV` codes, TMF-style `Error` body,
documented on Confluence "Back End Module Error Codes") and implement our own
generic facility that ANY project can consume. We own it; no upstream coordination
required.

---

## 1. Artifacts (new repo in the opentmf family, BOM-managed)

Repo: `opentmf-errors`, two modules:

| Module | Deps | Content |
|---|---|---|
| `opentmf-errors-core` | **ZERO** (optionally jackson-annotations) | the contract: `ErrorCode` interface + `CommonErrorCode` enum + generated `error-codes.json` + shared OAS fragment |
| `opentmf-errors-spring` | `spring-web` only | optional renderers: `ErrorCode` → `ProblemDetail` or TMF `Error` body |

Both added to `opentmf-versions`. Versioning: append-only catalog ⇒ minor bumps for
new codes, major only for interface changes.

## 2. `opentmf-errors-core` — the contract layer (the registry)

### 2.1 `ErrorCode` interface (the genericization pivot)

```java
public interface ErrorCode {
  String code();            // "400.422-99" — the NNN.NNN-VV wire value
  int httpStatus();         // plain int; NO Spring types
  String reasonTemplate();  // "... Failed for {bvrShortName}. Detail: {bvrDetail}"
  String remedy();          // the actionable "message" text
  default String reason(Object... args) { /* positional/named template formatting */ }
}
```

- The SHARED catalog is `CommonErrorCode implements ErrorCode` (enum).
- **Any project defines its own enum implementing `ErrorCode`** for domain codes —
  extension without forking; renderers accept the interface, so project codes and
  common codes render identically.

### 2.2 `CommonErrorCode` — the seed catalog

- Seeded with the SAME code values as the established dnext catalog (**59 entries,
  extracted 2026-07-28 — full table in Appendix A**) so wire responses stay
  interoperable with everything already speaking those codes. The enum IS the
  source of truth from then on (no parity test against the old lib; nothing to
  reconcile). Extraction verified: `CODE == STATUS` in all 59 source classes —
  confirming the single-stored-value model below.
- `${placeholder}` string-replace in the old reasons becomes `{name}` template args.
- The old `code`/`status` duplication is NOT modeled — one stored value; renderers
  emit it into both wire fields where the TMF shape wants both.

### 2.3 Machine-readable + docs surfaces

- `error-codes.json` shipped in the jar, regenerated/verified by a unit test from
  the enum — consumable by UIs (localized user messages keyed by code), ops
  tooling/journal classification, gateways, docs generators; no JVM needed.
- A shared **OAS 3.1 YAML components fragment**: the TMF-style `Error` schema +
  the ProblemDetail-with-`code` schema; every project's API spec `$ref`s it.

### 2.4 Governance rules (in the registry README)

1. **Code allocation:** common codes live in `CommonErrorCode`; project-specific
   codes use variant suffixes/sub-ranges not occupied by the common catalog,
   recorded in the owning project's enum javadoc. No two meanings per code.
2. **Append-only:** a published code never changes meaning or HTTP status;
   corrections mint a new variant. This is what makes the JSON safe to build on.
3. i18n later: `code` is the stable key; per-locale bundles can localize
   user-facing texts without touching the registry.

## 3. `opentmf-errors-spring` — the rendering layer (optional)

Given any `ErrorCode` + args (+ instance detail):

- **`ProblemDetail` renderer** — `status` from the code, `title` = formatted
  reason, `detail` = instance-specific, extension property `code`, and
  `type: urn:dnext:error:<code>` (dnext-generic URN, not project-branded).
- **TMF `Error` renderer** — field-compatible with the established TMF-style body
  (`code`, `status` (= code), `reason`, `message`, `referenceError`, `@type`, …)
  for announced-OAS/TMF endpoints, where the published spec's error class wins.

Projects not wanting Spring simply skip this module and render by hand — the
registry never drags Spring in.

## 4. Consumption pattern (DNMS §12; the model for any project)

- Services keep their semantic unchecked exception family; business code never
  string-builds a code.
- The single `GlobalExceptionMapper` per service owns the exception→`ErrorCode`
  mapping table and picks the renderer: TMF `Error` on TMF/announced-OAS
  endpoints (681/667/683), ProblemDetail elsewhere.
- For deep-in-business-logic cases the exception family carries an optional
  `ErrorCode` + args (e.g. business-rule validation with rule short-name).

## 5. Work breakdown

1. Scaffold the repo per the dnms combined standard (BOM-only pom, enforcer,
   jacoco, release profile). *(half day)*
2. `ErrorCode` + template formatting + tests. *(half day)*
3. Extraction script over `common-exception` sources → `CommonErrorCode` seed;
   manual review pass of all entries. *(half day)*
4. `error-codes.json` generation/verification test + OAS fragment. *(half day)*
5. `opentmf-errors-spring`: two renderers + tests (incl. a sample
   `@RestControllerAdvice` in the test tree as usage doc). *(1 day)*
6. README (governance rules, consumption pattern) + CHANGELOG + add to
   `opentmf-versions`; release. *(half day)*
7. DNMS side: fold consumption rules into `combined-rules.md` §12/§7 (closes O7)
   and use in the service template's `GlobalExceptionMapper`.

## 6. Acceptance criteria

- Registry module has zero runtime dependencies; a plain-Java consumer can read
  the full catalog (enum and JSON agree, test-enforced).
- All seeded code values byte-identical to the established catalog's wire values.
- One `ErrorCode` renders to both body shapes with identical `code` on the wire.
- A project-defined enum implementing `ErrorCode` renders through both renderers
  with no registry change.

## Appendix A — the seed catalog (extracted 2026-07-28 from `common-exception` sources)

59 entries; `CODE == STATUS` in every source class (extraction-verified), so the
registry stores ONE value and the TMF renderer emits it into both wire fields.
Reason/remedy texts are verbatim from the source (including `${placeholder}`
templates, to become `{name}` args); pipes escaped for markdown only.

| Code | HTTP status | Source class | Reason (template) | Remedy message |
|---|---|---|---|---|
| `200.200-99` | OK | `DryRunSuccessException` | Processable Payload - Business Rule Validations successfully executed. | Request can be submitted without x-dry-run header to perform actual operation. |
| `400.401` | UNAUTHORIZED | `UnauthorizedException` | Missing/invalid authentication or missing http-Request Header field: "Authorization" | Repeat the request with a new or replaced http-Request Header field: "Authorization" |
| `400.403` | FORBIDDEN | `ForbiddenException` | Invalid/Insufficient authorization and credentials to perform the requested operation on the given resource | Repeat the request with new or replaced credentials/roles |
| `400.404` | NOT_FOUND | `NotFoundException` | The server has not found anything matching the Request-URI | Repeat the request with new or updated Request-URI |
| `400.404-1` | BAD_REQUEST | `ReferenceNotFoundException` | Referenced value of: ${fieldName} with id ${value} must be created first | Resubmit the request with valid/supported payload data. |
| `400.405` | METHOD_NOT_ALLOWED | `MethodNotAllowedException` | The http-method ${method} is not allowed for the ${resource} in the Request-URI | Repeat the request with supported http-method as per API specification |
| `400.406` | NOT_ACCEPTABLE | `NotAcceptableException` |  | Operation condition failed. |
| `400.406-1` | BAD_REQUEST | `NotAcceptableAcceptHeaderException` | Not Acceptable. Missing/unsupported value in  http-Request Header field: "Accept" | Resubmit the request with supported Media Type in http-Request Header field: "Accept", such as "application/json" |
| `400.406-2` | BAD_REQUEST | `NotAcceptableContentTypeHeaderException` | Missing/unsupported value in  http-Request Header field: "Content-Type" for POST, PUT and/or PATCH | Resubmit the request with supported Media Type in http-Request Header field: "Content-Type" |
| `400.406-3` | BAD_REQUEST | `NotAcceptableHeaderException` | Not Acceptable. Missing/unsupported value in  http-Request Header field: ${headerName} | Resubmit the request with supported header value. Current Value : ${currentValue} |
| `400.406-4` | BAD_REQUEST | `ConflictingValidationHeadersException` | Not Acceptable. Conflicting validation headers. | Both X-Business-Validation-Off and X-Dry-Run headers cannot be set true at the same time. |
| `400.409` | CONFLICT | `ConflictException` | The request could not be completed due to a conflict with the current state of the resource. | Resubmit the request, after resolving the conflict or waiting for lock to be removed. |
| `400.412` | PRECONDITION_FAILED | `InvalidIfMatchHeaderException` | The revision number of this ${name} is invalid! Check your If-Match header | Resubmit the request with valid/supported If-Match header. |
| `400.413` | BAD_REQUEST | `PayloadTooLargeException` | Unprocessable or Unsupported Payload - Payload Too Large in Request Body | Request Payload Too Long/Large and cannot be parsed/processed. Resubmit the request with syntactically correct and supported payload format. |
| `400.414` | BAD_REQUEST | `URITooLongException` | Unprocessable or Unsupported Request URI. URI too long | URI too long. Resubmit the request with valid/supported Request URI |
| `400.415` | BAD_REQUEST | `UnprocessablePayloadException` | Unprocessable or Unsupported Payload - Syntax/Structural Error in Request Body | The request body contains mal-formed (i.e., syntactically incorrect), erroneous context. In case of DELETE, GET operations Request Payload must NOT be provided. Resubmit the request with syntactically correct and supported payload format. |
| `400.422-1` | BAD_REQUEST | `DuplicateIdException` | Unprocessable Payload - Duplicate Key. Cannot create object. Entity with ID already exists. | Resubmit the request with valid/supported payload data. |
| `400.422-10` | BAD_REQUEST | `UnprocessableRequestURIException` | Unprocessable or Unsupported Request URI and/or Path Parameters | The URL Path Parameter context contains mal-formed (i.e., syntactically incorrect), erroneous context. Resubmit the request with valid/supported Request URI |
| `400.422-11` | BAD_REQUEST | `InvalidPathParameterException` | Request URI Path Parameter Problem in http-GET. Unsupported URL Path Parameter: ${urlParameter} | Resubmit the request with valid/supported Request URI |
| `400.422-12` | BAD_REQUEST | `InvalidSortParameterException` | Request URI Path Parameter Value Problem in http-GET. Invalid/unsupported URL Path Parameter value for sort. | Resubmit the request with valid/supported Request URI |
| `400.422-13` | BAD_REQUEST | `InvalidPathParameterValueException` | Request URI Path Parameter Value Problem in http-GET. Invalid/mal-formed URL Path Parameter for filter. | Resubmit the request with valid/supported Request URI |
| `400.422-14` | BAD_REQUEST | `InvalidFieldParameterException` | Request URI Path Parameter Value Problem in http-GET. Invalid/mal-formed URL Path Parameter for fields. | Resubmit the request with valid/supported Request URI |
| `400.422-15` | BAD_REQUEST | `AdditionalFieldException` | Unprocessable Payload - Validation Error in Request Body. Additional Fields: ${attributes} | Resubmit the request with valid/supported payload data. |
| `400.422-16` | BAD_REQUEST | `InvalidObjectTypeException` | Unprocessable Payload - Validation Error in Request Body.  | Resubmit the request with valid/supported payload data. |
| `400.422-17` | BAD_REQUEST | `InconsistentDataException` | Unprocessable Payload - Validation Error in Request Body. Invalid value: ${value} for ${attribute}. Inconsistent data | Resubmit the request with valid/supported Request URI. |
| `400.422-18` | BAD_REQUEST | `InvalidBooleanException` | Unprocessable Payload - Validation Error in Request Body. Invalid value: ${value} for ${attribute}. Invalid Boolean | Resubmit the request with valid/supported payload data. |
| `400.422-19` | BAD_REQUEST | `DuplicateIdAndVersionException` | Unprocessable Payload - Duplicate Key. Cannot create object. Entity with ID and Version already exists. | Resubmit the request with valid/supported payload data. |
| `400.422-2` | BAD_REQUEST | `MissingRequiredFieldException` | Unprocessable Payload - Validation Error in Request Body. Missing Mandatory Fields: ${attributes} | Resubmit the request with valid/supported payload data. |
| `400.422-20` | BAD_REQUEST | `BlankMandatoryFieldException` |  | Resubmit the request with valid/supported payload data. |
| `400.422-21` | BAD_REQUEST | `InvalidTokenClaimException` | Invalid Token - Claim Error in Token Value. Invalid/unsupported Token value. | Resubmit the token with valid/supported token value. |
| `400.422-22` | BAD_REQUEST | `NullableOrNotBlankMandatoryFieldException` |  | Resubmit the request with valid/supported payload data. |
| `400.422-23` | BAD_REQUEST | `InvalidUrlParameterException` | Request URI Path Parameter Problem in http-GET. Missing URL Path Parameter: ${urlParameter} | Resubmit the request with valid/supported Request URI |
| `400.422-24` | BAD_REQUEST | `UnsupportedExtensionsFilterException` | Invalid filtering attempt on 'extensions' field. | Filtering on the 'extensions' field is only supported via JSONPath expressions.  |
| `400.422-3` | BAD_REQUEST | `InvalidNumericValueRangeException` | Unprocessable Payload - Validation Error in Request Body. Invalid value: ${value} for ${attribute}.MinValue: ${minValue}, MaxValue: ${maxValue} | Resubmit the request with valid/supported payload data. |
| `400.422-4` | BAD_REQUEST | `InvalidLengthException` | Unprocessable Payload - Validation Error in Request Body. Invalid value: ${value} for ${attribute}. MinLength: ${minValue}, MaxLength: ${maxValue} | Resubmit the request with valid/supported payload data. |
| `400.422-5` | BAD_REQUEST | `InvalidRegexException` | Unprocessable Payload - Validation Error in Request Body. Invalid value: ${value} for ${attribute}. Must comply to regexp: ${regExp} | Resubmit the request with valid/supported payload data. |
| `400.422-6` | BAD_REQUEST | `InvalidDateException` | Unprocessable Payload - Validation Error in Request Body. Invalid value: ${value} for ${attribute}. Invalid Date | Resubmit the request with valid/supported payload data. |
| `400.422-7` | BAD_REQUEST | `InvalidNumberException` | Unprocessable Payload - Validation Error in Request Body. Invalid value: ${value} for ${attribute}. Invalid Number | Resubmit the request with valid/supported payload data. |
| `400.422-8` | BAD_REQUEST | `InvalidEnumerationException` | Unprocessable Payload - Validation Error in Request Body. Invalid value: ${value} for ${attribute}. Unsupported/Invalid Enumeration | Resubmit the request with valid/supported payload data. |
| `400.422-9` | BAD_REQUEST | `InvalidIdException` | Request URI Path Parameter Problem in http-GET to retrieve resource by ID.  Invalid/unsupported ID value format: ${id} | Resubmit the request with valid/supported payload data. |
| `400.422-98` | BAD_REQUEST | `AggregateApiValidationException` | Unprocessable Payload - Api Validations Failed. See errorDetail | Resubmit the request with valid/supported payload data. |
| `400.422-98` | BAD_REQUEST | `ApiValidationException` | Unprocessable Payload - Api Validation Failed for ${apiValidatorName}. Detail: ${apiDetail} | Resubmit the request with valid/supported payload data. |
| `400.422-99` | BAD_REQUEST | `AggregateBusinessValidationException` | Unprocessable Payload - Business Rule Validations Failed. See errorDetail | Resubmit the request with valid/supported payload data. |
| `400.422-99` | BAD_REQUEST | `BusinessValidationException` | Unprocessable Payload - Business Rule Validation Failed for ${bvrShortName}. Detail: ${bvrDetail} | Resubmit the request with valid/supported payload data. |
| `400.428` | PRECONDITION_REQUIRED | `MissingIfMatchHeaderException` | Not Acceptable. Missing/unsupported value in  http-Request Header field: "If-Match" | Resubmit the request with valid/supported If-Match header |
| `400.999` | BAD_REQUEST | `OtherBadRequestException` |  | Resubmit the request with valid/supported Request URI and or payload data. |
| `500.001` | INTERNAL_SERVER_ERROR | `InternalSystemErrorException` | Internal System Error. An Unexpected Error Occurred while executing Module specific Service Logic during accessing and/or context transformation of ${attribute} , Error Message: ${message} | Internal Processing Failure - System. Please contact System Admin. |
| `500.100-503` | INTERNAL_SERVER_ERROR | `DatabaseNotAvailableException` | Database Not Available. Cannot access database. | Database Problem. Cannot access database. Please contact System Admin. |
| `500.100-504` | INTERNAL_SERVER_ERROR | `DatabaseTimeoutException` | Database Timeout Problem. | Database Problem. Database Timeout Problem. Please contact System Admin. |
| `500.100-999` | INTERNAL_SERVER_ERROR | `DatabaseProcessingException` | Database Processing Problem. dbErrorCode: ${errorCode}, dbErrorMessage: ${message} | Database Processing Problem. |
| `500.200-503` | INTERNAL_SERVER_ERROR | `KafkaNotAvailableException` | Message Streaming Platform Not Available. Cannot access Kafka. | Message Streaming Platform Not Available. Cannot access Kafka. Please contact System Admin. |
| `500.200-504` | INTERNAL_SERVER_ERROR | `KafkaTimeoutException` | Message Streaming Platform (Kafka) Timeout Problem. | Message Streaming Problem. Database Message Streaming Platform Problem. Please contact System Admin. |
| `500.200-999` | INTERNAL_SERVER_ERROR | `KafkaProcessingException` | Message Streaming Platform (Kafka) Processing Problem. errorCode: ${errorCode}, errorMessage: ${message} | Message Streaming Platform (Kafka) Processing Problem |
| `500.502-001` | INTERNAL_SERVER_ERROR | `DependentWebServiceResponseValidationException` | Dependent Web Service Response Validation Problem |  |
| `500.502-503` | INTERNAL_SERVER_ERROR | `DependentWebServiceNotAvailableException` | Dependent Web Service Not Available. Cannot access Dependent Web Service. Service-url: ${serviceUrl} | Dependent Web Service Problem. Cannot access Dependent Web Service. Please contact System Admin. |
| `500.502-504` | INTERNAL_SERVER_ERROR | `DependentWebServiceTimeoutException` | Dependent Web Service Timeout Problem. Service-url: ${serviceUrl} | Dependent Web Service Problem. Dependent Web Service Timeout Problem. Please contact System Admin. |
| `500.502-999` | INTERNAL_SERVER_ERROR | `DependentWebServiceProcessingProblem` | Dependent Web Service Processing Problem.\n | Depedent Web Service Processing Problem |
| `500.522-98` | BAD_REQUEST | `ApiValidationExecutionFailedException` | Api Validation Rule Execution Failed. $(apiValidatorName).  Detail ${failReason} | Business Validation Rule Execution Failed. Please contact System Admin. |
| `500.522-99` | BAD_REQUEST | `BusinessValidationExecutionFailedException` | Business Validation Rule Execution Failed. ${bvrShortName}. Detail ${failReason} | Business Validation Rule Execution Failed. Please contact System Admin. |

### Seed-review findings (resolve during work-breakdown step 3's manual pass)

1. **Deliberately shared codes** — `400.422-98` (`AggregateApiValidationException`
   + `ApiValidationException`) and `400.422-99` (`AggregateBusinessValidation…` +
   `BusinessValidation…`): the aggregate wrapper and the per-rule detail share a
   code, details riding in `errorDetail[]`. The registry must therefore key enum
   entries by SEMANTIC NAME, not by code; the governance rule "no two meanings per
   code" reads as "no two unrelated meanings" — these two pairs are one meaning in
   aggregate/single form. Model as two entries each, same `code()` value.
2. **Code-vs-HTTP-status mismatches mirrored from the source** — `400.404-1`,
   `400.406-1..4`, `400.413`, `400.414`, `400.415`, `400.428`→(PRECONDITION_REQUIRED)
   are fine by design (the middle segment names the SEMANTIC, the outer NNN the
   actual class), but **`500.522-98` and `500.522-99` return HTTP 400** while their
   code says 500 — ❓ looks like a defect in the source; seed faithfully, flag for
   an explicit keep-or-fix decision (append-only rule: a fix = new variant).
3. **Source text defects to normalize at seed time** (display text, not wire
   contract): `$(apiValidatorName)` wrong delimiter in `500.522-98`; "Depedent"
   typo + trailing `\n` in `500.502-999`; double spaces in several reasons; empty
   reason in `400.406`, `400.422-20`, `400.422-22`, `400.999`; empty remedy in
   `500.502-001`.
4. `200.200-99` (dry-run success) is a SUCCESS code living in the error catalog —
   keep (it renders as a body with 200), but document it so consumers don't treat
   presence-of-code as failure.
