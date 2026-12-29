package org.opentmf.errors.spring.metrics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.opentmf.errors.CommonErrorCode;
import org.opentmf.errors.ErrorCode;
import org.opentmf.errors.spring.ProblemDetailRenderer;
import org.opentmf.errors.spring.TmfError;
import org.opentmf.errors.spring.TmfErrorRenderer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

class ErrorMetricsAutoConfigurationTest {

  private static final String ENABLED = "opentmf.errors.metrics.enabled=true";

  private final WebApplicationContextRunner web =
      new WebApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(ErrorMetricsAutoConfiguration.class))
          .withUserConfiguration(Service.class);

  private final WebApplicationContextRunner metered =
      web.withBean(MeterRegistry.class, SimpleMeterRegistry::new);

  private final WebApplicationContextRunner enabled = metered.withPropertyValues(ENABLED);

  @Test
  void isListedAsAnAutoConfiguration() {
    assertThat(ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader()))
        .contains(ErrorMetricsAutoConfiguration.class.getName());
  }

  // --- a service that sets nothing, or has no registry, sees nothing -----------------------------

  @Test
  void withoutThePropertyThereIsNoBeanAndNoMeter() {
    metered.run(
        context -> {
          assertThat(answerOf(context, "/problem").getStatus()).isEqualTo(404);

          assertThat(context).doesNotHaveBean(ErrorAnswerMeter.class);
          assertThat(context).doesNotHaveBean(ResponseBodyAdvice.class);
          assertThat(context.getBean(MeterRegistry.class).getMeters()).isEmpty();
        });
  }

  @Test
  void switchedOffIsTheSameAsNotSet() {
    metered
        .withPropertyValues("opentmf.errors.metrics.enabled=false")
        .run(context -> assertThat(context).doesNotHaveBean(ErrorAnswerMeter.class));
  }

  @Test
  void withoutARegistryTheServiceStartsAndAnswersAsBefore() {
    web.withPropertyValues(ENABLED)
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              assertThat(context).doesNotHaveBean(ErrorAnswerMeter.class);
              assertThat(context).doesNotHaveBean(ResponseBodyAdvice.class);
              MockHttpServletResponse answer = answerOf(context, "/problem");
              assertThat(answer.getStatus()).isEqualTo(404);
              assertThat(answer.getContentAsString()).contains("\"code\":\"400.404\"");
            });
  }

  @Test
  void withoutMicrometerOnTheClassPathTheServiceStarts() {
    web.withPropertyValues(ENABLED)
        .withClassLoader(new FilteredClassLoader("io.micrometer"))
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              assertThat(context).doesNotHaveBean(ErrorMetricsAutoConfiguration.class);
            });
  }

  @Test
  void aComponentScanOverTheLibraryDoesNotStopAServiceWithoutARegistry() {
    web.withPropertyValues(ENABLED)
        .withUserConfiguration(ScansTheLibrary.class)
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              assertThat(context).doesNotHaveBean(ResponseBodyAdvice.class);
            });
  }

  @Test
  void aComponentScanOverTheLibraryChangesNothingWhenOff() {
    metered
        .withUserConfiguration(ScansTheLibrary.class)
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              assertThat(context).doesNotHaveBean(ResponseBodyAdvice.class);
            });
  }

  // --- switched on: every written error answer is counted once, with the status that was sent ----

  @Test
  void countsAProblemDetailAndLeavesTheAnswerAsItIs() {
    enabled.run(
        context -> {
          MockHttpServletResponse answer = answerOf(context, "/problem");

          assertThat(answer.getStatus()).isEqualTo(404);
          assertThat(answer.getContentAsString())
              .contains("\"code\":\"400.404\"", "\"detail\":\"No customer with id 42\"");

          assertOnly(context, "404", "400.404");
        });
  }

  @Test
  void countsATmfError() {
    enabled.run(
        context -> {
          MockHttpServletResponse answer = answerOf(context, "/tmf");

          assertThat(answer.getStatus()).isEqualTo(400);
          assertThat(answer.getContentAsString()).contains("\"code\":\"400.422-99\"");

          assertOnly(context, "400", "400.422-99");
        });
  }

  @Test
  void countsTheStatusThatIsSentNotTheOneOfTheCode() {
    enabled.run(
        context -> {
          assertThat(answerOf(context, "/overridden").getStatus()).isEqualTo(422);

          assertOnly(context, "422", "400.422-99");
        });
  }

  @Test
  void countsAProblemReturnedByAControllerItself() {
    enabled.run(
        context -> {
          assertThat(answerOf(context, "/returned").getStatus()).isEqualTo(409);

          assertOnly(context, "409", "400.409");
        });
  }

  @Test
  void aProblemWithoutACodeIsNone() {
    enabled.run(
        context -> {
          assertThat(answerOf(context, "/codeless").getStatus()).isEqualTo(503);

          assertOnly(context, "503", "none");
        });
  }

  @Test
  void aProblemWithOtherPropertiesButNoCodeIsNone() {
    enabled.run(
        context -> {
          assertThat(answerOf(context, "/traced").getStatus()).isEqualTo(503);

          assertOnly(context, "503", "none");
        });
  }

  @Test
  void aCodeThatIsNoTextIsOther() {
    enabled.run(
        context -> {
          assertThat(answerOf(context, "/numeric").getStatus()).isEqualTo(400);

          assertOnly(context, "400", "other");
        });
  }

  @Test
  void countsAnErrorHandedToTheResolverFromOutsideAController() {
    enabled.run(
        context -> {
          HandlerExceptionResolver resolver =
              context.getBean("handlerExceptionResolver", HandlerExceptionResolver.class);
          MockHttpServletResponse response = new MockHttpServletResponse();
          resolver.resolveException(
              new MockHttpServletRequest(), response, null, new SecurityException("denied"));

          assertThat(response.getStatus()).isEqualTo(403);
          assertOnly(context, "403", "400.403");
        });
  }

  @Test
  void theAnswerOfADryRunIsNotCounted() {
    enabled.run(
        context -> {
          MockHttpServletResponse answer = answerOf(context, "/dry-run");

          assertThat(answer.getStatus()).isEqualTo(200);
          assertThat(answer.getContentAsString()).contains("\"code\":\"200.200-99\"");

          assertThat(context.getBean(MeterRegistry.class).getMeters()).isEmpty();
        });
  }

  @Test
  void aRenderingThatIsNeverSentIsNotCounted() {
    enabled.run(
        context -> {
          assertThat(answerOf(context, "/rendered-only").getStatus()).isEqualTo(200);

          assertThat(context.getBean(MeterRegistry.class).getMeters()).isEmpty();
        });
  }

  @Test
  void anErrorStatusWithAnotherBodyIsNotCounted() {
    enabled.run(
        context -> {
          assertThat(answerOf(context, "/other-body").getStatus()).isEqualTo(400);

          assertThat(context.getBean(MeterRegistry.class).getMeters()).isEmpty();
        });
  }

  @Test
  void aMeterThatThrowsLeavesTheAnswerAsItIs() {
    enabled
        .withBean(
            ErrorAnswerMeter.class,
            () -> new ServletErrorAnswersTest.ThrowingMeter(new IllegalStateException("refuses")))
        .run(
            context -> {
              MockHttpServletResponse answer = answerOf(context, "/problem");

              assertThat(answer.getStatus()).isEqualTo(404);
              assertThat(answer.getContentAsString()).contains("\"code\":\"400.404\"");
            });
  }

  @Test
  void theLimitIsAProperty() {
    enabled
        .withPropertyValues("opentmf.errors.metrics.max-codes=1")
        .run(
            context -> {
              answerOf(context, "/problem");
              answerOf(context, "/returned");

              assertThat(count(context, "404", "400.404")).isEqualTo(1);
              assertThat(count(context, "409", "other")).isEqualTo(1);
            });
  }

  @Test
  void theLimitIsEightyWhenNotSet() {
    enabled.run(
        context -> {
          for (int i = 1; i <= 81; i++) {
            assertThat(answerOf(context, "/coded/" + i).getStatus()).isEqualTo(409);
          }

          assertThat(count(context, "409", "400.409-80")).isEqualTo(1);
          assertThat(count(context, "409", "other")).isEqualTo(1);
          assertThat(context.getBean(MeterRegistry.class).getMeters()).hasSize(81);
        });
  }

  @Test
  void aLimitBelowOneStopsTheStartByName() {
    enabled
        .withPropertyValues("opentmf.errors.metrics.max-codes=0")
        .run(
            context ->
                assertThat(context)
                    .getFailure()
                    .hasStackTraceContaining("opentmf.errors.metrics.max-codes"));
  }

  @Test
  void aComponentScanOverTheLibraryDoesNotCountTwice() {
    enabled
        .withUserConfiguration(ScansTheLibrary.class)
        .run(
            context -> {
              assertThat(answerOf(context, "/problem").getStatus()).isEqualTo(404);

              assertOnly(context, "404", "400.404");
            });
  }

  // --- where the advice does not reach, the meter is there to be called --------------------------

  @Test
  void aReactiveServiceGetsTheMeterToCall() {
    new ReactiveWebApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ErrorMetricsAutoConfiguration.class))
        .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
        .withPropertyValues(ENABLED)
        .run(
            context -> {
              assertThat(context).hasSingleBean(ErrorAnswerMeter.class);
              assertThat(context).doesNotHaveBean(ResponseBodyAdvice.class);
            });
  }

  @Test
  void aServiceWithoutSpringMvcGetsTheMeterToCall() {
    new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ErrorMetricsAutoConfiguration.class))
        .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
        .withPropertyValues(ENABLED)
        .withClassLoader(new FilteredClassLoader("org.springframework.web.servlet"))
        .run(
            context -> {
              assertThat(context).hasNotFailed();
              assertThat(context).hasSingleBean(ErrorAnswerMeter.class);
            });
  }

  private static MockHttpServletResponse answerOf(WebApplicationContext context, String path)
      throws Exception {
    return MockMvcBuilders.webAppContextSetup(context)
        .build()
        .perform(get(path))
        .andReturn()
        .getResponse();
  }

  private static double count(WebApplicationContext context, String status, String code) {
    return context
        .getBean(MeterRegistry.class)
        .get(ErrorAnswerMeter.NAME)
        .tags("status", status, "code", code)
        .counter()
        .count();
  }

  private static void assertOnly(WebApplicationContext context, String status, String code) {
    assertThat(context.getBean(MeterRegistry.class).getMeters()).hasSize(1);
    assertThat(count(context, status, code)).isEqualTo(1);
  }

  @Configuration
  @ComponentScan(
      basePackages = "org.opentmf.errors.spring",
      excludeFilters = @Filter(type = FilterType.REGEX, pattern = ".*Test(\\$.*)?|.*\\.Sample.*"))
  static class ScansTheLibrary {}

  @Configuration
  @EnableWebMvc
  static class Service {

    @Bean
    Controller controller() {
      return new Controller();
    }

    @Bean
    Mapper mapper() {
      return new Mapper();
    }
  }

  @RestController
  static class Controller {

    @GetMapping("/problem")
    String problem() {
      throw new IllegalStateException("No customer with id 42");
    }

    @GetMapping("/tmf")
    String tmf() {
      throw new UnsupportedOperationException("quota exceeded");
    }

    @GetMapping("/overridden")
    String overridden() {
      throw new IllegalArgumentException("feature not configured");
    }

    @GetMapping("/returned")
    ProblemDetail returned() {
      return ProblemDetailRenderer.render(CommonErrorCode.CONFLICT);
    }

    @GetMapping("/coded/{variant}")
    ProblemDetail coded(@PathVariable("variant") int variant) {
      ProblemDetail body = ProblemDetailRenderer.render(CommonErrorCode.CONFLICT);
      body.setProperty("code", String.format("400.409-%02d", variant));
      return body;
    }

    @GetMapping("/codeless")
    ProblemDetail codeless() {
      return ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @GetMapping("/traced")
    ProblemDetail traced() {
      ProblemDetail body = ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE);
      body.setProperty("traceId", "4bf92f3577b34da6");
      return body;
    }

    @GetMapping("/numeric")
    ProblemDetail numeric() {
      ProblemDetail body = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
      body.setProperty("code", 42);
      return body;
    }

    @GetMapping("/dry-run")
    ProblemDetail dryRun() {
      return ProblemDetailRenderer.render(CommonErrorCode.DRY_RUN_SUCCESS);
    }

    @GetMapping("/rendered-only")
    TmfError renderedOnly() {
      TmfError answer = new TmfError();
      answer.setReason(ProblemDetailRenderer.render(CommonErrorCode.NOT_FOUND).getDetail());
      return answer;
    }

    @GetMapping("/other-body")
    ResponseEntity<String> otherBody() {
      return ResponseEntity.badRequest().body("400.404");
    }
  }

  @RestControllerAdvice
  static class Mapper {

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<ProblemDetail> notFound(IllegalStateException e) {
      return answer(CommonErrorCode.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(SecurityException.class)
    ResponseEntity<ProblemDetail> denied(SecurityException e) {
      return answer(CommonErrorCode.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ProblemDetail> overridden(IllegalArgumentException e) {
      ProblemDetail body =
          ProblemDetailRenderer.renderWithDetail(
              CommonErrorCode.BUSINESS_VALIDATION, e.getMessage(), "rule", "not configured");
      body.setStatus(422);
      return ResponseEntity.status(422).body(body);
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    ResponseEntity<TmfError> tmf(UnsupportedOperationException e) {
      ErrorCode code = CommonErrorCode.BUSINESS_VALIDATION;
      return ResponseEntity.status(code.httpStatus())
          .body(TmfErrorRenderer.render(code, "BVR_042", e.getMessage()));
    }

    private static ResponseEntity<ProblemDetail> answer(ErrorCode code, String detail) {
      return ResponseEntity.status(code.httpStatus())
          .body(ProblemDetailRenderer.renderWithDetail(code, detail));
    }
  }
}
