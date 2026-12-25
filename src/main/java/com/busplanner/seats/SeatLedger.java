package com.busplanner.seats;

import com.busplanner.model.Trip;

/**
 * Counts the reserved seats on every segment of every trip.
 * Riding from stop index b to stop index a uses segments b .. a-1.
 */
public interface SeatLedger {
    int occupied(Trip trip, int segIdx);

    /** Largest occupied count on segments fromSeg .. toSeg, both included. */
    int maxOccupied(Trip trip, int fromSeg, int toSeg);

    /** Adds delta to segments fromSeg .. toSeg, both included. */
    void add(Trip trip, int fromSeg, int toSeg, int delta);

    String name();

    default boolean hasSeat(Trip trip, int segIdx) {
        return occupied(trip, segIdx) < trip.capacity;
    }

    default boolean canRide(Trip trip, int boardIdx, int alightIdx) {
        return maxOccupied(trip, boardIdx, alightIdx - 1) < trip.capacity;
    }
}
