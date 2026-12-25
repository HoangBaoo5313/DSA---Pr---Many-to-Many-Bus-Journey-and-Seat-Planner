package com.busplanner.routing;

import com.busplanner.ds.ArrayStack;
import com.busplanner.model.Connection;
import com.busplanner.model.Footpath;
import com.busplanner.model.Itinerary;
import com.busplanner.model.Leg;
import com.busplanner.model.Network;
import com.busplanner.model.Request;
import com.busplanner.model.Trip;
import com.busplanner.seats.SeatLedger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Finds the earliest arrival journey with the Connection Scan Algorithm (CSA).
 * Connections are sorted by departure time, so one pass over the list is enough.
 */
public class CsaRouter {
    private static final int INFINITY = Integer.MAX_VALUE;

    /** One leg of a journey, linked to the step before it. */
    private static class Step {
        final Leg leg;
        final Step previous;

        Step(Leg leg, Step previous) {
            this.leg = leg;
            this.previous = previous;
        }
    }

    private final Network net;

    /** Number of connections checked by the last call to route(). */
    public long lastScanned;

    // ready[s] is the earliest time the passenger can board a bus at stop s.
    private int[] ready;
    private Step[] stepToStop;

    private boolean[] onTrip;
    private int[] boardIdx;
    private Step[] stepBeforeTrip;

    private int bestArrival;
    private Step bestStep;

    public CsaRouter(Network net) {
        this.net = net;
    }

    public Itinerary route(Request request, SeatLedger ledger, Set<Integer> excludedTrips) {
        return route(request.origin, request.dest, request.earliestDep, ledger, excludedTrips);
    }

    /**
     * Returns the earliest arrival journey, or null if there is none.
     * A null ledger ignores seat limits, and null excludedTrips allows every trip.
     */
    public Itinerary route(int origin, int dest, int startTime, SeatLedger ledger, Set<Integer> excludedTrips) {
        lastScanned = 0;
        if (!isValidStop(origin) || !isValidStop(dest) || origin == dest) {
            return null;
        }

        reset();
        ready[origin] = startTime;
        walkFromOrigin(origin, dest, startTime);

        for (Connection c : net.connections()) {
            if (c.dep() < startTime) {
                continue;
            }
            if (c.dep() >= bestArrival) {
                break;
            }
            lastScanned++;

            Trip trip = c.trip;
            if (excludedTrips != null && excludedTrips.contains(trip.id)) {
                continue;
            }
            if (ledger != null && !ledger.hasSeat(trip, c.segIdx)) {
                onTrip[trip.id] = false;
                continue;
            }

            if (!onTrip[trip.id] && canBoard(c)) {
                board(c);
            }
            if (onTrip[trip.id]) {
                getOff(c, dest);
            }
        }

        if (bestStep == null) {
            return null;
        }
        return buildItinerary(bestStep);
    }

    private boolean isValidStop(int stopId) {
        return stopId >= 0 && stopId < net.stops.size();
    }

    private void reset() {
        int stopCount = net.stops.size();
        int tripCount = net.trips.size();

        ready = new int[stopCount];
        Arrays.fill(ready, INFINITY);
        stepToStop = new Step[stopCount];

        onTrip = new boolean[tripCount];
        boardIdx = new int[tripCount];
        stepBeforeTrip = new Step[tripCount];

        bestArrival = INFINITY;
        bestStep = null;
    }

    private void walkFromOrigin(int origin, int dest, int startTime) {
        for (Footpath path : net.footpathsFrom.get(origin)) {
            // A journey must use at least one bus, so walking straight to dest is skipped.
            if (path.to == dest) {
                continue;
            }
            Leg walk = Leg.walk(origin, path.to, path.seconds);
            updateReady(path.to, startTime + path.seconds, new Step(walk, null));
        }
    }

    private boolean canBoard(Connection c) {
        int stop = c.from();
        return ready[stop] <= c.dep() && !net.stop(stop).closedAt(c.dep());
    }

    private void board(Connection c) {
        int tripId = c.trip.id;
        onTrip[tripId] = true;
        boardIdx[tripId] = c.segIdx;
        stepBeforeTrip[tripId] = stepToStop[c.from()];
    }

    private void getOff(Connection c, int dest) {
        int stop = c.to();
        int arrival = c.arr();
        // The bus still passes through a closed stop, but nobody can get off there.
        if (net.stop(stop).closedAt(arrival)) {
            return;
        }

        int tripId = c.trip.id;
        Leg ride = Leg.ride(c.trip, boardIdx[tripId], c.segIdx + 1);
        Step rideStep = new Step(ride, stepBeforeTrip[tripId]);

        if (stop == dest) {
            updateBest(arrival, rideStep);
            return;
        }

        int readyTime = arrival + net.minTransfer;
        updateReady(stop, readyTime, rideStep);

        for (Footpath path : net.footpathsFrom.get(stop)) {
            Step walkStep = new Step(Leg.walk(stop, path.to, path.seconds), rideStep);
            if (path.to != dest) {
                updateReady(path.to, readyTime + path.seconds, walkStep);
            } else if (!net.stop(dest).closedAt(arrival + path.seconds)) {
                updateBest(arrival + path.seconds, walkStep);
            }
        }
    }

    private void updateReady(int stop, int time, Step step) {
        if (time < ready[stop]) {
            ready[stop] = time;
            stepToStop[stop] = step;
        }
    }

    private void updateBest(int arrival, Step step) {
        if (arrival < bestArrival) {
            bestArrival = arrival;
            bestStep = step;
        }
    }

    /** Steps are linked from the last leg to the first, so a stack puts them back in order. */
    private Itinerary buildItinerary(Step lastStep) {
        ArrayStack<Leg> stack = new ArrayStack<>();
        for (Step step = lastStep; step != null; step = step.previous) {
            stack.push(step.leg);
        }

        List<Leg> legs = new ArrayList<>();
        while (!stack.isEmpty()) {
            legs.add(stack.pop());
        }
        return new Itinerary(legs);
    }
}
