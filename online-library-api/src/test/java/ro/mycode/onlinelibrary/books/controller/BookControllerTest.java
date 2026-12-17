package ro.mycode.onlinelibrary.books.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import ro.mycode.onlinelibrary.books.BookFixtures;
import ro.mycode.onlinelibrary.books.dto.BookRequest;
import ro.mycode.onlinelibrary.books.exceptions.BookAlreadyExistsException;
import ro.mycode.onlinelibrary.books.exceptions.BookNotFoundException;
import ro.mycode.onlinelibrary.books.service.BookCommandService;
import ro.mycode.onlinelibrary.books.service.BookQueryService;
import ro.mycode.onlinelibrary.system.GlobalExceptionHandler;

class BookControllerTest {

    private static final String VALID_BODY = """
            {"isbn": "9780000000001", "title": "Java Basics", "publishedYear": 2020, "totalCopies": 3}
            """;

    private final BookQueryService bookQueryService = mock(BookQueryService.class);
    private final BookCommandService bookCommandService = mock(BookCommandService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean(Clock.class, () -> Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC));
        context.refresh();
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setApplicationContext(context);
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new BookController(bookQueryService, bookCommandService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void findAllReturns200WithBooks() throws Exception {
        // Arrange
        when(bookQueryService.findAll())
                .thenReturn(List.of(BookFixtures.firstResponse(1L)));

        // Act + Assert
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].isbn").value(BookFixtures.FIRST))
                .andExpect(jsonPath("$[0].availableCopies").value(3));
    }

    @Test
    void findByIdReturns200WithBook() throws Exception {
        // Arrange
        when(bookQueryService.findById(1L)).thenReturn(BookFixtures.firstResponse(1L));

        // Act + Assert
        mockMvc.perform(get("/api/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Java Basics"))
                .andExpect(jsonPath("$.publishedYear").value(2020));
    }

    @Test
    void findByIdReturns404WhenBookIsMissing() throws Exception {
        // Arrange
        when(bookQueryService.findById(99L)).thenThrow(new BookNotFoundException(99L));

        // Act + Assert
        mockMvc.perform(get("/api/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book with id 99 was not found"));
    }

    @Test
    void findByIdReturns400WhenIdIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/books/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        verify(bookQueryService, never()).findById(anyLong());
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        // Arrange
        when(bookCommandService.create(any(BookRequest.class))).thenReturn(BookFixtures.firstResponse(7L));

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/books/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.isbn").value(BookFixtures.FIRST));
        verify(bookCommandService).create(BookFixtures.firstRequest());
    }

    @Test
    void createReturns409WhenIsbnIsTaken() throws Exception {
        // Arrange
        when(bookCommandService.create(any(BookRequest.class)))
                .thenThrow(new BookAlreadyExistsException(BookFixtures.FIRST));

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Book with ISBN '9780000000001' already exists"));
    }

    @Test
    void createReturns400WhenIsbnIsInvalid() throws Exception {
        // Arrange
        String body = """
                {"isbn": "123", "title": "Java Basics", "publishedYear": 2020, "totalCopies": 3}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isbn").value("must have exactly 13 digits"));
        verify(bookCommandService, never()).create(any());
    }

    @Test
    void createReturns400WhenPublishedYearIsInTheFuture() throws Exception {
        // Arrange
        String body = """
                {"isbn": "9780000000001", "title": "Java Basics", "publishedYear": 2027, "totalCopies": 3}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.publishedYear").exists());
        verify(bookCommandService, never()).create(any());
    }

    @Test
    void createReturns400WhenBodyIsEmpty() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isbn").exists())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.publishedYear").exists())
                .andExpect(jsonPath("$.errors.totalCopies").exists());
        verify(bookCommandService, never()).create(any());
    }

    @Test
    void createReturns400WhenTotalCopiesIsZero() throws Exception {
        // Arrange
        String body = """
                {"isbn": "9780000000001", "title": "Java Basics", "publishedYear": 2020, "totalCopies": 0}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.totalCopies").value("must be at least 1"));
        verify(bookCommandService, never()).create(any());
    }

    @Test
    void updateReturns200WithBook() throws Exception {
        // Arrange
        when(bookCommandService.update(anyLong(), any(BookRequest.class)))
                .thenReturn(BookFixtures.firstResponse(1L));

        // Act + Assert
        mockMvc.perform(put("/api/books/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Java Basics"));
        verify(bookCommandService).update(1L, BookFixtures.firstRequest());
    }

    @Test
    void updateReturns404WhenBookIsMissing() throws Exception {
        // Arrange
        when(bookCommandService.update(anyLong(), any(BookRequest.class)))
                .thenThrow(new BookNotFoundException(99L));

        // Act + Assert
        mockMvc.perform(put("/api/books/99").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book with id 99 was not found"));
    }

    @Test
    void updateReturns409WhenIsbnIsTaken() throws Exception {
        // Arrange
        when(bookCommandService.update(anyLong(), any(BookRequest.class)))
                .thenThrow(new BookAlreadyExistsException(BookFixtures.FIRST));

        // Act + Assert
        mockMvc.perform(put("/api/books/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Book with ISBN '9780000000001' already exists"));
    }

    @Test
    void updateReturns400WhenBodyIsInvalid() throws Exception {
        // Arrange
        String body = """
                {"isbn": "123", "title": "", "publishedYear": 1000, "totalCopies": 3}
                """;

        // Act + Assert
        mockMvc.perform(put("/api/books/1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isbn").exists())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.publishedYear").exists());
        verify(bookCommandService, never()).update(anyLong(), any());
    }

    @Test
    void updateReturns400WhenIdIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(put("/api/books/abc").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        verify(bookCommandService, never()).update(anyLong(), any());
    }

    @Test
    void deleteReturns204() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/books/1"))
                .andExpect(status().isNoContent());
        verify(bookCommandService).delete(1L);
    }

    @Test
    void deleteReturns404WhenBookIsMissing() throws Exception {
        // Arrange
        doThrow(new BookNotFoundException(99L)).when(bookCommandService).delete(99L);

        // Act + Assert
        mockMvc.perform(delete("/api/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Book with id 99 was not found"));
    }

    @Test
    void deleteReturns400WhenIdIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/books/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        verify(bookCommandService, never()).delete(anyLong());
    }
}
