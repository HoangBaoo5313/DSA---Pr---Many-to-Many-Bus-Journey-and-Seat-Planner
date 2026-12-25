package com.busplanner.seats;

import com.busplanner.ds.ArrayStack;
import com.busplanner.model.Itinerary;
import com.busplanner.model.Leg;

import java.util.IdentityHashMap;
import java.util.Map;

/** Giữ và trả ghế cho cả hành trình theo kiểu "tất cả hoặc không". */
public class ReservationManager {
    private final SeatLedger ledger;
    /** Số lần mỗi hành trình đang được giữ, để chặn việc trả ghế hai lần. */
    private final Map<Itinerary, Integer> held = new IdentityHashMap<>();

    public ReservationManager(SeatLedger ledger) {
        this.ledger = ledger;
    }

    public SeatLedger ledger() { return ledger; }

    /** true: đã giữ ghế mọi chặng. false: sổ ghế không thay đổi. */
    public boolean reserve(Itinerary itinerary) {
        ArrayStack<Leg> done = new ArrayStack<>();
        for (Leg leg : itinerary.rides()) {
            if (!ledger.canRide(leg.trip, leg.boardIdx, leg.alightIdx)) {
                while (!done.isEmpty()) change(done.pop(), -1);   // rollback theo thứ tự ngược
                return false;
            }
            change(leg, +1);
            done.push(leg);
        }
        held.merge(itinerary, 1, Integer::sum);
        return true;
    }

    /** Trả ghế của một hành trình đã giữ. Ném lỗi nếu hành trình không được giữ. */
    public void release(Itinerary itinerary) {
        Integer count = held.get(itinerary);
        if (count == null) throw new IllegalStateException("Hành trình này không đang giữ ghế");
        if (count == 1) held.remove(itinerary);
        else held.put(itinerary, count - 1);
        for (Leg leg : itinerary.rides()) change(leg, -1);
    }

    private void change(Leg leg, int delta) {
        ledger.add(leg.trip, leg.boardIdx, leg.alightIdx - 1, delta);
    }
}
