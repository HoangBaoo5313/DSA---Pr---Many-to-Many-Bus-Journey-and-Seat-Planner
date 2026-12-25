package com.busplanner;

import com.busplanner.check.Checker;
import com.busplanner.coord.*;
import com.busplanner.io.Scenario;
import com.busplanner.io.ScenarioIO;
import com.busplanner.model.*;
import com.busplanner.seats.*;

import java.nio.file.Path;
import java.util.*;

/** Test của Role 3: sổ ghế, đặt chỗ, điều phối. */
public class SeatTests {
    static void register() {
        AllTests.test("Seat: hai sổ ghế cho cùng kết quả", SeatTests::ledgersAgree);
        AllTests.test("Seat: ghế được dùng lại sau khi khách xuống", SeatTests::seatReused);
        AllTests.test("Seat: rollback và chặn trả ghế hai lần", SeatTests::rollbackAndRelease);
        AllTests.test("Coord: demo_conflict FIFO 1/2, hai planner kia 2/2", SeatTests::conflict);
        AllTests.test("Coord: B&B bằng brute force trên 200 bộ ngẫu nhiên", SeatTests::randomInstances);
    }

    static void ledgersAgree() {
        Random random = new Random(1);
        for (int size = 1; size <= 40; size++) {
            Network net = new Network();
            int[] stops = new int[size + 1], times = new int[size + 1];
            for (int i = 0; i <= size; i++) {
                stops[i] = net.addStop("S" + i, i, 0).id;
                times[i] = i * 60;
            }
            Trip t = net.addTrip("T", "L", 100, stops, times, times.clone());
            SeatLedger a = new ArraySeatLedger(), b = new SegmentTreeSeatLedger();
            for (int step = 0; step < 300; step++) {
                int from = random.nextInt(size), to = from + random.nextInt(size - from);
                int delta = random.nextInt(5) - 2;
                a.add(t, from, to, delta);
                b.add(t, from, to, delta);
                int x = random.nextInt(size), y = x + random.nextInt(size - x);
                AllTests.check(a.maxOccupied(t, x, y) == b.maxOccupied(t, x, y), "lệch ở size " + size);
            }
        }
    }

    /** Một chuyến A-B-C-D, sức chứa 1. */
    private static Network line() {
        Network net = new Network();
        for (String name : new String[]{"A", "B", "C", "D"}) net.addStop(name, net.stops.size(), 0);
        int[] times = {100, 200, 300, 400};
        net.addTrip("T1", "L1", 1, new int[]{0, 1, 2, 3}, times, times.clone());
        net.addTrip("T2", "L2", 1, new int[]{2, 3}, new int[]{500, 600}, new int[]{500, 600});
        net.rebuildConnections();
        return net;
    }

    static void seatReused() {
        Network net = line();
        ReservationManager m = new ReservationManager(new ArraySeatLedger());
        Trip t = net.trips.get(0);
        AllTests.check(m.reserve(new Itinerary(List.of(Leg.ride(t, 0, 2)))), "A->C phải giữ được");
        AllTests.check(m.reserve(new Itinerary(List.of(Leg.ride(t, 2, 3)))), "C->D phải giữ được");
        AllTests.check(!m.reserve(new Itinerary(List.of(Leg.ride(t, 1, 2)))), "B->C phải hết ghế");
    }

    static void rollbackAndRelease() {
        Network net = line();
        ReservationManager m = new ReservationManager(new ArraySeatLedger());
        Trip t1 = net.trips.get(0), t2 = net.trips.get(1);
        Itinerary other = new Itinerary(List.of(Leg.ride(t2, 0, 1)));
        AllTests.check(m.reserve(other), "giữ T2");
        Itinerary both = new Itinerary(List.of(Leg.ride(t1, 0, 2), Leg.ride(t2, 0, 1)));
        AllTests.check(!m.reserve(both), "T2 đã đầy");
        AllTests.check(m.ledger().maxOccupied(t1, 0, 2) == 0, "T1 phải được rollback");
        m.release(other);
        boolean thrown = false;
        try {
            m.release(other);
        } catch (IllegalStateException e) {
            thrown = true;
        }
        AllTests.check(thrown, "trả ghế lần hai phải báo lỗi");
        AllTests.check(m.ledger().occupied(t2, 0) == 0, "số ghế không được âm");
    }

    static void conflict() throws Exception {
        Scenario s = ScenarioIO.load(Path.of("scenarios/demo_conflict.txt"));
        Planner[] planners = {new FifoPlanner(s.network), new HardestFirstPlanner(s.network, 3),
                new BranchAndBoundPlanner(s.network, 3, true)};
        int[] expected = {1, 2, 2};
        for (int i = 0; i < planners.length; i++) {
            PlanResult r = planners[i].plan(s.requests, new ReservationManager(new ArraySeatLedger()));
            AllTests.check(r.served() == expected[i], r.toString());
            AllTests.check(Checker.check(s.network, r.bookings).isEmpty(), "checker báo lỗi");
        }
    }

    static void randomInstances() {
        for (int seed = 0; seed < 200; seed++) {
            Random random = new Random(seed);
            Network net = new Network();
            for (int i = 0; i < 6; i++) net.addStop("S" + i, i, 0);
            for (int t = 0; t < 6; t++) {
                List<Integer> ids = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
                Collections.shuffle(ids, random);
                int[] stops = new int[4], times = new int[4];
                int time = 100 + random.nextInt(1000);
                for (int i = 0; i < 4; i++) {
                    stops[i] = ids.get(i);
                    times[i] = time;
                    time += 100 + random.nextInt(300);
                }
                net.addTrip("T" + t, "L" + t, 1, stops, times, times.clone());
            }
            net.rebuildConnections();
            List<Request> requests = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                int origin = random.nextInt(6);
                requests.add(new Request(i, "R" + i, origin, (origin + 1 + random.nextInt(5)) % 6, 0));
            }
            PlanResult hard = run(net, new HardestFirstPlanner(net, 3), requests);
            PlanResult bb = run(net, new BranchAndBoundPlanner(net, 3, true), requests);
            PlanResult brute = run(net, new BranchAndBoundPlanner(net, 3, false), requests);
            run(net, new FifoPlanner(net), requests);
            AllTests.check(!brute.hitLimit, "brute force chạm giới hạn, seed " + seed);
            AllTests.check(bb.served() == brute.served()
                    && bb.totalTravelSeconds() == brute.totalTravelSeconds(), "B&B sai ở seed " + seed);
            AllTests.check(bb.served() >= hard.served(), "B&B kém Hardest-first, seed " + seed);
        }
    }

    /** Chạy planner, kiểm tra bằng Checker và đối chiếu sổ ghế với bookings. */
    private static PlanResult run(Network net, Planner planner, List<Request> requests) {
        ReservationManager m = new ReservationManager(new SegmentTreeSeatLedger());
        PlanResult result = planner.plan(requests, m);
        AllTests.check(Checker.check(net, result.bookings).isEmpty(), planner.name() + ": checker báo lỗi");
        for (Booking b : result.bookings) if (b.isServed()) m.release(b.itinerary);
        for (Trip t : net.trips)
            AllTests.check(m.ledger().maxOccupied(t, 0, t.segmentCount() - 1) == 0, planner.name() + ": rò ghế");
        return result;
    }
}
