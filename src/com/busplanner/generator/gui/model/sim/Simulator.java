package src.com.busplanner.generator.gui.model.sim;

import src.com.busplanner.generator.gui.model.Booking;
import src.com.busplanner.generator.gui.model.BookingStatus;
import src.com.busplanner.generator.gui.model.Leg;
import src.com.busplanner.generator.gui.model.Journey;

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


    public void put(Booking booking, Journey journey) {

        int requestId = booking.getRequestId();

        Booking oldBooking = bookings.get(requestId);

        if (oldBooking != null) {
            remove(oldBooking);
        }

        bookings.put(requestId, booking);

        if (booking.getStatus().equals(BookingStatus.UNSERVED)){
            return;
        }

        for (Leg leg : journey.getLegs()) {

            if (leg.isRide()) {

                addIndex(byTrip, leg.getTripId(), requestId);

                int from = leg.getTripId().stops[leg.getBoardIndex()];

                int to = leg.getTripId().stops[leg.getAlightIndex()];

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

        int requestId = booking.getRequestId();

      
        if (bookings.get(requestId) != booking) {
            return;
        }

        bookings.remove(requestId);

        if (booking.getStatus().equals(BookingStatus.UNSERVED)) {
            return;
        }

        for (Leg leg : booking.journey.legs) {

            if (leg.isRide()) {

                removeIndex(byTrip, leg.getTripId(), requestId);

                int from = leg.getTripId().stops[leg.getBoardIndex()];
                int to = leg.getTripId().stops[leg.getAlightIndex()];

                removeIndex(byStop, from, requestId);
                removeIndex(byStop, to, requestId);

            } else {

                removeIndex(byStop, leg.getWalkFrom(), requestId);
                removeIndex(byStop, leg.getWalkTo(), requestId);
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
