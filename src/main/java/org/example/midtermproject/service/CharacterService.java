package org.example.midtermproject.service;

import org.example.midtermproject.dto.request.CharacterRequest;
import org.example.midtermproject.dto.response.CharacterResponse;
import org.example.midtermproject.entity.Book;
import org.example.midtermproject.entity.Character;
import org.example.midtermproject.exception.BadRequestException;
import org.example.midtermproject.exception.ResourceNotFoundException;
import org.example.midtermproject.repository.BookRepository;
import org.example.midtermproject.repository.CharacterRepository;
import org.example.midtermproject.util.LogContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CharacterService {

  private static final Logger log = LoggerFactory.getLogger(CharacterService.class);

  private final CharacterRepository characterRepository;
  private final BookRepository bookRepository;

  public CharacterService(CharacterRepository characterRepository,
      BookRepository bookRepository) {
    this.characterRepository = characterRepository;
    this.bookRepository = bookRepository;
  }

  @Transactional
  public CharacterResponse createCharacter(Long bookId, CharacterRequest characterRequest) {
    Book book = bookRepository.findById(bookId)
        .orElseThrow(() -> new ResourceNotFoundException("error.book.not.found", bookId));
    String name = characterRequest.name().trim();

    if (characterRepository.existsByBookIdAndNameIgnoreCase(bookId, name)) {
      throw new BadRequestException("error.character.duplicate", name);
    }

    Character character = new Character();
    character.setName(name);
    character.setRole(characterRequest.role());
    character.setBook(book);

    Character saved = characterRepository.save(character);
    log.info("Character created: characterId={} bookId={} actor={}", saved.getId(), bookId,
        LogContext.currentPrincipal());
    return CharacterResponse.from(saved);
  }

  @Transactional
  public CharacterResponse updateCharacter(Long characterId, CharacterRequest characterRequest) {
    Character character = findCharacter(characterId);
    String newName = characterRequest.name().trim();

    if (!character.getName().equalsIgnoreCase(newName)
        && characterRepository.existsByBookIdAndNameIgnoreCase(character.getBook().getId(),
        newName)) {
      throw new BadRequestException("error.character.duplicate", newName);
    }

    character.setName(newName);
    character.setRole(characterRequest.role());
    Character saved = characterRepository.save(character);
    log.info("Character updated: characterId={} bookId={} actor={}", saved.getId(),
        saved.getBook().getId(), LogContext.currentPrincipal());
    return CharacterResponse.from(saved);
  }

  @Transactional
  public void deleteCharacter(Long characterId) {
    Character character = findCharacter(characterId);
    characterRepository.delete(character);
    log.info("Character deleted: characterId={} actor={}", characterId,
        LogContext.currentPrincipal());
  }

  @Transactional(readOnly = true)
  public CharacterResponse getCharacter(Long characterId) {
    Character character = findCharacter(characterId);
    log.debug("Character retrieved: characterId={} actor={}", characterId,
        LogContext.currentPrincipal());
    return CharacterResponse.from(character);
  }

  @Transactional(readOnly = true)
  public Page<CharacterResponse> getCharactersByBook(Long bookId, Character.Role role,
      Pageable pageable) {
    if (!bookRepository.existsById(bookId)) {
      throw new ResourceNotFoundException("error.book.not.found", bookId);
    }

    Page<Character> characters = role == null
        ? characterRepository.findByBookId(bookId, pageable)
        : characterRepository.findByBookIdAndRole(bookId, role, pageable);

    log.debug("Characters listed: bookId={} role={} count={} actor={}", bookId, role,
        characters.getNumberOfElements(), LogContext.currentPrincipal());
    return characters.map(CharacterResponse::from);
  }

  private Character findCharacter(Long characterId) {
    return characterRepository.findById(characterId)
        .orElseThrow(() -> new ResourceNotFoundException("error.character.not.found",
            characterId));
  }
}
