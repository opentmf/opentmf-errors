package org.opentmf.errors.spring.metrics;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The settings of the error answer counter.
 *
 * @param enabled whether error answers are counted; off by default
 * @param maxCodes how many different pairs of status and code keep their code as a label before
 *     further ones are counted as {@code other}
 */
@ConfigurationProperties("opentmf.errors.metrics")
public record ErrorMetricsProperties(
    @DefaultValue("false") boolean enabled, @DefaultValue("80") int maxCodes) {}
