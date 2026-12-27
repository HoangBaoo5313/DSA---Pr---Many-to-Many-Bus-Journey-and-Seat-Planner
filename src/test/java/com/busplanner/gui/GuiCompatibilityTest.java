package com.busplanner.gui;

import com.busplanner.gui.GuiData.*;
import com.busplanner.model.*;
import com.busplanner.sim.*;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.swing.*;

/** Chạy với -Djava.awt.headless=true; không cần thư viện test ngoài. */
public final class GuiCompatibilityTest {
    private static int checks;
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
    private static void rejects(Runnable action) {
        boolean rejected = false;
        try { action.run(); } catch (IllegalArgumentException e) { rejected = true; }
        check(rejected, "Phải từ chối đầu vào không hợp lệ");
    }
    private static void paint(JPanel panel) {
        panel.setSize(900, 500);
        var g = new BufferedImage(900, 500, BufferedImage.TYPE_INT_RGB).createGraphics();
        try { panel.paint(g); } finally { g.dispose(); }
        check(true, "Vẽ panel");
    }
    public static void main(String[] args) throws Exception {
        checks = 0;
        SwingUtilities.invokeAndWait(GuiCompatibilityTest::run);
        System.out.println("PASS: " + checks + " checks (Model/Adapter/Simulator/panel rendering)");
    }
    private static int parseTime(String text) {
        try {
            var method = MainWindow.class.getDeclaredMethod("parse", String.class);
            method.setAccessible(true);
            return (Integer) method.invoke(null, text);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw (RuntimeException) e.getCause();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
    private static void run() {
        check(parseTime("08:25") == 30300, "Đọc giờ/phút thành giây");
        check(parseTime("08:25:30") == 30330, "Đọc cả giây");
        rejects(() -> parseTime("08:60"));
        rejects(() -> parseTime("08:25:"));
        rejects(() -> parseTime("-1:00"));
        rejects(() -> parseTime("48:00"));
        Network net = new Network();
        for (int i = 0; i < 5; i++) net.addStop("S" + i, i, 0);
        int t0 = Time.parse("08:00");
        Trip trip = net.addTrip("T0", "Tuyến xanh", 2, new int[]{1,2,3},
                new int[]{t0+120,t0+420,t0+720}, new int[]{t0+120,t0+420,t0+720});
        Request r = new Request(7, "Khách 7", 0, 4, t0);
        Booking ride = Booking.served(r, new Itinerary(List.of(
                Leg.walk(0,1,60), Leg.ride(trip,0,2), Leg.walk(3,4,90))));
        List<JourneyView> views = GuiAdapter.toViews(net, List.of(r), List.of(ride), Set.of(7));
        JourneyView j = views.get(0);
        check(j.status() == Status.REBOOKED, "Đặt lại");
        check(j.legs().get(0).start() == t0 && j.legs().get(0).end() == t0+60, "Đi bộ đầu");
        check(j.legs().get(1).start() == t0+120, "Giờ lên xe");
        check(j.legs().get(2).end() == t0+810 && j.arrival() == t0+810, "Đi bộ cuối");
        check(j.legs().get(1).line().equals(trip.line), "Tên tuyến String");
        check(Palette.time(t0).equals("08:00"), "Giây -> HH:mm");
        check(Palette.time(t0+1).equals("08:00:01"), "Giữ phần giây");
        check(Palette.time(-1).equals("--:--"), "Chưa có giờ đến");
        check(GuiAdapter.toViews(net,List.of(r),List.of(),Set.of()).get(0).status()==Status.PENDING,"Chờ");
        check(GuiAdapter.toViews(net,List.of(r),List.of(ride),Set.of()).get(0).status()==Status.SERVED,"Đã bố trí");
        var unserved = GuiAdapter.toViews(net,List.of(r),List.of(Booking.unserved(r,Reason.NO_SEAT)),Set.of()).get(0);
        check(unserved.status()==Status.UNSERVED && unserved.reason().equals("NO_SEAT"),"Lý do enum");
        var walk = Booking.served(r,new Itinerary(List.of(Leg.walk(0,4,300))));
        JourneyView walking = GuiAdapter.toViews(net,List.of(r),List.of(walk),Set.of()).get(0);
        // Model waitSeconds()/arrivalTime() assume a ride or absolute timestamp.
        // GUI statistics for walking-only must use the adapter's ready-based times.
        check(walking.served() && walking.legs().size()==1 && !walking.legs().get(0).ride(),
                "Walking-only không có chặng xe giả");
        check(walking.legs().get(0).start()==t0 && walking.legs().get(0).end()==t0+300
                && walking.arrival()-walking.ready()==300, "Thống kê walking-only");
        check(walking.legs().get(0).start()-walking.ready()==0,"Walking-only không chờ xe");
        check(ride.travelSeconds()==810, "Thống kê cả đi bộ cuối");
        check(GuiAdapter.toViews(net,List.of(r),List.of(Booking.served(r,new Itinerary(List.of()))),Set.of()).get(0).arrival()==t0, "Adapter itinerary rỗng");
        rejects(() -> GuiAdapter.toViews(net,List.of(r),List.of(Booking.served(r,new Itinerary(List.of(Leg.ride(trip,-1,2))))),Set.of()));
        rejects(() -> GuiAdapter.toViews(net,List.of(r),List.of(Booking.served(r,new Itinerary(List.of(Leg.ride(trip,0,3))))),Set.of()));
        rejects(() -> GuiAdapter.toViews(net,List.of(r),List.of(Booking.served(r,new Itinerary(List.of(Leg.walk(0,1,-1))))),Set.of()));

        rejects(() -> GuiAdapter.toViews(net,List.of(r),List.of(ride,ride),Set.of()));
        rejects(() -> GuiAdapter.toViews(net,List.of(),List.of(ride),Set.of()));
        rejects(() -> GuiAdapter.toViews(net,List.of(r,r),List.of(),Set.of()));
        rejects(() -> GuiAdapter.toSeatRow(trip,List.of(3,0)));
        rejects(() -> GuiAdapter.toSeatRow(trip,List.of(-1,0)));
        SeatRow row=GuiAdapter.toSeatRow(trip,List.of(1,1));
        check(row.stops().equals(List.of(1,2,3)) && row.name().equals("T0"),"SeatRow theo mảng Model");

        Simulator sim = new Simulator();
        sim.put(ride);
        check(sim.affectedRequests(Event.delay(t0,trip.id,0,300)).equals(Set.of(7)),"Index chuyến");
        check(sim.affectedRequests(Event.closeStop(t0,4)).equals(Set.of(7)),"Index đi bộ");
        check(sim.affectedRequests(Event.closeStop(t0,1)).equals(Set.of(7)),"Index lên xe");
        sim.put(walk);
        check(sim.affectedRequests(Event.delay(t0,trip.id,0,300)).isEmpty(),"Xóa index cũ khi thay");
        sim.remove(ride);
        check(sim.booking(7)==walk,"Không xóa nhầm booking mới");
        sim.remove(walk);
        check(sim.affectedRequests(Event.closeStop(t0,4)).isEmpty(),"Xóa index trạm");
        sim.put(Booking.unserved(r,Reason.NO_ROUTE));
        check(sim.bookings().size()==1,"Lưu khách unserved");
        Event early=Event.closeStop(t0,1), later=Event.reopenStop(t0+60,1);
        Event tie=Event.newRequest(t0,r);
        sim.schedule(later);sim.schedule(tie);sim.schedule(early);
        check(sim.nextEvent()==early && sim.nextEvent()==tie && sim.nextEvent()==later,"PQ thời gian và thứ tự hòa");
        check(early.describe(net).startsWith("[08:00] Đóng trạm S1"),"Mô tả dùng Time và Stop mới");
        check(Event.delay(t0,0,0,300).describe(net).contains("5.0 phút"),"Trễ giây -> phút");

        // CityMap 3 ô ngang, mỗi đoạn đường chỉ lấy một lần.
        net.map = new CityMap(3,1,new int[]{CityMap.E,CityMap.W|CityMap.E,CityMap.W});
        net.linePaths.put(trip.line,new int[]{0,1,2});
        MapData map=GuiAdapter.toMapData(net);
        check(map.roads().size()==2 && map.routePaths().get(trip.line).get(2).x==2,"Hình học map");
        MapPanel mp=new MapPanel();
        mp.setMapData(map);
        for(Mode mode:Mode.values()) {
            mp.setView(mode,j,views,List.of(row),trip.id,Set.of(7),Set.of(1));
            paint(mp);
        }
        TimelinePanel timeline=new TimelinePanel();
        timeline.setData(views,7,t0+120);paint(timeline);
        SeatPanel seat=new SeatPanel();seat.setData(List.of(row),j,trip.id);paint(seat);
        timeline.setData(List.of(unserved),-1,-1);paint(timeline);
        mp.setMapData(null);paint(mp);
        MapData demo=DemoData.map();
        check(demo.network().stops.size()==20 && GuiAdapter.lines(demo.network()).size()==5,"Demo mạng");
        check(DemoData.pending().stream().allMatch(v->v.status()==Status.PENDING),"Demo chờ");
        check(DemoData.result().stream().filter(JourneyView::served).count()==4,"Demo kết quả");
        check(DemoData.seats(demo).get(0).occupied().equals(List.of(2,2,2)),"Demo ghế đúng");
        check(new EventInput("DELAY_TRIP",t0,0,0,300,0,0,1,t0).delayMin()==5,"EventInput đơn vị");
    }
}
