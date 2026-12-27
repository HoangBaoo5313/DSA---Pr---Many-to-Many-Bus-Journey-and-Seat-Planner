package com.busplanner.app;

import com.busplanner.check.Checker;
import com.busplanner.coord.BranchAndBoundPlanner;
import com.busplanner.coord.FifoPlanner;
import com.busplanner.coord.HardestFirstPlanner;
import com.busplanner.coord.PlanResult;
import com.busplanner.coord.Planner;
import com.busplanner.generator.CityGenerator;
import com.busplanner.generator.GenParams;
import com.busplanner.generator.RequestGenerator;
import com.busplanner.io.Scenario;
import com.busplanner.io.ScenarioIO;
import com.busplanner.model.Booking;
import com.busplanner.model.Leg;
import com.busplanner.model.Network;
import com.busplanner.model.Request;
import com.busplanner.model.Trip;
import com.busplanner.seats.ArraySeatLedger;
import com.busplanner.seats.ReservationManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** So FIFO, Hardest-first và Branch and Bound, ghi ra bench/results.md. Chạy từ thư mục gốc của repo. */
public final class BenchmarkMain {
    private static final String[] NAMES = {"FIFO", "Hardest-first", "Branch and Bound"};
    private static final int[][] WORKLOADS = {{10, 1}, {40, 1}, {200, 1}, {200, 2}};
    private static final int SETS = 20;
    private static final int K = 3;

    public static void main(String[] args) throws IOException {
        StringBuilder out = new StringBuilder("# Planner benchmark\n\n");
        out.append("Java ").append(System.getProperty("java.version"))
                .append(", ").append(System.getProperty("os.name"))
                .append(", ").append(Runtime.getRuntime().availableProcessors()).append(" processor(s). ")
                .append("Every plan is verified by `Checker`.\n");
        demos(out);
        warmUp();
        generated(out);
        Path file = Path.of("bench", "results.md");
        Files.createDirectories(file.getParent());
        Files.write(file, out.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println(out);
    }

    private static Planner[] planners(Network net) {
        return new Planner[]{new FifoPlanner(net), new HardestFirstPlanner(net, K),
                new BranchAndBoundPlanner(net, K, true)};
    }

    private static PlanResult run(Network net, Planner planner, List<Request> requests) {
        PlanResult result = planner.plan(requests, new ReservationManager(new ArraySeatLedger()));
        List<String> errors = Checker.check(net, result.bookings);
        if (!errors.isEmpty()) throw new IllegalStateException(planner.name() + ": " + errors);
        return result;
    }

    private static void demos(StringBuilder out) throws IOException {
        out.append("\n## Demo scenarios\n\n")
                .append("| Scenario | Planner | Served | Total travel (min) | Mean wait (min) |\n")
                .append("|---|---|---|---|---|\n");
        for (String name : new String[]{"demo_spec", "demo_conflict", "demo_transfer"}) {
            Scenario s = ScenarioIO.load(Path.of("scenarios", name + ".txt"));
            Planner[] planners = planners(s.network);
            for (int i = 0; i < planners.length; i++) {
                PlanResult r = run(s.network, planners[i], s.requests);
                out.append(String.format(Locale.US, "| %s | %s | %d/%d | %.1f | %.2f |%n", name, NAMES[i],
                        r.served(), r.bookings.size(), r.totalTravelSeconds() / 60.0, r.avgWaitMinutes()));
            }
        }
    }

    private static Network city(int capacity) {
        GenParams params = new GenParams();
        params.capacity = capacity;
        return new CityGenerator(params).generate();
    }

    private static void warmUp() {
        Network net = city(1);
        List<Request> requests = new RequestGenerator(net, 1).generate(40);
        for (int i = 0; i < 3; i++)
            for (Planner p : planners(net)) run(net, p, requests);
    }

    private static void generated(StringBuilder out) {
        out.append("\n## Generated city (seed 42)\n\n")
                .append(SETS).append(" request sets per workload. Served, travel, wait, full segments and nodes are ")
                .append("means per set. Time is the median. Mean travel and wait count served passengers only.\n\n")
                .append("| Requests | Seats | Planner | Served | Mean travel (min) | Mean wait (min) ")
                .append("| Full segments | Time (ms) | Nodes | Node limit hit | More / fewer than FIFO |\n")
                .append("|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (int[] w : WORKLOADS) {
            int count = w[0], capacity = w[1];
            Network net = city(capacity);
            double[] served = new double[3], travel = new double[3], wait = new double[3];
            double[] full = new double[3], nodes = new double[3];
            double[][] millis = new double[3][SETS];
            int[] limit = new int[3], more = new int[3], fewer = new int[3];
            for (int set = 0; set < SETS; set++) {
                List<Request> requests = new RequestGenerator(net, 1000 + set).generate(count);
                Planner[] planners = planners(net);
                int fifo = 0;
                for (int i = 0; i < planners.length; i++) {
                    PlanResult r = run(net, planners[i], requests);
                    if (i == 0) fifo = r.served();
                    served[i] += r.served();
                    travel[i] += r.avgTravelMinutes();
                    wait[i] += r.avgWaitMinutes();
                    full[i] += fullSegments(net, r);
                    nodes[i] += r.nodesExplored;
                    millis[i][set] = r.computeNanos / 1e6;
                    if (r.hitLimit) limit[i]++;
                    if (r.served() > fifo) more[i]++;
                    if (r.served() < fifo) fewer[i]++;
                }
            }
            for (int i = 0; i < 3; i++) {
                Arrays.sort(millis[i]);
                double median = (millis[i][(SETS - 1) / 2] + millis[i][SETS / 2]) / 2;
                out.append(String.format(Locale.US,
                        "| %d | %d | %s | %.2f | %.2f | %.2f | %.1f | %.2f | %.0f | %d/%d | %d / %d |%n",
                        count, capacity, NAMES[i], served[i] / SETS, travel[i] / SETS, wait[i] / SETS,
                        full[i] / SETS, median, nodes[i] / SETS, limit[i], SETS, more[i], fewer[i]));
            }
        }
    }

    /** Số đoạn (chuyến, segment) đã hết ghế sau khi lập kế hoạch. */
    private static int fullSegments(Network net, PlanResult result) {
        List<int[]> load = new ArrayList<>();
        for (Trip t : net.trips) load.add(new int[t.segmentCount()]);
        for (Booking b : result.bookings) {
            if (!b.isServed()) continue;
            for (Leg leg : b.itinerary.rides())
                for (int s = leg.boardIdx; s < leg.alightIdx; s++) load.get(leg.trip.id)[s]++;
        }
        int full = 0;
        for (Trip t : net.trips)
            for (int n : load.get(t.id))
                if (n >= t.capacity) full++;
        return full;
    }
}
