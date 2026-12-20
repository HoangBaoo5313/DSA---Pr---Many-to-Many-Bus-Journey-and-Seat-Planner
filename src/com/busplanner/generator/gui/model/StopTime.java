package src.com.busplanner.generator.gui.model;

public class StopTime {
    private int stopId;
    private int arriveMin;
    private int departMin;

    public StopTime(int stopId, int arriveMin, int departMin) {
        this.stopId = stopId;
        this.arriveMin = arriveMin;
        this.departMin = departMin;
    }

    public int getArriveMin() {
        return arriveMin;
    }

    public int getDepartMin() {
        return departMin;
    }

    public int getStopId() {
        return stopId;
    }
}
