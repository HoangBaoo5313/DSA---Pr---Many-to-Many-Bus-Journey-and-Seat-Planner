package src.com.busplanner.generator.gui.model;

public final class Stop {
    public static final int NEVER = Integer.MAX_VALUE;

    public final int id;
    public final String name;
    public final int x, y;
   
    public int closedFrom = NEVER;

    public Stop(int id, String name, int x, int y) {
        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
    }

    /** Trạm có bị đóng tại thời điểm t không. */
    public boolean closedAt(int t) { return t >= closedFrom; }

    /** Trạm đang có lệnh đóng (bất kể thời điểm). */
    public boolean hasClosure() { return closedFrom != NEVER; }

    @Override public String toString() { return name; }
}