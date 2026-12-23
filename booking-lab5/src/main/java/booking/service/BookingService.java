package booking.service;

import booking.dto.BookingDto;
import booking.dto.BookingRequest;
import booking.dto.BookingType;
import booking.dto.ConflictCheck;
import booking.dto.ImportIssue;
import booking.dto.ImportIssueCode;
import booking.dto.ImportMode;
import booking.dto.ImportReport;
import booking.model.Booking;
import booking.model.Editable;
import booking.store.BookingStore;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Predicate;
import java.util.function.Supplier;

// Предметная логика бронирования: проверки, конфликты комнат, read-only, импорт
@Service
public class BookingService {
    private static final System.Logger LOG = System.getLogger(BookingService.class.getName());
    private static final int FIRST_ID = 1;
    private static final String MSG_NO_TYPE = "Не указан тип брони";

    private final BookingStore store;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final List<BookingChangeListener> listeners = new CopyOnWriteArrayList<>();
    private int nextId = FIRST_ID; // изменяется только под write-lock

    public BookingService(BookingStore store) {
        this.store = store;
    }

    public void addListener(BookingChangeListener listener) {
        listeners.add(listener);
    }

    public void removeListener(BookingChangeListener listener) {
        listeners.remove(listener);
    }

    public BookingDto create(BookingRequest request) {
        BookingDto created = write(() -> insertNew(request));
        publish(ChangeKind.ADDED, created.id());
        return created;
    }

    public BookingDto update(int id, BookingRequest request) {
        BookingDto updated = write(() -> replaceExisting(id, request));
        publish(ChangeKind.UPDATED, id);
        return updated;
    }

    public void delete(int id) {
        write(() -> {
            if (!store.remove(id)) throw new BookingNotFoundException(id);
            return null;
        });
        publish(ChangeKind.REMOVED, id);
    }

    public BookingDto get(int id) {
        return read(() -> store.findById(id)
                .map(BookingMapper::toDto)
                .orElseThrow(() -> new BookingNotFoundException(id)));
    }

    public List<BookingDto> find(BookingFilter filter) {
        if (filter.hasInterval() && filter.from() != null && filter.to() != null) {
            requireInterval(filter.from(), filter.to());
        }
        return read(() -> {
            List<Booking> candidates = filter.hasInterval()
                    ? store.findOverlapping(filter.fromOrMin(), filter.toOrMax())
                    : store.findAll();
            List<BookingDto> result = new ArrayList<>();
            for (Booking booking : candidates) {
                if (filter.matches(booking)) result.add(BookingMapper.toDto(booking));
            }
            return result;
        });
    }

    public List<BookingDto> findOverlapping(LocalDateTime from, LocalDateTime to) {
        requireInterval(from, to);
        return find(new BookingFilter(null, null, null, from, to));
    }

    public ConflictCheck checkConflict(String room, LocalDateTime from, LocalDateTime to) {
        if (room == null || room.isBlank()) {
            throw new BookingValidationException(List.of("Не указана комната"));
        }
        requireInterval(from, to);
        return read(() -> {
            List<BookingDto> clashes = conflictsOf(room.trim(), from, to, other -> false).stream()
                    .map(BookingMapper::toDto)
                    .toList();
            return new ConflictCheck(!clashes.isEmpty(), clashes);
        });
    }

    public ImportReport importBookings(List<Booking> incoming, ImportMode mode) {
        ImportReport report = write(() -> doImport(incoming, mode));
        publish(ChangeKind.IMPORTED, BookingChange.NO_ID);
        return report;
    }

    private BookingDto insertNew(BookingRequest request) {
        Booking booking = BookingMapper.toEntity(nextId, requireType(request.type()), request);
        requireValid(booking);
        requireRoomFree(booking);
        store.add(booking);
        nextId++;
        return BookingMapper.toDto(booking);
    }

    private BookingDto replaceExisting(int id, BookingRequest request) {
        Booking existing = store.findById(id).orElseThrow(() -> new BookingNotFoundException(id));
        if (!(existing instanceof Editable)) throw ReadOnlyBookingException.forUpdate(id);

        BookingType currentType = BookingMapper.typeOf(existing);
        if (request.type() != null && request.type() != currentType) {
            throw new BookingValidationException(List.of("Тип брони изменить нельзя"));
        }
        Booking changed = BookingMapper.toEntity(id, currentType, request);
        requireValid(changed);
        requireRoomFree(changed, other -> other.getId() == id);
        store.replace(changed);
        return BookingMapper.toDto(changed);
    }

