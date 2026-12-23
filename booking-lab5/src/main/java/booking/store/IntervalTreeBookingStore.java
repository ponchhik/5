package booking.store;

import booking.ds.IntervalTree;
import booking.model.Booking;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Основное хранилище — дерево интервалов по началу брони (лаб. 2); Map по id нужна только для быстрого поиска.
// Объекты Booking после добавления не меняются: сервис заменяет бронь целиком, поэтому ключ в дереве не «уплывает».
@Component
public class IntervalTreeBookingStore implements BookingStore {
    private final IntervalTree<LocalDateTime, Booking> tree =
            new IntervalTree<>(Booking::getStart, Booking::getEnd, Comparator.comparingInt(Booking::getId));
    private final Map<Integer, Booking> byId = new HashMap<>();

    @Override
    public boolean add(Booking booking) {
        if (byId.containsKey(booking.getId())) return false;
        tree.insert(booking);
        byId.put(booking.getId(), booking);
        return true;
    }

    @Override
    public Optional<Booking> findById(int id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public boolean remove(int id) {
        Booking removed = byId.remove(id);
        if (removed == null) return false;
        tree.remove(removed);
        return true;
    }

    @Override
    public void replace(Booking booking) {
        remove(booking.getId());
        add(booking);
    }

    @Override
    public List<Booking> findOverlapping(LocalDateTime from, LocalDateTime to) {
        List<Booking> found = new ArrayList<>();
        tree.forEachOverlapping(from, to, found::add);
        return found;
    }

    @Override
    public List<Booking> findAll() {
        List<Booking> all = new ArrayList<>(byId.size());
        tree.forEachInOrder(all::add);
        return all;
    }

    @Override
    public int size() {
        return tree.size();
    }

    @Override
    public void clear() {
        tree.clear();
        byId.clear();
    }
}
