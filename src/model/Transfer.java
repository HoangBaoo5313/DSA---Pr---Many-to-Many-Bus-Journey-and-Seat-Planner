package model;

public class Transfer {
    private int FromStop;
    private int ToStop;
    private int WalkMin;

    public Transfer(int FromStop, int ToStop, int WalkMin) {
        this.FromStop = FromStop;
        this.ToStop = ToStop;
        this.WalkMin = WalkMin;
    }
    
    public int getFromStop() {
        return FromStop;
    }

    public int getToStop() {
        return ToStop;
    }
    
    public int getWalkMin() {
        return WalkMin;
    }
}
