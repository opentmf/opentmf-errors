# opentmf-errors

Generic, framework-agnostic error-code registry and renderers for the opentmf
family — and for any project that wants a stable, machine-readable error
catalog on the wire.

| Module | Dependencies | Content |
|---|---|---|
| `opentmf-errors-core` | **zero** | `ErrorCode` interface, `CommonErrorCode` seed catalog, generated `error-codes.json`, shared OAS 3.1 components fragment |
| `opentmf-errors-spring` | `spring-web` (+ jackson-annotations) | optional renderers: `ErrorCode` → Spring `ProblemDetail` or TMF-style `Error` body; an optional [counter](#counting-error-answers) of the error answers |

Projects not wanting Spring simply skip the spring module and render by hand —
the registry never drags Spring in.

## Installation

```xml
<dependency>
  <groupId>org.opentmf.errors</groupId>
  <artifactId>opentmf-errors-core</artifactId>
</dependency>
<!-- optional rendering layer -->
<dependency>
  <groupId>org.opentmf.errors</groupId>
  <artifactId>opentmf-errors-spring</artifactId>
</dependency>
```

Both modules are managed by the `opentmf-versions` BOM (from their first
release on); without the BOM, add explicit versions.

## The contract

```java
public interface ErrorCode {
  String code();            // the wire value: "400.404" or "400.422-99"
  int httpStatus();         // plain int; no framework types
  String reasonTemplate();  // "... Failed for {bvrShortName}. Detail: {bvrDetail}"
  String remedy();          // the actionable "message" text
  // + default reason(Object...) / reason(Map) template formatting
}
```

The shared catalog is the `CommonErrorCode` enum — 59 entries, wire-value
identical to the established dnext catalog ("Back End Module Error Codes"), so
responses stay interoperable with everything already speaking those codes.

**Any project defines its own enum implementing `ErrorCode`** for domain
codes — extension without forking. Renderers accept the interface, so project
codes and common codes render identically:

```java
public enum PetstoreErrorCode implements ErrorCode {
  PET_ALREADY_ADOPTED("400.422-51", 400,
      "Unprocessable Payload - Pet {petId} is already adopted.",
      "Resubmit the request with a pet that is still available for adoption.");
  // fields + accessors
}
```

## Machine-readable surfaces

- **`error-codes.json`** — shipped in the core jar at
  `org/opentmf/errors/error-codes.json`, regenerated and verified from the enum
  by a unit test. Consumable with no JVM: UIs (localized user messages keyed by
  code), ops tooling and journal classification, gateways, docs generators.
- **OAS 3.1 components fragment** — `org/opentmf/errors/opentmf-errors-oas31.yaml`
  carries the TMF-style `Error` schema and the ProblemDetail-with-`code`
  schema; `$ref` it from every project's API spec:

  ```yaml
  schema:
    $ref: "./opentmf-errors-oas31.yaml#/components/schemas/Error"
  ```

## Rendering (opentmf-errors-spring)

```java
// RFC 9457 ProblemDetail — non-TMF endpoints
ProblemDetail problem =
    ProblemDetailRenderer.renderWithDetail(CommonErrorCode.NOT_FOUND, "No customer with id 42");
// status=404, type=urn:dnext:error:400.404, title=<formatted reason>,
// detail=<instance-specific>, extension code="400.404"

// TMF-style Error body — TMF/announced-OAS endpoints, where the published
// spec's error class wins
TmfError body =
    TmfErrorRenderer.render(CommonErrorCode.BUSINESS_VALIDATION, "BVR_042", "quota exceeded");
// code=status="400.422-99" (the single stored value on both wire fields),
// reason=<formatted>, message=<remedy>, @type="Error"
```

### Consumption pattern

Services keep their semantic unchecked exception family; business code never
string-builds a code. The single `GlobalExceptionMapper` per service owns the
exception→`ErrorCode` mapping table and picks the renderer: TMF `Error` on
TMF/announced-OAS endpoints, `ProblemDetail` elsewhere. For
deep-in-business-logic cases the exception family carries an optional
`ErrorCode` plus reason args. A complete sample `@RestControllerAdvice` lives
in the spring module's test tree
(`SampleGlobalExceptionMapper`).

## Counting error answers

`opentmf-errors-spring` can count a service's error answers, so that a dashboard
shows why requests are refused. It is **off by default**:

```yaml
opentmf:
  errors:
    metrics:
      enabled: true
```

It needs Spring Boot (3 or 4) and a Micrometer `MeterRegistry`, for example from
`spring-boot-starter-actuator`. Without a registry, or without the property,
nothing is registered.

| Meter | Label | Value |
|---|---|---|
| `opentmf.errors.answers` (counter; in Prometheus `opentmf_errors_answers_total`) | `status` | the HTTP status that was sent, which may differ from the code's own |
| | `code` | the error code in the body, for example `400.409`; `none` when the body has no code; `other` as described below |

### What is counted

In a Spring MVC service, every answer of a controller or an exception handler
with a status from 400 to 599 and a `ProblemDetail` or this library's `TmfError`
as its body. It is counted where the body is written, not where it is rendered:
a status changed after rendering is counted as sent, and a body that is rendered
but never sent is not counted. `DRY_RUN_SUCCESS` (HTTP 200) is not an error and
is not counted.

Some answers do not pass there: a body type of the service's own, an answer
written by the servlet container, a filter or a functional endpoint, and every
answer of a reactive service. Count those with one call:

```java
private final ObjectProvider<ErrorAnswerMeter> meter; // absent when switched off

meter.ifAvailable(m -> m.count(status, code)); // code may be null
```

### The limit on codes

A code is used as a label only when it has the shape of a catalog code
(`NNN.NNN` or `NNN.NNN-V`, the variant one to three digits). Any other value is
counted as `other`, so a message, a path or a token can never become a label.

The first **80** different pairs of status and code keep their code. Every
further pair is counted as `other` under its status. A service therefore has at
most 80 series, plus one `other` and one `none` per error status. The status
itself is not capped: it is whatever error status, 400 to 599, the service
sends.

A series appears with its first error answer, not at start, so an alert has to
cope with a series that does not exist yet.

A service that answers with more codes than the limit loses detail, not counts:

- the codes beyond the limit are no longer told apart, they are all `other`;
- which codes those are depends on the order in which they first occur, so it
  can differ from one instance to the next and after a restart. A sum over all
  instances of one code is then too low, because some of them count it as
  `other`.

Such a service raises the limit above its number of codes:

```yaml
opentmf:
  errors:
    metrics:
      enabled: true
      max-codes: 200
```

If the service also limits the number of values of a label by a `MeterFilter` of
its own, that limit has to be raised with it.

## Governance rules

1. **Code allocation.** Common codes live in `CommonErrorCode`;
   project-specific codes use variant suffixes/sub-ranges not occupied by the
   common catalog, recorded in the owning project's enum javadoc. No two
   unrelated meanings per code — the deliberately shared pairs `400.422-98`
   (aggregate/single api validation) and `400.422-99` (aggregate/single
   business validation) are one meaning in two forms, with per-item details in
   `errorDetail[]`. The registry therefore keys entries by semantic name, not
   by code.
2. **Append-only.** A published code never changes meaning or HTTP status;
   corrections mint a new variant. This is what makes `error-codes.json` safe
   to build on.
3. **i18n later.** `code` is the stable key; per-locale bundles can localize
   user-facing texts without touching the registry.

**Versioning:** minor bumps for new codes and for additions such as the counter,
major only for interface changes.

## Catalog notes

- `200.200-99` (`DRY_RUN_SUCCESS`) is a **success** code living in the error
  catalog: it renders as a body with HTTP 200. Consumers must not treat
  presence-of-code as failure.
- `500.522-98`/`500.522-99` return **HTTP 400** while their code says 500 —
  mirrored faithfully from the source catalog and flagged; a fix, if decided,
  mints new variants (see `docs/seed-review-resolutions.md`).

## License

Apache License 2.0 — see [LICENSE](LICENSE).
