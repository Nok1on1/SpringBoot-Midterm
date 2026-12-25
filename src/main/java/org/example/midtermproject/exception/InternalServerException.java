package org.example.midtermproject.exception;

import org.springframework.http.HttpStatus;

public class InternalServerException extends ApiException {

  public InternalServerException(String messageKey, Throwable cause) {
    super(HttpStatus.INTERNAL_SERVER_ERROR, messageKey, cause);
  }

  public InternalServerException(String messageKey) {
    super(HttpStatus.INTERNAL_SERVER_ERROR, messageKey);
  }
}
