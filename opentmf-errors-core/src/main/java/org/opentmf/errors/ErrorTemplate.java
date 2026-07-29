package org.opentmf.errors;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Formats {@code {name}} placeholder templates, either positionally or by name. Zero dependencies;
 * placeholders that cannot be resolved are left verbatim so a partially formatted reason never
 * throws.
 */
public final class ErrorTemplate {

  private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z][A-Za-z0-9]*)}");

  private ErrorTemplate() {}

  /**
   * Replaces each {@code {name}} placeholder, in order of appearance, with the next argument.
   * Surplus placeholders are left verbatim; surplus arguments are ignored.
   */
  public static String format(String template, Object... args) {
    if (template == null || args == null || args.length == 0) {
      return template;
    }
    Matcher matcher = PLACEHOLDER.matcher(template);
    StringBuilder result = new StringBuilder();
    int next = 0;
    while (matcher.find()) {
      String replacement = next < args.length ? String.valueOf(args[next++]) : matcher.group();
      matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
    }
    matcher.appendTail(result);
    return result.toString();
  }

  /**
   * Replaces each {@code {name}} placeholder with the map value registered under {@code name}.
   * Placeholders without a mapping are left verbatim.
   */
  public static String format(String template, Map<String, ?> args) {
    if (template == null || args == null || args.isEmpty()) {
      return template;
    }
    Matcher matcher = PLACEHOLDER.matcher(template);
    StringBuilder result = new StringBuilder();
    while (matcher.find()) {
      String name = matcher.group(1);
      String replacement =
          args.containsKey(name) ? String.valueOf(args.get(name)) : matcher.group();
      matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
    }
    matcher.appendTail(result);
    return result.toString();
  }
}
