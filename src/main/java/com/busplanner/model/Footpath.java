package src.com.busplanner.generator.gui.model;

public final class Footpath {
    public final int from, to, seconds;

    public Footpath(int from, int to, int seconds) {
        this.from = from;
        this.to = to;
        this.seconds = seconds;
    }
}