package com.busplanner;

import com.busplanner.gui.GuiCompatibilityTest;
import com.busplanner.gui.MetroAtlasTest;
import com.busplanner.gui.GuiData.*;
import com.busplanner.gui.PlannerCore;
import com.busplanner.gui.SimulatorIntegrationTest;
import com.busplanner.model.*;
import com.busplanner.sim.Event;
import java.util.*;

import static com.busplanner.AllTests.check;

/** Role 4: event scheduling, local replanning and GUI integration. */
public final class SimTests {
    private SimTests() {}

    public static void register() {
        AllTests.test("Sim: MinHeap chronological order and ties", SimTests::queueOrder);
        AllTests.test("Sim: empty heap and clear", SimTests::emptyAndClear);
        AllTests.test("Sim: delay propagation", SimTests::delayPropagation);
        SimulatorIntegrationTest.register();
        AllTests.test("GUI: demo_spec.txt + prescribed delay", SimTests::demoSpec);
        AllTests.test("GUI: scenario dropdown and prescribed event button", MetroAtlasTest::demoSpecControls);
        AllTests.test("GUI: compatibility and walking-only statistics",
                () -> GuiCompatibilityTest.main(new String[0]));
    }

    private static void queueOrder() {
        Event.EventQueue q = new Event.EventQueue();
        List<Event> expected = new ArrayList<>();
        for (int i = 0; i < 40; i++) expected.add(Event.closeStop(100 + i % 5, 0));
        List<Event> shuffled = new ArrayList<>(expected);
        Collections.shuffle(shuffled, new Random(42));
        for (Event e : shuffled) q.schedule(e);
        Collections.sort(expected);
        check(q.size() == 40, "Heap must grow beyond initial capacity");
        for (Event e : expected) {
            check(q.peek() == e && q.poll() == e, "Time or creation-order tie mismatch");
        }
        check(q.isEmpty(), "All events consumed");
    }

    private static void emptyAndClear() {
        Event.EventQueue q = new Event.EventQueue();
        check(q.peek() == null && q.poll() == null, "Keep EventQueue empty contract");
        q.schedule(Event.closeStop(10, 0));
        q.clear();
        check(q.isEmpty() && q.size() == 0 && q.peek() == null && q.poll() == null,
                "Clear should discard all events");
        Event e = Event.reopenStop(20, 0);
        q.schedule(e);
        check(q.poll() == e, "Heap remains usable after clear");
    }

    private static void delayPropagation() {
        Network net = new Network();
        for (int i = 0; i < 3; i++) net.addStop("S"+i, i, 0);
        Trip t = net.addTrip("T", "L", 1, new int[]{0,1,2},
                new int[]{100,200,300}, new int[]{110,210,310});
        t.delayFrom(1, 60);
        check(Arrays.equals(t.arr, new int[]{100,200,360}), "Arrival propagation");
        check(Arrays.equals(t.dep, new int[]{110,270,370}), "Departure propagation");
    }

    private static void demoSpec() {
        PlannerCore core = new PlannerCore();
        Options options = new Options(Options.SPEC_SCENARIO,"FIFO",7,100,2,30,"Cao điểm");
        var scenario = core.generate(options);
        Network n = scenario.map().network();
        check(n.stops.size()==5 && n.trips.size()==2 && scenario.requests().size()==2,
                "Demo file must override generator options");
        var plan = core.run("FIFO");
        check(plan.bookings().size()==2 && plan.bookings().stream().allMatch(Booking::isServed),
                "Both requests must be served");
        Booking r1 = plan.bookings().stream().filter(b -> b.request.name.equals("R1")).findFirst().orElseThrow();
        Booking r2 = plan.bookings().stream().filter(b -> b.request.name.equals("R2")).findFirst().orElseThrow();
        check(r1.itinerary.rides().get(0).trip.name.equals("T1"), "R1 should use T1");
        check(r2.itinerary.rides().get(0).trip.name.equals("T2"), "R2 should use alternative T2");
        check(plan.seats().stream().allMatch(row -> row.occupied().stream().allMatch(v -> v <= row.capacity())),
                "No overbooking");
        var dispatch = core.applyNextScenarioEvent();
        check(dispatch.event().time()==Time.parse("08:11"), "Prescribed event time");
        check(n.trips.get(1).dep[0]==Time.parse("08:22"), "T2 delayed ten minutes");
        var after = dispatch.plan().bookings().stream().filter(b -> b.request.id==r2.request.id).findFirst().orElseThrow();
        check(after.isServed() && after.itinerary.arrivalTime()==Time.parse("08:42"), "R2 arrives later");
        check(dispatch.event().affected().contains(r2.request.id), "Affected passenger");
        boolean empty = false;
        try { core.applyNextScenarioEvent(); } catch (IllegalStateException e) { empty = true; }
        check(empty, "File event cannot execute twice");
        var reloaded = core.generate(options);
        check(reloaded.map().network().trips.get(1).dep[0]==Time.parse("08:12"), "Reload restores schedule");
        core.run("FIFO");
        core.applyNextScenarioEvent();
    }
}
