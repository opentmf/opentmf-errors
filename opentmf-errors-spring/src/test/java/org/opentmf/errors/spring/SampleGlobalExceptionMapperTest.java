package org.opentmf.errors.spring;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.opentmf.errors.CommonErrorCode;
import org.opentmf.errors.spring.SampleGlobalExceptionMapper.SampleBusinessRuleException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

class SampleGlobalExceptionMapperTest {

  private final SampleGlobalExceptionMapper mapper = new SampleGlobalExceptionMapper();

  @Test
  void mapsNotFoundToProblemDetail() {
    ResponseEntity<ProblemDetail> response =
        mapper.handleNotFound(new NoSuchElementException("No customer with id 42"));

    assertThat(response.getStatusCode().value()).isEqualTo(404);
    ProblemDetail body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.getProperties()).containsEntry("code", "400.404");
    assertThat(body.getDetail()).isEqualTo("No customer with id 42");
  }

  @Test
  void mapsBusinessRuleExceptionToTmfError() {
    ResponseEntity<TmfError> response = mapper.handleBusinessRule(
        new SampleBusinessRuleException(
            CommonErrorCode.BUSINESS_VALIDATION, "BVR_042", "quota exceeded"));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    TmfError body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.getCode()).isEqualTo("400.422-99");
    assertThat(body.getStatus()).isEqualTo("400.422-99");
    assertThat(body.getReason())
        .isEqualTo("Unprocessable Payload - Business Rule Validation Failed for BVR_042."
            + " Detail: quota exceeded");
  }

  @Test
  void projectDefinedCodesFlowThroughTheSameMapper() {
    ResponseEntity<TmfError> response = mapper.handleBusinessRule(
        new SampleBusinessRuleException(PetstoreErrorCode.PET_ALREADY_ADOPTED, "PET-7"));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    TmfError body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.getCode()).isEqualTo("400.422-51");
  }
}
