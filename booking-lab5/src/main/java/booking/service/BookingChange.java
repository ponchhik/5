package booking.service;

// Событие об изменении данных
public record BookingChange(ChangeKind kind, int bookingId) {
    public static final int NO_ID = 0;
}
