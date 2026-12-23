package booking.api;

import booking.service.BookingConflictException;
import booking.service.BookingNotFoundException;
import booking.service.BookingServiceException;
import booking.service.BookingValidationException;
import booking.service.ErrorCode;
import booking.service.ReadOnlyBookingException;
import booking.service.SerializationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.Locale;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final System.Logger LOG = System.getLogger(ApiExceptionHandler.class.getName());
    private static final String TYPE_PREFIX = "urn:booking:problem:";
    private static final String PROP_CODE = "code";
    private static final String PROP_ERRORS = "errors";
    private static final String PROP_CONFLICTING_IDS = "conflictingIds";
    private static final String INTERNAL_ERROR_DETAIL = "Внутренняя ошибка сервера";

    //404
    @ExceptionHandler(BookingNotFoundException.class)
    public ProblemDetail notFound(BookingNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, ex);
    }

    //409
    @ExceptionHandler(BookingConflictException.class)
    public ProblemDetail conflict(BookingConflictException ex) {
        ProblemDetail problem = problem(HttpStatus.CONFLICT, ex);
        problem.setProperty(PROP_CONFLICTING_IDS, ex.getConflictingIds());
        return problem;
    }

    // 422
    @ExceptionHandler(ReadOnlyBookingException.class)
    public ProblemDetail readOnly(ReadOnlyBookingException ex) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, ex);
    }

    //400
    @ExceptionHandler(BookingValidationException.class)
    public ProblemDetail invalid(BookingValidationException ex) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, ex);
        problem.setProperty(PROP_ERRORS, ex.getErrors());
        return problem;
    }

    // Битый или неизвестный файл —400; файл из будущего разобран, но не поддерживается 422
    @ExceptionHandler(SerializationException.class)
    public ProblemDetail serialization(SerializationException ex) {
        HttpStatus status = ex.getCode() == ErrorCode.VERSION_TOO_NEW
                ? HttpStatus.UNPROCESSABLE_ENTITY
                : HttpStatus.BAD_REQUEST;
        return problem(status, ex);
    }

    // Всё непредвиденное: пишем в лог и отдаём 500 без подробностей наружу
    @ExceptionHandler(Exception.class)
    public ProblemDetail unexpected(Exception ex) {
        LOG.log(System.Logger.Level.ERROR, "Необработанная ошибка при обработке запроса", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_DETAIL);
    }

    private static ProblemDetail problem(HttpStatus status, BookingServiceException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        problem.setTitle(ex.getCode().getTitle());
        problem.setType(URI.create(TYPE_PREFIX + ex.getCode().name().toLowerCase(Locale.ROOT)));
        problem.setProperty(PROP_CODE, ex.getCode().name());
        return problem;
    }
}
