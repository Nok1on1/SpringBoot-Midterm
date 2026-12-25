package org.example.midtermproject.i18n;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Locale;
import org.springframework.web.servlet.LocaleResolver;

/**
 * Resolves the response language from the standard {@code Accept-Language} header.
 *
 * <p>Supported languages are Georgian ({@code ka}, the default and fallback language) and English
 * ({@code en}). Regional tags such as {@code en-US} or {@code ka-GE} are matched by language.
 * Missing, invalid, or unsupported headers fall back to Georgian.
 */
public class ApiLocaleResolver implements LocaleResolver {

  public static final Locale GEORGIAN = Locale.forLanguageTag("ka");
  public static final Locale ENGLISH = Locale.ENGLISH;
  public static final List<Locale> SUPPORTED_LOCALES = List.of(GEORGIAN, ENGLISH);

  @Override
  public Locale resolveLocale(HttpServletRequest request) {
    String header = request.getHeader("Accept-Language");
    if (header == null || header.isBlank()) {
      return GEORGIAN;
    }

    try {
      for (Locale.LanguageRange range : Locale.LanguageRange.parse(header)) {
        String requested = range.getRange();
        if ("*".equals(requested)) {
          return GEORGIAN;
        }
        for (Locale supported : SUPPORTED_LOCALES) {
          String language = supported.getLanguage();
          if (requested.equalsIgnoreCase(language)
              || requested.toLowerCase(Locale.ROOT).startsWith(language + "-")) {
            return supported;
          }
        }
      }
    } catch (IllegalArgumentException ignored) {
      // Malformed Accept-Language header: use the default language.
    }

    return GEORGIAN;
  }

  @Override
  public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
    // The locale is determined per request; there is no session state to update.
  }
}
