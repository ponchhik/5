package booking.gui;

import booking.dto.BookingDto;
import booking.dto.BookingRequest;
import booking.dto.ImportIssue;
import booking.dto.ImportMode;
import booking.dto.ImportReport;
import booking.io.CsvLoadException;
import booking.io.CsvLoader;
import booking.io.CsvSaver;
import booking.model.Booking;
import booking.service.BookingFilter;
import booking.service.BookingMapper;
import booking.service.BookingService;
import booking.service.BookingServiceException;
import javafx.concurrent.Task;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

// Действия кнопок окна
final class BookingActions {
    private static final String WORKER_THREAD_NAME = "booking-gui-worker";
    private static final String CSV_FILTER_TITLE = "CSV (*.csv)";
    private static final String CSV_FILTER_PATTERN = "*.csv";
    private static final String TITLE_ADD = "Добавить бронь";
    private static final String TITLE_EDIT = "Изменить бронь";

    private final BookingService service;
    private final Window owner;
    private final BookingTable table;
    private final CsvLoader loader = new CsvLoader();
    private final CsvSaver saver = new CsvSaver();

    BookingActions(BookingService service, Window owner, BookingTable table) {
        this.service = service;
        this.owner = owner;
        this.table = table;
    }

    void refresh() {
        Task<List<BookingDto>> task = new Task<>() {
            @Override
            protected List<BookingDto> call() {
                return service.find(BookingFilter.ALL);
            }
        };
        task.setOnSucceeded(event -> table.showAll(task.getValue()));
        task.setOnFailed(event -> showFailure("Обновление таблицы", task.getException()));
        start(task);
    }

    void add() {
        editLoop(TITLE_ADD, null, false, service::create);
    }

    void edit(BookingDto selected) {
        BookingRequest initial = BookingEditorDialog.requestFrom(selected);
        editLoop(TITLE_EDIT, initial, true, request -> service.update(selected.id(), request));
    }

    void loadCsv() {
        File file = csvChooser("Загрузить из CSV").showOpenDialog(owner);
        if (file == null) return;

        Task<CsvOutcome> task = new Task<>() {
            @Override
            protected CsvOutcome call() throws Exception {
                CsvLoader.LoadResult loaded = loader.load(file.toPath());
                ImportReport report = service.importBookings(loaded.bookings(), ImportMode.REPLACE);
                return new CsvOutcome(loaded.errors(), report);
            }
        };
        task.setOnSucceeded(event -> showCsvOutcome(task.getValue()));
        task.setOnFailed(event -> showFailure("Загрузка CSV", task.getException()));
        start(task);
    }

    void saveCsv() {
        File file = csvChooser("Сохранить в CSV").showSaveDialog(owner);
        if (file == null) return;

        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                List<Booking> all = service.find(BookingFilter.ALL).stream()
                        .map(BookingMapper::toEntity)
                        .toList();
                saver.save(file.toPath(), all);
                return all.size();
            }
        };
        task.setOnSucceeded(event ->
                Alerts.info(owner, "Сохранение", "Сохранено записей: " + task.getValue()));
        task.setOnFailed(event -> showFailure("Сохранение CSV", task.getException()));
        start(task);
    }

    // Диалог открывается заново с введёнными значениями, пока сервис отклоняет данные или пользователь не отменит
    private void editLoop(String title, BookingRequest initial, boolean typeLocked,
                          Function<BookingRequest, BookingDto> operation) {
        BookingRequest draft = initial;
        while (true) {
            Optional<BookingRequest> entered = new BookingEditorDialog(owner, title, draft, typeLocked).showAndWait();
            if (entered.isEmpty()) return;
            try {
                operation.apply(entered.get());
                return;
            } catch (BookingServiceException ex) {
                Alerts.error(owner, ex.getCode().getTitle(), ex.getMessage());
                draft = entered.get();
            }
        }
    }

    private void showCsvOutcome(CsvOutcome outcome) {
        ImportReport report = outcome.report();
        boolean clean = outcome.csvErrors().isEmpty() && report.skipped().isEmpty();
        if (clean) {
            Alerts.info(owner, "Загрузка завершена", "Загружено записей: " + report.imported());
            return;
        }
        StringBuilder details = new StringBuilder();
        for (CsvLoadException error : outcome.csvErrors()) {
            details.append(error).append('\n');
        }
        for (ImportIssue issue : report.skipped()) {
            details.append("id ").append(issue.id()).append(" [").append(issue.code()).append("]: ")
                    .append(issue.details()).append('\n');
        }
        Alerts.report(owner, "Загрузка завершена",
                "Загружено записей: " + report.imported() + ". Пропущено строк: "
                        + (outcome.csvErrors().size() + report.skipped().size()),
                details.toString());
    }

    private void showFailure(String operation, Throwable error) {
        Alerts.error(owner, operation, Alerts.describe(error));
    }

    private FileChooser csvChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(CSV_FILTER_TITLE, CSV_FILTER_PATTERN));
        return chooser;
    }

    private void start(Task<?> task) {
        Thread worker = new Thread(task, WORKER_THREAD_NAME);
        worker.setDaemon(true);
        worker.start();
    }

    private record CsvOutcome(List<CsvLoadException> csvErrors, ImportReport report) {
    }
}
