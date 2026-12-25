package com.busplanner.coord;

import com.busplanner.model.*;
import com.busplanner.routing.AlternativeFinder;
import com.busplanner.seats.ReservationManager;

import java.util.*;

/**
 * Branch and Bound. Mục tiêu theo thứ tự: (1) phục vụ nhiều khách nhất, (2) tổng thời gian ít nhất.
 * Mỗi khách chọn một hành trình ứng viên hoặc không được phục vụ.
 * Chỉ tối ưu TRONG tập ứng viên, không phải trên mọi hành trình có thể.
 * prune = false: không cắt nhánh (brute force), dùng để kiểm chứng.
 */
public class BranchAndBoundPlanner extends Planner {
    private final int k;
    private final boolean prune;
    public long nodeLimit = 3_000_000;

    // Trạng thái của một lần plan()
    private ReservationManager manager;
    private List<Request> order;
    private List<List<Itinerary>> candidates;
    private long[] minTravelSuffix;
    private Itinerary[] current, best;
    private int bestServed;
    private long bestTravel, nodes;
    private boolean hitLimit;

    public BranchAndBoundPlanner(Network net, int k, boolean prune) {
        super(net);
        this.k = k;
        this.prune = prune;
    }

    @Override public String name() { return prune ? "Branch and Bound" : "Brute force"; }

    @Override public PlanResult plan(List<Request> requests, ReservationManager manager) {
        long start = System.nanoTime();
        this.manager = manager;
        int n = requests.size();

        // 1. Lời giải ban đầu: Hardest-first, sau đó trả lại ghế.
        Map<Request, Itinerary> initial = new IdentityHashMap<>();
        for (Booking b : new HardestFirstPlanner(net, k).plan(requests, manager).bookings)
            if (b.isServed()) {
                initial.put(b.request, b.itinerary);
                manager.release(b.itinerary);
            }

        // 2. Ứng viên của từng khách.
        AlternativeFinder finder = new AlternativeFinder(router);
        Map<Request, List<Itinerary>> byRequest = new IdentityHashMap<>();
        for (Request r : requests) {
            List<Itinerary> list = new ArrayList<>();
            if (validate(r) == null) {
                list.addAll(finder.find(r, k, null));
                Itinerary h = initial.get(r);
                if (h != null && list.stream().noneMatch(x -> x.signature().equals(h.signature()))) list.add(h);
                list.sort(Comparator.comparingInt(Itinerary::arrivalTime));
            }
            byRequest.put(r, list);
        }

        // 3. Khách ít ứng viên đứng ở gốc cây.
        order = new ArrayList<>(requests);
        order.sort(Comparator.comparingInt((Request r) -> byRequest.get(r).size()).thenComparingInt(r -> r.id));
        candidates = new ArrayList<>();
        for (Request r : order) candidates.add(byRequest.get(r));

        minTravelSuffix = new long[n + 1];
        for (int i = n - 1; i >= 0; i--) {
            long min = candidates.get(i).isEmpty() ? 0
                    : candidates.get(i).get(0).arrivalTime() - order.get(i).earliestDep;
            minTravelSuffix[i] = minTravelSuffix[i + 1] + min;
        }

        current = new Itinerary[n];
        best = new Itinerary[n];
        bestServed = 0;
        bestTravel = 0;
        for (int i = 0; i < n; i++) {
            Itinerary h = initial.get(order.get(i));
            if (h == null) continue;
            best[i] = h;
            bestServed++;
            bestTravel += h.arrivalTime() - order.get(i).earliestDep;
        }
        if (!prune) {
            bestServed = -1;
            bestTravel = Long.MAX_VALUE;
        }

        nodes = 0;
        hitLimit = false;
        search(0, 0, 0);

        // 4. Giữ ghế cho lời giải tốt nhất.
        Map<Request, Booking> booked = new IdentityHashMap<>();
        for (int i = 0; i < n; i++)
            if (best[i] != null && manager.reserve(best[i]))
                booked.put(order.get(i), Booking.served(order.get(i), best[i]));

        PlanResult result = new PlanResult(name());
        for (Request r : requests) {
            Booking b = booked.get(r);
            result.bookings.add(b != null ? b : Booking.unserved(r, explainFailure(r)));
        }
        result.nodesExplored = nodes;
        result.hitLimit = hitLimit;
        result.computeNanos = System.nanoTime() - start;
        return result;
    }

    private void search(int i, int served, long travel) {
        if (nodes >= nodeLimit) {
            hitLimit = true;
            return;
        }
        nodes++;
        if (i == order.size()) {
            if (served > bestServed || (served == bestServed && travel < bestTravel)) {
                bestServed = served;
                bestTravel = travel;
                best = current.clone();
            }
            return;
        }
        if (prune) {
            int maxServed = served + order.size() - i;
            if (maxServed < bestServed) return;
            if (maxServed == bestServed && travel + minTravelSuffix[i] >= bestTravel) return;
        }
        Request r = order.get(i);
        for (Itinerary it : candidates.get(i)) {
            if (!manager.reserve(it)) continue;
            current[i] = it;
            search(i + 1, served + 1, travel + it.arrivalTime() - r.earliestDep);
            manager.release(it);                 // quay lui
            current[i] = null;
        }
        search(i + 1, served, travel);           // không phục vụ khách này
    }
}
