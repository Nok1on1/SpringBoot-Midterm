package org.example.midtermproject.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;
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
  @SecurityRequirement(name = "basicAuth")
  @Operation(summary = "Create a book", description = "Creates a new book. Requires authentication.")
  public BookResponse createBook(@Valid @RequestBody BookRequest bookRequest) {
    return bookService.createBook(bookRequest);
  }

  @GetMapping
  @Operation(summary = "List books", description = "Returns a paginated list of books.")
  public PageResponse<SearchBookResponse> getBooks(
      @Valid @ModelAttribute PaginationRequest pagination) {
    Pageable pageable = PAGEABLE.of(pagination);
    return PageResponse.from(bookService.getBooks(pageable));
  }

  @PostMapping("/advanced-search")
  @SecurityRequirement(name = "basicAuth")
  @Operation(summary = "Search books",
      description = "Advanced book search with optional filters. Requires authentication.")
  public List<SearchBookResponse> advancedSearch(
      @Valid @RequestBody SearchBookRequest searchBookRequest) {
    return bookService.searchBooks(searchBookRequest);
  }

  @GetMapping("/{bookId}")
  @Operation(summary = "Get a book by id", description = "Returns a single book.")
  public BookResponse getBook(@PathVariable @Positive Long bookId) {
    return bookService.getBook(bookId);
  }

  @PutMapping("/{bookId}")
  @SecurityRequirement(name = "basicAuth")
  @Operation(summary = "Update a book", description = "Replaces an existing book. Requires authentication.")
  public BookResponse updateBook(@PathVariable @Positive Long bookId,
      @Valid @RequestBody BookRequest bookRequest) {
    return bookService.updateBook(bookId, bookRequest);
  }

  @DeleteMapping("/{bookId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @SecurityRequirement(name = "basicAuth")
  @Operation(summary = "Delete a book", description = "Deletes an existing book. Requires authentication.")
  public void deleteBook(@PathVariable @Positive Long bookId) {
    bookService.deleteBook(bookId);
  }

  @PostMapping(path = "/{bookId}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @SecurityRequirement(name = "basicAuth")
  @Operation(summary = "Upload a book cover",
      description = "Uploads a cover image as multipart/form-data. Requires authentication.")
  public Map<String, String> uploadCoverImage(@PathVariable @Positive Long bookId,
      @RequestParam("image") MultipartFile image) {
    String imagePath = bookService.uploadBookCoverImage(bookId, image);
    return Map.of("coverImagePath", imagePath);
  }

  @GetMapping("/{bookId}/cover")
  @Operation(summary = "Get a book cover", description = "Returns the stored cover image.")
  public ResponseEntity<Resource> getCoverImage(@PathVariable @Positive Long bookId) {
    Resource resource = bookService.loadCoverImage(bookId);
    MediaType mediaType = MediaTypeFactory.getMediaType(resource)
        .orElse(MediaType.APPLICATION_OCTET_STREAM);
    return ResponseEntity.ok().contentType(mediaType).body(resource);
  }
}
