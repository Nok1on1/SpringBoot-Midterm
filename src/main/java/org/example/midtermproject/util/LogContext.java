package org.example.midtermproject.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helpers for writing safe, useful log entries without exposing credentials or tokens.
 */
public final class LogContext {

  public static final String ANONYMOUS = "anonymous";
  private static final int MAX_LOG_VALUE_LENGTH = 256;

  private LogContext() {
  }

  /**
   * Returns the authenticated username for the current request, or {@code anonymous}.
   */
  public static String currentPrincipal() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      return ANONYMOUS;
    }
    return safe(authentication.getName(), MAX_LOG_VALUE_LENGTH);
  }

  /**
   * Removes control characters and limits the length of user-controlled values before logging.
   */
  public static String safe(String value, int maxLength) {
    if (value == null) {
      return "unknown";
    }
    String sanitized = value.replaceAll("[\\p{Cntrl}]", "_");
    if (sanitized.length() > maxLength) {
      return sanitized.substring(0, maxLength) + "...";
    }
    return sanitized;
  }

  /**
   * Logs only the request path; query strings and headers are deliberately excluded.
   */
  public static String requestPath(HttpServletRequest request) {
    return safe(request.getRequestURI(), MAX_LOG_VALUE_LENGTH);
  }
}
