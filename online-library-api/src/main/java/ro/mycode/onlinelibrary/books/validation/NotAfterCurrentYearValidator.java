package ro.mycode.onlinelibrary.books.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.Clock;
import java.time.Year;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotAfterCurrentYearValidator implements ConstraintValidator<NotAfterCurrentYear, Integer> {

    private final Clock clock;

    @Override
    public boolean isValid(Integer year, ConstraintValidatorContext context) {
        return year == null || year <= Year.now(clock).getValue();
    }
}
