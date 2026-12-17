package src.com.busplanner.model;
import java.util.List;

public class Route {
    private int RouteID;
    private String RouteName;
    private List<Integer> StopID;

    public Route(int RouteID, String RouteName, List<Integer> StopID) {
        this.RouteID = RouteID;
        this.RouteName = RouteName;
        this.StopID = StopID;
    }

    public int getRouteID() {
        return RouteID;
    }

    public String getRouteName() {
        return RouteName;
    }

    public List<Integer> getStopID() {
        return StopID;
    }
}
