import model.*;
import generator.*;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Network net = NetworkGenerator.smallNetwork();
        System.out.println("Stops: " + net.getStops().size());
        System.out.println("Routes: " + net.getRoutes().size());
        for (Route route : net.getRoutes()) {
            System.out.println("Route ID: " + route.getRouteID() + ", Name: " + route.getRouteName() + ", Stops: " + route.getStopID());
        }
        System.out.println("Trips: " + net.getTrips().size());
        for (Trip t : net.getTrips()) {
            System.out.println("Trip " + t.getTripID() + " route " + t.getRouteID()
                + " start " + t.getStopTime().get(0).getArriveMin());
        }

        System.out.println("Connections: " + net.getConnections().size());
        for (Connection c : net.getConnections()) {
            System.out.println(c);
        }
    }
}