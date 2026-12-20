package src.com.busplanner.generator.gui.model;

public class Stop {
    private int stopId;
    private String stopName;
    private int x;
    private int y;

    public Stop(int stopId, String stopName, int x, int y) {
        this.stopId = stopId;
        this.stopName = stopName;
        this.x = x;
        this.y = y;
    }

    public int getStopId() {
        return stopId;
    }

    public String getStopName() {
        return stopName;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
}