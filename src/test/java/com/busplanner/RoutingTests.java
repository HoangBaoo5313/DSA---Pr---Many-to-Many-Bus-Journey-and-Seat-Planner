package com.busplanner;

import static com.busplanner.AllTests.check;

import com.busplanner.check.Checker;
import com.busplanner.io.Scenario;
import com.busplanner.io.ScenarioIO;
import com.busplanner.model.Booking;
import com.busplanner.model.Connection;
import com.busplanner.model.Itinerary;
import com.busplanner.model.Leg;
import com.busplanner.model.Network;
import com.busplanner.model.Request;
import com.busplanner.model.Time;
import com.busplanner.model.Trip;
import com.busplanner.routing.AlternativeFinder;
import com.busplanner.routing.CsaRouter;
import com.busplanner.seats.SeatLedger;

import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Tests for Role 2: CsaRouter and AlternativeFinder. */
public class RoutingTests {
    private static final int EIGHT_OCLOCK = Time.parse("08:00");

    static void register() {
        AllTests.test("CSA: demo_spec arrival times", RoutingTests::demoSpec);
        AllTests.test("CSA: R2 takes T2 when T1 is full", RoutingTests::avoidsFullSegment);
        AllTests.test("CSA: transfer needs minTransfer seconds", RoutingTests::respectsMinTransfer);
        AllTests.test("CSA: a delayed trip misses its connection", RoutingTests::delayedTrip);
        AllTests.test("CSA: walking between two trips", RoutingTests::walksToAnotherStop);
        AllTests.test("CSA: closed stops", RoutingTests::closedStops);
        AllTests.test("CSA: invalid requests return null", RoutingTests::invalidRequests);
        AllTests.test("CSA matches ReferenceRouter",
                () -> matchesReference(1, false, false));
        AllTests.test("CSA matches ReferenceRouter with full segments",
                () -> matchesReference(2, true, false));
        AllTests.test("CSA matches ReferenceRouter with full segments and closed stops",
                () -> matchesReference(3, true, true));
        AllTests.test("AlternativeFinder: demo_conflict gives T1 and T2 to R2", RoutingTests::demoConflict);
        AllTests.test("AlternativeFinder: journeys are different and valid", RoutingTests::alternativesAreValid);
    }

    /** Simple ledger where a segment is either empty or full. */
    private static class FakeLedger implements SeatLedger {
        private final Set<String> fullSegments = new HashSet<>();

        void fill(Trip trip, int segIdx) {
            fullSegments.add(trip.id + ":" + segIdx);
        }

        @Override
        public int occupied(Trip trip, int segIdx) {
            if (fullSegments.contains(trip.id + ":" + segIdx)) {
                return trip.capacity;
            }
            return 0;
        }

        @Override
        public int maxOccupied(Trip trip, int fromSeg, int toSeg) {
            int max = 0;
            for (int i = fromSeg; i <= toSeg; i++) {
                max = Math.max(max, occupied(trip, i));
            }
            return max;
        }

        @Override
        public void add(Trip trip, int fromSeg, int toSeg, int delta) {
            throw new UnsupportedOperationException("the router must not change the ledger");
        }

        @Override
        public String name() {
            return "Fake";
        }
    }

    static void demoSpec() throws Exception {
        Scenario scenario = load("demo_spec.txt");
        Request r1 = scenario.requests.get(0);
        Request r2 = scenario.requests.get(1);
        CsaRouter router = new CsaRouter(scenario.network);

        Itinerary first = router.route(r1, null, null);
        Itinerary second = router.route(r2, null, null);

        checkArrival(first, "08:25");
        checkArrival(second, "08:27");
        checkValid(scenario.network, r1, first);
        checkValid(scenario.network, r2, second);
    }

