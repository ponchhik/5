package booking.api;

import booking.dto.BookingDto;
import booking.dto.BookingRequest;
import booking.dto.BookingType;
import booking.dto.ConflictCheck;
import booking.service.BookingFilter;
import booking.service.BookingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

//HTTP
@RestController
@RequestMapping(BookingController.BASE_PATH)
public class BookingController {
    public static final String BASE_PATH = "/api/bookings";

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @GetMapping
    public List<BookingDto> list(
            @RequestParam(required = false) String room,
            @RequestParam(required = false) String employee,
            @RequestParam(required = false) BookingType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return service.find(new BookingFilter(room, employee, type, from, to));
    }

    @GetMapping("/{id}")
    public BookingDto one(@PathVariable int id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<BookingDto> create(@RequestBody BookingRequest request) {
        BookingDto created = service.create(request);
        return ResponseEntity.created(URI.create(BASE_PATH + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public BookingDto update(@PathVariable int id, @RequestBody BookingRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/overlapping")
    public List<BookingDto> overlapping(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return service.findOverlapping(from, to);
    }

    @GetMapping("/conflict")
    public ConflictCheck conflict(
            @RequestParam String room,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return service.checkConflict(room, from, to);
    }
}
