package booking.exchange;

import java.util.Arrays;
import java.util.Locale;

// Форматы обмена: имя в параметре запроса, MIME-тип ответа и имя файла при скачивании
public enum ExportFormat {
    JSON("application/json", "bookings.json"),
    BIN("application/octet-stream", "bookings.bin");

    private final String mimeType;
    private final String fileName;

    ExportFormat(String mimeType, String fileName) {
        this.mimeType = mimeType;
        this.fileName = fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public String getFileName() {
        return fileName;
    }

    public static ExportFormat parse(String text) {
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        for (ExportFormat format : values()) {
            if (format.name().equals(normalized)) return format;
        }
        throw new IllegalArgumentException(
                "Неизвестный формат «" + text + "». Допустимо: " + Arrays.toString(values()));
    }
}
