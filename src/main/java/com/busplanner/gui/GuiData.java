package com.busplanner.gui;

import com.busplanner.model.Network;
import java.awt.Point;
import java.util.List;
import java.util.Map;
import java.util.Set;


public final class GuiData {
    private GuiData() {}
    public enum Status { PENDING, SERVED, REBOOKED, UNSERVED }
    public enum Mode { MAP, JOURNEYS, SEATS, TIMELINE, COMPARE, EVENTS }

    public static final class LegView {
        private final boolean ride;
        private final int tripId;
        private final String line;
        private final int boardIdx;
        private final int alightIdx;
        private final int fromStop;
        private final int toStop;
        private final int start;
        private final int end;
        private final List<Point> path;

        public LegView(boolean ride, int tripId, String line, int boardIdx, int alightIdx, int fromStop, int toStop, int start, int end, List<Point> path) {
            this.ride = ride;
            this.tripId = tripId;
            this.line = line;
            this.boardIdx = boardIdx;
            this.alightIdx = alightIdx;
            this.fromStop = fromStop;
            this.toStop = toStop;
            this.start = start;
            this.end = end;
            this.path = List.copyOf(path);
        }

        public boolean ride() { return ride; }
        public int tripId() { return tripId; }
        public String line() { return line; }
        public int boardIdx() { return boardIdx; }
        public int alightIdx() { return alightIdx; }
        public int fromStop() { return fromStop; }
        public int toStop() { return toStop; }
        public int start() { return start; }
        public int end() { return end; }
        public List<Point> path() { return path; }
    }

    public static final class JourneyView {
        private final int id;
        private final String name;
        private final int origin;
        private final int destination;
        private final int ready;
        private final Status status;
        private final String reason;
        private final List<LegView> legs;
        private final int arrival;

        public JourneyView(int id, int origin, int destination, int ready, Status status, String reason, List<LegView> legs, int arrival) {
            this(id, "R" + id, origin, destination, ready, status, reason, legs, arrival);
        }

        public JourneyView(int id, String name, int origin, int destination, int ready, Status status, String reason, List<LegView> legs, int arrival) {
            this.id = id;
            this.name = name;
            this.origin = origin;
            this.destination = destination;
            this.ready = ready;
            this.status = status;
            this.reason = reason;
            this.legs = List.copyOf(legs);
            this.arrival = arrival;
        }

        public int id() { return id; }
        public String name() { return name; }
        public int origin() { return origin; }
        public int destination() { return destination; }
        public int ready() { return ready; }
        public Status status() { return status; }
        public String reason() { return reason; }
        public List<LegView> legs() { return legs; }
        public int arrival() { return arrival; }

        public boolean served() { return status == Status.SERVED || status == Status.REBOOKED; }
    }

    public static final class SeatRow {
        private final int tripId;
        private final String line;
        private final String name;
        private final int capacity;
        private final List<Integer> stops;
        private final List<Integer> occupied;

        public SeatRow(int tripId, String line, String name, int capacity, List<Integer> stops, List<Integer> occupied) {
            this.tripId = tripId;
            this.line = line;
            this.name = name;
            this.capacity = capacity;
            this.stops = List.copyOf(stops);
            this.occupied = List.copyOf(occupied);
            if (capacity <= 0 || this.stops.size() != this.occupied.size() + 1)
                throw new IllegalArgumentException("SeatRow: kích thước dữ liệu không hợp lệ");
        }

        public int tripId() { return tripId; }
        public String line() { return line; }
        public String name() { return name; }
        public int capacity() { return capacity; }
        public List<Integer> stops() { return stops; }
        public List<Integer> occupied() { return occupied; }
    }

    public static final class Road {
        private final Point from;
        private final Point to;

        public Road(Point from, Point to) {
            this.from = from;
            this.to = to;
        }

        public Point from() { return from; }
        public Point to() { return to; }
    }

    public static final class MapData {
        private final Network network;
        private final List<Road> roads;
        private final Map<String, List<Point>> routePaths;

        public MapData(Network network, List<Road> roads, Map<String, List<Point>> routePaths) {
            this.network = network;
            this.roads = List.copyOf(roads);
            this.routePaths = Map.copyOf(routePaths);
        }

        public Network network() { return network; }
        public List<Road> roads() { return roads; }
        public Map<String, List<Point>> routePaths() { return routePaths; }
    }

    public static final class Options {
        public static final String SPEC_SCENARIO = "Demo đề (demo_spec.txt)";
        private final String scenario;
        private final String planner;
        private final int seed;
        private final int stops;
        private final int seats;
        private final int requests;
        private final String window;

        public Options(String scenario, String planner, int seed, int stops, int seats, int requests, String window) {
            this.scenario = scenario;
            this.planner = planner;
            this.seed = seed;
            this.stops = stops;
            this.seats = seats;
            this.requests = requests;
            this.window = window;
        }

        public String scenario() { return scenario; }
        public String planner() { return planner; }
        public int seed() { return seed; }
        public int stops() { return stops; }
        public int seats() { return seats; }
        public int requests() { return requests; }
        public String window() { return window; }
    }

    public static final class EventInput {
        private final String type;
        private final int time;
        private final int tripId;
        private final int stopIndex;
        private final int delaySeconds;
        private final int stopId;
        private final int origin;
        private final int destination;
        private final int ready;

        public EventInput(String type, int time, int tripId, int stopIndex, int delaySeconds, int stopId, int origin, int destination, int ready) {
            this.type = type;
            this.time = time;
            this.tripId = tripId;
            this.stopIndex = stopIndex;
            this.delaySeconds = delaySeconds;
            this.stopId = stopId;
            this.origin = origin;
            this.destination = destination;
            this.ready = ready;
        }

        public String type() { return type; }
        public int time() { return time; }
        public int tripId() { return tripId; }
        public int stopIndex() { return stopIndex; }
        public int delaySeconds() { return delaySeconds; }
        public int stopId() { return stopId; }
        public int origin() { return origin; }
        public int destination() { return destination; }
        public int ready() { return ready; }

        public int timeMin() { return time / 60; }
        public int delayMin() { return delaySeconds / 60; }
        public int readyMin() { return ready < 0 ? -1 : ready / 60; }
    }

    public static final class EventResult {
        private final String message;
        private final Set<Integer> affected;
        private final Set<Integer> closedStops;
        private final int time;

        public EventResult(String message, Set<Integer> affected, Set<Integer> closedStops, int time) {
            this.message = message;
            this.affected = Set.copyOf(affected);
            this.closedStops = Set.copyOf(closedStops);
            this.time = time;
        }

        public String message() { return message; }
        public Set<Integer> affected() { return affected; }
        public Set<Integer> closedStops() { return closedStops; }
        public int time() { return time; }
    }

    public static final class Comparison {
        private final String planner;
        private final int served;
        private final int total;
        private final double waitMinutes;
        private final double travelMinutes;
        private final double millis;

        public Comparison(String planner, int served, int total, double waitMinutes, double travelMinutes, double millis) {
            this.planner = planner;
            this.served = served;
            this.total = total;
            this.waitMinutes = waitMinutes;
            this.travelMinutes = travelMinutes;
            this.millis = millis;
        }

        public String planner() { return planner; }
        public int served() { return served; }
        public int total() { return total; }
        public double waitMinutes() { return waitMinutes; }
        public double travelMinutes() { return travelMinutes; }
        public double millis() { return millis; }
    }

}
