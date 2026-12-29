package org.opentmf.errors.spring.metrics;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.opentmf.errors.spring.TmfError;
import org.springframework.core.MethodParameter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Counts an error answer where Spring MVC writes its body. The renderers are not the place: a
 * service may change the status after rendering, and may render a body it never sends.
 *
 * <p>Counting never costs a caller its answer: whatever fails here is logged once, and the body
 * goes out as it is.
 */
final class ServletErrorAnswers {

  private static final Log log = LogFactory.getLog(ServletErrorAnswers.class);

  private final ErrorAnswerMeter meter;
  private final AtomicBoolean failureLogged = new AtomicBoolean();

  ServletErrorAnswers(ErrorAnswerMeter meter) {
    this.meter = meter;
  }

  Advice advice() {
    return new Advice();
  }

  /**
   * An inner class on purpose, not a static one: a component scan that covers this package skips
   * inner classes, so only the auto-configuration can register the advice. It runs first, to see
   * the body as the handler returned it, and hands it on unchanged.
   */
  @ControllerAdvice
  @Order(Ordered.HIGHEST_PRECEDENCE)
  final class Advice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(
        MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
      return true;
    }

    @Override
    public Object beforeBodyWrite(
        Object body,
        MethodParameter returnType,
        MediaType selectedContentType,
        Class<? extends HttpMessageConverter<?>> selectedConverterType,
        ServerHttpRequest request,
        ServerHttpResponse response) {
      countSafely(body, response);
      return body;
    }

    /** A linkage error is caught too: it is how a Spring version that does not fit shows itself. */
    private void countSafely(Object body, ServerHttpResponse response) {
      try {
        count(body, response);
      } catch (RuntimeException | LinkageError e) {
        if (failureLogged.compareAndSet(false, true)) {
          log.warn("Error answers are not counted: counting failed", e);
        }
      }
    }

    /** The status is set on the servlet response before the body is written. */
    private void count(Object body, ServerHttpResponse response) {
      if (!(response instanceof ServletServerHttpResponse servletResponse)) {
        return;
      }
      if (body instanceof ProblemDetail problem) {
        meter.count(servletResponse.getServletResponse().getStatus(), codeOf(problem));
      } else if (body instanceof TmfError error) {
        meter.count(servletResponse.getServletResponse().getStatus(), error.getCode());
      }
    }

    private static String codeOf(ProblemDetail problem) {
      Map<String, Object> properties = problem.getProperties();
      Object code = properties == null ? null : properties.get("code");
      if (code == null) {
        return null;
      }
      return code instanceof String text ? text : ErrorAnswerMeter.OTHER_CODE;
    }
  }
}
