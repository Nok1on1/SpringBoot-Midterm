package org.example.midtermproject.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.example.midtermproject.config.OpenApiConfig;
import org.example.midtermproject.dto.request.ChangeRoleRequest;
import org.example.midtermproject.dto.request.RegisterRequest;
import org.example.midtermproject.dto.response.UserResponse;
import org.example.midtermproject.service.AppUserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Validated
@Tag(name = "Users", description = "Registration, current user profile and role management")
public class UserController {

  private final AppUserService userService;

  public UserController(AppUserService userService) {
    this.userService = userService;
  }

  @PostMapping("/auth/register")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(summary = "Register a new user",
      description = "Creates a user with the USER role. This endpoint is public.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "User registered"),
      @ApiResponse(responseCode = "400", description = "Invalid input or username already taken")
  })
  public UserResponse register(@Valid @RequestBody RegisterRequest registerRequest) {
    return userService.register(registerRequest);
  }

  @GetMapping("/profile")
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Get the currently authenticated user",
      description = "Returns the profile of the user identified by the HTTP Basic credentials.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Authenticated user profile"),
      @ApiResponse(responseCode = "401", description = "Authentication is required")
  })
  public UserResponse getProfile(Authentication authentication) {
    return userService.getProfile(authentication.getName());
  }

  @PutMapping("/users/{userId}/role")
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Change a user's role (ADMIN only)",
      description = "Updates the role of an existing user. Requires the ADMIN role. "
          + "Administrators cannot demote themselves.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Role updated"),
      @ApiResponse(responseCode = "400", description = "Invalid role or self-demotion attempt"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "403", description = "Authenticated user is not an ADMIN"),
      @ApiResponse(responseCode = "404", description = "User not found")
  })
  public UserResponse changeRole(@PathVariable @Positive(message = "{validation.id.positive}") Long userId,
      @Valid @RequestBody ChangeRoleRequest changeRoleRequest, Authentication authentication) {
    return userService.changeRole(userId, changeRoleRequest.role(), authentication.getName());
  }
}
