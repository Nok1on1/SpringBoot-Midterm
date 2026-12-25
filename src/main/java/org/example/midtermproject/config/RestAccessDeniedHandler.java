package org.example.midtermproject.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.example.midtermproject.exception.ApiError;
import org.example.midtermproject.i18n.LocalizedMessages;
import org.example.midtermproject.util.LogContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
public class RestAccessDeniedHandler implements AccessDeniedHandler {

  private final ObjectMapper objectMapper;
  private final LocalizedMessages messages;
  private final LocaleResolver localeResolver;

  public RestAccessDeniedHandler(ObjectMapper objectMapper, LocalizedMessages messages,
      LocaleResolver localeResolver) {
    this.objectMapper = objectMapper;
    this.messages = messages;
    this.localeResolver = localeResolver;
  }

  @Override
  public void handle(HttpServletRequest request, HttpServletResponse response,
      AccessDeniedException accessDeniedException) throws IOException {
    Locale locale = localeResolver.resolveLocale(request);

    log.warn("Security event: access denied: status={} method={} path={} principal={} clientIp={} reason={}",
        HttpStatus.FORBIDDEN.value(), request.getMethod(), LogContext.requestPath(request),
        LogContext.currentPrincipal(), LogContext.safe(request.getRemoteAddr(), 64),
        "access_denied");

    response.setStatus(HttpStatus.FORBIDDEN.value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    objectMapper.writeValue(response.getOutputStream(),
        ApiError.of(HttpStatus.FORBIDDEN, messages.get(locale, "error.forbidden")));
  }
}
