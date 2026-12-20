package src.com.busplanner.generator.gui.model;
import java.util.List;

public class Route {
    private int routeId;
    private String routeName;
    private List<Integer> stopIds;

    public Route(int routeId, String routeName, List<Integer> stopIds) {
        this.routeId = routeId;
        this.routeName = routeName;
        this.stopIds = stopIds;
    }

    public int getRouteId() {
        return routeId;
    }

    public String getRouteName() {
        return routeName;
    }

    public List<Integer> getStopIds() {
        return stopIds;
    }
}
