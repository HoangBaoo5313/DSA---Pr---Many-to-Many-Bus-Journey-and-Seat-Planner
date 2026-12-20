package src.com.busplanner.generator.gui.model;

public class Request {
    private int requestId;
    private int originStop;
    private int destinationStop;
    private int earliestDepartMin;
    private int createdMin;

    public Request(int requestId, int originStop, int destinationStop, int earliestDepartMin, int createdMin) {
        this.requestId = requestId;
        this.originStop = originStop;
        this.destinationStop = destinationStop;
        this.earliestDepartMin = earliestDepartMin;
        this.createdMin = createdMin;
    }

    public int getRequestId() {
        return requestId;
    }

    public int getOriginStop() {
        return originStop;
    }

    public int getDestinationStop() {
        return destinationStop;
    }

    public int getEarliestDepartMin() {
        return earliestDepartMin;
    }

    public int getCreatedMin() {
        return createdMin;
    }
}
