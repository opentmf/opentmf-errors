package org.opentmf.errors.spring.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

/**
 * Counts the error answers of a service: the counter {@value #NAME} with the labels {@code status}
 * (the HTTP status that was sent) and {@code code} (the {@code ErrorCode} value in the body).
 *
 * <p>In a Spring MVC service every {@code ProblemDetail} and {@code TmfError} a controller or an
 * exception handler answers with is counted without a call. {@link #record} is for the answers
 * that path does not see: a body type of the service's own, an answer written by the servlet
 * container or a filter, a reactive service.
 *
 * <p>The label {@code code} is bounded. Only a value with the shape of a catalog code ({@code
 * NNN.NNN} or {@code NNN.NNN-V}, the variant up to three digits) is used as it is, so no message,
 * path or token can become a label; anything else is {@value #OTHER_CODE}. The first {@code
 * maxCodes} different pairs of status and code keep their code, later ones are {@value
 * #OTHER_CODE}. An answer without a code is {@value #NO_CODE}. That is at most {@code maxCodes}
 * series, plus one {@value #OTHER_CODE} and one {@value #NO_CODE} per error status.
 */
public class ErrorAnswerMeter {

  /** The counter's name. */
  public static final String NAME = "opentmf.errors.answers";

  /** The {@code code} label of an answer that carries no code. */
  public static final String NO_CODE = "none";

  /** The {@code code} label of a value without the catalog's shape, or beyond the limit. */
  public static final String OTHER_CODE = "other";

  private static final Log log = LogFactory.getLog(ErrorAnswerMeter.class);

  private static final Pattern CATALOG_SHAPE =
      Pattern.compile("[0-9]{3}\\.[0-9]{3}(-[0-9]{1,3})?");

  private final MeterRegistry registry;
  private final int maxCodes;

  /** The pairs of status and code that keep their code; never more than {@link #maxCodes}. */
  private final Set<String> named = ConcurrentHashMap.newKeySet();

  private final AtomicBoolean failureLogged = new AtomicBoolean();

  /**
   * Creates the meter; no series exists before the first error answer.
   *
   * @param registry where the counter is registered
   * @param maxCodes how many different pairs of status and code keep their code, at least 1
   */
  public ErrorAnswerMeter(MeterRegistry registry, int maxCodes) {
    if (maxCodes < 1) {
      throw new IllegalArgumentException(
          "opentmf.errors.metrics.max-codes must be at least 1, but is " + maxCodes);
    }
    this.registry = registry;
    this.maxCodes = maxCodes;
  }

  /**
   * Counts one error answer. A status outside 400 to 599 is not an error and is not counted. A
   * failure of the registry is logged once and never reaches the caller, whose answer matters more.
   *
   * @param status the HTTP status that is sent, which may differ from the code's own
   * @param code the code in the body, or {@code null} when it has none
   */
  public void record(int status, String code) {
    if (status < 400 || status > 599) {
      return;
    }
    try {
      Counter.builder(NAME)
          .description("Error answers by the HTTP status sent and the error code in the body")
          .tag("status", String.valueOf(status))
          .tag("code", label(status, code))
          .register(registry)
          .increment();
    } catch (RuntimeException e) {
      if (failureLogged.compareAndSet(false, true)) {
        log.warn("Error answers are not counted: the meter registry failed", e);
      }
    }
  }

  private String label(int status, String code) {
    if (code == null) {
      return NO_CODE;
    }
    boolean keepsItsCode =
        CATALOG_SHAPE.matcher(code).matches() && isNamed(status + " " + code);
    return keepsItsCode ? code : OTHER_CODE;
  }

  private boolean isNamed(String pair) {
    if (named.contains(pair)) {
      return true;
    }
    if (named.size() >= maxCodes) {
      return false;
    }
    synchronized (named) {
      return named.contains(pair) || (named.size() < maxCodes && named.add(pair));
    }
  }
}
