package src.com.busplanner.model;

public class Stop {
    private int StopID;
    private String StopName;
    private int x;
    private int y;

    public Stop(int StopID, String StopName, int x, int y) {
        this.StopID = StopID;
        this.StopName = StopName;
        this.x = x;
        this.y = y;
    }

    public int getStopID() {
        return StopID;
    }

    public String getStopName() {
        return StopName;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
}