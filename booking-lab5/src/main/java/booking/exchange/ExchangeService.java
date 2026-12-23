package booking.exchange;

import booking.dto.BookingDto;
import booking.dto.ImportIssue;
import booking.dto.ImportIssueCode;
import booking.dto.ImportMode;
import booking.dto.ImportReport;
import booking.model.Booking;
import booking.service.BookingFilter;
import booking.service.BookingMapper;
import booking.service.BookingService;
import booking.service.BookingServiceException;
import booking.service.ErrorCode;
import booking.service.SerializationException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// Экспорт и импорт через набор сериализаторов
@Service
public class ExchangeService {
    private final BookingService bookings;
    private final Map<ExportFormat, BookingSerializer> serializers = new EnumMap<>(ExportFormat.class);

    public ExchangeService(BookingService bookings, List<BookingSerializer> available) {
        this.bookings = bookings;
        for (BookingSerializer serializer : available) {
            serializers.put(serializer.format(), serializer);
        }
    }

    public byte[] export(ExportFormat format) {
        BookingSnapshot snapshot = new BookingSnapshot(SchemaVersion.CURRENT, bookings.find(BookingFilter.ALL));
        return serializers.get(format).serialize(snapshot);
    }

    public ImportReport importData(byte[] data, ImportMode mode) {
        BookingSnapshot snapshot = detect(data).deserialize(data);

        List<Booking> entities = new ArrayList<>();
        List<ImportIssue> unreadable = new ArrayList<>();
        for (BookingDto dto : snapshot.bookings()) {
            try {
                entities.add(BookingMapper.toEntity(dto));
            } catch (BookingServiceException ex) {
                unreadable.add(new ImportIssue(dto.id(), ImportIssueCode.INVALID, ex.getMessage()));
            }
        }
        return bookings.importBookings(entities, mode).withSkipped(unreadable);
    }

    private BookingSerializer detect(byte[] data) {
        for (BookingSerializer serializer : serializers.values()) {
            if (serializer.accepts(data)) return serializer;
        }
        throw new SerializationException(ErrorCode.UNKNOWN_FORMAT,
                "Не удалось определить формат файла: ожидается JSON или бинарный файл приложения");
    }
}
