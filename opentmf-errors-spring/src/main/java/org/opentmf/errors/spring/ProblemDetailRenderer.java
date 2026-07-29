package org.opentmf.errors.spring;

import java.net.URI;
import org.opentmf.errors.ErrorCode;
import org.springframework.http.ProblemDetail;

/**
 * Renders an {@link ErrorCode} to a Spring {@link ProblemDetail}: {@code status} from the code,
 * {@code title} = formatted reason, {@code detail} = instance-specific text (the code's remedy
 * when none is given), extension property {@code code}, and
 * {@code type: urn:dnext:error:<code>}.
 */
public final class ProblemDetailRenderer {

  /** The dnext-generic (not project-branded) URN prefix used for the {@code type} member. */
  public static final String TYPE_PREFIX = "urn:dnext:error:";

  private ProblemDetailRenderer() {}

  /**
   * Renders with the code's remedy as {@code detail}. {@code reasonArgs} format the reason
   * template positionally.
   */
  public static ProblemDetail render(ErrorCode code, Object... reasonArgs) {
    return renderWithDetail(code, code.remedy(), reasonArgs);
  }

  /**
   * Renders with an instance-specific {@code detail}. {@code reasonArgs} format the reason
   * template positionally.
   */
  public static ProblemDetail renderWithDetail(
      ErrorCode code, String detail, Object... reasonArgs) {
    ProblemDetail problem = ProblemDetail.forStatus(code.httpStatus());
    problem.setType(URI.create(TYPE_PREFIX + code.code()));
    problem.setTitle(code.reason(reasonArgs));
    problem.setDetail(detail);
    problem.setProperty("code", code.code());
    return problem;
  }
}
