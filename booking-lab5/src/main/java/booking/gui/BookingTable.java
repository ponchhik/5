package booking.gui;

import booking.dto.BookingDto;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

// Таблица броней
final class BookingTable extends TableView<BookingDto> {
    private static final double ID_WIDTH = 60;
    private static final double TYPE_WIDTH = 170;
    private static final double TEXT_WIDTH = 130;
    private static final double TIME_WIDTH = 140;
    private static final double EXTRA_WIDTH = 220;

    BookingTable() {
        getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        getColumns().add(column("ID", ID_WIDTH, BookingDto::id));
        getColumns().add(column("Тип", TYPE_WIDTH, booking -> DisplayText.typeTitle(booking.type())));
        getColumns().add(column("Комната", TEXT_WIDTH, BookingDto::room));
        getColumns().add(column("Сотрудник", TEXT_WIDTH, BookingDto::employee));
        getColumns().add(column("Начало", TIME_WIDTH, booking -> booking.start().format(DisplayText.DATE_TIME)));
        getColumns().add(column("Конец", TIME_WIDTH, booking -> booking.end().format(DisplayText.DATE_TIME)));
        getColumns().add(column("Дополнительно", EXTRA_WIDTH, DisplayText::extra));
    }

    // Подставляет новые данные и сохраняет выделенную строку, если такая бронь осталась
    void showAll(List<BookingDto> bookings) {
        Optional<Integer> selectedId = selected().map(BookingDto::id);
        setItems(FXCollections.observableArrayList(bookings));
        selectedId.ifPresent(this::selectById);
    }

    Optional<BookingDto> selected() {
        return Optional.ofNullable(getSelectionModel().getSelectedItem());
    }

    private void selectById(int id) {
        for (BookingDto booking : getItems()) {
            if (booking.id() == id) {
                getSelectionModel().select(booking);
                return;
            }
        }
    }

    private static <T> TableColumn<BookingDto, T> column(String title, double width, Function<BookingDto, T> value) {
        TableColumn<BookingDto, T> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        return column;
    }
}
