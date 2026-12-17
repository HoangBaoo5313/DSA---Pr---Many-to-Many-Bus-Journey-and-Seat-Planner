package src.com.busplanner.model;
import java.util.List;

public class Trip {
    private int RouteID;
    private int TripID;
    private int Capacity;
    private List<StopTime> StopTime;

    public Trip(int TripID, int RouteID, int Capacity, List<StopTime> StopTime) {
        this.TripID = TripID;
        this.Capacity = Capacity;
        this.StopTime = StopTime;
        this.RouteID = RouteID;
    }

    public int getTripID() {
        return TripID;
    }

    public int getCapacity() {
        return Capacity;
    }

    public List<StopTime> getStopTime() {
        return StopTime;
    }

    public int NumStops() {
        return StopTime.size();
    }

    public int getRouteID() {
        return RouteID;
    }
}
