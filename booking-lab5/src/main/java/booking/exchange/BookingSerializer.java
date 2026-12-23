package booking.exchange;

public interface BookingSerializer {

    ExportFormat format();

    //определение формата при импорте
    boolean accepts(byte[] data);

    byte[] serialize(BookingSnapshot snapshot);

    // SerializationException
    BookingSnapshot deserialize(byte[] data);
}
