package org.example.midtermproject.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.example.midtermproject.util.LogContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Logs a safe one-line summary for every request that reaches the MVC layer.
 *
 * <p>Ordered after the Spring Security filter chain so the authenticated principal is still
 * available, but inside {@link RequestIdFilter} so the correlation id is already in the MDC.
 * Request bodies, query strings, and headers (especially Authorization) are never logged.
 */
@Component
@Order(0)
public class RequestLoggingFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    long startedAt = System.nanoTime();
    try {
      filterChain.doFilter(request, response);
    } finally {
      long durationMs = (System.nanoTime() - startedAt) / 1_000_000;
      log.info("HTTP request completed: method={} path={} status={} durationMs={} principal={} clientIp={}",
          request.getMethod(),
          LogContext.requestPath(request),
          response.getStatus(),
          durationMs,
          LogContext.currentPrincipal(),
          LogContext.safe(request.getRemoteAddr(), 64));
    }
  }
}
