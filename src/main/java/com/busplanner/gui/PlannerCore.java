package com.busplanner.gui;

import com.busplanner.check.Checker;
import com.busplanner.coord.*;
import com.busplanner.generator.*;
import com.busplanner.gui.AppState.*;
import com.busplanner.gui.GuiData.*;
import com.busplanner.model.*;
import com.busplanner.io.Scenario;
import com.busplanner.io.ScenarioIO;
import java.io.IOException;
import java.nio.file.Path;
import com.busplanner.seats.*;
import com.busplanner.sim.Event;
import com.busplanner.sim.Simulator;

import java.util.ArrayList;
import java.util.List;

/** Bridge between Swing and the actual project algorithms. No sample data here. */
public final class PlannerCore implements AppState.Core {
    private static final int ALTERNATIVES = 3;
    private Network network;
    private Simulator simulator;
    private List<Request> requests = List.of();
    private Event.EventQueue scenarioEvents = new Event.EventQueue();

    @Override public ScenarioData generate(Options options) {
        if (Options.SPEC_SCENARIO.equals(options.scenario())) {
            Path file = Path.of("scenarios", "demo_spec.txt");
            try {
                Scenario scenario = ScenarioIO.load(file);
                return load(scenario.network, scenario.requests, scenario.events);
            } catch (IOException ex) {
                throw new IllegalStateException("Không mở được " + file.toAbsolutePath()
                        + ". Hãy chạy ứng dụng từ thư mục gốc project.", ex);
            }
        }
        GenParams p = new GenParams();
        p.seed = options.seed();
        p.targetStops = options.stops();
        p.capacity = options.seats();
        Network next = new CityGenerator(p).generate();
        RequestGenerator gen = new RequestGenerator(next, p.seed);
        if (options.window().startsWith("Cuối ngày")) {
            gen.windowStart = Time.parse("09:00");
            gen.windowEnd = Time.parse("09:25");
        } else {
            gen.windowStart = Time.parse("07:00");
            gen.windowEnd = Time.parse("08:00");
        }
        List<Request> generated = List.copyOf(gen.generate(options.requests()));
        return load(next, generated, List.of());
    }

    private ScenarioData load(Network next, List<Request> input, List<Event> events) {
        MapData map = GuiAdapter.toMapData(next);
        network = next;
        requests = List.copyOf(input);
        simulator = null;
        scenarioEvents.clear();
        for (Event event : events) scenarioEvents.schedule(event);
        return new ScenarioData(map, requests);
    }

    private void requireNetwork() {
        if (network == null) throw new IllegalStateException("Hãy sinh thành phố trước.");
    }

    private Planner planner(String name) {
        switch (name) {
            case "FIFO": return new FifoPlanner(network);
            case "Hardest-first": return new HardestFirstPlanner(network, ALTERNATIVES);
            case "Branch & Bound": return new BranchAndBoundPlanner(network, ALTERNATIVES, true);
            default: throw new IllegalArgumentException("Planner không hợp lệ: " + name);
        }
    }

    private PlanResult execute(String name, ReservationManager reservations) {
        PlanResult result = planner(name).plan(requests, reservations);
        List<String> errors = Checker.check(network, result.bookings);
        if (!errors.isEmpty()) throw new IllegalStateException("Kết quả planner không hợp lệ: " + errors.get(0));
        return result;
    }

    @Override public PlanData run(String name) {
        requireNetwork();
        if (simulator != null && simulator.time() >= 0)
            throw new IllegalStateException("Đã xử lý sự kiện. Tải lại kịch bản trước khi chạy planner mới.");
        // Fresh ledger: re-running must not keep seats from a previous run.
        ReservationManager reservations = new ReservationManager(new SegmentTreeSeatLedger());
        PlanResult result = execute(name, reservations);
        simulator = new Simulator(network, reservations, result.bookings);
        String summary = result.plannerName + " · Phục vụ " + result.served() + "/" + requests.size() + (result.hitLimit ? " · đạt giới hạn nút, chưa chắc tối ưu" : "");
        return snapshot(summary);
    }

