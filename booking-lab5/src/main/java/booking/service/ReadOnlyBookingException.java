package booking.service;

import booking.dto.BookingType;

// Попытка изменить запись, не реализующую Editable, или создать read-only тип
public class ReadOnlyBookingException extends BookingServiceException {

    private ReadOnlyBookingException(String message) {
        super(ErrorCode.READ_ONLY_BOOKING, message);
    }

    public static ReadOnlyBookingException forUpdate(int id) {
        return new ReadOnlyBookingException("Бронь " + id + " доступна только для чтения и не может быть изменена");
    }

    public static ReadOnlyBookingException forCreate(BookingType type) {
        return new ReadOnlyBookingException(
                "Тип " + type + " доступен только для чтения: такие записи появляются только из файла");
    }
}
