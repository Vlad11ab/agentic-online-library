package ro.mycode.onlinelibrary.books.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ro.mycode.onlinelibrary.books.validation.NotAfterCurrentYear;

public record BookRequest(
        @NotNull(message = "must not be null")
        @Pattern(regexp = "^[0-9]{13}$", message = "must have exactly 13 digits")
        String isbn,
        @NotBlank(message = "must not be blank")
        @Size(max = 200, message = "must have at most 200 characters")
        String title,
        @NotNull(message = "must not be null")
        @Min(value = 1450, message = "must be at least 1450")
        @NotAfterCurrentYear
        Integer publishedYear,
        @NotNull(message = "must not be null")
        @Min(value = 1, message = "must be at least 1")
        Integer totalCopies) {
}
