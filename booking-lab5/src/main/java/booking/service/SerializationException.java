package booking.service;

// Ошибка разбора файла обмена: неизвестный формат, повреждение, версия из будущего
public class SerializationException extends BookingServiceException {

    public SerializationException(ErrorCode code, String message) {
        super(code, message);
    }

    public SerializationException(ErrorCode code, String message, Throwable cause) {
        super(code, message, cause);
    }
}
