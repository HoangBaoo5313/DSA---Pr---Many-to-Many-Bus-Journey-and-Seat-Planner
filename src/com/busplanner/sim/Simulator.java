package com.busplanner.sim;

import com.busplanner.model.Booking;
import com.busplanner.model.Walk;

import java.util.*;

public class Simulator {

    private final Map<Integer, Booking> bookings =
            new HashMap<>();

    private final Map<Integer, Set<Integer>> byTrip =
            new HashMap<>();

    private final Map<Integer, Set<Integer>> byStop =
            new HashMap<>();

    private final Event.EventQueue eventQueue =
            new Event.EventQueue();


    // add booking update
    public void put(Booking booking) {

        int requestId = booking.request.id;

        Booking oldBooking = bookings.get(requestId);

        if (oldBooking != null) {
            remove(oldBooking);
        }

        bookings.put(requestId, booking);

        // only update index if booking is served
        if (!booking.isServed()) {
            return;
        }

        for (Walk leg : booking.itinerary.legs) {

            if (leg.isRide()) {

                addIndex(byTrip, leg.trip.id, requestId);

                int from = leg.trip.stops[leg.boardIdx];

                int to = leg.trip.stops[leg.alightIdx];

                addIndex(byStop, from, requestId);
                addIndex(byStop, to, requestId);

            } else {

                // walk 
                addIndex(byStop, leg.walkFrom, requestId);
                addIndex(byStop, leg.walkTo, requestId);
            }
        }
    }


    // remove booking update
    public void remove(Booking booking) {

        int requestId = booking.request.id;

        // only remove if the booking is still the same as in the map
        if (bookings.get(requestId) != booking) {
            return;
        }

        bookings.remove(requestId);

        if (!booking.isServed()) {
            return;
        }

        for (Walk leg : booking.itinerary.legs) {

            if (leg.isRide()) {

                removeIndex(byTrip, leg.trip.id, requestId);

                int from = leg.trip.stops[leg.boardIdx];
                int to = leg.trip.stops[leg.alightIdx];

                removeIndex(byStop, from, requestId);
                removeIndex(byStop, to, requestId);

            } else {

                removeIndex(byStop, leg.walkFrom, requestId);
                removeIndex(byStop, leg.walkTo, requestId);
            }
        }
    }


    // add requestId to an index
    private void addIndex(
            Map<Integer, Set<Integer>> index,
            int key, int requestId) {

        index.computeIfAbsent(
                key, k -> new HashSet<>()
        ).add(requestId);
    }


    // remove requestId from an index
    private void removeIndex(
            Map<Integer, Set<Integer>> index,
            int key, int requestId) {

        Set<Integer> requests = index.get(key);

        if (requests == null) {
            return;
        }

        requests.remove(requestId);

        if (requests.isEmpty()) {
            index.remove(key);
        }
    }


    // find the affected requests by an event
    public Set<Integer> affectedRequests(Event event) {

        switch (event.type) {

            case DELAY_TRIP:
                return new HashSet<>(
                        byTrip.getOrDefault(
                                event.tripId,
                                Collections.emptySet()
                        )
                );

            case CLOSE_STOP:
            case REOPEN_STOP:
                return new HashSet<>(
                        byStop.getOrDefault(
                                event.stopId,
                                Collections.emptySet()
                        )
                );

            case NEW_REQUEST:
                return new HashSet<>();

            default:
                return new HashSet<>();
        }
    }


    // find the booking by requestId
    public Booking booking(int requestId) {
        return bookings.get(requestId);
    }


    // get all bookings
    public Collection<Booking> bookings() {
        return new ArrayList<>(bookings.values());
    }


    // schedule an event
    public void schedule(Event event) {
        eventQueue.schedule(event);
    }


    // get the next event
    public Event nextEvent() {
        return eventQueue.poll();
    }


    public boolean hasPendingEvents() {
        return !eventQueue.isEmpty();
    }


    public int pendingEvents() {
        return eventQueue.size();
    }
}
