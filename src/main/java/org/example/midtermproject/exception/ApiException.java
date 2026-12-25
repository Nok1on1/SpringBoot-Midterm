package org.example.midtermproject.exception;

import org.springframework.http.HttpStatus;

/**
 * Base runtime exception for API errors with a localized message key and optional message args.
 */
public class ApiException extends RuntimeException {

  private final HttpStatus status;
  private final String messageKey;
  private final Object[] messageArgs;

  public ApiException(HttpStatus status, String messageKey, Object... messageArgs) {
    this(status, messageKey, null, messageArgs);
  }

  public ApiException(HttpStatus status, String messageKey, Throwable cause,
      Object... messageArgs) {
    super(messageKey, cause);
    this.status = status;
    this.messageKey = messageKey;
    this.messageArgs = messageArgs == null ? new Object[0] : messageArgs;
  }

  public HttpStatus getStatus() {
    return status;
  }

  public String getMessageKey() {
    return messageKey;
  }

  public Object[] getMessageArgs() {
    return messageArgs;
  }
}
