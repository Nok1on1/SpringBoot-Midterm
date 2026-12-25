package org.example.midtermproject.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.read.ListAppender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.example.midtermproject.entity.Author;
import org.example.midtermproject.exception.ApiError;
import org.example.midtermproject.exception.GlobalExceptionHandler;
import org.example.midtermproject.repository.AuthorRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoggingIntegrationTest {

  private static final String ADMIN_USERNAME = "testadmin";
  private static final String ADMIN_PASSWORD = "test-admin-password";
  private static final String TEST_LOG_DIR = "target/test-logs";
  private static final String TEST_LOG_FILE = "library-api-test";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private AuthorRepository authorRepository;

  @Autowired
  private GlobalExceptionHandler globalExceptionHandler;

  private Logger appLogger;
  private ListAppender<ILoggingEvent> appLogs;

  @BeforeEach
  void attachListAppender() {
    appLogger = (Logger) LoggerFactory.getLogger("org.example.midtermproject");
    appLogs = new ListAppender<>();
    appLogs.start();
    appLogger.addAppender(appLogs);
  }

  @AfterEach
  void detachListAppender() {
    appLogger.detachAppender(appLogs);
    appLogs.stop();
  }

  @Test
  void logbackConfiguresConsoleRollingFileAndSeparateErrorAppenders() {
    LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
    Logger root = context.getLogger(Logger.ROOT_LOGGER_NAME);

    List<String> appenderNames = new ArrayList<>();
    root.iteratorForAppenders().forEachRemaining(appender -> appenderNames.add(appender.getName()));
    assertTrue(appenderNames.containsAll(List.of("CONSOLE", "FILE", "ERROR_FILE")),
        "Expected console, file, and error appenders, got " + appenderNames);

    Appender<ILoggingEvent> fileAppender = root.getAppender("FILE");
    Appender<ILoggingEvent> errorAppender = root.getAppender("ERROR_FILE");
    assertTrue(fileAppender instanceof RollingFileAppender<?>);
    assertTrue(errorAppender instanceof RollingFileAppender<?>);

    RollingFileAppender<?> file = (RollingFileAppender<?>) fileAppender;
    RollingFileAppender<?> error = (RollingFileAppender<?>) errorAppender;
    assertEquals(TEST_LOG_DIR + "/" + TEST_LOG_FILE + ".log", file.getFile());
    assertEquals(TEST_LOG_DIR + "/" + TEST_LOG_FILE + "-error.log", error.getFile());
    assertTrue(file.getRollingPolicy() instanceof SizeAndTimeBasedRollingPolicy<?>);
    assertTrue(error.getRollingPolicy() instanceof SizeAndTimeBasedRollingPolicy<?>);

    assertTrue(Files.exists(Path.of(TEST_LOG_DIR, TEST_LOG_FILE + ".log")));
    assertTrue(Files.exists(Path.of(TEST_LOG_DIR, TEST_LOG_FILE + "-error.log")));
  }

  @Test
  void crudOperationsProduceMeaningfulSafeLogs() throws Exception {
    String email = "log-author-" + UUID.randomUUID().toString().substring(0, 8)
        + "@example.com";
    String createBody = """
        {"firstName":"Log","lastName":"Tester","email":"%s","birthDate":"1970-01-01"}
        """.formatted(email);
    String updateBody = """
        {"firstName":"Updated","lastName":"Tester","email":"%s","birthDate":"1970-01-01"}
        """.formatted(email);
    String adminAuth = basicAuth(ADMIN_USERNAME, ADMIN_PASSWORD);

    mockMvc.perform(post("/api/authors")
            .header(HttpHeaders.AUTHORIZATION, adminAuth)
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .contentType(MediaType.APPLICATION_JSON)
            .content(createBody))
        .andExpect(status().isCreated())
        .andExpect(header().exists("X-Request-ID"))
        .andExpect(jsonPath("$.id").isNumber());

    Author author = authorRepository.findByEmailIgnoreCase(email).orElseThrow();

    mockMvc.perform(put("/api/authors/{authorId}", author.getId())
            .header(HttpHeaders.AUTHORIZATION, adminAuth)
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .contentType(MediaType.APPLICATION_JSON)
            .content(updateBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.firstName").value("Updated"));

    mockMvc.perform(delete("/api/authors/{authorId}", author.getId())
            .header(HttpHeaders.AUTHORIZATION, adminAuth)
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
        .andExpect(status().isNoContent());

    List<String> messages = formattedMessages();
    assertTrue(containsEvent(messages, "Author created: authorId=" + author.getId()
        + " actor=testadmin"), messages.toString());
    assertTrue(containsEvent(messages, "Author updated: authorId=" + author.getId()
        + " actor=testadmin"), messages.toString());
    assertTrue(containsEvent(messages, "Author deleted: authorId=" + author.getId()
        + " actor=testadmin"), messages.toString());
    assertTrue(containsEvent(messages,
        "HTTP request completed: method=POST path=/api/authors status=201"), messages.toString());
    assertTrue(containsEvent(messages,
        "HTTP request completed: method=PUT path=/api/authors/" + author.getId() + " status=200"),
        messages.toString());
    assertTrue(containsEvent(messages,
        "HTTP request completed: method=DELETE path=/api/authors/" + author.getId()
            + " status=204"), messages.toString());

    assertNoSensitiveValues(messages, List.of(ADMIN_PASSWORD, adminAuth, email,
        "Authorization", "Basic "));
  }

  @Test
  void securityExceptionAndRegistrationFlowsLogWithoutSecrets() throws Exception {
    String wrongPassword = "WrongSecret-Password-123";
    String badAuth = basicAuth(ADMIN_USERNAME, wrongPassword);

    mockMvc.perform(get("/api/profile")
            .header(HttpHeaders.AUTHORIZATION, badAuth)
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("Invalid username or password"));

    mockMvc.perform(get("/api/books/987654")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("Book not found: 987654"));

    String tooLongPassword = "ValidationSecret98765".repeat(5);
    mockMvc.perform(post("/api/auth/register")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"username":"log-validation-user","password":"%s"}
                """.formatted(tooLongPassword)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors.password")
            .value("Password must be between 8 and 72 characters"));

    String username = "loguser" + UUID.randomUUID().toString().substring(0, 8);
    String registrationPassword = "RegisterSecret-98765";
    mockMvc.perform(post("/api/auth/register")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"username":"%s","password":"%s"}
                """.formatted(username, registrationPassword)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.username").value(username));

    String userAuth = basicAuth(username, registrationPassword);
    mockMvc.perform(put("/api/users/1/role")
            .header(HttpHeaders.AUTHORIZATION, userAuth)
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"role":"ADMIN"}
                """))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value("Access denied"));

    List<String> messages = formattedMessages();

    ILoggingEvent securityFailure = findEvent(messages, "Security event: authentication failed");
    assertEquals(Level.WARN, securityFailure.getLevel());
    assertTrue(securityFailure.getFormattedMessage().contains("status=401"));
    assertTrue(securityFailure.getFormattedMessage().contains("reason=bad_credentials"));

    ILoggingEvent exceptionWarning = findEvent(messages, "Request rejected: status=404");
    assertEquals(Level.WARN, exceptionWarning.getLevel());
    assertTrue(exceptionWarning.getFormattedMessage().contains("reason=error.book.not.found"));

    ILoggingEvent accessDenied = findEvent(messages, "Security event: access denied");
    assertEquals(Level.WARN, accessDenied.getLevel());
    assertTrue(accessDenied.getFormattedMessage().contains("principal=" + username));

    assertTrue(containsEvent(messages, "User registered: userId="), messages.toString());
    assertTrue(containsEvent(messages, "username=" + username), messages.toString());
    assertTrue(accessDenied.getFormattedMessage().contains("status=403"));
    assertTrue(accessDenied.getFormattedMessage().contains("path=/api/users/1/role"));
    assertTrue(accessDenied.getFormattedMessage().contains("reason=access_denied"));

    assertNoSensitiveValues(messages, List.of(ADMIN_PASSWORD, wrongPassword, badAuth,
        registrationPassword, tooLongPassword, userAuth, "Authorization", "Basic "));
  }

  @Test
  void unexpectedExceptionsAreLoggedAsErrorToTheSeparateErrorLog() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/books");
    ResponseEntity<ApiError> response = globalExceptionHandler.handleException(
        new IllegalStateException("unexpected internal failure"), request);

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(500, response.getBody().status());
    assertFalse(response.getBody().message().contains("unexpected internal failure"));

    ILoggingEvent errorEvent = findEvent(formattedMessages(), "Unexpected request failure");
    assertEquals(Level.ERROR, errorEvent.getLevel());
    assertNotNull(errorEvent.getThrowableProxy(), "5xx errors should include a stack trace in logs");

    String errorLog = Files.readString(
        Path.of(TEST_LOG_DIR, TEST_LOG_FILE + "-error.log"), StandardCharsets.UTF_8);
    assertTrue(errorLog.contains("Unexpected request failure"),
        "Separate error log should contain the ERROR event");
  }

  private List<String> formattedMessages() {
    List<String> messages = new ArrayList<>();
    for (ILoggingEvent event : appLogs.list) {
      messages.add(event.getFormattedMessage());
    }
    return messages;
  }

  private ILoggingEvent findEvent(List<String> messages, String expectedFragment) {
    Map<String, ILoggingEvent> eventsByMessage = new LinkedHashMap<>();
    for (ILoggingEvent event : appLogs.list) {
      eventsByMessage.put(event.getFormattedMessage(), event);
    }
    return eventsByMessage.entrySet().stream()
        .filter(entry -> entry.getKey().contains(expectedFragment))
        .map(Map.Entry::getValue)
        .findFirst()
        .orElseThrow(() -> new AssertionError(
            "Expected log containing '" + expectedFragment + "', got " + messages));
  }

  private boolean containsEvent(List<String> messages, String expectedFragment) {
    return messages.stream().anyMatch(message -> message.contains(expectedFragment));
  }

  private void assertNoSensitiveValues(List<String> messages, List<String> sensitiveValues) {
    for (String message : messages) {
      for (String sensitive : sensitiveValues) {
        assertFalse(message.contains(sensitive),
            "Log entry must not contain sensitive value '" + sensitive + "': " + message);
      }
    }
  }

  private String basicAuth(String username, String password) {
    String credentials = username + ":" + password;
    return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
  }
}
