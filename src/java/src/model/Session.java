package model;

// класс сеанса
public class Session {
    private final int sessionId;
    private final int bookingId;
    private final int instructorId;
    private final String actualStart;
    private String actualEnd;
    private String status;

    public Session(int sessionId, int bookingId, int instructorId,
                   String actualStart, String actualEnd, String status) {
        this.sessionId = sessionId;
        this.bookingId = bookingId;
        this.instructorId = instructorId;
        this.actualStart = actualStart;
        this.actualEnd = actualEnd;
        this.status = status;
    }

    public Session(int sessionId, int bookingId, int instructorId,
                   String actualStart) {
        this.sessionId = sessionId;
        this.bookingId = bookingId;
        this.instructorId = instructorId;
        this.actualStart = actualStart;
    }

    public int getSessionId() {
        return sessionId;
    }

    public int getBookingId() {
        return bookingId;
    }

    public int getInstructorId() {
        return instructorId;
    }

    public String getActualStart() {
        return actualStart;
    }

    public String getActualEnd() {
        return actualEnd;
    }

    public String getStatus() {
        return status;
    }

    // Операция: завершить сеанс
    public void complete(String end) {
        this.actualEnd = end;
        this.status = "COMPLETED";
    }
}