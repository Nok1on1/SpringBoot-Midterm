package org.example.midtermproject.i18n;

import java.util.Arrays;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * Small wrapper around {@link MessageSource} that resolves messages for the current request locale.
 */
@Component
public class LocalizedMessages {

  private static final Logger log = LoggerFactory.getLogger(LocalizedMessages.class);

  private final MessageSource messageSource;

  public LocalizedMessages(MessageSource messageSource) {
    this.messageSource = messageSource;
  }

  public String get(String key, Object... args) {
    return get(LocaleContextHolder.getLocale(), key, args);
  }

  public String get(Locale locale, String key, Object... args) {
    try {
      // Stringify args so MessageFormat does not add locale-specific digit grouping to IDs.
      Object[] stringArgs = args == null ? null
          : Arrays.stream(args).map(String::valueOf).toArray(Object[]::new);
      return messageSource.getMessage(key, stringArgs, locale);
    } catch (NoSuchMessageException exception) {
      log.warn("Missing localized message: key={} locale={}", key, locale);
      return key;
    }
  }
}
