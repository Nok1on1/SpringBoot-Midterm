package org.example.midtermproject.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends ApiException {

  public BadRequestException(String messageKey, Object... messageArgs) {
    super(HttpStatus.BAD_REQUEST, messageKey, messageArgs);
  }
}
