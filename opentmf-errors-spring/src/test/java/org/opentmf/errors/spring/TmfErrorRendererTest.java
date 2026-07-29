package org.opentmf.errors.spring;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.opentmf.errors.CommonErrorCode;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

class TmfErrorRendererTest {

  @Test
  void emitsTheSingleStoredCodeValueIntoBothWireFields() {
    TmfError error = TmfErrorRenderer.render(
        CommonErrorCode.BUSINESS_VALIDATION, "BVR_042", "quota exceeded");

    assertThat(error.getCode()).isEqualTo("400.422-99");
    assertThat(error.getStatus()).isEqualTo("400.422-99");
    assertThat(error.getReason())
        .isEqualTo("Unprocessable Payload - Business Rule Validation Failed for BVR_042."
            + " Detail: quota exceeded");
    assertThat(error.getMessage())
        .isEqualTo("Resubmit the request with valid/supported payload data.");
    assertThat(error.getType()).isEqualTo("Error");
  }

  @Test
  void bothRenderersEmitTheIdenticalCodeOnTheWire() {
    TmfError tmf = TmfErrorRenderer.render(CommonErrorCode.CONFLICT);
    Object problemCode = ProblemDetailRenderer.render(CommonErrorCode.CONFLICT)
        .getProperties()
        .get("code");

    assertThat(tmf.getCode()).isEqualTo(problemCode).isEqualTo("400.409");
  }

  @Test
  void rendersProjectDefinedErrorCodesIdentically() {
    TmfError error = TmfErrorRenderer.render(PetstoreErrorCode.PET_ALREADY_ADOPTED, "PET-7");

    assertThat(error.getCode()).isEqualTo("400.422-51");
    assertThat(error.getStatus()).isEqualTo("400.422-51");
    assertThat(error.getReason())
        .isEqualTo("Unprocessable Payload - Pet PET-7 is already adopted.");
  }

  @Test
  void aggregateDetailsRideInErrorDetail() {
    TmfError aggregate = TmfErrorRenderer.render(CommonErrorCode.AGGREGATE_BUSINESS_VALIDATION);
    aggregate.setErrorDetail(List.of(
        TmfErrorRenderer.render(CommonErrorCode.BUSINESS_VALIDATION, "BVR_001", "first"),
        TmfErrorRenderer.render(CommonErrorCode.BUSINESS_VALIDATION, "BVR_002", "second")));

    assertThat(aggregate.getCode()).isEqualTo("400.422-99");
    assertThat(aggregate.getErrorDetail())
        .extracting(TmfError::getCode)
        .containsExactly("400.422-99", "400.422-99");
  }

  @Test
  void serializesWithAtPrefixedNamesAndOmitsNullFields() {
    TmfError error = TmfErrorRenderer.render(CommonErrorCode.NOT_FOUND);
    error.setReferenceError("https://docs.example.org/errors/400.404");
    error.setBaseType("Error");
    error.setSchemaLocation("https://docs.example.org/schemas/Error.json");

    Map<String, Object> wire = JsonMapper.builder()
        .build()
        .readValue(
            JsonMapper.builder().build().writeValueAsString(error),
            new TypeReference<>() {});

    assertThat(wire)
        .containsEntry("code", "400.404")
        .containsEntry("status", "400.404")
        .containsEntry("@type", "Error")
        .containsEntry("@baseType", "Error")
        .containsEntry("@schemaLocation", "https://docs.example.org/schemas/Error.json")
        .containsEntry("referenceError", "https://docs.example.org/errors/400.404")
        .doesNotContainKeys("errorDetail", "baseType", "schemaLocation", "type");
  }
}