    private PlanData snapshot(String summary) {
        List<SeatRow> rows = new ArrayList<>();
        for (Trip trip : network.trips) {
            List<Integer> occupied = new ArrayList<>();
            for (int s = 0; s < trip.segmentCount(); s++)
                occupied.add(simulator.ledger().occupied(trip, s));
            rows.add(GuiAdapter.toSeatRow(trip, occupied));
        }
        return new PlanData(new ArrayList<>(simulator.bookings()), rows, summary, simulator.walkStarts());
    }

    @Override public List<Comparison> compare() {
        requireNetwork();
        if (simulator != null && simulator.time() >= 0)
            throw new IllegalStateException("Tải lại kịch bản để so sánh planner trên cùng dữ liệu ban đầu.");
        List<Comparison> rows = new ArrayList<>();
        for (String name : List.of("FIFO", "Hardest-first", "Branch & Bound")) {
            // Same network and requests, independent seats for each planner.
            PlanResult result = execute(name, new ReservationManager(new SegmentTreeSeatLedger()));
            rows.add(new Comparison(name + (result.hitLimit ? " (giới hạn)" : ""),
                    result.served(), requests.size(), result.avgWaitMinutes(),
                    result.avgTravelMinutes(), result.computeNanos / 1_000_000.0));
        }
        return List.copyOf(rows);
    }

    @Override public DispatchData apply(EventInput input) {
        requireNetwork();
        if (simulator == null) throw new IllegalStateException("Hãy chạy mô phỏng trước.");
        Event next = scenarioEvents.peek();
        if (next != null && input.time() >= next.time)
            throw new IllegalStateException("Hãy áp dụng sự kiện kịch bản lúc "
                    + Time.fmt(next.time) + " trước.");
        Event event;
        switch (input.type()) {
            case "DELAY_TRIP":
                event=Event.delay(input.time(),input.tripId(),input.stopIndex(),input.delaySeconds()); break;
            case "CLOSE_STOP":
                event=Event.closeStop(input.time(),input.stopId()); break;
            case "REOPEN_STOP":
                event=Event.reopenStop(input.time(),input.stopId()); break;
            case "NEW_REQUEST":
                int id=requests.stream().mapToInt(r->r.id).max().orElse(-1)+1;
                // Scenario files reserve request IDs >= 1000 for NEW_REQUEST events.
                if (!scenarioEvents.isEmpty() && id >= 1000)
                    throw new IllegalStateException("Hãy xử lý hết sự kiện kịch bản trước khi thêm khách.");
                Request r=new Request(id,"R"+id,input.origin(),input.destination(),input.ready());
                event=Event.newRequest(input.time(),r); break;
            default: throw new IllegalArgumentException("Loại sự kiện không hợp lệ");
        }
        return executeEvent(event);
    }

    @Override public DispatchData applyNextScenarioEvent() {
        requireNetwork();
        if (simulator == null) throw new IllegalStateException("Hãy chạy mô phỏng trước.");
        Event event = scenarioEvents.peek();
        if (event == null) throw new IllegalStateException("Không còn sự kiện trong file kịch bản.");
        DispatchData result = executeEvent(event);
        scenarioEvents.poll();
        return result;
    }

    private DispatchData executeEvent(Event event) {
        simulator.schedule(event);
        Simulator.Result result=simulator.processNext();
        if (event.type==Event.Type.NEW_REQUEST) {
            List<Request> updated=new ArrayList<>(requests);
            updated.add(event.request);
            requests=List.copyOf(updated);
        }
        String description = event.describe(network);
        if (event.type == Event.Type.DELAY_TRIP && network.map == null) {
            Trip delayed = network.trips.get(event.tripId);
            description += " (" + delayed.name + ", " + network.stop(delayed.stops[event.stopIndex]).name + ")";
        }
        String message=description+"\nĐổi hành trình: "+result.changed.size()
            +" · Không tìm được hành trình: "+result.failed.size()
            +"\nID đổi tuyến: "+new java.util.TreeSet<>(result.changed)
            +"\nID không phục vụ: "+new java.util.TreeSet<>(result.failed)
            +"\nGhế các chặng đã bắt đầu được giữ lại; chỉ xếp lại phần còn lại.";
        EventResult view=new EventResult(message,result.affected,simulator.closedStops(),simulator.time());
        return new DispatchData(GuiAdapter.toMapData(network),requests,snapshot(""),view,simulator.rebookedIds());
    }
}
