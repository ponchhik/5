package booking.service;

import java.util.List;

// Комната уже занята в запрошенное время; в conflictingIds — мешающие брони
public class BookingConflictException extends BookingServiceException {
    private final List<Integer> conflictingIds;

    public BookingConflictException(String room, List<Integer> conflictingIds) {
        super(ErrorCode.ROOM_BUSY,
                "Комната «" + room + "» уже занята в это время (брони: " + conflictingIds + ")");
        this.conflictingIds = List.copyOf(conflictingIds);
    }

    public List<Integer> getConflictingIds() {
        return conflictingIds;
    }
}
