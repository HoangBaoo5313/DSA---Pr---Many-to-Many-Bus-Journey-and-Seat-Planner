package com.busplanner;

import com.busplanner.model.Connection;
import com.busplanner.model.Footpath;
import com.busplanner.model.Network;
import com.busplanner.model.Trip;
import com.busplanner.seats.SeatLedger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Slow but simple router used to check CsaRouter.
 * It scans the connections in random order until nothing changes (like Bellman-Ford),
 * so it does not depend on the sorted order that CSA needs.
 */
public class ReferenceRouter {

    /** Returns the earliest arrival time, or Integer.MAX_VALUE if dest cannot be reached. */
    public static int earliestArrival(Network net, int origin, int dest, int startTime,
                                      SeatLedger ledger, Set<Integer> excludedTrips, Random random) {
        int[] ready = new int[net.stops.size()];
        Arrays.fill(ready, Integer.MAX_VALUE);
        ready[origin] = startTime;
        for (Footpath path : net.footpathsFrom.get(origin)) {
            int time = startTime + path.seconds;
            if (path.to != dest && !net.stop(path.to).closedAt(time)) {
                ready[path.to] = Math.min(ready[path.to], time);
            }
        }

        // onBoard[t][i] is true if the passenger can be on trip t during segment i.
        boolean[][] onBoard = new boolean[net.trips.size()][];
        for (Trip trip : net.trips) {
            onBoard[trip.id] = new boolean[trip.segmentCount()];
        }

        List<Connection> connections = new ArrayList<>();
        for (Connection c : net.connections()) {
            boolean excluded = excludedTrips != null && excludedTrips.contains(c.trip.id);
            boolean full = ledger != null && !ledger.hasSeat(c.trip, c.segIdx);
            if (c.dep() >= startTime && !excluded && !full) {
                connections.add(c);
            }
        }

        int best = Integer.MAX_VALUE;
        boolean changed = true;
        while (changed) {
            changed = false;
            Collections.shuffle(connections, random);

            for (Connection c : connections) {
                boolean[] segments = onBoard[c.trip.id];
                if (!segments[c.segIdx]) {
                    boolean stays = c.segIdx > 0 && segments[c.segIdx - 1];
                    boolean boards = ready[c.from()] <= c.dep() && !net.stop(c.from()).closedAt(c.dep());
                    if (!stays && !boards) {
                        continue;
                    }
                    segments[c.segIdx] = true;
                    changed = true;
                }

                int stop = c.to();
                int arrival = c.arr();
                if (net.stop(stop).closedAt(arrival)) {
                    continue;
                }
                if (stop == dest && arrival < best) {
                    best = arrival;
                    changed = true;
                }
                if (arrival + net.minTransfer < ready[stop]) {
                    ready[stop] = arrival + net.minTransfer;
                    changed = true;
                }

                for (Footpath path : net.footpathsFrom.get(stop)) {
                    int walkArrival = arrival + path.seconds;
                    if (net.stop(path.to).closedAt(walkArrival)) {
                        continue;
                    }
                    if (path.to == dest && walkArrival < best) {
                        best = walkArrival;
                        changed = true;
                    }
                    if (walkArrival + net.minTransfer < ready[path.to]) {
                        ready[path.to] = walkArrival + net.minTransfer;
                        changed = true;
                    }
                }
            }
        }
        return best;
    }
}
