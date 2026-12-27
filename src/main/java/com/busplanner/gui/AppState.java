package com.busplanner.gui;

import com.busplanner.gui.GuiData.*;
import com.busplanner.model.*;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class AppState implements MainWindow.Controller {
    public static final class ScenarioData {
        private final MapData map;
        private final List<Request> requests;

        public ScenarioData(MapData map, List<Request> requests) {
            this.map = map;
            this.requests = List.copyOf(requests);
        }

        public MapData map() { return map; }
        public List<Request> requests() { return requests; }
    }

    public static final class PlanData {
        private final List<Booking> bookings;
        private final List<SeatRow> seats;
        private final String summary;
        private final Map<Integer,List<Integer>> walkStarts;

        public PlanData(List<Booking> bookings, List<SeatRow> seats) {
            this(bookings, seats, "");
        }

        public PlanData(List<Booking> bookings, List<SeatRow> seats, String summary) {
            this(bookings,seats,summary,Map.of());
        }

        public PlanData(List<Booking> bookings, List<SeatRow> seats, String summary, Map<Integer,List<Integer>> walkStarts) {
            this.bookings = List.copyOf(bookings);
            this.seats = List.copyOf(seats);
            this.summary = summary;
            this.walkStarts = Map.copyOf(walkStarts);
        }

        public List<Booking> bookings() { return bookings; }
        public List<SeatRow> seats() { return seats; }
        public String summary() { return summary; }
        public Map<Integer,List<Integer>> walkStarts() { return walkStarts; }
    }

    public static final class DispatchData {
        private final MapData map;
        private final List<Request> requests;
        private final PlanData plan;
        private final EventResult event;
        private final Set<Integer> rebookedIds;

        public DispatchData(MapData map, List<Request> requests, PlanData plan, EventResult event, Set<Integer> rebookedIds) {
            this.map = map;
            this.requests = List.copyOf(requests);
            this.plan = plan;
            this.event = event;
            this.rebookedIds = Set.copyOf(rebookedIds);
        }

        public MapData map() { return map; }
        public List<Request> requests() { return requests; }
        public PlanData plan() { return plan; }
        public EventResult event() { return event; }
        public Set<Integer> rebookedIds() { return rebookedIds; }
    }

    public interface Core {
        ScenarioData generate(Options options);
        PlanData run(String planner);
        List<Comparison> compare();
        DispatchData apply(EventInput input);
        default DispatchData applyNextScenarioEvent() {
            throw new IllegalStateException("Core chưa hỗ trợ sự kiện từ file.");
        }
    }

    private final MainWindow window;
    private final Core core;
    private Options loadedOptions;
    private MapData currentMap;
    private List<Request> currentRequests = List.of();
    private boolean hasPlan;
    private boolean busy;

    public AppState(MainWindow window, Core core) {
        this.window = window;
        this.core = core;
    }

    private Core requireCore() {
        if (core == null) throw new IllegalStateException(
                "Chưa kết nối Core. Hãy chọn Demo thủ công để chạy thử.");
        return core;
    }

    private void requireScenario() {
        if (loadedOptions == null) throw new IllegalStateException("Hãy sinh thành phố trước.");
    }

    /** Run core in a worker; all Swing updates happen on the EDT. */
    private <T> void submit(String label, Callable<T> work, Consumer<T> display) {
        if (busy) throw new IllegalStateException("Đang xử lý, vui lòng chờ.");
        busy = true;
        window.setBusy(true, label);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return work.call(); }
            @Override protected void done() {
                try { display.accept(get()); }
                catch (Exception ex) {
                    window.showError(ex.getCause() == null ? ex : ex.getCause());
                } finally {
                    busy = false;
                    window.setBusy(false, null);
                }
            }
        }.execute();
    }

    @Override public void generate(Options options) {
        Core c = requireCore();
        submit(Options.SPEC_SCENARIO.equals(options.scenario()) ? "Đang đọc demo_spec.txt..." : "Đang sinh thành phố...", () -> c.generate(options), result -> {
            List<Request> requests = List.copyOf(result.requests());
            List<JourneyView> pending = GuiAdapter.toViews(
                    result.map().network(), requests, List.of(), Set.of());
            window.showScenario(result.map(), pending);
            currentMap = result.map();
            currentRequests = requests;
            loadedOptions = options;
            hasPlan = false;
        });
    }

    @Override public void run(Options options) {
        Core c = requireCore();
        requireScenario();
        submit("Đang chạy " + options.planner() + "...", () -> c.run(options.planner()), result -> {
            window.showResults(GuiAdapter.toViews(currentMap.network(), currentRequests,
                    result.bookings(), Set.of(), result.walkStarts()), result.seats());
            window.showPlanSummary(result.summary());
            hasPlan = true;
        });
    }

    @Override public void reload(Options options) {
        requireCore();
        requireScenario();
        generate(loadedOptions);
    }

    @Override public void compare(Options options) {
        Core c = requireCore();
        requireScenario();
        submit("Đang so sánh 3 planner...", c::compare, rows -> {
            window.showComparison(rows);
            window.showPlanSummary("Đã so sánh 3 planner · cùng kịch bản, ghế độc lập");
        });
    }

    @Override public void event(EventInput input) {
        Core c = requireCore();
        requireScenario();
        if (!hasPlan) throw new IllegalStateException(
                "Hãy chạy mô phỏng trước khi áp dụng sự kiện.");
        dispatch(() -> c.apply(input));
    }

    @Override public void nextScenarioEvent() {
        Core c = requireCore();
        requireScenario();
        if (!hasPlan) throw new IllegalStateException("Hãy chạy mô phỏng trước khi áp dụng sự kiện.");
        dispatch(c::applyNextScenarioEvent);
    }

    private void dispatch(Callable<DispatchData> action) {
        submit("Đang xử lý sự kiện...", action, result -> {
            List<Request> requests = List.copyOf(result.requests());
            List<JourneyView> views = GuiAdapter.toViews(result.map().network(), requests,
                    result.plan().bookings(), result.rebookedIds(), result.plan().walkStarts());
            window.updateMapData(result.map());
            window.showResults(views, result.plan().seats());
            window.showEventResult(result.event());
            currentMap = result.map();
            currentRequests = requests;
        });
    }
}
