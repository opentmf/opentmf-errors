package org.opentmf.errors.spring.metrics;

import java.util.Map;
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
 */
final class ServletErrorAnswers {

  private final ErrorAnswerMeter meter;

  ServletErrorAnswers(ErrorAnswerMeter meter) {
    this.meter = meter;
  }

  Advice advice() {
    return new Advice();
  }

  private void count(Object body, ServerHttpResponse response) {
    if (body instanceof ProblemDetail problem) {
      meter.record(statusOf(response), codeOf(problem));
    } else if (body instanceof TmfError error) {
      meter.record(statusOf(response), error.getCode());
    }
  }

  /** The status is set on the servlet response before the body is written. */
  private static int statusOf(ServerHttpResponse response) {
    return ((ServletServerHttpResponse) response).getServletResponse().getStatus();
  }

  private static String codeOf(ProblemDetail problem) {
    Map<String, Object> properties = problem.getProperties();
    Object code = properties == null ? null : properties.get("code");
    if (code == null) {
      return null;
    }
    return code instanceof String text ? text : ErrorAnswerMeter.OTHER_CODE;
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
      count(body, response);
      return body;
    }
  }
}
