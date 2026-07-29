package org.opentmf.errors.spring;

import org.opentmf.errors.ErrorCode;

/**
 * A project-defined catalog, as any consumer would write one: variant suffixes in a sub-range not
 * occupied by the common catalog ({@code 400.422-5x}), recorded here per the governance rules.
 * Exists to prove renderers accept the {@link ErrorCode} interface with no registry change.
 */
enum PetstoreErrorCode implements ErrorCode {
  PET_ALREADY_ADOPTED(
      "400.422-51",
      400,
      "Unprocessable Payload - Pet {petId} is already adopted.",
      "Resubmit the request with a pet that is still available for adoption.");

  private final String code;
  private final int httpStatus;
  private final String reasonTemplate;
  private final String remedy;

  PetstoreErrorCode(String code, int httpStatus, String reasonTemplate, String remedy) {
    this.code = code;
    this.httpStatus = httpStatus;
    this.reasonTemplate = reasonTemplate;
    this.remedy = remedy;
  }

  @Override
  public String code() {
    return code;
  }

  @Override
  public int httpStatus() {
    return httpStatus;
  }

  @Override
  public String reasonTemplate() {
    return reasonTemplate;
  }

  @Override
  public String remedy() {
    return remedy;
  }
}
