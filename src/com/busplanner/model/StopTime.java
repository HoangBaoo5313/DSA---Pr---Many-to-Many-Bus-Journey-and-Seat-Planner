package src.com.busplanner.model;

public class StopTime {
    private int StopID;
    private String ArriveMin;
    private String DepartMin;

    public StopTime(int StopID, String ArriveMin, String DepartMin) {
        this.StopID = StopID;
        this.ArriveMin = ArriveMin;
        this.DepartMin = DepartMin;
    }

    public String getArriveMin() {
        return ArriveMin;
    }

    public String getDepartMin() {
        return DepartMin;
    }

    public int getStopID() {
        return StopID;
    }
}
