package ro.mycode.onlinelibrary.books.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.mycode.onlinelibrary.books.BookFixtures;
import ro.mycode.onlinelibrary.books.dto.BookRequest;
import ro.mycode.onlinelibrary.books.dto.BookResponse;
import ro.mycode.onlinelibrary.books.exceptions.BookAlreadyExistsException;
import ro.mycode.onlinelibrary.books.exceptions.BookNotFoundException;
import ro.mycode.onlinelibrary.books.model.Book;
import ro.mycode.onlinelibrary.books.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class BookCommandServiceTest {

    @Mock
    private BookRepository bookRepository;

    private BookCommandService bookCommandService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(BookFixtures.CREATED_AT, ZoneOffset.UTC);
        bookCommandService = new BookCommandServiceImpl(bookRepository, clock);
    }

    @Test
    void createSavesBookWhenIsbnIsFree() {
        // Arrange
        when(bookRepository.existsByIsbn(BookFixtures.FIRST)).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenReturn(BookFixtures.first(1L));

        // Act
        BookResponse created = bookCommandService.create(BookFixtures.firstRequest());

        // Assert
        assertThat(created).isEqualTo(BookFixtures.firstResponse(1L));
    }

    @Test
    void createPassesRequestFieldsAndClockTimeToSavedEntity() {
        // Arrange
        BookRequest request = BookFixtures.firstRequest();
        when(bookRepository.existsByIsbn(BookFixtures.FIRST)).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenReturn(BookFixtures.first(1L));

        // Act
        bookCommandService.create(request);

        // Assert
        ArgumentCaptor<Book> saved = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(saved.capture());
        assertThat(saved.getValue().getIsbn()).isEqualTo(request.isbn());
        assertThat(saved.getValue().getTitle()).isEqualTo(request.title());
        assertThat(saved.getValue().getPublishedYear()).isEqualTo(request.publishedYear());
        assertThat(saved.getValue().getTotalCopies()).isEqualTo(request.totalCopies());
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(BookFixtures.CREATED_AT);
    }

    @Test
    void createThrowsWhenIsbnIsTaken() {
        // Arrange
        when(bookRepository.existsByIsbn(BookFixtures.FIRST)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> bookCommandService.create(BookFixtures.firstRequest()))
                .isInstanceOf(BookAlreadyExistsException.class)
                .hasMessage("Book with ISBN '" + BookFixtures.FIRST + "' already exists");
        verify(bookRepository, never()).save(any(Book.class));
    }

    @Test
    void updateCopiesRequestFieldsOntoExistingBook() {
        // Arrange
        BookRequest request = BookFixtures.changedRequest();
        when(bookRepository.findById(1L)).thenReturn(Optional.of(BookFixtures.first(1L)));
        when(bookRepository.existsByIsbnAndIdNot(BookFixtures.CHANGED, 1L)).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        BookResponse response = bookCommandService.update(1L, request);

        // Assert
        assertThat(response).isEqualTo(new BookResponse(
                1L,
                request.isbn(),
                request.title(),
                request.publishedYear(),
                request.totalCopies(),
                request.totalCopies(),
                BookFixtures.CREATED_AT));
        ArgumentCaptor<Book> saved = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(saved.capture());
        assertThat(saved.getValue().getIsbn()).isEqualTo(request.isbn());
        assertThat(saved.getValue().getTitle()).isEqualTo(request.title());
        assertThat(saved.getValue().getPublishedYear()).isEqualTo(request.publishedYear());
        assertThat(saved.getValue().getTotalCopies()).isEqualTo(request.totalCopies());
    }

    @Test
    void updateThrowsWhenBookIsMissing() {
        // Arrange
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> bookCommandService.update(99L, BookFixtures.firstRequest()))
                .isInstanceOf(BookNotFoundException.class);
        verify(bookRepository, never()).save(any(Book.class));
    }

    @Test
    void updateThrowsWhenIsbnBelongsToAnotherBook() {
        // Arrange
        when(bookRepository.findById(2L)).thenReturn(Optional.of(BookFixtures.second(2L)));
        when(bookRepository.existsByIsbnAndIdNot(BookFixtures.FIRST, 2L)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(() -> bookCommandService.update(2L, BookFixtures.firstRequest()))
                .isInstanceOf(BookAlreadyExistsException.class);
        verify(bookRepository, never()).save(any(Book.class));
    }

    @Test
    void deleteRemovesExistingBook() {
        // Arrange
        Book existing = BookFixtures.first(1L);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(existing));

        // Act
        bookCommandService.delete(1L);

        // Assert
        verify(bookRepository).delete(existing);
    }

    @Test
    void deleteThrowsWhenBookIsMissing() {
        // Arrange
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> bookCommandService.delete(99L))
                .isInstanceOf(BookNotFoundException.class);
        verify(bookRepository, never()).delete(any(Book.class));
    }

    @Test
    void deleteReturnsVoid() throws NoSuchMethodException {
        // Arrange
        Method delete = BookCommandService.class.getMethod("delete", Long.class);

        // Act
        Class<?> returnType = delete.getReturnType();

        // Assert
        assertThat(returnType).isEqualTo(void.class);
    }
}
