package src.com.busplanner.generator;
import src.com.busplanner.generator.gui.model.*;
import java.util.*;

public class NetworkGenerator {
    public static Network smallNetwork() {
        List<Stop> stops = new ArrayList<>();
        List<Route> routes = new ArrayList<>();
        List<Trip> trips = new ArrayList<>();
        List<Connection> connections = new ArrayList<>();

        for (int id = 0; id < 5; id++) {
            stops.add(new Stop(id, "Stop " + id, id * 5, 0));
        }

        List<Integer> route1Stops = new ArrayList<>();
        route1Stops.add(0);
        route1Stops.add(1);
        route1Stops.add(2);
        Route route1 = new Route(0, "Route 1", route1Stops);
        routes.add(route1);

        for (int i = 0; i < 3; i++) {
            trips.add(makeTrip(i, 0, route1Stops, 480 + i * 30, 2));
        }

        List<Integer> route2Stops = new ArrayList<>();
        route2Stops.add(2);
        route2Stops.add(3);
        route2Stops.add(4);
        Route route2 = new Route(1, "Route 2", route2Stops);
        routes.add(route2);

        for (int i = 0; i < 3; i++) {
            trips.add(makeTrip(3 + i, 1, route2Stops, 520 + i * 30, 2));
        }

        for (Trip t : trips) {
            addConnections(t, connections);
        }

        connections.sort((a, b) -> a.getDepartMin() - b.getDepartMin());

        return new Network(stops, routes, trips, connections, new ArrayList<>());

    }

    private static Trip makeTrip(int tripId, int routeId, List<Integer> stopIds, int startMin, int capacity) {
        List<StopTime> stopTimes = new ArrayList<>();
        int time = startMin;
        for (int i = 0; i < stopIds.size(); i++ ) {
            int arrive = time;
            int depart = arrive + 2;

            stopTimes.add(new StopTime(stopIds.get(i), arrive, depart));

            time = depart + 10;
        }

        return new Trip(tripId, routeId, capacity, stopTimes);
    }

    private static void addConnections(Trip trip, List<Connection> connections) {
        List<StopTime> stopTimes = trip.getStopTimes();
        for (int i = 0; i < stopTimes.size() - 1; i++) {
            StopTime from = stopTimes.get(i);
            StopTime to = stopTimes.get(i + 1);

            connections.add(new Connection(trip.getTripId(), from.getStopId(), to.getStopId(), from.getDepartMin(), to.getArriveMin(), i));
        }
    }

}