    static void avoidsFullSegment() throws Exception {
        Scenario scenario = load("demo_spec.txt");
        FakeLedger ledger = new FakeLedger();
        ledger.fill(scenario.network.tripByName("T1"), 1);

        Request r2 = scenario.requests.get(1);
        Itinerary itinerary = new CsaRouter(scenario.network).route(r2, ledger, null);

        checkArrival(itinerary, "08:32");
        check(firstTrip(itinerary).equals("T2"), "R2 should take T2: " + itinerary);
    }

    static void respectsMinTransfer() throws Exception {
        Network net = load("demo_spec.txt").network;
        int a = net.stopByName("A").id;
        int c = net.stopByName("C").id;
        CsaRouter router = new CsaRouter(net);

        // T1 reaches B at 08:10 and T2 leaves B at 08:12, exactly 120 seconds later.
        net.minTransfer = 120;
        checkArrival(router.route(a, c, EIGHT_OCLOCK, null, null), "08:22");

        net.minTransfer = 121;
        checkNoRoute(router.route(a, c, EIGHT_OCLOCK, null, null));
    }

    static void delayedTrip() throws Exception {
        Scenario scenario = load("demo_transfer.txt");
        Network net = scenario.network;
        Request r1 = scenario.requests.get(0);
        CsaRouter router = new CsaRouter(net);
        checkArrival(router.route(r1, null, null), "08:19");

        net.tripByName("X1").delayFrom(0, 300);
        net.rebuildConnections();

        Itinerary itinerary = router.route(r1, null, null);
        checkArrival(itinerary, "08:34");
        checkValid(net, r1, itinerary);
    }

    static void walksToAnotherStop() {
        Network net = walkingNetwork();
        int a = net.stopByName("A").id;
        int w = net.stopByName("W").id;
        int b = net.stopByName("B").id;
        CsaRouter router = new CsaRouter(net);

        // 08:10 arrival + 60 s transfer + 120 s walk = 08:13, just in time for Z1.
        Itinerary itinerary = router.route(a, b, EIGHT_OCLOCK, null, null);
        checkArrival(itinerary, "08:20");
        check(itinerary.legs.size() == 3, "expected bus, walk, bus: " + itinerary);

        Set<Integer> excludedTrips = Set.of(net.tripByName("Z1").id);
        checkArrival(router.route(a, b, EIGHT_OCLOCK, null, excludedTrips), "08:36");

        // Walking to the destination does not need the transfer time.
        checkArrival(router.route(a, w, EIGHT_OCLOCK, null, null), "08:12");
    }

    static void closedStops() throws Exception {
        Network walking = walkingNetwork();
        int a = walking.stopByName("A").id;
        int b = walking.stopByName("B").id;
        CsaRouter router = new CsaRouter(walking);

        walking.stopByName("W").closedFrom = Time.parse("08:05");
        checkNoRoute(router.route(a, b, EIGHT_OCLOCK, null, null));
        walking.stopByName("W").closedFrom = Time.parse("08:25");
        checkArrival(router.route(a, b, EIGHT_OCLOCK, null, null), "08:20");

        // T1 still drives through D when D is closed.
        Network net = load("demo_spec.txt").network;
        int start = net.stopByName("A").id;
        int d = net.stopByName("D").id;
        int e = net.stopByName("E").id;
        net.stop(d).closedFrom = EIGHT_OCLOCK;
        router = new CsaRouter(net);
        checkArrival(router.route(start, e, EIGHT_OCLOCK, null, null), "08:27");
        checkNoRoute(router.route(start, d, EIGHT_OCLOCK, null, null));
    }

    static void invalidRequests() throws Exception {
        Network net = load("demo_spec.txt").network;
        CsaRouter router = new CsaRouter(net);
        checkNoRoute(router.route(0, 0, EIGHT_OCLOCK, null, null));
        checkNoRoute(router.route(-1, 2, EIGHT_OCLOCK, null, null));
        checkNoRoute(router.route(0, net.stops.size(), EIGHT_OCLOCK, null, null));
        checkNoRoute(router.route(0, 2, Time.parse("23:00"), null, null));
    }

