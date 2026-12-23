package booking.service;

public abstract class BookingServiceException extends RuntimeException {
    private final ErrorCode code;

    protected BookingServiceException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    protected BookingServiceException(ErrorCode code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
