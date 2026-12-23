package booking.dto;

import java.util.List;

// Результат проверки: занята ли комната в интервале и какие брони мешают
public record ConflictCheck(boolean conflict, List<BookingDto> conflicting) {
}
