package src.com.busplanner.generator.gui.model;
import java.util.List;

public class Trip {
    private int routeId;
    private int tripId;
    private int capacity;
    private List<StopTime> stopTimes;

    public Trip(int tripId, int routeId, int capacity, List<StopTime> stopTimes) {
        this.tripId = tripId;
        this.capacity = capacity;
        this.stopTimes = stopTimes;
        this.routeId = routeId;
    }

    public int getTripId() {
        return tripId;
    }

    public int getCapacity() {
        return capacity;
    }

    public List<StopTime> getStopTimes() {
        return stopTimes;
    }

    public int numStops() {
        return stopTimes.size();
    }

    public int getRouteId() {
        return routeId;
    }
}
