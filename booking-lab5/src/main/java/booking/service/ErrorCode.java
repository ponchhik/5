package booking.service;

// Коды доменных ошибок. API передаёт их клиенту в поле code, GUI показывает title.
public enum ErrorCode {
    BOOKING_NOT_FOUND("Бронь не найдена"),
    ROOM_BUSY("Комната занята"),
    READ_ONLY_BOOKING("Запись доступна только для чтения"),
    VALIDATION_FAILED("Ошибка проверки данных"),
    CORRUPTED_FILE("Файл повреждён"),
    UNKNOWN_FORMAT("Неизвестный формат файла"),
    VERSION_TOO_NEW("Версия файла новее поддерживаемой");

    private final String title;

    ErrorCode(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
