package booking.gui;

import booking.service.BookingChange;
import booking.service.BookingChangeListener;
import booking.service.BookingService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

// Главное окно
final class MainWindow {
    private static final String TITLE = "Бронирование переговорных";
    private static final double WIDTH = 1000;
    private static final double HEIGHT = 500;
    private static final double STATUS_PADDING = 6;
    private static final String STATUS_READY = "Готово";

    private final BookingService service;
    private final Stage stage;
    private final BookingTable table = new BookingTable();
    private final Label status = new Label(STATUS_READY);
    private final Button editButton = new Button("Изменить");
    private final BookingActions actions;
    private final BookingChangeListener listener = change -> Platform.runLater(() -> onChange(change));

    MainWindow(BookingService service, Stage stage) {
        this.service = service;
        this.stage = stage;
        this.actions = new BookingActions(service, stage, table);

        Button refreshButton = new Button("Обновить");
        Button loadButton = new Button("Загрузить из CSV");
        Button saveButton = new Button("Сохранить в CSV");
        Button addButton = new Button("Добавить");

        refreshButton.setOnAction(event -> actions.refresh());
        loadButton.setOnAction(event -> actions.loadCsv());
        saveButton.setOnAction(event -> actions.saveCsv());
        addButton.setOnAction(event -> actions.add());
        editButton.setOnAction(event -> table.selected().ifPresent(actions::edit));

        // «Изменить» доступна, только если выбрана бронь, реализующая Editable
        table.getSelectionModel().selectedItemProperty().addListener(
                (observable, old, selected) -> updateEditButton());
        updateEditButton();

        BorderPane root = new BorderPane();
        root.setTop(new ToolBar(refreshButton, loadButton, saveButton, addButton, editButton));
        root.setCenter(table);
        root.setBottom(status);
        BorderPane.setMargin(status, new Insets(STATUS_PADDING));

        stage.setTitle(TITLE);
        stage.setScene(new Scene(root, WIDTH, HEIGHT));
        service.addListener(listener);
    }

    void show() {
        stage.show();
        actions.refresh();
    }

    void dispose() {
        service.removeListener(listener);
    }

    private void onChange(BookingChange change) {
        status.setText(DisplayText.describe(change));
        actions.refresh();
    }

    private void updateEditButton() {
        editButton.setDisable(table.selected().map(booking -> !booking.editable()).orElse(true));
    }
}
