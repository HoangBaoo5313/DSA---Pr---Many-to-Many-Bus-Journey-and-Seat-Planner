package src.com.busplanner.generator.gui.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Network {
    public static final int CELL_METERS = 100;

    public final List<Stop> stops = new ArrayList<>();
    public final List<Trip> trips = new ArrayList<>();
    public final List<List<Footpath>> footpathsFrom = new ArrayList<>();
    public int minTransfer = 120;
    public CityMap map;
    public final java.util.Map<String, int[]> linePaths = new java.util.LinkedHashMap<>();

    private List<Connection> connections = new ArrayList<>();

    public Stop addStop(String name, int x, int y) {
        Stop s = new Stop(stops.size(), name, x, y);
        stops.add(s);
        footpathsFrom.add(new ArrayList<>());
        return s;
    }

    public Trip addTrip(String name, String line, int capacity, int[] stopIds, int[] arr, int[] dep) {
        Trip t = new Trip(trips.size(), name, line, capacity, stopIds, arr, dep);
        trips.add(t);
        return t;
    }

    public void addFootpath(int a, int b, int seconds) {
        footpathsFrom.get(a).add(new Footpath(a, b, seconds));
    }

    public Stop stop(int id) { return stops.get(id); }

    public Stop stopByName(String name) {
        for (Stop s : stops) if (s.name.equals(name)) return s;
        throw new IllegalArgumentException("Không có trạm " + name);
    }

    public Trip tripByName(String name) {
        for (Trip t : trips) if (t.name.equals(name)) return t;
        throw new IllegalArgumentException("Không có chuyến " + name);
    }

    public int walkSeconds(int a, int b) {
        for (Footpath f : footpathsFrom.get(a)) if (f.to == b) return f.seconds;
        return -1;
    }

    public void rebuildConnections() {
        List<Connection> list = new ArrayList<>();
        for (Trip t : trips)
            for (int i = 0; i < t.segmentCount(); i++) list.add(new Connection(t, i));
        list.sort(Comparator.comparingInt(Connection::dep)
                .thenComparingInt(Connection::arr)
                .thenComparingInt(c -> c.trip.id)
                .thenComparingInt(c -> c.segIdx));
        connections = list;
    }

    public List<Connection> connections() { return connections; }
}