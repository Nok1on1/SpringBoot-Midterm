package org.example.midtermproject.service;

import jakarta.persistence.criteria.Predicate;
import jakarta.validation.constraints.Positive;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.example.midtermproject.dto.request.AuthorRequest;
import org.example.midtermproject.dto.request.SearchAuthorRequest;
import org.example.midtermproject.dto.response.AuthorResponse;
import org.example.midtermproject.entity.Author;
import org.example.midtermproject.entity.Book;
import org.example.midtermproject.exception.BadRequestException;
import org.example.midtermproject.exception.ResourceNotFoundException;
import org.example.midtermproject.repository.AuthorRepository;
import org.example.midtermproject.repository.BookRepository;
import org.example.midtermproject.util.LogContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthorService {

  private static final Logger log = LoggerFactory.getLogger(AuthorService.class);

  private final AuthorRepository authorRepository;
  private final BookRepository bookRepository;

  public AuthorService(AuthorRepository authorRepository, BookRepository bookRepository) {
    this.authorRepository = authorRepository;
    this.bookRepository = bookRepository;
  }

  @Transactional
  public AuthorResponse createAuthor(AuthorRequest authorRequest) {
    ensureEmailAvailable(authorRequest.email(), null);

    Author author = new Author();
    author.from(authorRequest);
    Author saved = authorRepository.save(author);
    log.info("Author created: authorId={} actor={}", saved.getId(), LogContext.currentPrincipal());
    return AuthorResponse.from(saved);
  }

  @Transactional
  public AuthorResponse updateAuthor(Long authorId, AuthorRequest authorRequest) {
    Author author = findAuthorWithBooks(authorId);
    ensureEmailAvailable(authorRequest.email(), authorId);

    author.from(authorRequest);
    Author saved = authorRepository.save(author);
    log.info("Author updated: authorId={} actor={}", saved.getId(), LogContext.currentPrincipal());
    return AuthorResponse.from(saved);
  }

  @Transactional
  public void deleteAuthor(Long authorId) {
    Author author = findAuthorWithBooks(authorId);

    for (Book book : author.getBooks()) {
      book.getAuthors().remove(author);
    }
    author.getBooks().clear();

    authorRepository.delete(author);
    log.info("Author deleted: authorId={} actor={}", authorId, LogContext.currentPrincipal());
  }

  @Transactional(readOnly = true)
  public Page<AuthorResponse> getAuthors(Pageable pageable) {
    Page<AuthorResponse> authors = authorRepository.findAll(pageable).map(AuthorResponse::from);
    log.debug("Authors listed: page={} size={} count={} actor={}", pageable.getPageNumber(),
        pageable.getPageSize(), authors.getNumberOfElements(), LogContext.currentPrincipal());
    return authors;
  }

  @Transactional(readOnly = true)
  public Page<AuthorResponse> getAuthors(SearchAuthorRequest searchAuthorRequest,
      Pageable pageable) {
    Specification<Author> spec = (root, query, criteriaBuilder) -> {
      List<Predicate> predicates = new ArrayList<>();
      if (searchAuthorRequest.firstName() != null && !searchAuthorRequest.firstName().isBlank()) {
        predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("firstName")),
            "%" + searchAuthorRequest.firstName().trim().toLowerCase() + "%"));
      }
      if (searchAuthorRequest.lastName() != null && !searchAuthorRequest.lastName().isBlank()) {
        predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("lastName")),
            "%" + searchAuthorRequest.lastName().trim().toLowerCase() + "%"));
      }
      if (searchAuthorRequest.email() != null && !searchAuthorRequest.email().isBlank()) {
        predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("email")),
            "%" + searchAuthorRequest.email().trim().toLowerCase() + "%"));
      }
      if (searchAuthorRequest.birthDate() != null) {
        predicates.add(criteriaBuilder.equal(root.get("birthDate"),
            searchAuthorRequest.birthDate()));
      }

      query.distinct(true);
      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
    Page<AuthorResponse> authors = authorRepository.findAll(spec, pageable)
        .map(AuthorResponse::from);
    log.debug("Author search completed: resultCount={} actor={}", authors.getNumberOfElements(),
        LogContext.currentPrincipal());
    return authors;
  }

  @Transactional(readOnly = true)
  public AuthorResponse getAuthor(Long authorId) {
    Author author = authorRepository.findById(authorId)
        .orElseThrow(() -> new ResourceNotFoundException("error.author.not.found", authorId));
    log.debug("Author retrieved: authorId={} actor={}", authorId, LogContext.currentPrincipal());
    return AuthorResponse.from(author);
  }

  @Transactional(readOnly = true)
  public List<Author> findAllById(Collection<Long> authorIds) {
    List<Author> foundAuthors = authorRepository.findAllById(authorIds);
    if (foundAuthors.size() != authorIds.size()) {
      throw new ResourceNotFoundException("error.authors.not.found");
    }
    return foundAuthors;
  }

  private Author findAuthorWithBooks(Long authorId) {
    return authorRepository.findByIdWithBook(authorId)
        .orElseThrow(() -> new ResourceNotFoundException("error.author.not.found", authorId));
  }

  private void ensureEmailAvailable(String email, Long currentAuthorId) {
    authorRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
      if (currentAuthorId == null || existing.getId() != currentAuthorId) {
        throw new BadRequestException("error.email.in.use", email);
      }
    });
  }

  @Transactional
  public void addBookToAuthor(@Positive Long authorId, @Positive Long bookId) {
    Author author = authorRepository.findById(authorId)
        .orElseThrow(() -> new ResourceNotFoundException("error.author.not.found", authorId));
    Book book = bookRepository.findByIdWithAuthors(bookId)
        .orElseThrow(() -> new ResourceNotFoundException("error.book.not.found", bookId));

    boolean alreadyLinked = book.getAuthors().stream()
        .anyMatch(existingAuthor -> existingAuthor.getId() == authorId);
    if (!alreadyLinked) {
      book.getAuthors().add(author);
      log.info("Book associated with author: authorId={} bookId={} actor={}", authorId, bookId,
          LogContext.currentPrincipal());
    } else {
      log.debug("Book already associated with author: authorId={} bookId={}", authorId, bookId);
    }
  }
}
