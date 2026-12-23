package booking.dto;

import java.util.Arrays;
import java.util.Locale;

// Тип брони в API и в файлах обмена
public enum BookingType {
    SINGLE(true),
    RECURRING(true),
    PAST(false);

    private final boolean editable;

    BookingType(boolean editable) {
        this.editable = editable;
    }

    public boolean isEditable() {
        return editable;
    }

    // Разбор значения из параметра запроса без учёта регистра
    public static BookingType parse(String text) {
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        for (BookingType type : values()) {
            if (type.name().equals(normalized)) return type;
        }
        throw new IllegalArgumentException(
                "Неизвестный тип брони «" + text + "». Допустимо: " + Arrays.toString(values()));
    }
}
