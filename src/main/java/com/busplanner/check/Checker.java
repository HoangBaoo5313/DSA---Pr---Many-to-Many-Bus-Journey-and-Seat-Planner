package com.busplanner.check;
import com.busplanner.model.*;
import java.util.*;

public final class Checker {
    private Checker() {}

    public static List<String> check(Network net, Collection<Booking> bookings) {
        List<String> errors = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        Map<Integer, int[]> load = new HashMap<>();

        for (Booking b : bookings) {
            Request r = b.request;
            if (!seen.add(r.id)) 
                errors.add(r.name + ": more than one booking");
           
            if (!b.isServed()) {
                if (b.reason == null) errors.add(r.name + ": unserved but has no reason");
                continue;
            }

            List<Leg> legs = b.itinerary.legs;
            if (legs.isEmpty()) {
                errors.add(r.name + ": empty itinerary");
                continue;
            }

            int pos = r.origin;
            int time = r.earliestDep;
            boolean lastWasRide = false;
            boolean hasRide = false;

            for (int i = 0; i < legs.size(); i++) {
                Leg l = legs.get(i);
                if (l.fromStop() != pos)
                    errors.add(r.name + ": leg starts at stop " + l.fromStop() + " but passenger is at " + pos);

                if (l.isRide()) {
                    Trip t = l.trip;
                    if (l.boardIdx < 0 || l.alightIdx >= t.stopCount() || l.boardIdx >= l.alightIdx) {
                        errors.add(r.name + ": bad board/alight index on " + t.name);
                        continue;
                    }

                    int boardTime = t.dep[l.boardIdx];
                    int alightTime = t.arr[l.alightIdx];

                    int earliest = time;
                    if (lastWasRide) earliest = time + net.minTransfer;
                    if (boardTime < earliest)
                        errors.add(r.name + ": boards " + t.name + " at " + Time.fmt(boardTime)
                                + " but can only be there at " + Time.fmt(earliest));

                    if (net.stop(t.stops[l.boardIdx]).closedAt(boardTime))
                        errors.add(r.name + ": boards at closed stop " + net.stop(t.stops[l.boardIdx]).name);
                    if (net.stop(t.stops[l.alightIdx]).closedAt(alightTime))
                        errors.add(r.name + ": alights at closed stop " + net.stop(t.stops[l.alightIdx]).name);

                    int[] seats = load.computeIfAbsent(t.id, k -> new int[t.segmentCount()]);
                    for (int s = l.boardIdx; s < l.alightIdx; s++) seats[s]++;

                    time = alightTime;
                    pos = t.stops[l.alightIdx];
                    lastWasRide = true;
                    hasRide = true;
                } else {
                    int w = net.walkSeconds(l.walkFrom, l.walkTo);
                    if (w < 0) errors.add(r.name + ": no footpath " + l.walkFrom + "->" + l.walkTo);
                    else if (w != l.walkSeconds) errors.add(r.name + ": wrong walk time");

                    boolean isLast = (i == legs.size() - 1);
                    int arriveWalk = time + l.walkSeconds;
                    if (l.walkTo >= 0 && l.walkTo < net.stops.size() && net.stop(l.walkTo).closedAt(arriveWalk))
                        errors.add(r.name + ": walks to closed stop " + net.stop(l.walkTo).name);
                    time = time + l.walkSeconds;
                    if (lastWasRide && !isLast) time = time + net.minTransfer;

                    pos = l.walkTo;
                    lastWasRide = false;
                }
            }

            if (pos != r.dest) 
                errors.add(r.name + ": ends at stop " + pos + " instead of " + r.dest);
            
            if (!hasRide) 
                errors.add(r.name + ": itinerary has no bus leg");
        }

        for (Map.Entry<Integer, int[]> e : load.entrySet()) {
            Trip t = net.trips.get(e.getKey());
            int[] seats = e.getValue();
            for (int s = 0; s < seats.length; s++)
                if (seats[s] > t.capacity)
                    errors.add(t.name + ": segment " + s + " has " + seats[s] + " passengers > capacity " + t.capacity);
        }
        return errors;
    }

    public static void main(String[] args) throws java.io.IOException {
        com.busplanner.io.Scenario sc = com.busplanner.io.ScenarioIO.load(java.nio.file.Path.of("scenarios/demo_spec.txt"));
        Network net = sc.network;
        Request r1 = sc.requests.get(0), r2 = sc.requests.get(1);
        Trip t1 = net.tripByName("T1"), t2 = net.tripByName("T2");

        List<Booking> good = new ArrayList<>();
        good.add(Booking.served(r1, new Itinerary(List.of(Leg.ride(t1, 0, 2)))));
        good.add(Booking.served(r2, new Itinerary(List.of(Leg.ride(t2, 0, 2)))));
        System.out.println("good: " + check(net, good));

        Request late = new Request(10, "Late", net.stopByName("A").id, net.stopByName("D").id, Time.parse("09:00"));
        List<Booking> bad1 = List.of(Booking.served(late, new Itinerary(List.of(Leg.ride(t1, 0, 2)))));
        System.out.println("bad1 (early board): " + check(net, bad1));

        net.minTransfer = 300;
        Request tr = new Request(11, "Transfer", net.stopByName("A").id, net.stopByName("E").id, Time.parse("08:00"));
        List<Booking> bad2 = List.of(Booking.served(tr, new Itinerary(List.of(Leg.ride(t1, 0, 1), Leg.ride(t2, 0, 2)))));
        System.out.println("bad2 (transfer): " + check(net, bad2));
        net.minTransfer = 120;

        List<Booking> bad3 = new ArrayList<>();
        bad3.add(Booking.served(r1, new Itinerary(List.of(Leg.ride(t1, 0, 2)))));
        bad3.add(Booking.served(r2, new Itinerary(List.of(Leg.ride(t1, 1, 3)))));
        System.out.println("bad3 (over capacity): " + check(net, bad3));

        int d = net.stopByName("D").id, e =net.stopByName("E").id;
        net.addFootpath(d, e, 150);
        Request wc = new Request(12, "WalkClosed", net.stopByName("A").id, e, Time.parse("08:00"));
        List<Booking> walkOk = List.of(Booking.served(wc, new Itinerary(List.of(Leg.ride(t1, 0, 2), Leg.walk(d, e, 150)))));
        System.out.println("walk, E open (expect[]): " + check(net, walkOk));
        net.stop(e).closedFrom = Time.parse("08:27");
        System.out.println("bad4 (walk to closed stop): " + check(net, walkOk));
        net.stop(e).closedFrom = Stop.NEVER;
    }
}
