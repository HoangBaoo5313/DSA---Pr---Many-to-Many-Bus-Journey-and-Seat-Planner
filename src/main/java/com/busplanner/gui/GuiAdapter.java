package com.busplanner.gui;

import com.busplanner.model.*;
import com.busplanner.gui.GuiData.*;
import java.awt.Point;
import java.util.*;

/** Chuyển Model mới thành dữ liệu hiển thị; mọi mốc thời gian là giây. */
public final class GuiAdapter {
    private GuiAdapter() {}

    public static List<JourneyView> toViews(Network network,
            List<Request> requests, List<Booking> bookings,
            Set<Integer> rebookedIds) {
        return toViews(network,requests,bookings,rebookedIds,Map.of());
    }

    public static List<JourneyView> toViews(Network network,
            List<Request> requests, List<Booking> bookings,
            Set<Integer> rebookedIds, Map<Integer,List<Integer>> walkStarts) {
        Objects.requireNonNull(network, "network");
        Map<Integer, Booking> byRequest = new HashMap<>();
        for (Booking b : bookings) {
            if (byRequest.put(b.request.id, b) != null)
                throw new IllegalArgumentException("Booking trùng ID: " + b.request.id);
        }
        Set<Integer> requestIds = new HashSet<>();
        List<JourneyView> result = new ArrayList<>();
        for (Request r : requests) {
            if (!requestIds.add(r.id))
                throw new IllegalArgumentException("Request trùng ID: " + r.id);
            Booking b = byRequest.remove(r.id);
            Status status = Status.PENDING;
            String reason = "";
            int arrival = -1;
            int cursor = r.earliestDep;
            List<LegView> legs = new ArrayList<>();
            if (b != null) {
                reason = b.reason == null ? "" : b.reason.name();
                if (!b.isServed()) {
                    status = Status.UNSERVED;
                } else {
                    status = rebookedIds.contains(r.id) ? Status.REBOOKED : Status.SERVED;
                    boolean lastRide = false;
                    for (int i = 0; i < b.itinerary.legs.size(); i++) {
                        Leg l = b.itinerary.legs.get(i);
                        if (l.isRide()) {
                            Trip t = Objects.requireNonNull(l.trip, "RIDE thiếu trip");
                            int a = l.boardIdx, z = l.alightIdx;
                            if (a < 0 || z <= a || z >= t.stopCount())
                                throw new IllegalArgumentException("Index lên/xuống sai: " + t.name);
                            if (l.boardTime() < cursor)
                                throw new IllegalArgumentException("Hành trình đi lùi thời gian: R" + r.id);
                            legs.add(new LegView(true, t.id, t.line, a, z,
                                    l.fromStop(), l.toStop(), l.boardTime(), l.alightTime(), List.of()));
                            cursor = l.alightTime();
                            lastRide = true;
                        } else {
                            if (l.walkSeconds < 0)
                                throw new IllegalArgumentException("Thời gian đi bộ âm");
                            // CSA requires a transfer buffer before walking to another bus,
                            // but not before the final walk to the destination.
                            if (lastRide && i < b.itinerary.legs.size() - 1)
                                cursor = Math.addExact(cursor, network.minTransfer);
                            List<Integer> starts=walkStarts.get(r.id);
                            if (starts!=null && i<starts.size() && starts.get(i)>=0)
                                cursor=starts.get(i);
                            int end = Math.addExact(cursor, l.walkSeconds);
                            legs.add(new LegView(false, -1, "", -1, -1,
                                    l.fromStop(), l.toStop(), cursor, end, List.of()));
                            cursor = end;
                            lastRide = false;
                        }
                    }
                    // Tính từ ready để xử lý cả itinerary chỉ có đi bộ hoặc rỗng.
                    arrival = cursor;
                }
            }
            result.add(new JourneyView(r.id, network.map == null ? r.name : "R" + r.id, r.origin, r.dest, r.earliestDep,
                    status, reason, legs, arrival));
        }
        if (!byRequest.isEmpty())
            throw new IllegalArgumentException("Thiếu Request: " + byRequest.keySet());
        return List.copyOf(result);
    }

    public static SeatRow toSeatRow(Trip trip, List<Integer> occupied) {
        for (int used : occupied) if (used < 0 || used > trip.capacity)
            throw new IllegalArgumentException("Ghế không hợp lệ: " + trip.name);
        return new SeatRow(trip.id, trip.line, trip.name, trip.capacity,
                Arrays.stream(trip.stops).boxed().collect(java.util.stream.Collectors.toList()), occupied);
    }

    /** Tên tuyến lấy từ linePaths và Trip.line, không cần class Route. */
    public static Set<String> lines(Network network) {
        Set<String> names = new LinkedHashSet<>(network.linePaths.keySet());
        for (Trip t : network.trips) names.add(t.line);
        return Collections.unmodifiableSet(names);
    }

    /** linePaths chứa chỉ số ô CityMap (y * width + x). */
    public static MapData toMapData(Network network) {
        List<Road> roads = new ArrayList<>();
        Map<String, List<Point>> paths = new LinkedHashMap<>();
        CityMap city = network.map;
        if (city != null) {
            for (int y = 0; y < city.height; y++)
                for (int x = 0; x < city.width; x++)
                    for (int d : new int[]{1, 2})
                        if (city.connected(x, y, d))
                            roads.add(new Road(new Point(x, y),
                                    new Point(x + CityMap.DX[d], y + CityMap.DY[d])));
            for (var entry : network.linePaths.entrySet()) {
                List<Point> points = new ArrayList<>();
                for (int cell : entry.getValue()) {
                    if (cell < 0 || cell >= city.width * city.height)
                        throw new IllegalArgumentException("Ô ngoài CityMap: " + cell);
                    points.add(new Point(cell % city.width, cell / city.width));
                }
                paths.put(entry.getKey(), points);
            }
        }
        return new MapData(network, roads, paths);
    }
}
