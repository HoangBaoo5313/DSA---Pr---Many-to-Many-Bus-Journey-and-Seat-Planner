package src.com.busplanner.generator.gui.model;

public final class Connection {
    public final Trip trip;
    public final int segIdx;

    public Connection(Trip trip, int segIdx) {
        this.trip = trip;
        this.segIdx = segIdx;
    }

    public int from() { return trip.stops[segIdx]; }
    public int to() { return trip.stops[segIdx + 1]; }
    public int dep() { return trip.dep[segIdx]; }
    public int arr() { return trip.arr[segIdx + 1]; }

    @Override public String toString() {
        return trip.name + "#" + segIdx + " " + from() + "->" + to() + " " + Time.fmt(dep()) + "-" + Time.fmt(arr());
    }
}