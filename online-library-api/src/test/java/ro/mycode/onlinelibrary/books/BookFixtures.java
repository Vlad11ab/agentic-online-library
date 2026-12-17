package ro.mycode.onlinelibrary.books;

import java.time.Instant;
import ro.mycode.onlinelibrary.books.dto.BookRequest;
import ro.mycode.onlinelibrary.books.dto.BookResponse;
import ro.mycode.onlinelibrary.books.model.Book;

public final class BookFixtures {

    public static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");
    public static final String FIRST = "9780000000001";
    public static final String SECOND = "9780000000002";
    public static final String CHANGED = "9780000000003";

    private BookFixtures() {
    }

    public static BookRequest firstRequest() {
        return new BookRequest(FIRST, "Java Basics", 2020, 3);
    }

    public static BookRequest changedRequest() {
        return new BookRequest(CHANGED, "Java Advanced", 2024, 5);
    }

    public static Book first(Long id) {
        return Book.builder()
                .id(id)
                .isbn(FIRST)
                .title("Java Basics")
                .publishedYear(2020)
                .totalCopies(3)
                .createdAt(CREATED_AT)
                .build();
    }

    public static Book second(Long id) {
        return Book.builder()
                .id(id)
                .isbn(SECOND)
                .title("Spring Boot")
                .publishedYear(2023)
                .totalCopies(2)
                .createdAt(CREATED_AT)
                .build();
    }

    public static BookResponse firstResponse(Long id) {
        return new BookResponse(id, FIRST, "Java Basics", 2020, 3, 3, CREATED_AT);
    }
}
