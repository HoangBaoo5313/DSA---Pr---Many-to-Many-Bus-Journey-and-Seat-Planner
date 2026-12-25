package com.busplanner.routing;

import com.busplanner.ds.LinkedQueue;
import com.busplanner.model.Itinerary;
import com.busplanner.model.Leg;
import com.busplanner.model.Request;
import com.busplanner.seats.SeatLedger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds up to k different journeys for one request.
 * It runs a BFS over sets of excluded trips: each time a journey is found,
 * every trip it uses is excluded in turn to force a different journey.
 */
public class AlternativeFinder {
    private final CsaRouter router;

    /** Maximum number of CSA runs for one request. */
    public int maxRuns = 30;

    public AlternativeFinder(CsaRouter router) {
        this.router = router;
    }

    /** Returns the journeys sorted by arrival time, then by number of transfers. */
    public List<Itinerary> find(Request request, int k, SeatLedger ledger) {
        List<Itinerary> result = new ArrayList<>();
        Set<String> foundSignatures = new HashSet<>();
        Set<Set<Integer>> triedSets = new HashSet<>();

        LinkedQueue<Set<Integer>> queue = new LinkedQueue<>();
        queue.enqueue(new HashSet<>());
        int runs = 0;

        while (!queue.isEmpty() && result.size() < k && runs < maxRuns) {
            Set<Integer> excludedTrips = queue.dequeue();
            if (!triedSets.add(excludedTrips)) {
                continue;
            }

            Itinerary itinerary = router.route(request, ledger, excludedTrips);
            runs++;
            if (itinerary == null) {
                continue;
            }
            if (foundSignatures.add(itinerary.signature())) {
                result.add(itinerary);
            }

            for (Leg ride : itinerary.rides()) {
                Set<Integer> nextSet = new HashSet<>(excludedTrips);
                nextSet.add(ride.trip.id);
                queue.enqueue(nextSet);
            }
        }

        result.sort(Comparator.comparingInt(Itinerary::arrivalTime)
                .thenComparingInt(Itinerary::transfers));
        return result;
    }
}
