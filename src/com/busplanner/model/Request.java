package model;

public class Request {
    private int RequestID;
    private int OriginStop;
    private int DestinationStop;
    private int EarliestDepartMin;
    private int CreatedMin;

    public Request(int RequestID, int OriginStop, int DestinationStop, int EarliestDepartMin, int CreatedMin) {
        this.RequestID = RequestID;
        this.OriginStop = OriginStop;
        this.DestinationStop = DestinationStop;
        this.EarliestDepartMin = EarliestDepartMin;
        this.CreatedMin = CreatedMin;
    }

    public int getRequestID() {
        return RequestID;
    }

    public int getOriginStop() {
        return OriginStop;
    }

    public int getDestinationStop() {
        return DestinationStop;
    }

    public int getEarliestDepartMin() {
        return EarliestDepartMin;
    }

    public int getCreatedMin() {
        return CreatedMin;
    }
}
