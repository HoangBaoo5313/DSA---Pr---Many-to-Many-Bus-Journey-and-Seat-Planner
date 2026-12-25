package com.busplanner.seats;

import com.busplanner.model.Trip;

import java.util.HashMap;
import java.util.Map;

/** Sổ ghế bằng mảng: mỗi chuyến một int[] theo đoạn. Hỏi 1 đoạn O(1), max/cộng trên L đoạn O(L). */
public class ArraySeatLedger implements SeatLedger {
    private final Map<Integer, int[]> seats = new HashMap<>();

    @Override public int occupied(Trip trip, int segIdx) {
        int[] a = seats.get(trip.id);
        return a == null ? 0 : a[segIdx];
    }

    @Override public int maxOccupied(Trip trip, int fromSeg, int toSeg) {
        int[] a = seats.get(trip.id);
        if (a == null) return 0;
        int best = a[fromSeg];
        for (int i = fromSeg + 1; i <= toSeg; i++) best = Math.max(best, a[i]);
        return best;
    }

    @Override public void add(Trip trip, int fromSeg, int toSeg, int delta) {
        int[] a = seats.computeIfAbsent(trip.id, k -> new int[trip.segmentCount()]);
        for (int i = fromSeg; i <= toSeg; i++) a[i] += delta;
    }

    @Override public String name() { return "Array"; }
}
