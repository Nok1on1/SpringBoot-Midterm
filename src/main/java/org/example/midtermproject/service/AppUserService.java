package org.example.midtermproject.service;

import java.util.NoSuchElementException;
import org.example.midtermproject.dto.request.RegisterRequest;
import org.example.midtermproject.dto.response.UserResponse;
import org.example.midtermproject.entity.AppUser;
import org.example.midtermproject.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppUserService {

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
      throw new IllegalArgumentException("Username is already taken: " + username);
    }

    AppUser user = new AppUser();
    user.setUsername(username);
    user.setPassword(passwordEncoder.encode(registerRequest.password()));
    user.setRole(AppUser.Role.USER);
    user.setEnabled(true);

    return UserResponse.from(userRepository.save(user));
  }

  @Transactional(readOnly = true)
  public UserResponse getProfile(String username) {
    return UserResponse.from(userRepository.findByUsernameIgnoreCase(username)
        .orElseThrow(() -> new NoSuchElementException("User not found: " + username)));
  }

  @Transactional
  public UserResponse changeRole(Long userId, AppUser.Role role, String currentUsername) {
    AppUser user = userRepository.findById(userId)
        .orElseThrow(() -> new NoSuchElementException("User not found: " + userId));

    if (user.getUsername().equalsIgnoreCase(currentUsername) && role != AppUser.Role.ADMIN) {
      throw new IllegalArgumentException("Administrators cannot demote themselves");
    }

    user.setRole(role);
    return UserResponse.from(userRepository.save(user));
  }
}
