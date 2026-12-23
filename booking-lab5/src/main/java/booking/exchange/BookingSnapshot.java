package booking.exchange;

import booking.dto.BookingDto;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// Содержимое файла обмена: версия схемы + все брони
public record BookingSnapshot(@JsonProperty("schema_version") int schemaVersion, List<BookingDto> bookings) {
}
