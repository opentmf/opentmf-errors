package org.opentmf.errors.spring.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.opentmf.errors.CommonErrorCode;
import org.opentmf.errors.spring.ProblemDetailRenderer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletResponse;

class ServletErrorAnswersTest {

  private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
  private final ProblemDetail body = ProblemDetailRenderer.render(CommonErrorCode.NOT_FOUND);

  @Test
  void aResponseOfAnotherTypeCountsNothingAndTheBodyGoesOutUnchanged() {
    ServletErrorAnswers answers = new ServletErrorAnswers(new ErrorAnswerMeter(registry, 80));

    assertThat(write(answers, new OtherResponse())).isSameAs(body);
    assertThat(registry.getMeters()).isEmpty();
  }

  @Test
  void aMeterThatThrowsLeavesTheBodyAsItIsAndIsLoggedOnce() {
    ServletErrorAnswers answers =
        new ServletErrorAnswers(new ThrowingMeter(new IllegalStateException("meter refuses")));

    List<LogRecord> logged =
        logOf(
            () -> {
              assertThat(write(answers, notFound())).isSameAs(body);
              assertThat(write(answers, notFound())).isSameAs(body);
            });

    assertThat(logged).hasSize(1);
    assertThat(logged.get(0).getThrown()).hasMessage("meter refuses");
  }

  @Test
  void aMethodMissingInAnotherSpringVersionLeavesTheBodyAsItIs() {
    ServletErrorAnswers answers =
        new ServletErrorAnswers(new ThrowingMeter(new NoSuchMethodError("getServletResponse")));

    assertThat(logOf(() -> assertThat(write(answers, notFound())).isSameAs(body))).hasSize(1);
  }

  private Object write(ServletErrorAnswers answers, ServerHttpResponse response) {
    return answers.advice().beforeBodyWrite(body, null, null, null, null, response);
  }

  private static ServerHttpResponse notFound() {
    MockHttpServletResponse response = new MockHttpServletResponse();
    response.setStatus(404);
    return new ServletServerHttpResponse(response);
  }

  private static List<LogRecord> logOf(Runnable action) {
    List<LogRecord> records = new ArrayList<>();
    Handler handler =
        new Handler() {
          @Override
          public void publish(LogRecord logRecord) {
            records.add(logRecord);
          }

          @Override
          public void flush() {
            // nothing is buffered
          }

          @Override
          public void close() {
            // nothing is open
          }
        };
    Logger logger = Logger.getLogger(ServletErrorAnswers.class.getName());
    logger.addHandler(handler);
    try {
      action.run();
    } finally {
      logger.removeHandler(handler);
    }
    return records;
  }

  /** An adopter's own meter, or a Spring version whose classes do not fit. */
  static class ThrowingMeter extends ErrorAnswerMeter {

    private final Throwable failure;

    ThrowingMeter(Throwable failure) {
      super(new SimpleMeterRegistry(), 80);
      this.failure = failure;
    }

    @Override
    public void record(int status, String code) {
      if (failure instanceof Error error) {
        throw error;
      }
      throw (RuntimeException) failure;
    }
  }

  /** A response that is not backed by the servlet response type the advice knows. */
  private static class OtherResponse implements ServerHttpResponse {

    private final HttpHeaders headers = new HttpHeaders();
    private final OutputStream out = new ByteArrayOutputStream();

    @Override
    public void setStatusCode(HttpStatusCode status) {
      // the status cannot be read back from here
    }

    @Override
    public HttpHeaders getHeaders() {
      return headers;
    }

    @Override
    public OutputStream getBody() {
      return out;
    }

    @Override
    public void flush() {
      // nothing is buffered
    }

    @Override
    public void close() {
      // nothing is open
    }
  }
}
