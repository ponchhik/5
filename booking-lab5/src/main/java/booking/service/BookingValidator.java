package booking.service;

import booking.model.Booking;
import booking.model.Editable;

import java.util.List;

// Проверка полей брони: у редактируемых типов — их validate(), у read-only — общие правила
final class BookingValidator {

    private BookingValidator() {
    }

    static List<String> problems(Booking booking) {
        return booking instanceof Editable editable ? editable.validate() : booking.validateCommon();
    }
}
