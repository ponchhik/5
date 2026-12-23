package booking.exchange;

import booking.dto.BookingDto;
import booking.service.ErrorCode;
import booking.service.SerializationException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

// JSON
@Component
public class JsonBookingSerializer implements BookingSerializer {
    private static final String FIELD_VERSION = "schema_version";
    private static final String FIELD_BOOKINGS = "bookings";
    private static final byte OBJECT_START = '{';

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    @Override
    public ExportFormat format() {
        return ExportFormat.JSON;
    }

    @Override
    public boolean accepts(byte[] data) {
        for (byte b : data) {
            if (!Character.isWhitespace(b)) return b == OBJECT_START;
        }
        return false;
    }

    @Override
    public byte[] serialize(BookingSnapshot snapshot) {
        try {
            return mapper.writeValueAsBytes(snapshot);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Override
    public BookingSnapshot deserialize(byte[] data) {
        try {
            JsonNode root = mapper.readTree(data);
            JsonNode version = root == null ? null : root.get(FIELD_VERSION);
            if (version == null || !version.isInt()) {
                throw corrupted("нет числового поля " + FIELD_VERSION, null);
            }
            SchemaVersion.requireSupported(version.intValue());

            JsonNode bookings = root.get(FIELD_BOOKINGS);
            if (bookings == null || !bookings.isArray()) {
                throw corrupted("нет массива " + FIELD_BOOKINGS, null);
            }
            List<BookingDto> list = mapper.readerFor(new TypeReference<List<BookingDto>>() { }).readValue(bookings);
            if (list.contains(null)) {
                throw corrupted("в массиве " + FIELD_BOOKINGS + " есть пустой элемент", null);
            }
            return new BookingSnapshot(version.intValue(), list);
        } catch (IOException ex) {
            throw corrupted(ex.getMessage(), ex);
        }
    }

    private static SerializationException corrupted(String details, Throwable cause) {
        return new SerializationException(ErrorCode.CORRUPTED_FILE, "Некорректный JSON: " + details, cause);
    }
}
