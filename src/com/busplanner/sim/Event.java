
package com.busplanner.sim;

import com.busplanner.model.Request;
import com.busplanner.model.Network;
import com.busplanner.model.Time;

import java.util.PriorityQueue;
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

    // delay event
    public static Event delay(int time, int tripId,
                              int stopIndex, int delaySeconds) {

        return new Event(
                Type.DELAY_TRIP, time,
                tripId, stopIndex, delaySeconds,
                -1, null
        );
    }

    // stop close event
    public static Event closeStop(int time, int stopId) {

        return new Event(
                Type.CLOSE_STOP, time,
                -1, -1, 0,
                stopId, null
        );
    }

    // stop reopen event
    public static Event reopenStop(int time, int stopId) {

        return new Event(
                Type.REOPEN_STOP, time,
                -1, -1, 0,
                stopId, null
        );
    }

    // new request event
    public static Event newRequest(int time, Request request) {

        return new Event(
                Type.NEW_REQUEST, time,
                -1, -1, 0,
                -1, request
        );
    }

    // priority: time first -> same time, compare order
    @Override
    public int compareTo(Event other) {

        int cmp = Integer.compare(this.time, other.time);

        if (cmp != 0) {
            return cmp;
        }

        return Long.compare(this.order, other.order);
    }

    // event description for logging
    public String describe(Network net) {

        String prefix = "[" + Time.fmt(time) + "] ";

        switch (type) {

            case DELAY_TRIP:
                return prefix + "Chuyến " + tripId
                        + " trễ " + delaySeconds / 60.0
                        + " phút từ trạm thứ " + stopIndex;

            case CLOSE_STOP:
                return prefix + "Đóng trạm "
                        + net.stop(stopId).name;

            case REOPEN_STOP:
                return prefix + "Mở lại trạm "
                        + net.stop(stopId).name;

            case NEW_REQUEST:
                return prefix + "Yêu cầu mới: "
                        + request.name;

            default:
                return prefix + "Unknown event";
        }
    }

    // manage event class
    public static class EventQueue {

        private final PriorityQueue<Event> queue;

        public EventQueue() {
            queue = new PriorityQueue<>();
        }

        // Add event
        public void schedule(Event event) {
            queue.offer(event);
        }

        // Lấy và xóa sự kiện tiếp theo
        public Event poll() {
            return queue.poll();
        }

        // Xem sự kiện tiếp theo
        public Event peek() {
            return queue.peek();
        }

        public boolean isEmpty() {
            return queue.isEmpty();
        }

        public int size() {
            return queue.size();
        }

        public void clear() {
            queue.clear();
        }
    }
}
