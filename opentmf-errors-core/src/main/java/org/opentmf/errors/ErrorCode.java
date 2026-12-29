package org.opentmf.errors;

import java.util.Map;

/**
 * The contract every error-code catalog entry fulfills.
 *
 * <p>The shared catalog is {@link CommonErrorCode}. Any project defines its own enum implementing
 * this interface for domain-specific codes; renderers accept the interface, so project codes and
 * common codes render identically. Project-specific codes must use variant suffixes or sub-ranges
 * not occupied by the common catalog, recorded in the owning project's enum javadoc.
 *
 * <p>The catalog is append-only: a published code never changes meaning or HTTP status;
 * corrections mint a new variant.
 */
public interface ErrorCode {

  /**
   * The wire value of this error code, e.g. {@code "400.404"} or {@code "400.422-99"}. The leading
   * segment names the actual HTTP status class, the middle one the semantic (three digits each),
   * and the optional suffix of one to three digits the variant.
   */
  String code();

  /**
   * The HTTP status this code is served with, as a plain int. Usually — but not necessarily —
   * matches the leading segment of {@link #code()}; the code catalog, not the transport, is
   * authoritative.
   */
  int httpStatus();

  /**
   * The reason text template. Placeholders use single-brace names, e.g.
   * {@code "Business Rule Validation Failed for {bvrShortName}. Detail: {bvrDetail}"}.
   */
  String reasonTemplate();

  /** The actionable remedy ("message") text presented to the caller. */
  String remedy();

  /**
   * Formats {@link #reasonTemplate()} positionally: each {@code {name}} placeholder is replaced, in
   * order of appearance, with the next argument. Surplus placeholders are left verbatim; surplus
   * arguments are ignored.
   */
  default String reason(Object... args) {
    return ErrorTemplate.format(reasonTemplate(), args);
  }

  /**
   * Formats {@link #reasonTemplate()} by name: each {@code {name}} placeholder is replaced with the
   * map value registered under {@code name}. Placeholders without a mapping are left verbatim.
   */
  default String reason(Map<String, ?> args) {
    return ErrorTemplate.format(reasonTemplate(), args);
  }
}
