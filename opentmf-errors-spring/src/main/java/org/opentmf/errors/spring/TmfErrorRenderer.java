package org.opentmf.errors.spring;

import org.opentmf.errors.ErrorCode;

/**
 * Renders an {@link ErrorCode} to the TMF-style {@link TmfError} body for announced-OAS/TMF
 * endpoints, where the published spec's error class wins. The registry's single stored code value
 * is emitted into both wire fields ({@code code} and {@code status}); {@code reason} is the
 * formatted reason, {@code message} the remedy, and {@code @type} is {@code "Error"}. Callers add
 * instance specifics ({@code referenceError}, {@code errorDetail}, …) on the returned object.
 */
public final class TmfErrorRenderer {

  /** The default {@code @type} of the rendered body. */
  public static final String TYPE = "Error";

  private TmfErrorRenderer() {}

  /** Renders the base body. {@code reasonArgs} format the reason template positionally. */
  public static TmfError render(ErrorCode code, Object... reasonArgs) {
    TmfError error = new TmfError();
    error.setCode(code.code());
    error.setStatus(code.code());
    error.setReason(code.reason(reasonArgs));
    error.setMessage(code.remedy());
    error.setType(TYPE);
    return error;
  }
}
