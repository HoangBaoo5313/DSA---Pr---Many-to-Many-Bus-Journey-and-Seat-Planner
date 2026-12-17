package model;

public class Booking {
    private int RequestID;
    private Journey Journey;        
    private BookingStatus Status;
    private String Reason;          

    public Booking(int RequestID, Journey Journey, BookingStatus Status, String Reason) {
        this.RequestID = RequestID;
        this.Journey = Journey;
        this.Status = Status;
        this.Reason = Reason;
    }

    public int getRequestID() { return RequestID; }
    public Journey getJourney() { return Journey; }
    public BookingStatus getStatus() { return Status; }
    public String getReason() { return Reason; }

    @Override
    public String toString() {
        return "Booking " + RequestID + " " + Status
             + (Status == BookingStatus.UNSERVED ? " (" + Reason + ")" : "");
    }
}