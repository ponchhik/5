package booking.gui;

import booking.dto.BookingDto;
import booking.dto.BookingRequest;
import booking.dto.BookingType;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Диалог добавления и изменения брони
final class BookingEditorDialog extends Dialog<BookingRequest> {
    private static final int GAP = 8;
    private static final int PADDING = 12;
    private static final int FIELD_COLUMNS = 24;

    private final ChoiceBox<BookingType> typeBox = new ChoiceBox<>();
    private final TextField roomField = new TextField();
    private final TextField employeeField = new TextField();
    private final TextField startField = new TextField();
    private final TextField endField = new TextField();
    private final TextField commentField = new TextField();
    private final Map<DayOfWeek, CheckBox> dayBoxes = new EnumMap<>(DayOfWeek.class);

    BookingEditorDialog(Window owner, String title, BookingRequest initial, boolean typeLocked) {
        initOwner(owner);
        setTitle(title);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        getDialogPane().setContent(buildForm());

        typeBox.getItems().addAll(BookingType.SINGLE, BookingType.RECURRING);
        typeBox.setConverter(new TypeTitleConverter());
        typeBox.valueProperty().addListener((observable, old, selected) -> updateEnabled());
        fill(initial);
        typeBox.setDisable(typeLocked);
        updateEnabled();

        Node okButton = getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (readRequest().isEmpty()) event.consume(); // диалог остаётся открытым
        });
        setResultConverter(button -> button == ButtonType.OK ? readRequest().orElse(null) : null);
    }

    static BookingRequest requestFrom(BookingDto booking) {
        return new BookingRequest(booking.type(), booking.room(), booking.employee(),
                booking.start(), booking.end(), booking.comment(), booking.days());
    }

    private GridPane buildForm() {
        GridPane grid = new GridPane();
        grid.setHgap(GAP);
        grid.setVgap(GAP);
        grid.setPadding(new Insets(PADDING));

        FlowPane daysPane = new FlowPane(GAP, GAP);
        for (DayOfWeek day : DayOfWeek.values()) {
            CheckBox box = new CheckBox(DisplayText.dayShort(day));
            dayBoxes.put(day, box);
            daysPane.getChildren().add(box);
        }
        for (TextField field : new TextField[]{roomField, employeeField, startField, endField, commentField}) {
            field.setPrefColumnCount(FIELD_COLUMNS);
        }

        addRow(grid, 0, "Тип:", typeBox);
        addRow(grid, 1, "Комната:", roomField);
        addRow(grid, 2, "Сотрудник:", employeeField);
        addRow(grid, 3, "Начало (" + DisplayText.DATE_TIME_HINT + "):", startField);
        addRow(grid, 4, "Конец (" + DisplayText.DATE_TIME_HINT + "):", endField);
        addRow(grid, 5, "Комментарий (обычная):", commentField);
        addRow(grid, 6, "Дни недели (регулярная):", daysPane);
        return grid;
    }

    private static void addRow(GridPane grid, int row, String label, Node control) {
        grid.add(new Label(label), 0, row);
        grid.add(control, 1, row);
    }

    private void fill(BookingRequest initial) {
        if (initial == null) {
            LocalDateTime next = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0).plusHours(1);
            typeBox.setValue(BookingType.SINGLE);
            startField.setText(next.format(DisplayText.DATE_TIME));
            endField.setText(next.plusHours(1).format(DisplayText.DATE_TIME));
            return;
        }
        typeBox.setValue(initial.type());
        roomField.setText(initial.room());
        employeeField.setText(initial.employee());
        startField.setText(initial.start().format(DisplayText.DATE_TIME));
        endField.setText(initial.end().format(DisplayText.DATE_TIME));
        commentField.setText(initial.comment() == null ? "" : initial.comment());
        if (initial.days() != null) {
            initial.days().forEach(day -> dayBoxes.get(day).setSelected(true));
        }
    }

    private void updateEnabled() {
        boolean recurring = typeBox.getValue() == BookingType.RECURRING;
        commentField.setDisable(recurring);
        dayBoxes.values().forEach(box -> box.setDisable(!recurring));
    }

    // Пустой Optional — дата введена неверно
    private Optional<BookingRequest> readRequest() {
        LocalDateTime start;
        LocalDateTime end;
        try {
            start = LocalDateTime.parse(startField.getText().trim(), DisplayText.DATE_TIME);
            end = LocalDateTime.parse(endField.getText().trim(), DisplayText.DATE_TIME);
        } catch (DateTimeParseException ex) {
            Alerts.error(getOwner(), "Неверная дата",
                    "Ожидается формат " + DisplayText.DATE_TIME_HINT + ", например 2026-10-05 09:30");
            return Optional.empty();
        }
        BookingType type = typeBox.getValue();
        String comment = type == BookingType.SINGLE ? commentField.getText() : null;
        Set<DayOfWeek> days = type == BookingType.RECURRING ? selectedDays() : null;
        return Optional.of(new BookingRequest(type, roomField.getText(), employeeField.getText(),
                start, end, comment, days));
    }

    private Set<DayOfWeek> selectedDays() {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        dayBoxes.forEach((day, box) -> {
            if (box.isSelected()) days.add(day);
        });
        return days;
    }
}
