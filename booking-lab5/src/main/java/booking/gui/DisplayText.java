package booking.gui;

import booking.dto.BookingDto;
import booking.dto.BookingType;
import booking.service.BookingChange;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.stream.Collectors;

// Тексты для интерфейса: подписи типов, даты, события
final class DisplayText {
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    static final String DATE_TIME_HINT = "гггг-мм-дд чч:мм";
    private static final Locale RU = Locale.forLanguageTag("ru");

    private DisplayText() {
    }

    static String typeTitle(BookingType type) {
        return switch (type) {
            case SINGLE -> "Обычная";
            case RECURRING -> "Регулярная";
            case PAST -> "Прошедшая (только чтение)";
        };
    }

    static String dayShort(DayOfWeek day) {
        return day.getDisplayName(TextStyle.SHORT, RU);
    }

    // Комментарий обычной брони или дни недели регулярной
    static String extra(BookingDto booking) {
        if (booking.comment() != null) return booking.comment();
        if (booking.days() == null) return "";
        return booking.days().stream().map(DisplayText::dayShort).collect(Collectors.joining(", "));
    }

    static String describe(BookingChange change) {
        return switch (change.kind()) {
            case ADDED -> "Добавлена бронь #" + change.bookingId();
            case UPDATED -> "Изменена бронь #" + change.bookingId();
            case REMOVED -> "Удалена бронь #" + change.bookingId();
            case IMPORTED -> "Данные загружены из файла";
        };
    }
}
