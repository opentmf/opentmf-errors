package org.opentmf.errors.spring;

import java.util.NoSuchElementException;
import org.opentmf.errors.CommonErrorCode;
import org.opentmf.errors.ErrorCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Usage documentation: the single {@code GlobalExceptionMapper} a consuming service owns. It maps
 * the service's semantic exception family to {@link ErrorCode}s — business code never
 * string-builds a code — and picks the renderer per endpoint class: the TMF {@code Error} body on
 * TMF/announced-OAS endpoints, {@link ProblemDetail} everywhere else.
 */
@RestControllerAdvice
class SampleGlobalExceptionMapper {

  /** ProblemDetail flavor, for non-TMF endpoints. */
  @ExceptionHandler(NoSuchElementException.class)
  ResponseEntity<ProblemDetail> handleNotFound(NoSuchElementException e) {
    ProblemDetail body =
        ProblemDetailRenderer.renderWithDetail(CommonErrorCode.NOT_FOUND, e.getMessage());
    return ResponseEntity.status(body.getStatus()).body(body);
  }

  /**
   * TMF Error flavor, for TMF/announced-OAS endpoints. Deep-in-business-logic exceptions carry
   * their {@link ErrorCode} plus reason args themselves.
   */
  @ExceptionHandler(SampleBusinessRuleException.class)
  ResponseEntity<TmfError> handleBusinessRule(SampleBusinessRuleException e) {
    TmfError body = TmfErrorRenderer.render(e.errorCode(), e.reasonArgs());
    return ResponseEntity.status(e.errorCode().httpStatus()).body(body);
  }

  /** A semantic service exception carrying its error code and reason args. */
  static class SampleBusinessRuleException extends RuntimeException {

    private final transient ErrorCode errorCode;
    private final transient Object[] reasonArgs;

    SampleBusinessRuleException(ErrorCode errorCode, Object... reasonArgs) {
      super(errorCode.reason(reasonArgs));
      this.errorCode = errorCode;
      this.reasonArgs = reasonArgs;
    }

    ErrorCode errorCode() {
      return errorCode;
    }

    Object[] reasonArgs() {
      return reasonArgs;
    }
  }
}
