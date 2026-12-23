package booking.exchange;

import booking.service.ErrorCode;
import booking.service.SerializationException;

// Версия схемы файлов обмена. Файл версии выше CURRENT не читается (VERSION_TOO_NEW).
public final class SchemaVersion {
    public static final int FIRST = 1;
    public static final int CURRENT = 1;

    private SchemaVersion() {
    }

    public static void requireSupported(int version) {
        if (version < FIRST) {
            throw new SerializationException(ErrorCode.CORRUPTED_FILE,
                    "Недопустимая версия схемы: " + version);
        }
        if (version > CURRENT) {
            throw new SerializationException(ErrorCode.VERSION_TOO_NEW,
                    "Файл версии " + version + ", приложение поддерживает версии до " + CURRENT);
        }
    }
}