    static void matchesReference(long seed, boolean limitedSeats, boolean closedStops) {
        Random random = new Random(seed);
        int transferCount = 0;
        int walkCount = 0;

        for (int round = 0; round < 300; round++) {
            Network net = randomNetwork(random);
            FakeLedger ledger = null;
            Set<Integer> excludedTrips = null;

            if (limitedSeats) {
                ledger = new FakeLedger();
                for (Connection c : net.connections()) {
                    if (random.nextInt(4) == 0) {
                        ledger.fill(c.trip, c.segIdx);
                    }
                }
                excludedTrips = Set.of(random.nextInt(net.trips.size()));
            }
            if (closedStops) {
                for (int i = 0; i < 2; i++) {
                    int stop = random.nextInt(net.stops.size());
                    net.stop(stop).closedFrom = randomTime(random, 60);
                }
            }

            CsaRouter router = new CsaRouter(net);
            for (int query = 0; query < 10; query++) {
                int origin = random.nextInt(net.stops.size());
                int dest = random.nextInt(net.stops.size());
                if (origin == dest) {
                    continue;
                }

                Request request = new Request(0, "Q", origin, dest, randomTime(random, 40));
                Itinerary itinerary = router.route(request, ledger, excludedTrips);
                int expected = ReferenceRouter.earliestArrival(net, origin, dest, request.earliestDep,
                        ledger, excludedTrips, random);

                if (itinerary == null) {
                    check(expected == Integer.MAX_VALUE, "CSA missed a journey in round " + round);
                    continue;
                }
                check(itinerary.arrivalTime() == expected, "round " + round + ": CSA arrives at "
                        + itinerary.arrivalTime() + ", expected " + expected);
                checkValid(net, request, itinerary);

                for (Leg ride : itinerary.rides()) {
                    if (limitedSeats) {
                        check(ledger.canRide(ride.trip, ride.boardIdx, ride.alightIdx), "no seat: " + ride);
                        check(!excludedTrips.contains(ride.trip.id), "excluded trip: " + ride);
                    }
                }
                if (itinerary.transfers() > 0) {
                    transferCount++;
                }
                if (itinerary.legs.size() > itinerary.rides().size()) {
                    walkCount++;
                }
            }
        }

        check(transferCount > 50, "too few journeys with a transfer: " + transferCount);
        check(walkCount > 50, "too few journeys with walking: " + walkCount);
    }

    static void demoConflict() throws Exception {
        Scenario scenario = load("demo_conflict.txt");
        Request r2 = scenario.requests.get(0);
        AlternativeFinder finder = new AlternativeFinder(new CsaRouter(scenario.network));

        List<Itinerary> journeys = finder.find(r2, 3, null);

        check(journeys.size() == 2, "expected 2 journeys, found " + journeys.size());
        check(firstTrip(journeys.get(0)).equals("T1"), "first journey should use T1");
        check(firstTrip(journeys.get(1)).equals("T2"), "second journey should use T2");
    }

    static void alternativesAreValid() {
        Random random = new Random(4);
        int severalJourneys = 0;

        for (int round = 0; round < 200; round++) {
            Network net = randomNetwork(random);
            CsaRouter router = new CsaRouter(net);
            Request request = new Request(0, "Q", 0, 1, EIGHT_OCLOCK);

            Itinerary fastest = router.route(request, null, null);
            List<Itinerary> journeys = new AlternativeFinder(router).find(request, 3, null);
            check(journeys.size() <= 3, "more than k journeys");
            if (fastest == null) {
                check(journeys.isEmpty(), "found a journey that CSA did not find");
                continue;
            }

            check(!journeys.isEmpty(), "the fastest journey is missing");
            int previousArrival = fastest.arrivalTime();
            check(journeys.get(0).arrivalTime() == previousArrival, "first journey is not the fastest");

            Set<String> signatures = new HashSet<>();
            for (Itinerary journey : journeys) {
                check(signatures.add(journey.signature()), "duplicate journey: " + journey);
                check(journey.arrivalTime() >= previousArrival, "journeys are not sorted");
                checkValid(net, request, journey);
                previousArrival = journey.arrivalTime();
            }
            if (journeys.size() > 1) {
                severalJourneys++;
            }
        }
        check(severalJourneys > 30, "too few requests with several journeys: " + severalJourneys);
    }

