package org.example.midtermproject.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;
import org.example.midtermproject.config.OpenApiConfig;
import org.example.midtermproject.dto.request.BookRequest;
import org.example.midtermproject.dto.request.PaginationRequest;
import org.example.midtermproject.dto.request.SearchBookRequest;
import org.example.midtermproject.dto.response.BookResponse;
import org.example.midtermproject.dto.response.PageResponse;
import org.example.midtermproject.dto.response.SearchBookResponse;
import org.example.midtermproject.entity.Book;
import org.example.midtermproject.service.BookService;
import org.example.midtermproject.util.PageableUtils;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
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
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Books", description = "Book CRUD, advanced search and cover images")
@RestController
@RequestMapping("/api/books")
@Validated
public class BookController {

  private static final PageableUtils PAGEABLE = new PageableUtils(Book.class);

  private final BookService bookService;

  public BookController(BookService bookService) {
    this.bookService = bookService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Create a book", description = "Creates a new book. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "201", description = "Book created"),
      @ApiResponse(responseCode = "400", description = "Validation failed"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "One or more authors not found")
  })
  public BookResponse createBook(@Valid @RequestBody BookRequest bookRequest) {
    return bookService.createBook(bookRequest);
  }

  @GetMapping
  @Operation(summary = "List books", description = "Returns a paginated list of books.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Paginated list of books"),
      @ApiResponse(responseCode = "400", description = "Invalid pagination or sort parameters")
  })
  public PageResponse<SearchBookResponse> getBooks(
      @Valid @ModelAttribute PaginationRequest pagination) {
    Pageable pageable = PAGEABLE.of(pagination);
    return PageResponse.from(bookService.getBooks(pageable));
  }

  @PostMapping("/advanced-search")
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Search books",
      description = "Advanced book search with optional filters. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Matching books"),
      @ApiResponse(responseCode = "400", description = "Validation failed"),
      @ApiResponse(responseCode = "401", description = "Authentication is required")
  })
  public List<SearchBookResponse> advancedSearch(
      @Valid @RequestBody SearchBookRequest searchBookRequest) {
    return bookService.searchBooks(searchBookRequest);
  }

  @GetMapping("/{bookId}")
  @Operation(summary = "Get a book by id", description = "Returns a single book.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Book found"),
      @ApiResponse(responseCode = "400", description = "Invalid book id"),
      @ApiResponse(responseCode = "404", description = "Book not found")
  })
  public BookResponse getBook(@PathVariable @Positive(message = "{validation.id.positive}") Long bookId) {
    return bookService.getBook(bookId);
  }

  @PutMapping("/{bookId}")
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Update a book", description = "Replaces an existing book. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Book updated"),
      @ApiResponse(responseCode = "400", description = "Validation failed"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Book or author not found")
  })
  public BookResponse updateBook(@PathVariable @Positive(message = "{validation.id.positive}") Long bookId,
      @Valid @RequestBody BookRequest bookRequest) {
    return bookService.updateBook(bookId, bookRequest);
  }

  @DeleteMapping("/{bookId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Delete a book", description = "Deletes an existing book. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "204", description = "Book deleted"),
      @ApiResponse(responseCode = "400", description = "Invalid book id"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Book not found")
  })
  public void deleteBook(@PathVariable @Positive(message = "{validation.id.positive}") Long bookId) {
    bookService.deleteBook(bookId);
  }

  @PostMapping(path = "/{bookId}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH_SCHEME)
  @Operation(summary = "Upload a book cover",
      description = "Uploads a cover image as multipart/form-data. Requires authentication.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Cover uploaded"),
      @ApiResponse(responseCode = "400", description = "Invalid image or book id"),
      @ApiResponse(responseCode = "401", description = "Authentication is required"),
      @ApiResponse(responseCode = "404", description = "Book not found"),
      @ApiResponse(responseCode = "413", description = "Uploaded file is too large")
  })
  public Map<String, String> uploadCoverImage(@PathVariable @Positive(message = "{validation.id.positive}") Long bookId,
      @RequestParam("image") MultipartFile image) {
    String imagePath = bookService.uploadBookCoverImage(bookId, image);
    return Map.of("coverImagePath", imagePath);
  }

  @GetMapping("/{bookId}/cover")
  @Operation(summary = "Get a book cover", description = "Returns the stored cover image.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Cover image"),
      @ApiResponse(responseCode = "400", description = "Invalid book id"),
      @ApiResponse(responseCode = "404", description = "Book or cover image not found")
  })
  public ResponseEntity<Resource> getCoverImage(@PathVariable @Positive(message = "{validation.id.positive}") Long bookId) {
    Resource resource = bookService.loadCoverImage(bookId);
    MediaType mediaType = MediaTypeFactory.getMediaType(resource)
        .orElse(MediaType.APPLICATION_OCTET_STREAM);
    return ResponseEntity.ok().contentType(mediaType).body(resource);
  }
}
