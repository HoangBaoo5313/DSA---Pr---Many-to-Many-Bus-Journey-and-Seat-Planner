package com.busplanner.sim;

import com.busplanner.model.Request;
import com.busplanner.model.Network;
import com.busplanner.model.Time;

import com.busplanner.ds.MinHeap;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

public class Event implements Comparable<Event> {

    public enum Type {
        DELAY_TRIP,
        CLOSE_STOP,
        REOPEN_STOP,
        NEW_REQUEST
    }

    public final Type type;
    public final int time;

    public final int tripId;
    public final int stopIndex;
    public final int delaySeconds;

    public final int stopId;

    public final Request request;

    private static final AtomicLong counter =
            new AtomicLong(0);

    private final long order;

  
    private Event(Type type, int time,
                  int tripId, int stopIndex,
                  int delaySeconds, int stopId,
                  Request request) {

        this.type = type;
        this.time = time;
        this.tripId = tripId;
        this.stopIndex = stopIndex;
        this.delaySeconds = delaySeconds;
        this.stopId = stopId;
        this.request = request;

        this.order = counter.getAndIncrement();
    }

    public static Event delay(int time, int tripId,
                              int stopIndex, int delaySeconds) {

        return new Event(
                Type.DELAY_TRIP, time,
                tripId, stopIndex, delaySeconds,
                -1, null
        );
    }

    public static Event closeStop(int time, int stopId) {

        return new Event(
                Type.CLOSE_STOP, time,
                -1, -1, 0,
                stopId, null
        );
    }

    public static Event reopenStop(int time, int stopId) {

        return new Event(
                Type.REOPEN_STOP, time,
                -1, -1, 0,
                stopId, null
        );
    }

    public static Event newRequest(int time, Request request) {

        return new Event(
                Type.NEW_REQUEST, time,
                -1, -1, 0,
                -1, request
        );
    }

   
    @Override
    public int compareTo(Event other) {

        int cmp = Integer.compare(this.time, other.time);

        if (cmp != 0) {
            return cmp;
        }

        return Long.compare(this.order, other.order);
    }


    private static String stopName(Network net, int stopId) {

        for (var stop : net.stops) {

            if (stop.id == stopId) {
            return stop.name;
            }
        }
        return "ID " + stopId;
    }

   
    public String describe(Network net) {

        String prefix = "[" + Time.fmt(time) + "] ";

    switch (type) {

        case DELAY_TRIP:
            return prefix + "Chuyến " + tripId
                    + " trễ " + delaySeconds / 60.0
                    + " phút từ vị trí trạm index " + stopIndex;

        case CLOSE_STOP:
            return prefix + "Đóng trạm "
                    + stopName(net, stopId);

        case REOPEN_STOP:
            return prefix + "Mở lại trạm "
                    + stopName(net, stopId);

        case NEW_REQUEST:
            return prefix + "Yêu cầu mới: R"
                    + request.id;

        default:
            return prefix + "Sự kiện không xác định";
    }
    }  

   
    public static class EventQueue {

        private MinHeap<Event> queue;

        public EventQueue() {
            queue = new MinHeap<>(Event::compareTo);
        }

        public void schedule(Event event) {
            queue.add(Objects.requireNonNull(event));
        }

        public Event poll() {
            return queue.isEmpty() ? null : queue.poll();
        }

        public Event peek() {
            return queue.isEmpty() ? null : queue.peek();
        }

        public boolean isEmpty() {
            return queue.isEmpty();
        }

        public int size() {
            return queue.size();
        }

        public void clear() {
            // MinHeap has no clear(); replace it with an empty heap.
            queue = new MinHeap<>(Event::compareTo);
        }
    }
}


