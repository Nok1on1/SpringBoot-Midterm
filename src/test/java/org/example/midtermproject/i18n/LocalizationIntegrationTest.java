package org.example.midtermproject.i18n;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.example.midtermproject.entity.AppUser;
import org.example.midtermproject.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LocalizationIntegrationTest {

  private static final String ADMIN_USERNAME = "testadmin";
  private static final String ADMIN_PASSWORD = "test-admin-password";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private AppUserRepository userRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Test
  void validationErrorsAreLocalizedInEnglishAndGeorgian() throws Exception {
    String invalidAuthor = """
        {"firstName":"","lastName":"","email":"not-an-email","birthDate":"2999-01-01"}
        """;

    mockMvc.perform(post("/api/authors")
            .header(HttpHeaders.AUTHORIZATION, basicAuth(ADMIN_USERNAME, ADMIN_PASSWORD))
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .contentType(MediaType.APPLICATION_JSON)
            .content(invalidAuthor))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("Validation failed"))
        .andExpect(jsonPath("$.fieldErrors.firstName").value("First name is required"))
        .andExpect(jsonPath("$.fieldErrors.lastName").value("Last name is required"))
        .andExpect(jsonPath("$.fieldErrors.email").value("Email must be valid"))
        .andExpect(jsonPath("$.fieldErrors.birthDate").value("Birth date must be in the past"));

    mockMvc.perform(post("/api/authors")
            .header(HttpHeaders.AUTHORIZATION, basicAuth(ADMIN_USERNAME, ADMIN_PASSWORD))
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka")
            .contentType(MediaType.APPLICATION_JSON)
            .content(invalidAuthor))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("ვალიდაცია ვერ გაიარა"))
        .andExpect(jsonPath("$.fieldErrors.firstName").value("სახელის მითითება სავალდებულოა"))
        .andExpect(jsonPath("$.fieldErrors.lastName").value("გვარის მითითება სავალდებულოა"))
        .andExpect(jsonPath("$.fieldErrors.email").value("ელფოსტის ფორმატი არასწორია"))
        .andExpect(jsonPath("$.fieldErrors.birthDate").value("დაბადების თარიღი უნდა იყოს წარსულში"));
  }

  @Test
  void georgianIsDefaultAndFallbackLanguage() throws Exception {
    mockMvc.perform(get("/api/books/999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("წიგნი ვერ მოიძებნა: 999999"));

    mockMvc.perform(get("/api/books/999999")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("წიგნი ვერ მოიძებნა: 999999"));

    mockMvc.perform(get("/api/books/999999")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "de-DE"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("წიგნი ვერ მოიძებნა: 999999"));
  }

  @Test
  void regionalEnglishAndGeorgianHeadersAreMatchedByLanguage() throws Exception {
    mockMvc.perform(get("/api/books/999999")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en-US,en;q=0.9,ka;q=0.8"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("Book not found: 999999"))
        .andExpect(header().string("Vary", org.hamcrest.Matchers.containsString("Accept-Language")));

    mockMvc.perform(get("/api/books/999999")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka-GE,ka;q=0.9,en;q=0.8"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("წიგნი ვერ მოიძებნა: 999999"));
  }

  @Test
  void businessAndRequestErrorsAreLocalized() throws Exception {
    mockMvc.perform(get("/api/books")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .param("sortBy", "unknown"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value(
            org.hamcrest.Matchers.startsWith("Invalid sort property unknown.")));

    mockMvc.perform(get("/api/books")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka")
            .param("sortBy", "unknown"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value(
            org.hamcrest.Matchers.startsWith("სორტირების თვისება unknown")));

    mockMvc.perform(post("/api/auth/register")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"username":"testadmin","password":"SomePassword123!"}
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Username is already taken: testadmin"));

    mockMvc.perform(post("/api/auth/register")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"username":"testadmin","password":"SomePassword123!"}
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value(
            "მომხმარებლის სახელი უკვე დაკავებულია: testadmin"));
  }

  @Test
  void methodValidationErrorsAreLocalized() throws Exception {
    mockMvc.perform(get("/api/books/0")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Validation failed"))
        .andExpect(jsonPath("$.fieldErrors.bookId").value("ID must be positive"));

    mockMvc.perform(get("/api/books/0")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("ვალიდაცია ვერ გაიარა"))
        .andExpect(jsonPath("$.fieldErrors.bookId").value("ID უნდა იყოს დადებითი"));
  }

  @Test
  void securityErrorsAreLocalized() throws Exception {
    mockMvc.perform(get("/api/profile")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("Authentication is required"));

    mockMvc.perform(get("/api/profile")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("საჭიროა ავტორიზაცია"));

    mockMvc.perform(get("/api/profile")
            .header(HttpHeaders.AUTHORIZATION, basicAuth(ADMIN_USERNAME, "wrong-password"))
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("Invalid username or password"));

    mockMvc.perform(get("/api/profile")
            .header(HttpHeaders.AUTHORIZATION, basicAuth(ADMIN_USERNAME, "wrong-password"))
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("მომხმარებლის სახელი ან პაროლი არასწორია"));

    String username = "viewer" + UUID.randomUUID().toString().substring(0, 8);
    String password = "ViewerPass123!";
    AppUser user = new AppUser();
    user.setUsername(username);
    user.setPassword(passwordEncoder.encode(password));
    user.setRole(AppUser.Role.USER);
    user.setEnabled(true);
    userRepository.save(user);

    String roleBody = """
        {"role":"ADMIN"}
        """;
    mockMvc.perform(put("/api/users/1/role")
            .header(HttpHeaders.AUTHORIZATION, basicAuth(username, password))
            .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
            .contentType(MediaType.APPLICATION_JSON)
            .content(roleBody))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value("Access denied"));

    mockMvc.perform(put("/api/users/1/role")
            .header(HttpHeaders.AUTHORIZATION, basicAuth(username, password))
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka")
            .contentType(MediaType.APPLICATION_JSON)
            .content(roleBody))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value("წვდომა აკრძალულია"));
  }

  @Test
  void georgianResponseIsUtf8() throws Exception {
    String body = mockMvc.perform(get("/api/books/999999")
            .header(HttpHeaders.ACCEPT_LANGUAGE, "ka"))
        .andExpect(status().isNotFound())
        .andReturn()
        .getResponse()
        .getContentAsString(StandardCharsets.UTF_8);

    org.junit.jupiter.api.Assertions.assertTrue(body.contains("წიგნი ვერ მოიძებნა: 999999"));
  }

  private String basicAuth(String username, String password) {
    String credentials = username + ":" + password;
    return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
  }
}
