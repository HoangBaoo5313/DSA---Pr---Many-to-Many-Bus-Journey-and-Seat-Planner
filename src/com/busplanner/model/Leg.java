package model;

public class Leg {
    private int TripID;
    private int BoardIDx;
    private int AlightIDx;
    private int BoardMin;
    private int AlightMin;

    public Leg(int TripID, int BoardIDx, int AlightIDx, int BoardMin, int AlightMin) {
        this.TripID = TripID;
        this.BoardIDx = BoardIDx;
        this.AlightIDx = AlightIDx;
        this.BoardMin = BoardMin;
        this.AlightMin = AlightMin;
    }

    public int getTripID() {
        return TripID;
    }

    public int getBoardIDx() {
        return BoardIDx;
    }

    public int getAlightIDx() {
        return AlightIDx;
    }

    public int getBoardMin() {
        return BoardMin;
    }

    public int getAlightMin() {
        return AlightMin;
    }
}
