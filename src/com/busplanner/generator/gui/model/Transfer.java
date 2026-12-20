package src.com.busplanner.generator.gui.model;

public class Transfer {
    private int fromStop;
    private int toStop;
    private int walkMin;

    public Transfer(int fromStop, int toStop, int walkMin) {
        this.fromStop = fromStop;
        this.toStop = toStop;
        this.walkMin = walkMin;
    }
    
    public int getFromStop() {
        return fromStop;
    }

    public int getToStop() {
        return toStop;
    }
    
    public int getWalkMin() {
        return walkMin;
    }
}