    private ImportReport doImport(List<Booking> incoming, ImportMode mode) {
        if (mode == ImportMode.REPLACE) {
            store.clear();
            nextId = FIRST_ID;
        }
        int imported = 0;
        List<ImportIssue> skipped = new ArrayList<>();
        for (Booking booking : incoming) {
            Optional<ImportIssue> rejection = rejectionOf(booking);
            if (rejection.isPresent()) {
                skipped.add(rejection.get());
                continue;
            }
            store.add(booking);
            nextId = Math.max(nextId, booking.getId() + 1);
            imported++;
        }
        return new ImportReport(imported, List.copyOf(skipped));
    }

    private Optional<ImportIssue> rejectionOf(Booking booking) {
        List<String> problems = BookingValidator.problems(booking);
        if (!problems.isEmpty()) {
            return Optional.of(new ImportIssue(booking.getId(), ImportIssueCode.INVALID, String.join("; ", problems)));
        }
        if (store.findById(booking.getId()).isPresent()) {
            return Optional.of(new ImportIssue(booking.getId(), ImportIssueCode.DUPLICATE_ID,
                    "id " + booking.getId() + " уже занят"));
        }
        List<Booking> clashes = conflictsOf(booking, other -> false);
        if (!clashes.isEmpty()) {
            return Optional.of(new ImportIssue(booking.getId(), ImportIssueCode.ROOM_BUSY,
                    "комната «" + booking.getRoom() + "» занята бронью " + clashes.get(0).getId()));
        }
        return Optional.empty();
    }

    private void requireValid(Booking booking) {
        List<String> problems = BookingValidator.problems(booking);
        if (!problems.isEmpty()) throw new BookingValidationException(problems);
    }

    private void requireRoomFree(Booking booking) {
        requireRoomFree(booking, other -> false);
    }

    private void requireRoomFree(Booking booking, Predicate<Booking> ignored) {
        List<Booking> clashes = conflictsOf(booking, ignored);
        if (!clashes.isEmpty()) {
            List<Integer> ids = clashes.stream().map(Booking::getId).toList();
            throw new BookingConflictException(booking.getRoom(), ids);
        }
    }

    private List<Booking> conflictsOf(Booking booking, Predicate<Booking> ignored) {
        return conflictsOf(booking.getRoom(), booking.getStart(), booking.getEnd(), ignored);
    }

    private List<Booking> conflictsOf(String room, LocalDateTime from, LocalDateTime to, Predicate<Booking> ignored) {
        List<Booking> clashes = new ArrayList<>();
        for (Booking other : store.findOverlapping(from, to)) {
            if (!ignored.test(other) && other.getRoom().equalsIgnoreCase(room)) clashes.add(other);
        }
        return clashes;
    }

    private static BookingType requireType(BookingType type) {
        if (type == null) throw new BookingValidationException(List.of(MSG_NO_TYPE));
        return type;
    }

    private static void requireInterval(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) {
            throw new BookingValidationException(List.of("Не указаны границы интервала"));
        }
        if (!from.isBefore(to)) {
            throw new BookingValidationException(List.of("Начало интервала должно быть раньше конца"));
        }
    }

    private void publish(ChangeKind kind, int bookingId) {
        BookingChange change = new BookingChange(kind, bookingId);
        for (BookingChangeListener listener : listeners) {
            try {
                listener.onChange(change);
            } catch (RuntimeException ex) {
                // сбой одного подписчика не должен ломать операцию и остальных подписчиков
                LOG.log(System.Logger.Level.ERROR, "Подписчик на изменения завершился с ошибкой", ex);
            }
        }
    }

    private <T> T read(Supplier<T> action) {
        lock.readLock().lock();
        try {
            return action.get();
        } finally {
            lock.readLock().unlock();
        }
    }

    private <T> T write(Supplier<T> action) {
        lock.writeLock().lock();
        try {
            return action.get();
        } finally {
            lock.writeLock().unlock();
        }
    }
}
