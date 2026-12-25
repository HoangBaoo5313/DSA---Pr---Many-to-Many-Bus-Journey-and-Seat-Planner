package com.busplanner.seats;

import com.busplanner.ds.SegmentTree;
import com.busplanner.model.Trip;

import java.util.HashMap;
import java.util.Map;

/** Sổ ghế bằng segment tree: mỗi chuyến một cây, mọi thao tác O(log L). */
public class SegmentTreeSeatLedger implements SeatLedger {
    private final Map<Integer, SegmentTree> trees = new HashMap<>();

    @Override public int occupied(Trip trip, int segIdx) {
        return maxOccupied(trip, segIdx, segIdx);
    }

    @Override public int maxOccupied(Trip trip, int fromSeg, int toSeg) {
        SegmentTree t = trees.get(trip.id);
        return t == null ? 0 : t.max(fromSeg, toSeg);
    }

    @Override public void add(Trip trip, int fromSeg, int toSeg, int delta) {
        trees.computeIfAbsent(trip.id, k -> new SegmentTree(trip.segmentCount())).add(fromSeg, toSeg, delta);
    }

    @Override public String name() { return "SegmentTree"; }
}
