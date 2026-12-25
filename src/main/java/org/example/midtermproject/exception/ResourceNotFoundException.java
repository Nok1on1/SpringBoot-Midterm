package org.example.midtermproject.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends ApiException {

  public ResourceNotFoundException(String messageKey, Object... messageArgs) {
    super(HttpStatus.NOT_FOUND, messageKey, messageArgs);
  }
}
