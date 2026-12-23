package booking.exchange;

import booking.dto.BookingDto;
import booking.dto.BookingType;
import booking.service.ErrorCode;
import booking.service.SerializationException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Собственный бинарный формат
@Component
public class BinaryBookingSerializer implements BookingSerializer {
    private static final byte[] MAGIC = {'B', 'K', 'N', 'G'};
    private static final int MAX_TEXT_BYTES = 1 << 20;

    @Override
    public ExportFormat format() {
        return ExportFormat.BIN;
    }

    @Override
    public boolean accepts(byte[] data) {
        return data.length >= MAGIC.length && Arrays.equals(Arrays.copyOf(data, MAGIC.length), MAGIC);
    }

    @Override
    public byte[] serialize(BookingSnapshot snapshot) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.write(MAGIC);
            out.writeInt(snapshot.schemaVersion());
            out.writeInt(snapshot.bookings().size());
            for (BookingDto booking : snapshot.bookings()) {
                writeBooking(out, booking);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }

    @Override
    public BookingSnapshot deserialize(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            in.skipNBytes(MAGIC.length);
            int version = in.readInt();
            SchemaVersion.requireSupported(version);
            int count = in.readInt();
            if (count < 0) throw new IOException("отрицательное число записей: " + count);

            List<BookingDto> bookings = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                bookings.add(readBooking(in));
            }
            return new BookingSnapshot(version, bookings);
        } catch (IOException | DateTimeParseException | IllegalArgumentException ex) {
            throw new SerializationException(ErrorCode.CORRUPTED_FILE,
                    "Повреждён бинарный файл: " + ex.getMessage(), ex);
        }
    }

    private static void writeBooking(DataOutputStream out, BookingDto booking) throws IOException {
        writeText(out, booking.type().name());
        out.writeInt(booking.id());
        writeText(out, booking.room());
        writeText(out, booking.employee());
        writeText(out, booking.start().toString());
        writeText(out, booking.end().toString());
        writeText(out, booking.comment() == null ? "" : booking.comment());
        out.writeByte(daysToMask(booking.days()));
    }

    private static BookingDto readBooking(DataInputStream in) throws IOException {
        BookingType type = BookingType.valueOf(readText(in));
        int id = in.readInt();
        String room = readText(in);
        String employee = readText(in);
        LocalDateTime start = LocalDateTime.parse(readText(in));
        LocalDateTime end = LocalDateTime.parse(readText(in));
        String comment = readText(in);
        int daysMask = in.readUnsignedByte();
        return new BookingDto(id, type, room, employee, start, end,
                type == BookingType.SINGLE ? comment : null,
                type == BookingType.RECURRING ? maskToDays(daysMask) : null,
                type.isEditable());
    }

    private static void writeText(DataOutputStream out, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String readText(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > MAX_TEXT_BYTES) {
            throw new IOException("недопустимая длина текста: " + length);
        }
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static int daysToMask(Set<DayOfWeek> days) {
        int mask = 0;
        if (days != null) {
            for (DayOfWeek day : days) mask |= 1 << (day.getValue() - 1);
        }
        return mask;
    }

    private static Set<DayOfWeek> maskToDays(int mask) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            if ((mask & (1 << (day.getValue() - 1))) != 0) days.add(day);
        }
        return days;
    }
}
