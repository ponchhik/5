package booking.gui;

import booking.dto.BookingType;
import javafx.util.StringConverter;

// Подписи типов в выпадающем списке диалога
final class TypeTitleConverter extends StringConverter<BookingType> {

    @Override
    public String toString(BookingType type) {
        return type == null ? "" : DisplayText.typeTitle(type);
    }

    @Override
    public BookingType fromString(String text) {
        throw new UnsupportedOperationException("Тип выбирается из списка, ввод текстом не поддерживается");
    }
}
