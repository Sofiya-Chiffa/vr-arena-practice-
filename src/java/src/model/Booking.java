package model;

// класс брони
public class Booking {
    public enum Status {ACTIVE, CLOSED, CANCELLED}

    private final int bookingId;
    private final int clientId;
    private final int slotId;
    private final int scenarioId;
    private final int participantsCount;
    private Status status;

    public Booking(int bookingId, int clientId, int slotId,
                   int scenarioId, int participantsCount) {
        this.bookingId = bookingId;
        this.clientId = clientId;
        this.slotId = slotId;
        this.scenarioId = scenarioId;
        this.participantsCount = participantsCount;
        this.status = Status.ACTIVE;
    }

    public int getBookingId() {
        return bookingId;
    }

    public int getClientId() {
        return clientId;
    }

    public int getSlotId() {
        return slotId;
    }

    public int getScenarioId() {
        return scenarioId;
    }

    public int getParticipantsCount() {
        return participantsCount;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    // Операция: закрыть бронь
    public void close() {
        if (!isActive()) throw new IllegalStateException("Бронь уже закрыта или отменена");
        this.status = Status.CLOSED;
    }

    // Операция: отменить бронь
    public void cancel() {
        if (!isActive()) throw new IllegalStateException("Бронь уже закрыта или отменена");
        this.status = Status.CANCELLED;
    }

    public String describe() {
        return "Бронь " + bookingId + " (клиент " + clientId + ", слот " + slotId
                + ", статус " + status + ")";
    }
}