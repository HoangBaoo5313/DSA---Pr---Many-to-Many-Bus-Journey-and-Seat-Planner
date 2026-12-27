package com.busplanner.gui;

import com.busplanner.model.*;
import com.busplanner.seats.*;
import com.busplanner.sim.*;
import com.busplanner.coord.FifoPlanner;
import com.busplanner.gui.GuiData.*;
import java.util.*;

public final class SimulatorIntegrationTest {
    private static int checks;
    static void ok(boolean value,String msg) { checks++; if(!value) throw new AssertionError(msg); }
    static void rejects(Runnable r) { try { r.run(); } catch(IllegalArgumentException|IllegalStateException expected) { checks++;return; } throw new AssertionError("expected rejection"); }
    static Network net(int n) {
        Network net=new Network(); net.minTransfer=10;
        for(int i=0;i<n;i++) net.addStop("S"+i,i,0);
        return net;
    }
    static Trip trip(Network n,int cap,int[] stops,int... times) {return n.addTrip("T"+n.trips.size(),"L",cap,stops,times.clone(),times.clone());}
    static Request r(int id,int from,int to,int ready) {return new Request(id,"R"+id,from,to,ready);}
    static Simulator sim(Network n,Request... requests) {
        n.rebuildConnections(); ReservationManager m=new ReservationManager(new SegmentTreeSeatLedger());
        return new Simulator(n,m,new FifoPlanner(n).plan(List.of(requests),m).bookings);
    }
    static Simulator.Result apply(Simulator s,Event e) { s.schedule(e);return s.processNext(); }
    static void delayTransfer() {
        Network n=net(5); Trip a=trip(n,1,new int[]{0,1,2},100,150,200);
        Trip b=trip(n,1,new int[]{2,3},230,250), c=trip(n,1,new int[]{2,3},320,350);
        Trip d=trip(n,1,new int[]{4,3},110,180);
        Simulator s=sim(n,r(1,0,3,90),r(2,4,3,90)); Booking untouched=s.booking(2);
        ok(s.booking(1).itinerary.rides().get(1).trip==b,"initial transfer");
        var e=apply(s,Event.delay(130,a.id,1,100));
        ok(e.changed.equals(Set.of(1)),"local change");
        ok(s.booking(1).itinerary.rides().get(0).trip==a && s.booking(1).itinerary.rides().get(1).trip==c,"preserved active ride and moved transfer");
        ok(s.booking(2)==untouched,"unaffected booking identity");
        ok(s.ledger().occupied(a,0)==1&&s.ledger().occupied(a,1)==1&&s.ledger().occupied(b,0)==0&&s.ledger().occupied(c,0)==1,"actual seat counts");
        ok(s.affectedRequests(Event.delay(140,b.id,0,10)).isEmpty(),"index old released");
        ok(s.affectedRequests(Event.delay(140,c.id,0,10)).equals(Set.of(1)),"index new");
        rejects(()->apply(s,Event.delay(100,a.id,0,10)));
        rejects(()->apply(s,Event.delay(140,a.id,0,10)));
        ok(s.time()==130,"rejected no clock mutation");
    }
    static void closeReopenNew() {
        Network n=net(3); Trip a=trip(n,1,new int[]{0,1,2},100,150,200);
        Trip b=trip(n,1,new int[]{0,1,2},300,350,400);
        Simulator s=sim(n,r(1,0,2,90));
        var e=apply(s,Event.closeStop(80,2));
        ok(e.failed.equals(Set.of(1)) && !s.booking(1).isServed(),"closure no route");
        ok(s.ledger().occupied(a,0)==0 && s.closedStops().contains(2),"released unstarted seats");
        var re=apply(s,Event.reopenStop(210,2));
        ok(re.changed.equals(Set.of(1)) && s.booking(1).itinerary.rides().get(0).trip==b,"retry after reopen, no past departure");
        ok(s.ledger().occupied(b,0)==1 && s.closedStops().isEmpty(),"reopen seats");
        var ne=apply(s,Event.newRequest(220,r(2,0,2,90)));
        ok(ne.failed.equals(Set.of(2)) && !s.booking(2).isServed(),"capacity and new request");
        rejects(()->apply(s,Event.newRequest(230,r(2,0,2,230))));
        ok(s.bookings().size()==2,"no duplicate IDs");
    }
    static void activeClosure() {
        Network n=net(4); Trip a=trip(n,1,new int[]{0,1,2},100,150,200);
        Trip b=trip(n,1,new int[]{1,2},170,220);
        Simulator s=sim(n,r(1,0,2,90)); // dest closure -> earlier safe stop, unserved
        var e=apply(s,Event.closeStop(120,2));
        ok(!s.booking(1).isServed() && e.failed.contains(1),"active destination closed");
        ok(s.ledger().occupied(a,0)==1 && s.ledger().occupied(a,1)==0,"retain travel only to open stop");
        var re=apply(s,Event.reopenStop(160,2));
        ok(s.booking(1).isServed() && re.changed.contains(1),"resume from safe stop");
        ok(s.booking(1).itinerary.rides().get(0).alightIdx==1 && s.booking(1).itinerary.rides().get(1).trip==b,"no teleport to origin");
        Network q=net(3); Trip x=trip(q,1,new int[]{0,1,2},100,150,200);
        Simulator z=sim(q,r(2,0,1,90)); apply(z,Event.closeStop(120,1));
        ok(z.ledger().occupied(x,0)==1 && z.ledger().occupied(x,1)==1,"extend to next open stop");
        Network k=net(2); Trip t=trip(k,1,new int[]{0,1},100,150); Simulator v=sim(k,r(3,0,1,90));
        rejects(()->apply(v,Event.closeStop(120,1)));
        ok(!k.stop(1).hasClosure() && v.ledger().occupied(t,0)==1,"unsafe closure rejected without mutation");
    }
    static void queueOrder() {
        Network n=net(2); trip(n,2,new int[]{0,1},100,150);
        Simulator s=sim(n);
        s.schedule(Event.reopenStop(40,0)); s.schedule(Event.closeStop(20,0));
        ok(s.processNext().event.type==Event.Type.CLOSE_STOP,"queue orders events by time");
        ok(s.processNext().event.type==Event.Type.REOPEN_STOP && s.time()==40,"queue next event");
        s.schedule(Event.closeStop(50,0));s.schedule(Event.reopenStop(50,0));
        ok(s.processNext().event.type==Event.Type.CLOSE_STOP && s.processNext().event.type==Event.Type.REOPEN_STOP,"same time insertion order");
    }
    static void walkTime() {
        Network n=net(4);n.addFootpath(0,1,20); Trip a=trip(n,1,new int[]{1,2},200,250);
        Simulator s=sim(n);
        apply(s,Event.newRequest(150,r(1,0,2,50)));
        ok(s.booking(1).isServed(),"walk starts after new request event");
        var views=GuiAdapter.toViews(n,List.of(s.booking(1).request),List.of(s.booking(1)),s.rebookedIds(),s.walkStarts());
        ok(views.get(0).legs().get(0).start()==150 && views.get(0).legs().get(0).end()==170,"timeline uses actual start");
        ok(s.ledger().occupied(a,0)==1,"new request reserves seats");
    }
    static void guiCore() {
        PlannerCore c=new PlannerCore();
        var options=new Options("Sinh thành phố","FIFO",7,100,2,30,"Cao điểm 07:00–08:00");
        var scenario=c.generate(options); c.run("FIFO");
        Trip t=scenario.map().network().trips.get(0);
        int before=t.dep[0];
        c.apply(new EventInput("DELAY_TRIP",0,t.id,0,300,0,0,1,0));
        ok(t.dep[0]==before+300,"delay through PlannerCore");
        var closed=c.apply(new EventInput("CLOSE_STOP",1,0,0,0,0,0,1,0));
        ok(closed.event().closedStops().contains(0),"GUI closure");
        var opened=c.apply(new EventInput("REOPEN_STOP",2,0,0,0,0,0,1,0));
        ok(opened.event().closedStops().isEmpty(),"GUI reopening");
        var result=c.apply(new EventInput("NEW_REQUEST",3,0,0,0,0,0,1,25200));
        ok(result.requests().size()==31,"GUI receives request");
        var views=GuiAdapter.toViews(result.map().network(),result.requests(),result.plan().bookings(),result.rebookedIds(),result.plan().walkStarts());
        ok(views.size()==31,"GUI receives real result");
        rejects(()->c.run("FIFO"));
        c.generate(options); ok(c.run("FIFO").bookings().size()==30,"reload clears events");
    }
    public static void register() {
        com.busplanner.AllTests.test("Sim: delay breaks transfer and replans locally", SimulatorIntegrationTest::delayTransfer);
        com.busplanner.AllTests.test("Sim: close, reopen, new request and capacity", SimulatorIntegrationTest::closeReopenNew);
        com.busplanner.AllTests.test("Sim: closure during ride", SimulatorIntegrationTest::activeClosure);
        com.busplanner.AllTests.test("Sim: chronological execution", SimulatorIntegrationTest::queueOrder);
        com.busplanner.AllTests.test("Sim: walk start after request event", SimulatorIntegrationTest::walkTime);
        com.busplanner.AllTests.test("GUI: simulator core integration", SimulatorIntegrationTest::guiCore);
    }

    public static void main(String[] args) {
        delayTransfer(); closeReopenNew(); activeClosure(); queueOrder(); walkTime(); guiCore();
        System.out.println("PASS: "+checks+" simulator/GUI integration checks");
    }
}
