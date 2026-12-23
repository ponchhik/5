package booking.gui;

import booking.io.CsvFileException;
import booking.service.BookingServiceException;
import javafx.scene.control.Alert;
import javafx.scene.control.TextArea;
import javafx.stage.Window;

// Стандартные диалоги: ошибка, информация, длинный отчёт
final class Alerts {
    private static final int REPORT_ROWS = 14;
    private static final int REPORT_COLUMNS = 70;

    private Alerts() {
    }

    static void error(Window owner, String title, String message) {
        show(Alert.AlertType.ERROR, owner, title, message);
    }

    static void info(Window owner, String title, String message) {
        show(Alert.AlertType.INFORMATION, owner, title, message);
    }

    static void report(Window owner, String title, String header, String details) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(header);
        TextArea area = new TextArea(details);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(REPORT_ROWS);
        area.setPrefColumnCount(REPORT_COLUMNS);
        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }

    // Текст ошибки для пользователя по типу исключения
    static String describe(Throwable error) {
        if (error instanceof CsvFileException fileError) {
            return "[" + fileError.getCode() + "] " + fileError.getCode().getTitle() + ":\n" + fileError.getMessage();
        }
        if (error instanceof BookingServiceException serviceError) {
            return serviceError.getCode().getTitle() + ":\n" + serviceError.getMessage();
        }
        return error.getClass().getSimpleName() + ": " + error.getMessage();
    }

    private static void show(Alert.AlertType type, Window owner, String title, String message) {
        Alert alert = new Alert(type);
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
