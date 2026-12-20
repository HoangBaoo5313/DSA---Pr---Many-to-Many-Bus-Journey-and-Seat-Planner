package src.com.busplanner.generator.gui;

import src.com.busplanner.generator.gui.model.Network;
import java.awt.Point;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class GuiData {
    private GuiData() {}
    public enum Status { PENDING, SERVED, REBOOKED, UNSERVED }
    public enum Mode { MAP, JOURNEYS, SEATS, TIMELINE, COMPARE, EVENTS }
    public record LegView(boolean ride, int tripId, int routeId, int boardIdx, int alightIdx,
                      int fromStop, int toStop, int start, int end, List<Point> path) {
        public LegView { path = List.copyOf(path); }
    }
    public record JourneyView(int id, int origin, int destination, int ready, Status status,
                          String reason, List<LegView> legs, int arrival) {
        public JourneyView { legs = List.copyOf(legs); }
        public boolean served() { return status == Status.SERVED || status == Status.REBOOKED; }

    }
    public record SeatRow(int tripId, int routeId, String name, int capacity,
                          List<Integer> stops, List<Integer> occupied) {
        public SeatRow {
            stops = List.copyOf(stops); occupied = List.copyOf(occupied);
            if (capacity <= 0 || stops.size() != occupied.size()+1) throw new IllegalArgumentException("SeatRow");
        }
    }
    public record Road(Point from, Point to) {}
    public record MapData(Network network, List<Road> roads, Map<Integer, List<Point>> routePaths) {
        public MapData { roads = List.copyOf(roads); routePaths = Map.copyOf(routePaths); }
    }
    public record Options(String scenario, String planner, int seed, int stops, int seats, int requests, String window) {}
    public record EventInput(String type, int time, int tripId, int stopIndex, int delaySeconds,
                             int stopId, int origin, int destination, int ready) {
        // Chuyển sang phút tại biên Core, không trộn đơn vị.
        public int timeMin() { return time / 60; }
        public int delayMin() { return delaySeconds / 60; }
        public int readyMin() { return ready < 0 ? -1 : ready / 60; }
    }
    public record EventResult(String message, Set<Integer> affected, Set<Integer> closedStops, int time) {
        public EventResult { affected = Set.copyOf(affected); closedStops = Set.copyOf(closedStops); }
    }
    public record Comparison(String planner, int served, int total, double waitMinutes, double travelMinutes, double millis) {}
}

