package com.busplanner.gui;

import com.busplanner.gui.GuiData.*;
import com.busplanner.model.*;
import java.util.*;

/** Dữ liệu mẫu cố định để xem GUI; không phải kết quả của thuật toán planner. */
public final class DemoData {
    private DemoData() {}
    private static Network network;

    public static MapData map() {
        Network n = new Network();
        for (int row = 0; row < 5; row++) {
            int[] ids = new int[4];
            for (int col = 0; col < 4; col++)
                ids[col] = n.addStop("S" + n.stops.size(), col * 3, row * 2).id;
            int start = Time.parse("07:00") + row * 60;
            int[] times = {start, start + 300, start + 600, start + 900};
            n.addTrip("T" + row, "L" + (row + 1), 2, ids, times.clone(), times.clone());
        }
        n.rebuildConnections();
        network = n;
        return GuiAdapter.toMapData(n);
    }

    private static Network network() {
        if (network == null) map();
        return network;
    }

    private static List<Request> requests() {
        int ready = Time.parse("06:58");
        return List.of(new Request(1, "Khách 1", 0, 3, ready),
                new Request(2, "Khách 2", 0, 3, ready),
                new Request(3, "Khách 3", 0, 3, ready),
                new Request(4, "Khách 4", 4, 7, ready),
                new Request(5, "Khách 5", 8, 11, ready));
    }

    private static List<Booking> bookings() {
        Network n = network();
        List<Request> r = requests();
        return List.of(
                Booking.served(r.get(0), new Itinerary(List.of(Leg.ride(n.trips.get(0), 0, 3)))),
                Booking.served(r.get(1), new Itinerary(List.of(Leg.ride(n.trips.get(0), 0, 3)))),
                Booking.unserved(r.get(2), Reason.NO_SEAT),
                Booking.served(r.get(3), new Itinerary(List.of(Leg.ride(n.trips.get(1), 0, 3)))),
                Booking.served(r.get(4), new Itinerary(List.of(Leg.ride(n.trips.get(2), 0, 3)))));
    }

    public static List<JourneyView> pending() {
        return GuiAdapter.toViews(network(), requests(), List.of(), Set.of());
    }

    public static List<JourneyView> result() {
        return GuiAdapter.toViews(network(), requests(), bookings(), Set.of());
    }

    public static List<SeatRow> seats(MapData data) {
        List<SeatRow> rows = new ArrayList<>();
        for (Trip t : data.network().trips) {
            int[] used = new int[t.segmentCount()];
            for (Booking b : bookings()) if (b.isServed())
                for (Leg leg : b.itinerary.legs) if (leg.isRide() && leg.trip.id == t.id)
                    for (int i = leg.boardIdx; i < leg.alightIdx; i++) used[i]++;
            rows.add(GuiAdapter.toSeatRow(t, Arrays.stream(used).boxed().collect(java.util.stream.Collectors.toList())));
        }
        return List.copyOf(rows);
    }
}
