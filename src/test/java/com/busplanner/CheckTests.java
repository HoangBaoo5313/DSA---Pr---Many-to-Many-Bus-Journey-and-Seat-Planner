package com.busplanner;

import com.busplanner.check.Checker;
import com.busplanner.io.Scenario;
import com.busplanner.io.ScenarioIO;
import com.busplanner.model.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CheckTests {

    private static Scenario demo() throws Exception {
        return ScenarioIO.load(Path.of("scenarios/demo_spec.txt"));
    }

    public static void register() {
        AllTests.test("Checker: the valid plan from the brief (R1 on T1, R2 on T2) has no errors", () -> {
            Scenario sc = demo();
            Network net = sc.network;
            List<Booking> bs = new ArrayList<>();
            bs.add(Booking.served(sc.requests.get(0), new Itinerary(List.of(Leg.ride(net.tripByName("T1"), 0, 2)))));
            bs.add(Booking.served(sc.requests.get(1), new Itinerary(List.of(Leg.ride(net.tripByName("T2"), 0, 2)))));
            List<String> errs = Checker.check(net, bs);
            AllTests.check(errs.isEmpty(), "expected no errors: " + errs);
        });

        AllTests.test("Checker: boarding before the passenger is ready is reported", () -> {
            Network net = demo().network;
            Request late = new Request(10, "Late", net.stopByName("A").id, net.stopByName("D").id, Time.parse("09:00"));
            List<String> errs = Checker.check(net, List.of(
                    Booking.served(late, new Itinerary(List.of(Leg.ride(net.tripByName("T1"), 0, 2))))));
            AllTests.check(!errs.isEmpty(), "early boarding must be reported");
        });

        AllTests.test("Checker: a transfer shorter than the minimum time is reported", () -> {
            Network net = demo().network;
            int old = net.minTransfer;
            try {
                net.minTransfer = 300; 
                Request tr = new Request(11, "Transfer", net.stopByName("A").id, net.stopByName("E").id, Time.parse("08:00"));
                List<String> errs = Checker.check(net, List.of(Booking.served(tr, new Itinerary(List.of(
                        Leg.ride(net.tripByName("T1"), 0, 1), Leg.ride(net.tripByName("T2"), 0, 2))))));
                AllTests.check(!errs.isEmpty(), "the short transfer must be reported");
            } finally {
                net.minTransfer = old;
            }
        });

        AllTests.test("Checker: going over the capacity on one segment is reported", () -> {
            Scenario sc = demo();
            Network net = sc.network;
            Trip t1 = net.tripByName("T1"); // capacity 1
            List<Booking> bs = new ArrayList<>();
            bs.add(Booking.served(sc.requests.get(0), new Itinerary(List.of(Leg.ride(t1, 0, 2)))));
            bs.add(Booking.served(sc.requests.get(1), new Itinerary(List.of(Leg.ride(t1, 1, 3)))));
            List<String> errs = Checker.check(net, bs);
            AllTests.check(!errs.isEmpty(), "the capacity overflow must be reported");
        });

        AllTests.test("Checker: walking to a closed stop is reported", () -> {
            Network net = demo().network;
            int d = net.stopByName("D").id, e = net.stopByName("E").id;
            net.addFootpath(d, e, 150);
            Request r = new Request(12, "WalkClosed", net.stopByName("A").id, e, Time.parse("08:00"));
            Booking b = Booking.served(r, new Itinerary(List.of(
                    Leg.ride(net.tripByName("T1"), 0, 2), Leg.walk(d, e, 150))));

            AllTests.check(Checker.check(net, List.of(b)).isEmpty(), "an open stop must give no errors");

            net.stop(e).closedFrom = Time.parse("08:27"); 
            List<String> errs = Checker.check(net, List.of(b));
            AllTests.check(!errs.isEmpty(), "walking to a closed stop must be reported");
        });
    }
}
