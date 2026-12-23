package booking.service;

import booking.dto.BookingType;
import booking.model.Booking;

import java.time.LocalDateTime;
import java.util.Locale;

// Фильтры выборки; null или пустая строка — «фильтр не задан»
public record BookingFilter(String room, String employee, BookingType type,
                            LocalDateTime from, LocalDateTime to) {

    public static final BookingFilter ALL = new BookingFilter(null, null, null, null, null);

    boolean hasInterval() {
        return from != null || to != null;
    }

    LocalDateTime fromOrMin() {
        return from == null ? LocalDateTime.MIN : from;
    }

    LocalDateTime toOrMax() {
        return to == null ? LocalDateTime.MAX : to;
    }

    boolean matches(Booking booking) {
        if (!isBlank(room) && !booking.getRoom().equalsIgnoreCase(room.trim())) return false;
        if (!isBlank(employee) && !containsIgnoreCase(booking.getEmployee(), employee.trim())) return false;
        return type == null || BookingMapper.typeOf(booking) == type;
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private static boolean containsIgnoreCase(String text, String part) {
        return text.toLowerCase(Locale.ROOT).contains(part.toLowerCase(Locale.ROOT));
    }
}
