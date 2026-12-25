package com.busplanner.coord;

import com.busplanner.ds.MinHeap;
import com.busplanner.model.Booking;
import com.busplanner.model.Network;
import com.busplanner.model.Request;
import com.busplanner.routing.AlternativeFinder;
import com.busplanner.seats.ReservationManager;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Heuristic "khó trước": khách càng ít phương án càng được đặt sớm.
 * Hòa thì xét giờ xuất phát rồi id. Không đảm bảo tối ưu.
 */
public class HardestFirstPlanner extends Planner {
    private final int k;

    public HardestFirstPlanner(Network net, int k) {
        super(net);
        this.k = k;
    }

    @Override public String name() { return "Hardest-first"; }

    @Override public PlanResult plan(List<Request> requests, ReservationManager manager) {
        long start = System.nanoTime();
        AlternativeFinder finder = new AlternativeFinder(router);
        int[] options = new int[requests.size()];
        // Heap chứa vị trí của khách trong danh sách requests.
        MinHeap<Integer> heap = new MinHeap<>(Comparator
                .comparingInt((Integer i) -> options[i])
                .thenComparingInt(i -> requests.get(i).earliestDep)
                .thenComparingInt(i -> requests.get(i).id));
        for (int i = 0; i < requests.size(); i++) {
            Request r = requests.get(i);
            options[i] = validate(r) != null ? 0 : finder.find(r, k, manager.ledger()).size();
            heap.add(i);
        }

        Booking[] bookings = new Booking[requests.size()];
        while (!heap.isEmpty()) {
            int i = heap.poll();
            bookings[i] = bookGreedy(requests.get(i), manager);
        }

        PlanResult result = new PlanResult(name());
        result.bookings.addAll(Arrays.asList(bookings));
        result.computeNanos = System.nanoTime() - start;
        return result;
    }
}
