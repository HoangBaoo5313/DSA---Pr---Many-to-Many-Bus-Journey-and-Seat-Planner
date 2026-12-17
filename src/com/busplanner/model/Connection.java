package src.com.busplanner.model;

public class Connection {
    private int FromStop;
    private int ToStop;
    private int SegmentIndex;
    private int TripID;
    private int ArriveMin;
    private int DepartMin;

    public Connection(int TripID, int FromStop, int ToStop, int DepartMin, int ArriveMin, int SegmentIndex) {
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

    public int getArriveMin() {
        return ArriveMin;
    }

    public int getDepartMin() {
        return DepartMin;
    }

    public String toString() {
        return "Trip " + TripID + ": " + FromStop + "->" + ToStop
         + " (" + toTime(DepartMin) + "->" + toTime(ArriveMin) + "), seg " + SegmentIndex;
    }

    static String toTime(int min) {
        return String.format("%02d:%02d", min / 60, min % 60);
    }
}
