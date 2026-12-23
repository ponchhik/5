package booking.service;

// Подписчик на изменения данных (GUI). Вызывается в потоке, который выполнил операцию.
@FunctionalInterface
public interface BookingChangeListener {
    void onChange(BookingChange change);
}
