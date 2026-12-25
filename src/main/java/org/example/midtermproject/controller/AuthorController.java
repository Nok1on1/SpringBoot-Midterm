package org.example.midtermproject.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.example.midtermproject.config.OpenApiConfig;
import org.example.midtermproject.dto.request.AuthorRequest;
import org.example.midtermproject.dto.request.PaginationRequest;
import org.example.midtermproject.dto.request.SearchAuthorRequest;
import org.example.midtermproject.dto.response.AuthorResponse;
import org.example.midtermproject.dto.response.PageResponse;
import org.example.midtermproject.dto.response.SearchBookResponse;
import org.example.midtermproject.entity.Author;
import org.example.midtermproject.entity.Book;
import org.example.midtermproject.service.AuthorService;
import org.example.midtermproject.service.BookService;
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

@Tag(name = "Authors", description = "Author CRUD, advanced search and book associations")
@RestController
@RequestMapping("/api/authors")
@Validated
public class AuthorController {

  private static final PageableUtils AUTHOR_PAGEABLE = new PageableUtils(Author.class);
  private static final PageableUtils BOOK_PAGEABLE = new PageableUtils(Book.class);

  private final AuthorService authorService;
  private final BookService bookService;

  public AuthorController(AuthorService authorService, BookService bookService) {
    this.authorService = authorService;
    this.bookService = bookService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Create an author",
      description = "Creates a new author. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Author created"),
      @ApiResponse(responseCode = "400", description = "Validation failed"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "409", description = "Email already exists")
  })
  public AuthorResponse createAuthor(@Valid @RequestBody AuthorRequest authorRequest) {
    return authorService.createAuthor(authorRequest);
  }

  @GetMapping
  @Operation(summary = "List authors", description = "Returns a paginated list of authors.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Paginated list of authors"),
      @ApiResponse(responseCode = "400", description = "Invalid pagination or sort parameters")
  })
  public PageResponse<AuthorResponse> getAuthors(
      @Valid @ModelAttribute PaginationRequest pagination) {
    Pageable pageable = AUTHOR_PAGEABLE.of(pagination);
    return PageResponse.from(authorService.getAuthors(pageable));
  }

  @PostMapping("/advanced-search")
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Search authors",
      description = "Advanced author search with optional filters. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Matching authors"),
      @ApiResponse(responseCode = "400", description = "Validation failed"),
      @ApiResponse(responseCode = "401", description = "Authentication is required")
  })
  public PageResponse<AuthorResponse> searchAuthors(
      @Valid @RequestBody SearchAuthorRequest searchAuthorRequest,
      @Valid @ModelAttribute PaginationRequest pagination) {
    Pageable pageable = AUTHOR_PAGEABLE.of(pagination);
    return PageResponse.from(authorService.getAuthors(searchAuthorRequest, pageable));
  }

  @GetMapping("/{authorId}")
  @Operation(summary = "Get an author by id", description = "Returns a single author.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Author found"),
      @ApiResponse(responseCode = "400", description = "Invalid author id"),
      @ApiResponse(responseCode = "404", description = "Author not found")
  })
  public AuthorResponse getAuthor(@PathVariable @Positive(message = "{validation.id.positive}") Long authorId) {
    return authorService.getAuthor(authorId);
  }

  @PutMapping("/{authorId}")
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Update an author",
      description = "Replaces an existing author. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Author updated"),
      @ApiResponse(responseCode = "400", description = "Validation failed"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Author not found"),
      @ApiResponse(responseCode = "409", description = "Email already exists")
  })
  public AuthorResponse updateAuthor(@PathVariable @Positive(message = "{validation.id.positive}") Long authorId,
      @Valid @RequestBody AuthorRequest authorRequest) {
    return authorService.updateAuthor(authorId, authorRequest);
  }

  @DeleteMapping("/{authorId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Delete an author",
      description = "Deletes an existing author. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Author deleted"),
      @ApiResponse(responseCode = "400", description = "Invalid author id"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Author not found")
  })
  public void deleteAuthor(@PathVariable @Positive(message = "{validation.id.positive}") Long authorId) {
    authorService.deleteAuthor(authorId);
  }

  @GetMapping("/{authorId}/books")
  @Operation(summary = "List an author's books",
      description = "Returns the books written by the given author.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Paginated list of books"),
      @ApiResponse(responseCode = "400", description = "Invalid author id or pagination parameters"),
      @ApiResponse(responseCode = "404", description = "Author not found")
  })
  public PageResponse<SearchBookResponse> getBooksByAuthor(
      @PathVariable @Positive(message = "{validation.id.positive}") Long authorId,
      @Valid @ModelAttribute PaginationRequest pagination) {
    Pageable pageable = BOOK_PAGEABLE.of(pagination);
    return PageResponse.from(bookService.getBooksByAuthor(authorId, pageable));
  }

  @PutMapping("/{authorId}/book")
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Add a book to an author",
      description = "Associates an existing book with an author. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Book associated with the author"),
      @ApiResponse(responseCode = "400", description = "Invalid author or book id"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Author or book not found")
  })
  public void addBookToAuthor(@PathVariable @Positive(message = "{validation.id.positive}") Long authorId,
      @RequestParam @Positive(message = "{validation.id.positive}") Long bookId) {
    authorService.addBookToAuthor(authorId, bookId);
  }
}
