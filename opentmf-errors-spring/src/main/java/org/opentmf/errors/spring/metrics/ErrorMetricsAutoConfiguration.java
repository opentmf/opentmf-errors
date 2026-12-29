package org.opentmf.errors.spring.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnSingleCandidate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Registers the error answer counter when {@code opentmf.errors.metrics.enabled=true} and the
 * application has a {@link MeterRegistry}. Without either there is no bean.
 *
 * <p>It runs after Boot's metrics auto-configuration, so that the registry exists when the
 * condition is evaluated. Those classes are named as text because they moved between Boot 3 and
 * Boot 4; the names of the other line are ignored.
 */
@AutoConfiguration(
    afterName = {
      "org.springframework.boot.actuate.autoconfigure.metrics.MetricsAutoConfiguration",
      "org.springframework.boot.actuate.autoconfigure.metrics."
          + "CompositeMeterRegistryAutoConfiguration",
      "org.springframework.boot.micrometer.metrics.autoconfigure.MetricsAutoConfiguration",
      "org.springframework.boot.micrometer.metrics.autoconfigure."
          + "CompositeMeterRegistryAutoConfiguration"
    })
@ConditionalOnClass(MeterRegistry.class)
@ConditionalOnProperty("opentmf.errors.metrics.enabled")
@ConditionalOnSingleCandidate(MeterRegistry.class)
@EnableConfigurationProperties(ErrorMetricsProperties.class)
public class ErrorMetricsAutoConfiguration {

  /** The meter, also for the answers a service has to count itself. */
  @Bean
  @ConditionalOnMissingBean
  public ErrorAnswerMeter errorAnswerMeter(
      MeterRegistry registry, ErrorMetricsProperties properties) {
    return new ErrorAnswerMeter(registry, properties.maxCodes());
  }

  /**
   * The part that needs Spring MVC. Without {@code @Configuration} on purpose: a component scan
   * that covers this package would register it alone, without the conditions of the class around
   * it. As a member class with a bean method it is read together with that class.
   */
  @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
  @ConditionalOnClass(ResponseBodyAdvice.class)
  static class ServletConfiguration {

    @Bean
    ServletErrorAnswers.Advice errorAnswerAdvice(ErrorAnswerMeter meter) {
      return new ServletErrorAnswers(meter).advice();
    }
  }
}
