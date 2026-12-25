package org.example.midtermproject.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import org.example.midtermproject.i18n.LocalizedMessages;
import org.example.midtermproject.util.LogContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessResourceUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private final LocalizedMessages messages;

  public GlobalExceptionHandler(LocalizedMessages messages) {
    this.messages = messages;
  }

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiError> handleApiException(ApiException exception,
      HttpServletRequest request) {
    if (exception.getStatus().is5xxServerError()) {
      log.error("Request failed: status={} method={} path={} reason={}",
          exception.getStatus().value(), request.getMethod(), LogContext.requestPath(request),
          exception.getMessageKey(), exception);
    } else {
      logClientError(request, exception.getStatus(), exception.getMessageKey());
    }
    return apiError(exception.getStatus(), exception.getMessageKey(), exception.getMessageArgs());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception,
      HttpServletRequest request) {
    Map<String, String> fieldErrors = new LinkedHashMap<>();
    for (FieldError error : exception.getBindingResult().getFieldErrors()) {
      fieldErrors.putIfAbsent(error.getField(), resolveValidationMessage(error.getDefaultMessage()));
    }
    return validationError(fieldErrors, request);
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ApiError> handleMethodValidation(
      HandlerMethodValidationException exception, HttpServletRequest request) {
    Map<String, String> fieldErrors = new LinkedHashMap<>();
    for (ParameterValidationResult result : exception.getParameterValidationResults()) {
      String parameterName = result.getMethodParameter().getParameterName();
      String field = parameterName == null || parameterName.isBlank() ? "request" : parameterName;
      for (MessageSourceResolvable error : result.getResolvableErrors()) {
        fieldErrors.putIfAbsent(field, resolveValidationMessage(error.getDefaultMessage()));
      }
    }
    for (MessageSourceResolvable error : exception.getCrossParameterValidationResults()) {
      fieldErrors.putIfAbsent("request", resolveValidationMessage(error.getDefaultMessage()));
    }
    return validationError(fieldErrors, request);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException exception,
      HttpServletRequest request) {
    Map<String, String> fieldErrors = new LinkedHashMap<>();
    for (ConstraintViolation<?> violation : exception.getConstraintViolations()) {
      String path = violation.getPropertyPath().toString();
      String field = path.contains(".")
          ? path.substring(path.lastIndexOf('.') + 1)
          : path;
      fieldErrors.putIfAbsent(field.isBlank() ? "request" : field,
          resolveValidationMessage(violation.getMessage()));
    }
    return validationError(fieldErrors, request);
  }

  @ExceptionHandler(NoSuchElementException.class)
  public ResponseEntity<ApiError> handleNotFound(NoSuchElementException exception,
      HttpServletRequest request) {
    logClientError(request, HttpStatus.NOT_FOUND, "not_found");
    return apiError(HttpStatus.NOT_FOUND, "error.resource.not.found");
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ApiError> handleNoResourceFound(NoResourceFoundException exception,
      HttpServletRequest request) {
    logClientError(request, HttpStatus.NOT_FOUND, "no_resource_found");
    return apiError(HttpStatus.NOT_FOUND, "error.resource.not.found");
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ApiError> handleIllegalArgument(IllegalArgumentException exception,
      HttpServletRequest request) {
    logClientError(request, HttpStatus.BAD_REQUEST, "bad_request");
    return apiError(HttpStatus.BAD_REQUEST, "error.bad.request");
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException exception,
      HttpServletRequest request) {
    logClientError(request, HttpStatus.BAD_REQUEST, "invalid_parameter");
    return apiError(HttpStatus.BAD_REQUEST, "error.request.parameter.invalid", exception.getName());
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException exception,
      HttpServletRequest request) {
    logClientError(request, HttpStatus.BAD_REQUEST, "unreadable_body");
    return apiError(HttpStatus.BAD_REQUEST, "error.request.unreadable");
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ApiError> handleMissingParameter(
      MissingServletRequestParameterException exception, HttpServletRequest request) {
    logClientError(request, HttpStatus.BAD_REQUEST, "missing_parameter");
    return apiError(HttpStatus.BAD_REQUEST, "error.request.parameter.missing",
        exception.getParameterName());
  }

  @ExceptionHandler(MissingServletRequestPartException.class)
  public ResponseEntity<ApiError> handleMissingPart(MissingServletRequestPartException exception,
      HttpServletRequest request) {
    logClientError(request, HttpStatus.BAD_REQUEST, "missing_part");
    return apiError(HttpStatus.BAD_REQUEST, "error.request.part.missing",
        exception.getRequestPartName());
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<ApiError> handleFileTooLarge(MaxUploadSizeExceededException exception,
      HttpServletRequest request) {
    logClientError(request, HttpStatus.CONTENT_TOO_LARGE, "file_too_large");
    return apiError(HttpStatus.CONTENT_TOO_LARGE, "error.file.too.large");
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ApiError> handleMethodNotSupported(
      HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
    logClientError(request, HttpStatus.METHOD_NOT_ALLOWED, "method_not_allowed");
    return apiError(HttpStatus.METHOD_NOT_ALLOWED, "error.method.not.allowed",
        exception.getMethod());
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ApiError> handleUnsupportedMediaType(
      HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
    logClientError(request, HttpStatus.UNSUPPORTED_MEDIA_TYPE, "unsupported_media_type");
    return apiError(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "error.media.type.not.supported");
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<ApiError> handleAuthentication(AuthenticationException exception,
      HttpServletRequest request) {
    logSecurityRejection(request, HttpStatus.UNAUTHORIZED, "authentication_required");
    return apiError(HttpStatus.UNAUTHORIZED, "error.unauthorized");
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException exception,
      HttpServletRequest request) {
    logSecurityRejection(request, HttpStatus.FORBIDDEN, "access_denied");
    return apiError(HttpStatus.FORBIDDEN, "error.forbidden");
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<ApiError> handleConflict(DataIntegrityViolationException exception,
      HttpServletRequest request) {
    log.warn("Request rejected: status={} method={} path={} reason={} errorType={}",
        HttpStatus.CONFLICT.value(), request.getMethod(), LogContext.requestPath(request),
        "data_integrity", exception.getClass().getSimpleName());
    return apiError(HttpStatus.CONFLICT, "error.conflict");
  }

  @ExceptionHandler(InvalidDataAccessResourceUsageException.class)
  public ResponseEntity<ApiError> handleInvalidDataAccess(
      InvalidDataAccessResourceUsageException exception, HttpServletRequest request) {
    log.error("Request failed: status={} method={} path={} reason={}",
        HttpStatus.INTERNAL_SERVER_ERROR.value(), request.getMethod(),
        LogContext.requestPath(request), "invalid_data_access", exception);
    return apiError(HttpStatus.INTERNAL_SERVER_ERROR, "error.invalid.data.access");
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleException(Exception exception,
      HttpServletRequest request) {
    log.error("Unexpected request failure: method={} path={}",
        request.getMethod(), LogContext.requestPath(request), exception);
    return apiError(HttpStatus.INTERNAL_SERVER_ERROR, "error.internal");
  }

  private ResponseEntity<ApiError> validationError(Map<String, String> fieldErrors,
      HttpServletRequest request) {
    log.warn("Request rejected: status={} method={} path={} reason={} fields={}",
        HttpStatus.BAD_REQUEST.value(), request.getMethod(), LogContext.requestPath(request),
        "validation", fieldErrors.keySet());
    return ResponseEntity.badRequest()
        .body(ApiError.withFieldErrors(HttpStatus.BAD_REQUEST, messages.get("error.validation"),
            fieldErrors));
  }

  private ResponseEntity<ApiError> apiError(HttpStatus status, String key, Object... args) {
    return ResponseEntity.status(status).body(ApiError.of(status, messages.get(key, args)));
  }

  private void logClientError(HttpServletRequest request, HttpStatus status, String reason) {
    log.warn("Request rejected: status={} method={} path={} reason={}",
        status.value(), request.getMethod(), LogContext.requestPath(request), reason);
  }

  private void logSecurityRejection(HttpServletRequest request, HttpStatus status,
      String reason) {
    log.warn("Security request rejected: status={} method={} path={} principal={} reason={}",
        status.value(), request.getMethod(), LogContext.requestPath(request),
        LogContext.currentPrincipal(), reason);
  }

  private String resolveValidationMessage(String value) {
    if (value == null || value.isBlank()) {
      return messages.get("error.validation");
    }
    if (value.startsWith("{") && value.endsWith("}")) {
      return messages.get(value.substring(1, value.length() - 1));
    }
    return value;
  }
}
