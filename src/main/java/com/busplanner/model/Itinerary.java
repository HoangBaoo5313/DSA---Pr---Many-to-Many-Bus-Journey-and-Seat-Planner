package src.com.busplanner.generator.gui.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Itinerary {
    public final List<Leg> legs;

    public Itinerary(List<Leg> legs) {
        this.legs = Collections.unmodifiableList(new ArrayList<>(legs));
    }

    public List<Leg> rides() {
        List<Leg> r = new ArrayList<>();
        for (Leg l : legs) if (l.isRide()) r.add(l);
        return r;
    }

    /** Giờ lên chuyến xe đầu tiên. */
    public int firstBoardTime() { return rides().get(0).boardTime(); }

    /** Giờ tới đích (nếu chặng cuối là đi bộ thì cộng thời gian đi bộ). */
    public int arrivalTime() {
        int t = 0;
        for (Leg l : legs) t = l.isRide() ? l.alightTime() : t + l.walkSeconds;
        return t;
    }

    public int transfers() { return Math.max(0, rides().size() - 1); }

    /** Chuỗi chuyến đã dùng, để so sánh hai hành trình có giống nhau không. */
    public String signature() {
        StringBuilder sb = new StringBuilder();
        for (Leg l : rides()) sb.append(l.trip.id).append(':').append(l.boardIdx).append('-').append(l.alightIdx).append(';');
        return sb.toString();
    }

    @Override public String toString() { return legs.toString(); }
}