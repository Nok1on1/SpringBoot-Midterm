package org.example.midtermproject.config;

import lombok.extern.slf4j.Slf4j;
import org.example.midtermproject.entity.AppUser;
import org.example.midtermproject.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class AdminUserSeeder implements CommandLineRunner {

  private final AppUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  @Value("${app.security.admin.username:admin}")
  private String adminUsername;

  @Value("${app.security.admin.password:admin123}")
  private String adminPassword;

  public AdminUserSeeder(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public void run(String... args) {
    if (userRepository.existsByUsernameIgnoreCase(adminUsername)) {
      log.debug("Admin user already exists: username={}", adminUsername);
      return;
    }

    AppUser admin = new AppUser();
    admin.setUsername(adminUsername);
    admin.setPassword(passwordEncoder.encode(adminPassword));
    admin.setRole(AppUser.Role.ADMIN);
    admin.setEnabled(true);

    AppUser saved = userRepository.save(admin);
    log.info("Admin user created: userId={} username={}", saved.getId(), saved.getUsername());
  }
}
