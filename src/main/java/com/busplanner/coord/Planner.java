package com.busplanner.coord;

import com.busplanner.model.*;
import com.busplanner.routing.CsaRouter;
import com.busplanner.seats.ReservationManager;

import java.util.List;

/** Lớp cha của các chiến lược điều phối. */
public abstract class Planner {
    protected final Network net;
    protected final CsaRouter router;

    protected Planner(Network net) {
        this.net = net;
        this.router = new CsaRouter(net);
    }

    public abstract String name();

    /** Giữ ghế cho cả lô; bookings trả về đúng thứ tự của requests. */
    public abstract PlanResult plan(List<Request> requests, ReservationManager manager);

    /** Đặt cho một khách: lấy hành trình đến sớm nhất còn ghế. */
    public Booking bookGreedy(Request r, ReservationManager manager) {
        Reason invalid = validate(r);
        if (invalid != null) return Booking.unserved(r, invalid);
        Itinerary it = router.route(r, manager.ledger(), null);
        if (it != null && manager.reserve(it)) return Booking.served(r, it);
        return Booking.unserved(r, explainFailure(r));
    }

    protected Reason validate(Request r) {
        int n = net.stops.size();
        if (r.origin < 0 || r.origin >= n || r.dest < 0 || r.dest >= n || r.origin == r.dest)
            return Reason.INVALID_REQUEST;
        if (net.stop(r.origin).closedAt(r.earliestDep)) return Reason.STOP_CLOSED;
        return null;
    }

    /** Nếu bỏ qua ghế mà vẫn có đường thì nguyên nhân là hết ghế. */
    protected Reason explainFailure(Request r) {
        Reason invalid = validate(r);
        if (invalid != null) return invalid;
        if (router.route(r, null, null) != null) return Reason.NO_SEAT;
        return net.stop(r.dest).hasClosure() ? Reason.STOP_CLOSED : Reason.NO_ROUTE;
    }
}
