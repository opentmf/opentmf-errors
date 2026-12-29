package org.opentmf.errors.spring.metrics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.config.MeterFilterReply;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.opentmf.errors.CommonErrorCode;

class ErrorAnswerMeterTest {

  private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
  private final ErrorAnswerMeter meter = new ErrorAnswerMeter(registry, 80);

  @Test
  void countsByStatusAndCode() {
    meter.record(409, "400.409-14");
    meter.record(409, "400.409-14");
    meter.record(404, "400.404");

    assertThat(count("409", "400.409-14")).isEqualTo(2);
    assertThat(count("404", "400.404")).isEqualTo(1);
    assertThat(registry.getMeters()).hasSize(2);
  }

  @Test
  void theSameCodeWithTwoStatusesIsTwoSeries() {
    meter.record(400, "400.422-99");
    meter.record(422, "400.422-99");

    assertThat(count("400", "400.422-99")).isEqualTo(1);
    assertThat(count("422", "400.422-99")).isEqualTo(1);
  }

  @Test
  void anAnswerWithoutACodeIsNone() {
    meter.record(503, null);

    assertThat(count("503", "none")).isEqualTo(1);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        " ",
        "No customer with id 42",
        "/customer/42",
        "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJ4In0.c2ln",
        "10.20.30.40",
        "400.404 ",
        "400.404\n",
        "400.404-1234",
        "400.404-",
        "400.404-1a",
        "4000.404",
        "٤٠٠.٤٠٤"
      })
  void aCodeWithoutTheCatalogShapeIsOther(String code) {
    meter.record(400, code);

    assertThat(codes()).containsExactly("other");
  }

  @ParameterizedTest
  @EnumSource(CommonErrorCode.class)
  void everyCodeOfTheCatalogHasTheShape(CommonErrorCode code) {
    meter.record(400, code.code());

    assertThat(codes()).containsExactly(code.code());
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 0, 100, 200, 204, 302, 399, 600, 999})
  void aStatusThatIsNoErrorIsNotCounted(int status) {
    meter.record(status, "200.200-99");

    assertThat(registry.getMeters()).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 599})
  void theErrorStatusesAreCountedToTheirEdges(int status) {
    meter.record(status, "400.404");

    assertThat(count(String.valueOf(status), "400.404")).isEqualTo(1);
  }

  @Test
  void codesBeyondTheLimitAreOtherAndTheKnownOnesGoOn() {
    ErrorAnswerMeter small = new ErrorAnswerMeter(registry, 2);

    small.record(409, "400.409-01");
    small.record(409, "400.409-02");
    small.record(409, "400.409-03");
    small.record(409, "400.409-04");
    small.record(409, "400.409-01");

    assertThat(count("409", "400.409-01")).isEqualTo(2);
    assertThat(count("409", "400.409-02")).isEqualTo(1);
    assertThat(count("409", "other")).isEqualTo(2);
    assertThat(registry.getMeters()).hasSize(3);
  }

  @Test
  void aCodeCountsOncePerStatusTowardsTheLimit() {
    ErrorAnswerMeter small = new ErrorAnswerMeter(registry, 1);

    small.record(400, "400.422-99");
    small.record(422, "400.422-99");

    assertThat(count("400", "400.422-99")).isEqualTo(1);
    assertThat(count("422", "other")).isEqualTo(1);
  }

  @Test
  void noneAndOtherDoNotUseUpTheLimit() {
    ErrorAnswerMeter small = new ErrorAnswerMeter(registry, 1);

    small.record(503, null);
    small.record(400, "not a code");
    small.record(409, "400.409");
    small.record(404, "400.404");
    small.record(503, null);

    assertThat(count("409", "400.409")).isEqualTo(1);
    assertThat(count("404", "other")).isEqualTo(1);
    assertThat(count("503", "none")).isEqualTo(2);
  }

  @Test
  void theLimitHoldsUnderConcurrentAnswers() throws Exception {
    ErrorAnswerMeter small = new ErrorAnswerMeter(registry, 10);
    ExecutorService threads = Executors.newFixedThreadPool(8);
    try {
      List<Future<?>> running = new ArrayList<>();
      for (int t = 0; t < 8; t++) {
        running.add(
            threads.submit(
                () ->
                    IntStream.range(0, 1000)
                        .forEach(i -> small.record(409, String.format("400.409-%03d", i)))));
      }
      for (Future<?> one : running) {
        one.get();
      }
    } finally {
      threads.shutdownNow();
    }

    assertThat(codes()).hasSize(11).contains("other");
    assertThat(registry.find(ErrorAnswerMeter.NAME).counters().stream().mapToDouble(Counter::count))
        .satisfies(counts -> assertThat(counts.stream().mapToDouble(d -> d).sum()).isEqualTo(8000));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1})
  void aLimitBelowOneIsRefusedByName(int maxCodes) {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new ErrorAnswerMeter(registry, maxCodes))
        .withMessageContaining("opentmf.errors.metrics.max-codes")
        .withMessageContaining(String.valueOf(maxCodes));
  }

  @Test
  void aRegistryThatFailsDoesNotReachTheCaller() {
    registry
        .config()
        .meterFilter(
            new MeterFilter() {
              @Override
              public MeterFilterReply accept(Meter.Id id) {
                throw new IllegalStateException("registry refuses");
              }
            });

    assertThatCode(
            () -> {
              meter.record(404, "400.404");
              meter.record(404, "400.404");
            })
        .doesNotThrowAnyException();
    assertThat(registry.getMeters()).isEmpty();
  }

  @Test
  void theLabelsAreStatusAndCodeOnly() {
    meter.record(404, "400.404");

    assertThat(registry.getMeters().get(0).getId().getTags())
        .containsExactlyInAnyOrder(Tag.of("status", "404"), Tag.of("code", "400.404"));
  }

  private double count(String status, String code) {
    return registry.get(ErrorAnswerMeter.NAME).tags("status", status, "code", code).counter()
        .count();
  }

  private Set<String> codes() {
    return registry.find(ErrorAnswerMeter.NAME).counters().stream()
        .map(counter -> counter.getId().getTag("code"))
        .collect(Collectors.toSet());
  }
}
