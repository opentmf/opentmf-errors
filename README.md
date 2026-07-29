# opentmf-errors

Generic, framework-agnostic error-code registry and renderers for the opentmf
family — and for any project that wants a stable, machine-readable error
catalog on the wire.

| Module | Dependencies | Content |
|---|---|---|
| `opentmf-errors-core` | **zero** | `ErrorCode` interface, `CommonErrorCode` seed catalog, generated `error-codes.json`, shared OAS 3.1 components fragment |
| `opentmf-errors-spring` | `spring-web` (+ jackson-annotations) | optional renderers: `ErrorCode` → Spring `ProblemDetail` or TMF-style `Error` body |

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
  String code();            // "400.422-99" — the NNN.NNN-VV wire value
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

**Versioning:** minor bumps for new codes, major only for interface changes.

## Catalog notes

- `200.200-99` (`DRY_RUN_SUCCESS`) is a **success** code living in the error
  catalog: it renders as a body with HTTP 200. Consumers must not treat
  presence-of-code as failure.
- `500.522-98`/`500.522-99` return **HTTP 400** while their code says 500 —
  mirrored faithfully from the source catalog and flagged; a fix, if decided,
  mints new variants (see `docs/seed-review-resolutions.md`).

## License

Apache License 2.0 — see [LICENSE](LICENSE).
