package src.com.busplanner.generator.gui.model;

public class Booking {
    private int requestId;
    private Journey journey;        
    private BookingStatus status;
    private String reason;          

    public Booking(int requestId, Journey journey, BookingStatus status, String reason) {
        this.requestId = requestId;
        this.journey = journey;
        this.status = status;
        this.reason = reason;
    }

    public int getRequestId() { return requestId; }
    public Journey getJourney() { return journey; }
    public BookingStatus getStatus() { return status; }
    public String getReason() { return reason; }

    @Override
    public String toString() {
        return "Booking " + requestId + " " + status
             + (status == BookingStatus.UNSERVED ? " (" + reason + ")" : "");
    }
}