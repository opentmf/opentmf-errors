package org.opentmf.errors;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ErrorTemplateTest {

  @Test
  void positionalReplacesPlaceholdersInOrderOfAppearance() {
    assertThat(ErrorTemplate.format("Invalid value: {value} for {attribute}.", 42, "age"))
        .isEqualTo("Invalid value: 42 for age.");
  }

  @Test
  void positionalLeavesSurplusPlaceholdersVerbatim() {
    assertThat(ErrorTemplate.format("{a} and {b}", "one"))
        .isEqualTo("one and {b}");
  }

  @Test
  void positionalIgnoresSurplusArguments() {
    assertThat(ErrorTemplate.format("only {a}", "one", "two", "three"))
        .isEqualTo("only one");
  }

  @Test
  void positionalWithoutArgumentsReturnsTemplateUnchanged() {
    assertThat(ErrorTemplate.format("keep {this}")).isEqualTo("keep {this}");
    assertThat(ErrorTemplate.format("keep {this}", (Object[]) null)).isEqualTo("keep {this}");
  }

  @Test
  void positionalToleratesNullTemplateAndNullArguments() {
    assertThat(ErrorTemplate.format((String) null, "x")).isNull();
    assertThat(ErrorTemplate.format("value: {v}", (Object) null)).isEqualTo("value: null");
  }

  @Test
  void positionalToleratesRegexSpecialCharactersInArguments() {
    assertThat(ErrorTemplate.format("price: {p}", "$5 \\ {raw}"))
        .isEqualTo("price: $5 \\ {raw}");
  }

  @Test
  void namedReplacesPlaceholdersByName() {
    assertThat(ErrorTemplate.format(
            "The http-method {method} is not allowed for the {resource}",
            Map.of("resource", "catalog", "method", "PATCH")))
        .isEqualTo("The http-method PATCH is not allowed for the catalog");
  }

  @Test
  void namedLeavesUnmappedPlaceholdersVerbatim() {
    assertThat(ErrorTemplate.format("{known} and {unknown}", Map.of("known", "yes")))
        .isEqualTo("yes and {unknown}");
  }

  @Test
  void namedWithoutArgumentsReturnsTemplateUnchanged() {
    assertThat(ErrorTemplate.format("keep {this}", Map.of())).isEqualTo("keep {this}");
    assertThat(ErrorTemplate.format("keep {this}", (Map<String, ?>) null))
        .isEqualTo("keep {this}");
    assertThat(ErrorTemplate.format((String) null, Map.of("a", "b"))).isNull();
  }

  @Test
  void placeholdersRequireALeadingLetter() {
    assertThat(ErrorTemplate.format("{0} {1} {name}", "x"))
        .isEqualTo("{0} {1} x");
  }
}
