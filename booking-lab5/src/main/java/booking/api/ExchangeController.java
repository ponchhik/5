package booking.api;

import booking.dto.ImportMode;
import booking.dto.ImportReport;
import booking.exchange.ExchangeService;
import booking.exchange.ExportFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Экспорт и импорт всех броней
@RestController
@RequestMapping("/api")
public class ExchangeController {
    private static final String DEFAULT_IMPORT_MODE = "REPLACE";

    private final ExchangeService exchange;

    public ExchangeController(ExchangeService exchange) {
        this.exchange = exchange;
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam ExportFormat format) {
        byte[] body = exchange.export(format);
        ContentDisposition attachment = ContentDisposition.attachment().filename(format.getFileName()).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(format.getMimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .body(body);
    }

    @PostMapping(value = "/import",
            consumes = {MediaType.APPLICATION_OCTET_STREAM_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public ImportReport importData(@RequestBody byte[] data,
                                   @RequestParam(defaultValue = DEFAULT_IMPORT_MODE) ImportMode mode) {
        return exchange.importData(data, mode);
    }
}
