package booking.dto;

import java.util.Arrays;
import java.util.Locale;

// REPLACE — заменить все данные содержимым файла, MERGE — добавить к имеющимся
public enum ImportMode {
    REPLACE,
    MERGE;

    public static ImportMode parse(String text) {
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        for (ImportMode mode : values()) {
            if (mode.name().equals(normalized)) return mode;
        }
        throw new IllegalArgumentException(
                "Неизвестный режим импорта «" + text + "». Допустимо: " + Arrays.toString(values()));
    }
}
