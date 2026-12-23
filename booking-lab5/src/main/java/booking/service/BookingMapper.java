package booking.service;

import booking.dto.BookingDto;
import booking.dto.BookingRequest;
import booking.dto.BookingType;
import booking.model.Booking;
import booking.model.Editable;
import booking.model.PastBooking;
import booking.model.RecurringBooking;
import booking.model.SingleBooking;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Преобразования Booking в  DTO
public final class BookingMapper {

    private BookingMapper() {
    }

    public static BookingType typeOf(Booking booking) {
        return switch (booking) {
            case PastBooking past -> BookingType.PAST;
            case SingleBooking single -> BookingType.SINGLE;
            case RecurringBooking recurring -> BookingType.RECURRING;
            default -> throw new IllegalArgumentException(
                    "Неизвестный класс брони: " + booking.getClass().getName());
        };
    }

    public static BookingDto toDto(Booking booking) {
        String comment = booking instanceof SingleBooking single ? single.getComment() : null;
        Set<DayOfWeek> days = booking instanceof RecurringBooking recurring ? copyOf(recurring.getDays()) : null;
        return new BookingDto(booking.getId(), typeOf(booking), booking.getRoom(), booking.getEmployee(),
                booking.getStart(), booking.getEnd(), comment, days, booking instanceof Editable);
    }

    // Новая или изменённая редактируемая бронь по запросу. PAST создать нельзя.
    public static Booking toEntity(int id, BookingType type, BookingRequest request) {
        String room = clean(request.room());
        String employee = clean(request.employee());
        return switch (type) {
            case SINGLE -> new SingleBooking(id, room, employee, request.start(), request.end(),
                    clean(request.comment()));
            case RECURRING -> new RecurringBooking(id, room, employee, request.start(), request.end(),
                    request.days() == null ? Set.of() : request.days());
            case PAST -> throw ReadOnlyBookingException.forCreate(type);
        };
    }

    // Запись из файла обмена; здесь допустим и PAST
    public static Booking toEntity(BookingDto dto) {
        if (dto.type() == null) {
            throw new BookingValidationException(List.of("Не указан тип брони"));
        }
        if (dto.type() == BookingType.PAST) {
            return new PastBooking(dto.id(), clean(dto.room()), clean(dto.employee()), dto.start(), dto.end());
        }
        BookingRequest request = new BookingRequest(dto.type(), dto.room(), dto.employee(),
                dto.start(), dto.end(), dto.comment(), dto.days());
        return toEntity(dto.id(), dto.type(), request);
    }

    private static Set<DayOfWeek> copyOf(Set<DayOfWeek> days) {
        EnumSet<DayOfWeek> copy = EnumSet.noneOf(DayOfWeek.class);
        copy.addAll(days);
        return copy;
    }

    private static String clean(String text) {
        return text == null ? null : text.trim();
    }
}
