package booking.api;

import booking.dto.ImportMode;
import booking.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Проверка HTTP-контракта: статусы, заголовки, формат ошибок
@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {
    private static final String API = "/api/bookings";
    private static final String PROBLEM_JSON = "application/problem+json";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private BookingService service;

    @BeforeEach
    void emptyStore() {
        service.importBookings(List.of(), ImportMode.REPLACE);
    }

    private static String singleJson(String room, String start, String end) {
        return """
                {"type": "SINGLE", "room": "%s", "employee": "Иванов И.",
                 "start": "%s", "end": "%s", "comment": "тест"}
                """.formatted(room, start, end);
    }

    private void createBooking(String room, String start, String end) throws Exception {
        mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON).content(singleJson(room, start, end)))
                .andExpect(status().isCreated());
    }

    //GET

    @Test
    void list_of_empty_store_is_empty_array() throws Exception {
        mvc.perform(get(API))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void list_filters_by_room() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");
        createBooking("Бета", "2026-11-16T09:00:00", "2026-11-16T10:00:00");

        mvc.perform(get(API).param("room", "Бета"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].room").value("Бета"));
    }

    @Test
    void list_filters_by_type_case_insensitively() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");

        mvc.perform(get(API).param("type", "past"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void list_filters_by_time_window() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");
        createBooking("Альфа", "2026-11-16T13:00:00", "2026-11-16T14:00:00");

        mvc.perform(get(API).param("from", "2026-11-16T12:00:00").param("to", "2026-11-16T15:00:00"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(2));
    }

    @Test
    void list_with_malformed_date_is_400() throws Exception {
        mvc.perform(get(API).param("from", "вчера"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void list_with_unknown_type_is_400() throws Exception {
        mvc.perform(get(API).param("type", "WEEKLY"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_by_id_returns_booking() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");

        mvc.perform(get(API + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room").value("Альфа"))
                .andExpect(jsonPath("$.editable").value(true));
    }

    @Test
    void get_unknown_id_is_404_problem() throws Exception {
        mvc.perform(get(API + "/42"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));
    }

    @Test
    void get_with_non_numeric_id_is_400() throws Exception {
        mvc.perform(get(API + "/abc"))
                .andExpect(status().isBadRequest());
    }

    //POST

    @Test
    void post_returns_201_and_location() throws Exception {
        mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON)
                        .content(singleJson("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(API + "/1")));
    }

    @Test
    void post_overlapping_booking_is_409_with_blocking_ids() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T11:00:00");

        mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON)
                        .content(singleJson("Альфа", "2026-11-16T10:00:00", "2026-11-16T12:00:00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_BUSY"))
                .andExpect(jsonPath("$.conflictingIds[0]").value(1));
    }

    @Test
    void post_with_invalid_fields_is_400_with_error_list() throws Exception {
        mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON)
                        .content(singleJson("Альфа", "2026-11-16T11:00:00", "2026-11-16T10:00:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors").isNotEmpty());
    }

    @Test
    void post_of_read_only_type_is_422() throws Exception {
        String body = """
                {"type": "PAST", "room": "Альфа", "employee": "Иванов И.",
                 "start": "2025-01-01T09:00:00", "end": "2025-01-01T10:00:00"}
                """;

        mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("READ_ONLY_BOOKING"));
    }

    @Test
    void post_with_broken_json_is_400() throws Exception {
        mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON).content("{не json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void post_without_body_is_400() throws Exception {
        mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    //PUT

    @Test
    void put_updates_editable_booking() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");

        mvc.perform(put(API + "/1").contentType(MediaType.APPLICATION_JSON)
                        .content(singleJson("Бета", "2026-11-16T09:00:00", "2026-11-16T10:00:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room").value("Бета"));
    }

    @Test
    void put_of_read_only_booking_is_422() throws Exception {
        mvc.perform(post("/api/import").contentType(MediaType.APPLICATION_JSON)
                .content(snapshotWithPastBooking(1))).andExpect(status().isOk());

        mvc.perform(put(API + "/1").contentType(MediaType.APPLICATION_JSON)
                        .content(singleJson("Альфа", "2025-01-01T09:00:00", "2025-01-01T10:00:00")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("READ_ONLY_BOOKING"));
    }

    @Test
    void put_of_unknown_id_is_404() throws Exception {
        mvc.perform(put(API + "/42").contentType(MediaType.APPLICATION_JSON)
                        .content(singleJson("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00")))
                .andExpect(status().isNotFound());
    }

    @Test
    void put_into_busy_slot_is_409() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");
        createBooking("Альфа", "2026-11-16T11:00:00", "2026-11-16T12:00:00");

        mvc.perform(put(API + "/2").contentType(MediaType.APPLICATION_JSON)
                        .content(singleJson("Альфа", "2026-11-16T09:30:00", "2026-11-16T10:30:00")))
                .andExpect(status().isConflict());
    }

    //DELETE

    @Test
    void delete_returns_204() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");

        mvc.perform(delete(API + "/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_unknown_id_is_404() throws Exception {
        mvc.perform(delete(API + "/42"))
                .andExpect(status().isNotFound());
    }


    @Test
    void overlapping_returns_only_intersecting_bookings() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T11:00:00");
        createBooking("Альфа", "2026-11-16T15:00:00", "2026-11-16T16:00:00");

        mvc.perform(get(API + "/overlapping")
                        .param("from", "2026-11-16T10:00:00").param("to", "2026-11-16T12:00:00"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void overlapping_without_parameters_is_400() throws Exception {
        mvc.perform(get(API + "/overlapping"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void overlapping_with_reversed_interval_is_400() throws Exception {
        mvc.perform(get(API + "/overlapping")
                        .param("from", "2026-11-16T12:00:00").param("to", "2026-11-16T10:00:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void conflict_endpoint_reports_busy_room() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T11:00:00");

        mvc.perform(get(API + "/conflict").param("room", "Альфа")
                        .param("from", "2026-11-16T10:00:00").param("to", "2026-11-16T12:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conflict").value(true));
    }

    @Test
    void conflict_endpoint_reports_free_room() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T11:00:00");

        mvc.perform(get(API + "/conflict").param("room", "Бета")
                        .param("from", "2026-11-16T10:00:00").param("to", "2026-11-16T12:00:00"))
                .andExpect(jsonPath("$.conflict").value(false));
    }

    //экспорт / импорт

    @Test
    void export_json_is_attachment_with_json_type() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");

        mvc.perform(post("/api/export").param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("bookings.json")))
                .andExpect(jsonPath("$.schema_version").value(1));
    }

    @Test
    void export_bin_is_octet_stream() throws Exception {
        mvc.perform(post("/api/export").param("format", "bin"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_OCTET_STREAM));
    }

    @Test
    void export_with_unknown_format_is_400() throws Exception {
        mvc.perform(post("/api/export").param("format", "xml"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void export_without_format_is_400() throws Exception {
        mvc.perform(post("/api/export"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void import_of_json_returns_report() throws Exception {
        mvc.perform(post("/api/import").contentType(MediaType.APPLICATION_JSON).content(snapshotWithPastBooking(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(1));
    }

    @Test
    void import_of_binary_export_restores_data() throws Exception {
        createBooking("Альфа", "2026-11-16T09:00:00", "2026-11-16T10:00:00");
        byte[] file = mvc.perform(post("/api/export").param("format", "bin"))
                .andReturn().getResponse().getContentAsByteArray();
        service.importBookings(List.of(), ImportMode.REPLACE);

        mvc.perform(post("/api/import").contentType(MediaType.APPLICATION_OCTET_STREAM).content(file))
                .andExpect(jsonPath("$.imported").value(1));
    }

    @Test
    void import_of_file_from_future_is_422() throws Exception {
        mvc.perform(post("/api/import").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"schema_version\": 99, \"bookings\": []}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VERSION_TOO_NEW"));
    }

    @Test
    void import_of_corrupted_file_is_400() throws Exception {
        mvc.perform(post("/api/import").contentType(MediaType.APPLICATION_JSON).content("{\"schema_version\": 1, "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CORRUPTED_FILE"));
    }

    @Test
    void import_of_unknown_format_is_400() throws Exception {
        mvc.perform(post("/api/import").contentType(MediaType.APPLICATION_OCTET_STREAM).content("мусор"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNKNOWN_FORMAT"));
    }

    @Test
    void import_with_form_content_type_is_415() throws Exception {
        mvc.perform(post("/api/import").contentType(MediaType.APPLICATION_FORM_URLENCODED).content("a=b"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void import_with_unknown_mode_is_400() throws Exception {
        mvc.perform(post("/api/import").param("mode", "wipe")
                        .contentType(MediaType.APPLICATION_JSON).content(snapshotWithPastBooking(1)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void import_in_merge_mode_keeps_existing_bookings() throws Exception {
        createBooking("Бета", "2026-11-16T09:00:00", "2026-11-16T10:00:00");

        mvc.perform(post("/api/import").param("mode", "merge")
                .contentType(MediaType.APPLICATION_JSON).content(snapshotWithPastBooking(5)));

        mvc.perform(get(API)).andExpect(jsonPath("$", hasSize(2)));
    }

    private static String snapshotWithPastBooking(int id) {
        return """
                {"schema_version": 1, "bookings": [
                  {"id": %d, "type": "PAST", "room": "Альфа", "employee": "Иванов И.",
                   "start": "2025-01-01T09:00:00", "end": "2025-01-01T10:00:00"}]}
                """.formatted(id);
    }
}
