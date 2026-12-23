package booking.store;

import booking.model.Booking;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Хранилище броней. Реализации не потокобезопасны — это забота BookingService.
public interface BookingStore {

    // false, если бронь с таким id уже есть
    boolean add(Booking booking);

    Optional<Booking> findById(int id);

    // false, если брони с таким id нет
    boolean remove(int id);

    // Заменяет бронь с тем же id (время начала могло измениться)
    void replace(Booking booking);

    // Брони, пересекающиеся с [from, to), по возрастанию начала
    List<Booking> findOverlapping(LocalDateTime from, LocalDateTime to);

    // Все брони по возрастанию начала
    List<Booking> findAll();

    int size();

    void clear();
}
