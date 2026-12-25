package org.example.midtermproject.service;

import org.example.midtermproject.dto.request.RegisterRequest;
import org.example.midtermproject.dto.response.UserResponse;
import org.example.midtermproject.entity.AppUser;
import org.example.midtermproject.exception.BadRequestException;
import org.example.midtermproject.exception.ResourceNotFoundException;
import org.example.midtermproject.repository.AppUserRepository;
import org.example.midtermproject.util.LogContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppUserService {

  private static final Logger log = LoggerFactory.getLogger(AppUserService.class);

  private final AppUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public AppUserService(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Transactional
  public UserResponse register(RegisterRequest registerRequest) {
    String username = registerRequest.username().trim();
    if (userRepository.existsByUsernameIgnoreCase(username)) {
      throw new BadRequestException("error.username.taken", username);
    }

    AppUser user = new AppUser();
    user.setUsername(username);
    user.setPassword(passwordEncoder.encode(registerRequest.password()));
    user.setRole(AppUser.Role.USER);
    user.setEnabled(true);

    AppUser saved = userRepository.save(user);
    // Password and password hash are deliberately excluded from logs and responses.
    log.info("User registered: userId={} username={}", saved.getId(), saved.getUsername());
    return UserResponse.from(saved);
  }

  @Transactional(readOnly = true)
  public UserResponse getProfile(String username) {
    AppUser user = userRepository.findByUsernameIgnoreCase(username)
        .orElseThrow(() -> new ResourceNotFoundException("error.user.not.found", username));
    log.debug("User profile retrieved: userId={} actor={}", user.getId(),
        LogContext.currentPrincipal());
    return UserResponse.from(user);
  }

  @Transactional
  public UserResponse changeRole(Long userId, AppUser.Role role, String currentUsername) {
    AppUser user = userRepository.findById(userId)
        .orElseThrow(() -> new ResourceNotFoundException("error.user.not.found", userId));

    if (user.getUsername().equalsIgnoreCase(currentUsername) && role != AppUser.Role.ADMIN) {
      throw new BadRequestException("error.user.cannot.demote.self");
    }

    AppUser.Role oldRole = user.getRole();
    user.setRole(role);
    AppUser saved = userRepository.save(user);
    log.info("User role changed: userId={} oldRole={} newRole={} actor={}", saved.getId(), oldRole,
        saved.getRole(), LogContext.safe(currentUsername, 50));
    return UserResponse.from(saved);
  }
}
