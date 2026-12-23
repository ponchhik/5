package booking.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Set;

// Неизменяемый снимок брони: ответ API, строка таблицы GUI
@JsonInclude(JsonInclude.Include.NON_NULL)
public record BookingDto(
        int id,
        BookingType type,
        String room,
        String employee,
        LocalDateTime start,
        LocalDateTime end,
        String comment,
        Set<DayOfWeek> days,
        boolean editable) {
}
