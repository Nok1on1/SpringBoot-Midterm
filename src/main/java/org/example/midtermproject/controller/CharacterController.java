package org.example.midtermproject.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.example.midtermproject.config.OpenApiConfig;
import org.example.midtermproject.dto.request.CharacterRequest;
import org.example.midtermproject.dto.request.PaginationRequest;
import org.example.midtermproject.dto.response.CharacterResponse;
import org.example.midtermproject.dto.response.PageResponse;
import org.example.midtermproject.entity.Character;
import org.example.midtermproject.service.CharacterService;
import org.example.midtermproject.util.PageableUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Characters", description = "Character management for books")
@RestController
@RequestMapping("/api")
@Validated
public class CharacterController {

  private static final PageableUtils PAGEABLE = new PageableUtils(Character.class);

  private final CharacterService characterService;

  public CharacterController(CharacterService characterService) {
    this.characterService = characterService;
  }

  @PostMapping("/books/{bookId}/character")
  @ResponseStatus(HttpStatus.CREATED)
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Create a character",
      description = "Creates a character for the given book. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Character created"),
      @ApiResponse(responseCode = "400", description = "Validation failed or duplicate character name"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Book not found")
  })
  public CharacterResponse createCharacter(@PathVariable @Positive(message = "{validation.id.positive}") Long bookId,
      @Valid @RequestBody CharacterRequest characterRequest) {
    return characterService.createCharacter(bookId, characterRequest);
  }

  @GetMapping("/books/{bookId}/characters")
  @Operation(summary = "List a book's characters",
      description = "Returns the characters of the given book, optionally filtered by role.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Paginated list of characters"),
      @ApiResponse(responseCode = "400", description = "Invalid book id, role or pagination parameters"),
      @ApiResponse(responseCode = "404", description = "Book not found")
  })
  public PageResponse<CharacterResponse> getCharacters(
      @PathVariable @Positive(message = "{validation.id.positive}") Long bookId,
      @RequestParam(required = false) Character.Role role,
      @Valid @ModelAttribute PaginationRequest pagination) {
    Pageable pageable = PAGEABLE.of(pagination);
    return PageResponse.from(characterService.getCharactersByBook(bookId, role, pageable));
  }

  @GetMapping("/characters/{characterId}")
  @Operation(summary = "Get a character by id", description = "Returns a single character.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Character found"),
      @ApiResponse(responseCode = "400", description = "Invalid character id"),
      @ApiResponse(responseCode = "404", description = "Character not found")
  })
  public CharacterResponse getCharacter(@PathVariable @Positive(message = "{validation.id.positive}") Long characterId) {
    return characterService.getCharacter(characterId);
  }

  @PutMapping("/characters/{characterId}")
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Update a character",
      description = "Replaces an existing character. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Character updated"),
      @ApiResponse(responseCode = "400", description = "Validation failed or duplicate character name"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Character not found")
  })
  public CharacterResponse updateCharacter(@PathVariable @Positive(message = "{validation.id.positive}") Long characterId,
      @Valid @RequestBody CharacterRequest characterRequest) {
    return characterService.updateCharacter(characterId, characterRequest);
  }

  @DeleteMapping("/characters/{characterId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Delete a character",
      description = "Deletes an existing character. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Character deleted"),
      @ApiResponse(responseCode = "400", description = "Invalid character id"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Character not found")
  })
  public void deleteCharacter(@PathVariable @Positive(message = "{validation.id.positive}") Long characterId) {
    characterService.deleteCharacter(characterId);
  }
}
