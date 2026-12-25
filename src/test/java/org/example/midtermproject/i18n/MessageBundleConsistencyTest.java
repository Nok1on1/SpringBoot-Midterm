package org.example.midtermproject.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class MessageBundleConsistencyTest {

  @Test
  void allLanguageBundlesContainTheSameKeysAndNoBlankValues() throws IOException {
    Properties fallback = load("messages.properties");
    Properties georgian = load("messages_ka.properties");
    Properties english = load("messages_en.properties");

    assertFalse(georgian.isEmpty());

    Set<String> expectedKeys = georgian.stringPropertyNames();
    assertEquals(expectedKeys, fallback.stringPropertyNames());
    assertEquals(expectedKeys, english.stringPropertyNames(), "English bundle keys must match Georgian");

    for (String key : expectedKeys) {
      assertFalse(georgian.getProperty(key).isBlank(), "Blank Georgian message: " + key);
      assertFalse(english.getProperty(key).isBlank(), "Blank English message: " + key);
    }
  }

  @Test
  void georgianBundleContainsGeorgianText() throws IOException {
    Properties georgian = load("messages_ka.properties");
    String message = georgian.getProperty("error.unauthorized");

    assertTrue(message.codePoints().anyMatch(codePoint -> codePoint >= 0x10D0 && codePoint <= 0x10FF),
        "Georgian message should contain Georgian letters");
  }

  private Properties load(String resourceName) throws IOException {
    Properties properties = new Properties();
    try (Reader reader = new InputStreamReader(
        new ClassPathResource(resourceName).getInputStream(), StandardCharsets.UTF_8)) {
      properties.load(reader);
    }
    return properties;
  }
}
