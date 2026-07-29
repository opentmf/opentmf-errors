package org.opentmf.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Enforces that the shipped {@code error-codes.json} and the {@link CommonErrorCode} enum agree.
 * On drift, the regenerated file is written to {@code target/error-codes.json} — copy it over
 * {@code src/main/resources/org/opentmf/errors/error-codes.json}.
 */
class ErrorCodesJsonTest {

  private static final String RESOURCE = "/org/opentmf/errors/error-codes.json";

  @Test
  void resourceMatchesEnum() throws IOException {
    String generated = ErrorCodesJsonWriter.write();
    String shipped = readResource();
    if (!generated.equals(shipped)) {
      Path regenerated = Path.of("target", "error-codes.json");
      Files.createDirectories(regenerated.getParent());
      Files.writeString(regenerated, generated);
      fail("error-codes.json is out of sync with CommonErrorCode. Regenerated file written to "
          + regenerated.toAbsolutePath()
          + "; copy it to src/main/resources" + RESOURCE);
    }
  }

  @Test
  void resourceIsValidJsonAndCompletelyMirrorsEnum() throws IOException {
    List<Map<String, Object>> entries =
        JsonMapper.builder().build().readValue(readResource(), new TypeReference<>() {});
    CommonErrorCode[] catalog = CommonErrorCode.values();
    assertThat(entries).hasSize(catalog.length);
    for (int i = 0; i < catalog.length; i++) {
      assertThat(entries.get(i))
          .containsEntry("name", catalog[i].name())
          .containsEntry("code", catalog[i].code())
          .containsEntry("httpStatus", catalog[i].httpStatus())
          .containsEntry("reasonTemplate", catalog[i].reasonTemplate())
          .containsEntry("remedy", catalog[i].remedy());
    }
  }

  private static String readResource() throws IOException {
    try (InputStream stream = ErrorCodesJsonTest.class.getResourceAsStream(RESOURCE)) {
      if (stream == null) {
        return "";
      }
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }
  }
}
