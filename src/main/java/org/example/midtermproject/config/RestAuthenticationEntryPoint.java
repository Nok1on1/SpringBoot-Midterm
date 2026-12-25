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
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final ObjectMapper objectMapper;
  private final LocalizedMessages messages;
  private final LocaleResolver localeResolver;

  public RestAuthenticationEntryPoint(ObjectMapper objectMapper, LocalizedMessages messages,
      LocaleResolver localeResolver) {
    this.objectMapper = objectMapper;
    this.messages = messages;
    this.localeResolver = localeResolver;
  }

  @Override
  public void commence(HttpServletRequest request, HttpServletResponse response,
      AuthenticationException authException) throws IOException {
    Locale locale = localeResolver.resolveLocale(request);
    boolean badCredentials = authException instanceof BadCredentialsException;
    String messageKey = badCredentials
        ? "error.auth.bad.credentials"
        : "error.unauthorized";
    String reason = badCredentials ? "bad_credentials" : "authentication_required";

    // Never log Authorization headers, credentials, or raw exception messages.
    log.warn("Security event: authentication failed: status={} method={} path={} clientIp={} reason={}",
        HttpStatus.UNAUTHORIZED.value(), request.getMethod(), LogContext.requestPath(request),
        LogContext.safe(request.getRemoteAddr(), 64), reason);

    response.setStatus(HttpStatus.UNAUTHORIZED.value());
    response.setHeader("WWW-Authenticate", "Basic realm=\"Realm\"");
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    objectMapper.writeValue(response.getOutputStream(),
        ApiError.of(HttpStatus.UNAUTHORIZED, messages.get(locale, messageKey)));
  }
}
