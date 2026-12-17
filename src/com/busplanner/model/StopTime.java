package src.com.busplanner.model;

public class StopTime {
    private int StopID;
    private int ArriveMin;
    private int DepartMin;

    public StopTime(int StopID, int ArriveMin, int DepartMin) {
        this.StopID = StopID;
        this.ArriveMin = ArriveMin;
        this.DepartMin = DepartMin;
    }

    public int getArriveMin() {
        return ArriveMin;
    }

    public int getDepartMin() {
        return DepartMin;
    }

    public int getStopID() {
        return StopID;
    }
}
