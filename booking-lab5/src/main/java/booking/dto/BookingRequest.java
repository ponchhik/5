package booking.dto;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Set;

// Тело POST/PUT
public record BookingRequest(
        BookingType type,
        String room,
        String employee,
        LocalDateTime start,
        LocalDateTime end,
        String comment,
        Set<DayOfWeek> days) {
}
