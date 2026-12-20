package src.com.busplanner.generator.gui.model;
import java.util.List;

public class Journey {
    private int arrivalMin;
    private List<Leg> legs;

    public Journey(int arrivalMin, List<Leg> legs) {
        this.arrivalMin = arrivalMin;
        this.legs = legs;
    }

    public int getArrivalMin() {
        return arrivalMin;
    }

    public List<Leg> getLegs() {
        return legs;
    }
}
