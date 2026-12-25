package com.busplanner.coord;

import com.busplanner.model.Booking;

import java.util.ArrayList;
import java.util.List;

/** Kết quả một lần lập kế hoạch và các chỉ số để so sánh. */
public class PlanResult {
    public final String plannerName;
    public final List<Booking> bookings = new ArrayList<>();
    public long computeNanos;
    /** Số nút đã duyệt (chỉ Branch and Bound dùng). */
    public long nodesExplored;
    /** true nếu chạm giới hạn nút, khi đó kết quả chưa chắc tối ưu. */
    public boolean hitLimit;

    public PlanResult(String plannerName) {
        this.plannerName = plannerName;
    }

    public int served() {
        int n = 0;
        for (Booking b : bookings) if (b.isServed()) n++;
        return n;
    }

    public long totalTravelSeconds() {
        long sum = 0;
        for (Booking b : bookings) if (b.isServed()) sum += b.travelSeconds();
        return sum;
    }

    public double avgTravelMinutes() {
        return served() == 0 ? 0 : totalTravelSeconds() / 60.0 / served();
    }

    public double avgWaitMinutes() {
        long sum = 0;
        for (Booking b : bookings) if (b.isServed()) sum += b.waitSeconds();
        return served() == 0 ? 0 : sum / 60.0 / served();
    }

    @Override public String toString() {
        return String.format("%s: phục vụ %d/%d, chờ TB %.1f phút, đi TB %.1f phút, tính %.2f ms",
                plannerName, served(), bookings.size(), avgWaitMinutes(), avgTravelMinutes(), computeNanos / 1e6);
    }
}
