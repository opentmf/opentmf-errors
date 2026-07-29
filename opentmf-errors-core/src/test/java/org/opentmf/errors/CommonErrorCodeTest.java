package org.opentmf.errors;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CommonErrorCodeTest {

  /**
   * The wire contract of the seed catalog, byte-identical to the established dnext catalog's
   * {@code code|httpStatus} pairs (Appendix A of the implementation plan, extracted 2026-07-28).
   */
  private static final List<String> EXPECTED_WIRE_VALUES = List.of(
      "200.200-99|200",
      "400.401|401",
      "400.403|403",
      "400.404|404",
      "400.404-1|400",
      "400.405|405",
      "400.406|406",
      "400.406-1|400",
      "400.406-2|400",
      "400.406-3|400",
      "400.406-4|400",
      "400.409|409",
      "400.412|412",
      "400.413|400",
      "400.414|400",
      "400.415|400",
      "400.422-1|400",
      "400.422-10|400",
      "400.422-11|400",
      "400.422-12|400",
      "400.422-13|400",
      "400.422-14|400",
      "400.422-15|400",
      "400.422-16|400",
      "400.422-17|400",
      "400.422-18|400",
      "400.422-19|400",
      "400.422-2|400",
      "400.422-20|400",
      "400.422-21|400",
      "400.422-22|400",
      "400.422-23|400",
      "400.422-24|400",
      "400.422-3|400",
      "400.422-4|400",
      "400.422-5|400",
      "400.422-6|400",
      "400.422-7|400",
      "400.422-8|400",
      "400.422-9|400",
      "400.422-98|400",
      "400.422-98|400",
      "400.422-99|400",
      "400.422-99|400",
      "400.428|428",
      "400.999|400",
      "500.001|500",
      "500.100-503|500",
      "500.100-504|500",
      "500.100-999|500",
      "500.200-503|500",
      "500.200-504|500",
      "500.200-999|500",
      "500.502-001|500",
      "500.502-503|500",
      "500.502-504|500",
      "500.502-999|500",
      "500.522-98|400",
      "500.522-99|400");

  @Test
  void catalogHas59EntriesWithTheEstablishedWireValues() {
    List<String> actual = Arrays.stream(CommonErrorCode.values())
        .map(entry -> entry.code() + "|" + entry.httpStatus())
        .toList();
    assertThat(actual).hasSize(59).isEqualTo(EXPECTED_WIRE_VALUES);
  }

  @Test
  void onlyTheDeliberatelySharedCodesAppearTwice() {
    Map<String, List<CommonErrorCode>> byCode = Arrays.stream(CommonErrorCode.values())
        .collect(Collectors.groupingBy(CommonErrorCode::code));
    Map<String, List<CommonErrorCode>> shared = byCode.entrySet().stream()
        .filter(entry -> entry.getValue().size() > 1)
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    assertThat(shared).containsOnlyKeys("400.422-98", "400.422-99");
    assertThat(shared.get("400.422-98"))
        .containsExactly(CommonErrorCode.AGGREGATE_API_VALIDATION, CommonErrorCode.API_VALIDATION);
    assertThat(shared.get("400.422-99"))
        .containsExactly(
            CommonErrorCode.AGGREGATE_BUSINESS_VALIDATION, CommonErrorCode.BUSINESS_VALIDATION);
  }

  @Test
  void entriesSharingACodeShareTheirHttpStatus() {
    Arrays.stream(CommonErrorCode.values())
        .forEach(entry -> assertThat(CommonErrorCode.findByCode(entry.code()))
            .allSatisfy(peer -> assertThat(peer.httpStatus()).isEqualTo(entry.httpStatus())));
  }

  @Test
  void noLegacyDollarPlaceholdersSurviveInAnyText() {
    Arrays.stream(CommonErrorCode.values()).forEach(entry -> {
      assertThat(entry.reasonTemplate()).doesNotContain("${").doesNotContain("$(");
      assertThat(entry.remedy()).doesNotContain("${").doesNotContain("$(");
    });
  }

  @Test
  void noTextIsEmptyOrCarriesWhitespaceDefects() {
    Arrays.stream(CommonErrorCode.values()).forEach(entry -> {
      assertThat(entry.reasonTemplate()).isNotBlank().doesNotContain("  ").doesNotContain("\n");
      assertThat(entry.remedy()).isNotBlank().doesNotContain("  ").doesNotContain("\n");
      assertThat(entry.reasonTemplate()).isEqualTo(entry.reasonTemplate().strip());
      assertThat(entry.remedy()).isEqualTo(entry.remedy().strip());
    });
  }

  @Test
  void reasonFormatsPositionally() {
    assertThat(CommonErrorCode.BUSINESS_VALIDATION.reason("BVR_042", "quota exceeded"))
        .isEqualTo("Unprocessable Payload - Business Rule Validation Failed for BVR_042."
            + " Detail: quota exceeded");
  }

  @Test
  void reasonFormatsByName() {
    assertThat(CommonErrorCode.METHOD_NOT_ALLOWED.reason(
            Map.of("method", "PATCH", "resource", "catalog")))
        .isEqualTo("The http-method PATCH is not allowed for the catalog in the Request-URI");
  }

  @Test
  void findByCodeReturnsSingleAndSharedEntries() {
    assertThat(CommonErrorCode.findByCode("400.401"))
        .containsExactly(CommonErrorCode.UNAUTHORIZED);
    assertThat(CommonErrorCode.findByCode("400.422-99"))
        .containsExactly(
            CommonErrorCode.AGGREGATE_BUSINESS_VALIDATION, CommonErrorCode.BUSINESS_VALIDATION);
    assertThat(CommonErrorCode.findByCode("999.999")).isEmpty();
  }
}
