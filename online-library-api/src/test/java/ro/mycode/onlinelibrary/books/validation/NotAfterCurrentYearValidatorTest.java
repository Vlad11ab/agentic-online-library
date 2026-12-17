package ro.mycode.onlinelibrary.books.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class NotAfterCurrentYearValidatorTest {

    private final NotAfterCurrentYearValidator validator = new NotAfterCurrentYearValidator(
            Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void acceptsCurrentYear() {
        // Act
        boolean valid = validator.isValid(2026, null);

        // Assert
        assertThat(valid).isTrue();
    }

    @Test
    void rejectsNextYear() {
        // Act
        boolean valid = validator.isValid(2027, null);

        // Assert
        assertThat(valid).isFalse();
    }

    @Test
    void leavesMissingYearToNotNull() {
        // Act
        boolean valid = validator.isValid(null, null);

        // Assert
        assertThat(valid).isTrue();
    }
}
