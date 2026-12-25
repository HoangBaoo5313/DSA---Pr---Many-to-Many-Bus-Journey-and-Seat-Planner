package com.busplanner.coord;

import com.busplanner.ds.LinkedQueue;
import com.busplanner.model.Booking;
import com.busplanner.model.Network;
import com.busplanner.model.Request;
import com.busplanner.seats.ReservationManager;

import java.util.List;

/** Baseline của đề: ai gửi yêu cầu trước được đặt trước. */
public class FifoPlanner extends Planner {
    public FifoPlanner(Network net) {
        super(net);
    }

    @Override public String name() { return "FIFO"; }

    @Override public PlanResult plan(List<Request> requests, ReservationManager manager) {
        long start = System.nanoTime();
        LinkedQueue<Request> queue = new LinkedQueue<>();
        for (Request r : requests) queue.enqueue(r);

        PlanResult result = new PlanResult(name());
        while (!queue.isEmpty()) {
            Booking b = bookGreedy(queue.dequeue(), manager);
            result.bookings.add(b);
        }
        result.computeNanos = System.nanoTime() - start;
        return result;
    }
}
