package src.com.busplanner.generator.gui.model;
import java.util.List;

public class Network {
    private List<Stop> stops;
    private List<Route> routes;
    private List<Trip> trips;
    private List<Connection> connections;
    private List<Transfer> transfers;

    public Network(List<Stop> stops, List<Route> routes, List<Trip> trips, List<Connection> connections, List<Transfer> transfers) {
        this.stops = stops;
        this.routes = routes;
        this.trips = trips;
        this.connections = connections;
        this.transfers = transfers;
    }

    public List<Stop> getStops() {
        return stops;
    }

    public List<Route> getRoutes() {
        return routes;
    }

    public List<Trip> getTrips() {
        return trips;
    }

    public List<Connection> getConnections() {
        return connections;
    }

    public List<Transfer> getTransfers() {
        return transfers;
    }
}
