package booking.service;

public class BookingNotFoundException extends BookingServiceException {

    public BookingNotFoundException(int id) {
        super(ErrorCode.BOOKING_NOT_FOUND, "Бронь с id " + id + " не найдена");
    }
}
