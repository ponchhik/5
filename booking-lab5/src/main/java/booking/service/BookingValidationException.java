package booking.service;

import java.util.List;

// Данные не прошли проверку; в errors — все найденные проблемы
public class BookingValidationException extends BookingServiceException {
    private final List<String> errors;

    public BookingValidationException(List<String> errors) {
        super(ErrorCode.VALIDATION_FAILED, String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
