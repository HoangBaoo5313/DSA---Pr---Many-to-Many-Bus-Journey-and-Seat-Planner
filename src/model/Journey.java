package model;
import java.util.List;

public class Journey {
    private int ArrivalMin;
    private List<Leg> Legs;

    public Journey(int ArrivalMin, List<Leg> Legs) {
        this.ArrivalMin = ArrivalMin;
        this.Legs = Legs;
    }

    public int getArrivalMin() {
        return ArrivalMin;
    }

    public List<Leg> getLegs() {
        return Legs;
    }
}