    private static Scenario load(String fileName) throws Exception {
        return ScenarioIO.load(Paths.get("scenarios", fileName));
    }

    private static String firstTrip(Itinerary itinerary) {
        return itinerary.rides().get(0).trip.name;
    }

    private static void checkArrival(Itinerary itinerary, String expected) {
        check(itinerary != null, "no journey found, expected arrival at " + expected);
        String actual = Time.fmt(itinerary.arrivalTime());
        check(actual.equals(expected), "arrives at " + actual + ", expected " + expected);
    }

    private static void checkNoRoute(Itinerary itinerary) {
        check(itinerary == null, "expected no journey, found " + itinerary);
    }

    private static void checkValid(Network net, Request request, Itinerary itinerary) {
        List<String> errors = Checker.check(net, List.of(Booking.served(request, itinerary)));
        check(errors.isEmpty(), "Checker found errors: " + errors);
    }

    /** A -X-> H, walk H -> W, then W -Z1-> B or W -Z2-> B. */
    private static Network walkingNetwork() {
        Network net = new Network();
        net.minTransfer = 60;
        int a = net.addStop("A", 0, 0).id;
        int h = net.addStop("H", 1, 0).id;
        int w = net.addStop("W", 1, 1).id;
        int b = net.addStop("B", 2, 1).id;
        addDirectTrip(net, "X", a, h, "08:00", "08:10");
        addDirectTrip(net, "Z1", w, b, "08:13", "08:20");
        addDirectTrip(net, "Z2", w, b, "08:30", "08:36");
        net.addFootpath(h, w, 120);
        net.rebuildConnections();
        return net;
    }

    private static void addDirectTrip(Network net, String name, int from, int to, String dep, String arr) {
        int[] stops = {from, to};
        int[] times = {Time.parse(dep), Time.parse(arr)};
        net.addTrip(name, name, 5, stops, times, times.clone());
    }

    private static int randomTime(Random random, int maxMinutes) {
        return EIGHT_OCLOCK + 60 * random.nextInt(maxMinutes);
    }

    /** All times are whole minutes, so exact connections happen often. */
    private static Network randomNetwork(Random random) {
        Network net = new Network();
        net.minTransfer = 60 * random.nextInt(4);

        int stopCount = 6 + random.nextInt(7);
        for (int i = 0; i < stopCount; i++) {
            net.addStop("S" + i, i, 0);
        }

        int tripCount = 8 + random.nextInt(15);
        for (int i = 0; i < tripCount; i++) {
            addRandomTrip(net, "T" + i, random);
        }

        for (int i = 0; i < stopCount; i++) {
            int from = random.nextInt(stopCount);
            int to = random.nextInt(stopCount);
            if (from != to && net.walkSeconds(from, to) < 0) {
                net.addFootpath(from, to, 60 * (1 + random.nextInt(6)));
            }
        }
        net.rebuildConnections();
        return net;
    }

    private static void addRandomTrip(Network net, String name, Random random) {
        int length = 2 + random.nextInt(5);
        int[] stops = new int[length];
        int[] arr = new int[length];
        int[] dep = new int[length];

        int stop = random.nextInt(net.stops.size());
        int time = randomTime(random, 60);
        for (int i = 0; i < length; i++) {
            stops[i] = stop;
            arr[i] = time;
            dep[i] = time + 60 * random.nextInt(2);

            int step = 1 + random.nextInt(net.stops.size() - 1);
            stop = (stop + step) % net.stops.size();
            time = dep[i] + 60 * (1 + random.nextInt(8));
        }
        net.addTrip(name, name, 1 + random.nextInt(3), stops, arr, dep);
    }
}
