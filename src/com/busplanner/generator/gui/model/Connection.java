package src.com.busplanner.generator.gui.model;

public class Connection {
    private int fromStop;
    private int toStop;
    private int segmentIndex;
    private int tripId;
    private int arriveMin;
    private int departMin;

    public Connection(int tripId, int fromStop, int toStop, int departMin, int arriveMin, int segmentIndex) {
        this.tripId = tripId;
        this.arriveMin = arriveMin;
        this.departMin = departMin;
        this.fromStop = fromStop;
        this.toStop = toStop;
        this.segmentIndex = segmentIndex;
    }

    public int getFromStop() {
        return fromStop;
    }

    public int getToStop() {
        return toStop;
    }

    public int getSegmentIndex() {
        return segmentIndex;
    }

    public int getTripId() {
        return tripId;
    }

    public int getArriveMin() {
        return arriveMin;
    }

    public int getDepartMin() {
        return departMin;
    }

    public String toString() {
        return "Trip " + tripId + ": " + fromStop + "->" + toStop
         + " (" + toTime(departMin) + "->" + toTime(arriveMin) + "), seg " + segmentIndex;
    }

    static String toTime(int min) {
        return String.format("%02d:%02d", min / 60, min % 60);
    }
}
