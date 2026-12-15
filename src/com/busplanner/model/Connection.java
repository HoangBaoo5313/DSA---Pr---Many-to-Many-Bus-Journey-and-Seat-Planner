package src.com.busplanner.model;

public class Connection {
    private int FromStop;
    private int ToStop;
    private int SegmentIndex;
    private int TripID;
    private String ArriveMin;
    private String DepartMin;

    public Connection(int TripID, int FromStop, int ToStop, String DepartMin, String ArriveMin, int SegmentIndex) {
        this.TripID = TripID;
        this.ArriveMin = ArriveMin;
        this.DepartMin = DepartMin;
        this.FromStop = FromStop;
        this.ToStop = ToStop;
        this.SegmentIndex = SegmentIndex;
    }

    public int getFromStop() {
        return FromStop;
    }

    public int getToStop() {
        return ToStop;
    }

    public int getSegmentIndex() {
        return SegmentIndex;
    }

    public int getTripID() {
        return TripID;
    }

    public String getArriveMin() {
        return ArriveMin;
    }

    public String getDepartMin() {
        return DepartMin;
    }

    public String toString() {
        return "Trip " + TripID + ": " + FromStop + "->" + ToStop
         + " (" + DepartMin + "->" + ArriveMin + "), seg " + SegmentIndex;
    }
}
