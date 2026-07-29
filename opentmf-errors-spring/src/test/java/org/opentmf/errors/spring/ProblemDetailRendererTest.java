package org.opentmf.errors.spring;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.opentmf.errors.CommonErrorCode;
import org.springframework.http.ProblemDetail;

class ProblemDetailRendererTest {

  @Test
  void rendersStatusTypeTitleAndCodeExtension() {
    ProblemDetail problem = ProblemDetailRenderer.render(
        CommonErrorCode.BUSINESS_VALIDATION, "BVR_042", "quota exceeded");

    assertThat(problem.getStatus()).isEqualTo(400);
    assertThat(problem.getType()).isEqualTo(URI.create("urn:dnext:error:400.422-99"));
    assertThat(problem.getTitle())
        .isEqualTo("Unprocessable Payload - Business Rule Validation Failed for BVR_042."
            + " Detail: quota exceeded");
    assertThat(problem.getProperties()).containsEntry("code", "400.422-99");
  }

  @Test
  void defaultDetailIsTheRemedy() {
    ProblemDetail problem = ProblemDetailRenderer.render(CommonErrorCode.NOT_FOUND);

    assertThat(problem.getStatus()).isEqualTo(404);
    assertThat(problem.getDetail())
        .isEqualTo("Repeat the request with new or updated Request-URI");
  }

  @Test
  void instanceSpecificDetailWinsOverTheRemedy() {
    ProblemDetail problem = ProblemDetailRenderer.renderWithDetail(
        CommonErrorCode.NOT_FOUND, "No customer with id 42");

    assertThat(problem.getDetail()).isEqualTo("No customer with id 42");
    assertThat(problem.getTitle())
        .isEqualTo("The server has not found anything matching the Request-URI");
  }

  @Test
  void rendersProjectDefinedErrorCodesIdentically() {
    ProblemDetail problem = ProblemDetailRenderer.render(
        PetstoreErrorCode.PET_ALREADY_ADOPTED, "PET-7");

    assertThat(problem.getStatus()).isEqualTo(400);
    assertThat(problem.getType()).isEqualTo(URI.create("urn:dnext:error:400.422-51"));
    assertThat(problem.getTitle())
        .isEqualTo("Unprocessable Payload - Pet PET-7 is already adopted.");
    assertThat(problem.getProperties()).containsEntry("code", "400.422-51");
  }

  @Test
  void successCatalogEntryRendersWithHttp200() {
    ProblemDetail problem = ProblemDetailRenderer.render(CommonErrorCode.DRY_RUN_SUCCESS);

    assertThat(problem.getStatus()).isEqualTo(200);
    assertThat(problem.getProperties()).containsEntry("code", "200.200-99");
  }
}
