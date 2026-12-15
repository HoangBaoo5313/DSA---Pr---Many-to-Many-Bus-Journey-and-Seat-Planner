package src.com.busplanner.model;
import java.util.List;

public class Network {
    private List<Stop> Stops;
    private List<Route> Routes;
    private List<Trip> Trips;
    private List<Connection> Connections;

    public Network(List<Stop> Stops, List<Route> Routes, List<Trip> Trips, List<Connection> Connections) {
        this.Stops = Stops;
        this.Routes = Routes;
        this.Trips = Trips;
        this.Connections = Connections;
    }

    public List<Stop> getStops() {
        return Stops;
    }

    public List<Route> getRoutes() {
        return Routes;
    }

    public List<Trip> getTrips() {
        return Trips;
    }

    public List<Connection> getConnections() {
        return Connections;
    }
}
