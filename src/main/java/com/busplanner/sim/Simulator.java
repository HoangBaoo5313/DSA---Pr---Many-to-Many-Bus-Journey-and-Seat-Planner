package com.busplanner.sim;

import com.busplanner.model.*;
import com.busplanner.routing.CsaRouter;
import com.busplanner.seats.ReservationManager;
import com.busplanner.seats.SeatLedger;
import java.util.*;

/**
 * Stateful reservation simulator. Clock is monotonic; events at the same time
 * are processed before departures at that time. No GUI dependency.
 */
public class Simulator {
    private final Map<Integer, Booking> bookings = new LinkedHashMap<>();
    private final Map<Integer, Set<Integer>> byTrip = new HashMap<>();
    private final Map<Integer, Set<Integer>> byStop = new HashMap<>();
    private final Event.EventQueue eventQueue = new Event.EventQueue();
    private final Map<Integer, Itinerary> held = new HashMap<>();
    private final Map<Integer, List<Integer>> walkFloors = new HashMap<>();
    private final Set<Integer> rebooked = new HashSet<>();
    private final Set<Integer> unserved = new HashSet<>();
    private final Network net;
    private final ReservationManager reservations;
    private int now = -1;

    /** Index-only mode, retained for existing tests/clients. */
    public Simulator() { this.net = null; this.reservations = null; }

    /** Initial served bookings already own seats in this exact manager. */
    public Simulator(Network net, ReservationManager reservations, Collection<Booking> initial) {
        this.net = Objects.requireNonNull(net);
        this.reservations = Objects.requireNonNull(reservations);
        for (Booking b : initial) {
            if (bookings.containsKey(b.request.id)) throw new IllegalArgumentException("Trùng request ID");
            replace(b, b.itinerary, Collections.emptyList());
        }
    }

    private void requireEngine() {
        if (net == null) throw new IllegalStateException("Simulator chưa được khởi tạo với Network và ReservationManager");
    }

    // Index operations for the original index-only API.
    public void put(Booking booking) {
        if (net != null) throw new IllegalStateException("Dùng sự kiện để đổi booking của simulator đang chạy");
        replace(Objects.requireNonNull(booking), booking.itinerary, Collections.emptyList());
    }
    public void put(Booking booking, Itinerary itinerary) {
        if (booking.itinerary != itinerary) throw new IllegalArgumentException("Itinerary khác Booking.itinerary");
        put(booking);
    }
    public void remove(Booking booking) {
        if (net != null) throw new IllegalStateException("Dùng sự kiện để đổi booking của simulator đang chạy");
        int id = booking.request.id;
        if (bookings.get(id) != booking) return;
        updateIndexes(id, held.remove(id), false);
        bookings.remove(id); walkFloors.remove(id); unserved.remove(id); rebooked.remove(id);
    }

    private void replace(Booking b, Itinerary reserved, List<Integer> floors) {
        int id = b.request.id;
        updateIndexes(id, held.remove(id), false);
        bookings.put(id, b);
        if (reserved != null) {
            held.put(id, reserved);
            updateIndexes(id, reserved, true);
        }
        walkFloors.put(id, List.copyOf(floors));
        if (b.isServed()) unserved.remove(id); else { unserved.add(id); rebooked.remove(id); }
    }
    private void updateIndexes(int id, Itinerary itinerary, boolean adding) {
        if (itinerary == null) return;
        for (Leg l : itinerary.legs) {
            if (l.isRide()) updateIndex(byTrip, l.trip.id, id, adding);
            updateIndex(byStop, l.fromStop(), id, adding);
            updateIndex(byStop, l.toStop(), id, adding);
        }
    }
    private void updateIndex(Map<Integer, Set<Integer>> index, int key, int id, boolean adding) {
        if (adding) index.computeIfAbsent(key, k -> new HashSet<>()).add(id);
        else {
            Set<Integer> ids = index.get(key);
            if (ids != null) { ids.remove(id); if (ids.isEmpty()) index.remove(key); }
        }
    }

    public Set<Integer> affectedRequests(Event event) {
        switch (event.type) {
            case DELAY_TRIP: return new HashSet<>(byTrip.getOrDefault(event.tripId, Set.of()));
            case CLOSE_STOP:
            case REOPEN_STOP: return new HashSet<>(byStop.getOrDefault(event.stopId, Set.of()));
            default: return new HashSet<>();
        }
    }

    public Booking booking(int requestId) { return bookings.get(requestId); }

    public Collection<Booking> bookings() { return new ArrayList<>(bookings.values()); }

    public int time() { return now; }

    public SeatLedger ledger() { requireEngine(); return reservations.ledger(); }

    public Set<Integer> rebookedIds() { return Set.copyOf(rebooked); }

    public Set<Integer> closedStops() {
        requireEngine();
        Set<Integer> ids = new TreeSet<>();
        for (Stop s : net.stops) if (s.closedAt(now)) ids.add(s.id);
        return ids;
    }

    public void schedule(Event event) {
        Objects.requireNonNull(event);
        if (event.time < now) throw new IllegalArgumentException("Sự kiện không thể quay ngược thời gian");
        eventQueue.schedule(event);
    }

    public Event nextEvent() { return eventQueue.poll(); }
    
    public boolean hasPendingEvents() { return !eventQueue.isEmpty(); }

    public int pendingEvents() { return eventQueue.size(); }

    public static final class Result {
        public final Event event;
        public final Set<Integer> affected, changed, failed;
        Result(Event event, Set<Integer> affected, Set<Integer> changed, Set<Integer> failed) {
            this.event = event;
            this.affected = Set.copyOf(affected);
            this.changed = Set.copyOf(changed);
            this.failed = Set.copyOf(failed);
        }
    }

    private static final class Times {
        final List<Integer> starts = new ArrayList<>(), ends = new ArrayList<>();
        boolean valid = true;
    }
    /** Walk start floors preserve waiting after a replan without changing Request. */
    private Times timeline(Request r, Itinerary it, List<Integer> floors, int at) {
        Times result = new Times();
        int cursor = r.earliestDep;
        int position = r.origin;
        boolean previousRide = false;
        for (int i = 0; i < it.legs.size(); i++) {
            Leg l = it.legs.get(i);
            int start, end;
            if (l.fromStop() != position) result.valid = false;
            if (l.isRide()) {
                start = l.boardTime(); end = l.alightTime();
                if (start < cursor + (previousRide ? net.minTransfer : 0)) result.valid = false;
                if (start >= at && net.stop(l.fromStop()).closedAt(start)) result.valid = false;
                if (end >= at && net.stop(l.toStop()).closedAt(end)) result.valid = false;
            } else {
                // A walk after a bus needs the transfer buffer unless it is the final walk.
                boolean finalWalk = i == it.legs.size()-1 && l.toStop() == r.dest;
                start = cursor + (previousRide && !finalWalk ? net.minTransfer : 0);
                if (i < floors.size()) start = Math.max(start, floors.get(i));
                end = start + l.walkSeconds;
                if (i == 0 && start >= at && net.stop(l.fromStop()).closedAt(start)) result.valid = false;
                if (finalWalk && end >= at && net.stop(l.toStop()).closedAt(end)) result.valid = false;
            }
            result.starts.add(start); result.ends.add(end);
            cursor = end; position = l.toStop(); previousRide = l.isRide();
        }
        return result;
    }

    public Map<Integer,List<Integer>> walkStarts() {
        requireEngine();
        Map<Integer,List<Integer>> result = new HashMap<>();
        for (Booking b : bookings.values()) if (b.isServed()) {
            Times t = timeline(b.request,b.itinerary,walkFloors.get(b.request.id),now);
            List<Integer> starts = new ArrayList<>();
            for (int i = 0; i < b.itinerary.legs.size(); i++)
                starts.add(b.itinerary.legs.get(i).isRide() ? -1 : t.starts.get(i));
            result.put(b.request.id,List.copyOf(starts));
        }
        return Map.copyOf(result);
    }

    private Trip trip(int id) {
        if (id < 0 || id >= net.trips.size()) throw new IllegalArgumentException("Trip ID không hợp lệ");
        return net.trips.get(id);
    }
    private Stop stop(int id) {
        if (id < 0 || id >= net.stops.size()) throw new IllegalArgumentException("Stop ID không hợp lệ");
        return net.stop(id);
    }
    private void validate(Event e) {
        if (e.time < 0 || e.time < now) throw new IllegalArgumentException("Thời gian sự kiện không hợp lệ / đã qua");
        switch (e.type) {
            case DELAY_TRIP:
                Trip t = trip(e.tripId);
                if (e.stopIndex < 0 || e.stopIndex >= t.stopCount()-1 || e.delaySeconds <= 0)
                    throw new IllegalArgumentException("Stop index hoặc thời lượng trễ không hợp lệ");
                if (t.dep[e.stopIndex] < e.time) throw new IllegalArgumentException("Xe đã rời trạm; không được sửa quá khứ");
                for (int i=e.stopIndex; i<t.stopCount(); i++) {
                    if (i>e.stopIndex) Math.addExact(t.arr[i],e.delaySeconds);
                    Math.addExact(t.dep[i],e.delaySeconds);
                }
                break;
            case CLOSE_STOP:
                if (stop(e.stopId).hasClosure()) throw new IllegalArgumentException("Trạm đã đóng");
                break;
            case REOPEN_STOP:
                if (!stop(e.stopId).hasClosure()) throw new IllegalArgumentException("Trạm đang mở");
                break;
            case NEW_REQUEST:
                Request r = Objects.requireNonNull(e.request);
                stop(r.origin); stop(r.dest);
                if (r.origin == r.dest || r.earliestDep < 0 || bookings.containsKey(r.id))
                    throw new IllegalArgumentException("Request không hợp lệ hoặc trùng ID");
                break;
        }
    }

    /** Apply the earliest queued event. Invalid events are consumed, not applied. */
    public Result processNext() {
        requireEngine();
        Event e = nextEvent();
        if (e == null) throw new IllegalStateException("Không có sự kiện");
        validate(e);
        Set<Integer> candidates = new HashSet<>(affectedRequests(e));
        // No itinerary exists for an unserved request; a reopened stop may restore
        // reachability even if it was not an endpoint. Retry the unserved set only.
        if (e.type == Event.Type.REOPEN_STOP) candidates.addAll(unserved);
        if (e.type == Event.Type.NEW_REQUEST) {
            now = e.time;
            Request r = e.request;
            Booking b = routeNew(r, Math.max(r.earliestDep, now));
            List<Integer> floors = b.isServed() ? List.of(Math.max(r.earliestDep, now)) : List.of();
            replace(b,b.itinerary,floors);
            return new Result(e,Set.of(r.id),Set.of(),b.isServed()?Set.of():Set.of(r.id));
        }

        Map<Integer,Times> before = new HashMap<>();
        Map<Integer,Leg> redirects = new HashMap<>();
        Map<Integer,int[]> extension = new HashMap<>();
        for (int id : new TreeSet<>(candidates)) {
            Itinerary old = held.get(id);
            if (old == null) continue;
            Times t = timeline(bookings.get(id).request,old,walkFloors.get(id),e.time);
            before.put(id,t);
            // Passenger already on a bus must stay on it until a reachable open stop.
            // Preflight alternatives (including extension seats) before changing the network.
            if (e.type == Event.Type.CLOSE_STOP)
                for (int i=0;i<old.legs.size();i++) {
                    Leg l=old.legs.get(i);
                    boolean finalWalk=!l.isRide() && l.toStop()==bookings.get(id).request.dest;
                    if (l.toStop()!=e.stopId || t.starts.get(i)>=e.time || t.ends.get(i)<e.time) continue;
                    if (finalWalk) throw new IllegalArgumentException("Khách R"+id+" đang đi bộ đến trạm này; không có vị trí giữa đường để replan. Chưa đóng trạm.");
                    if (!l.isRide()) continue;
                    int[] extra=extension.computeIfAbsent(l.trip.id,k->new int[l.trip.segmentCount()]);
                    int alight=-1;
                    for(int j=l.boardIdx+1;j<l.trip.stopCount();j++) {
                        if(l.trip.arr[j]<e.time || l.trip.stops[j]==e.stopId ||
                           net.stop(l.trip.stops[j]).closedAt(l.trip.arr[j])) continue;
                        boolean space=true;
                        for(int seg=l.alightIdx;seg<j;seg++)
                            if(ledger().occupied(l.trip,seg)+extra[seg]>=l.trip.capacity) {space=false;break;}
                        if(space) {alight=j;break;}
                    }
                    if(alight<0) throw new IllegalArgumentException("Khách R"+id+" đang trên xe và không có trạm xuống thay thế còn ghế. Chưa đóng trạm.");
                    for(int seg=l.alightIdx;seg<alight;seg++) extra[seg]++;
                    redirects.put(id,Leg.ride(l.trip,l.boardIdx,alight));
                }
        }

        if (e.type == Event.Type.DELAY_TRIP) {
            trip(e.tripId).delayFrom(e.stopIndex,e.delaySeconds);
            net.rebuildConnections();
        } else if (e.type == Event.Type.CLOSE_STOP) stop(e.stopId).closedFrom=e.time;
        else stop(e.stopId).closedFrom=Stop.NEVER;
        now = e.time;

        Set<Integer> affected = new TreeSet<>(), changed = new TreeSet<>(), failed = new TreeSet<>();
        List<Pending> pending = new ArrayList<>();
        for (int id : new TreeSet<>(candidates)) {
            Booking b=bookings.get(id);
            Itinerary old=held.get(id);
            Times previous=before.get(id);
            if (!b.isServed()) {
                if (e.type==Event.Type.REOPEN_STOP || redirects.containsKey(id)) {
                    affected.add(id);
                    pending.add(prepare(b,old,previous,redirects.get(id)));
                } else if (old != null && e.type==Event.Type.DELAY_TRIP) {
                    Times revised=timeline(b.request,old,walkFloors.get(id),now);
                    if (!previous.starts.equals(revised.starts)||!previous.ends.equals(revised.ends)) affected.add(id);
                }
                continue;
            }
            Times revised=timeline(b.request,old,walkFloors.get(id),now);
            if (!revised.valid) {
                affected.add(id);
                pending.add(prepare(b,old,previous,redirects.get(id)));
            } else if (!previous.starts.equals(revised.starts)||!previous.ends.equals(revised.ends)) {
                affected.add(id); // delayed, but connections still valid: no replan
            }
        }
        // Prepare all invalid bookings first: release unused seats for the whole affected set.
        pending.sort(Comparator.comparingInt((Pending p)->p.ready).thenComparingInt(p->p.request.id));
        for (Pending p : pending) {
            if (replan(p)) { changed.add(p.request.id); rebooked.add(p.request.id); }
            else failed.add(p.request.id);
        }
        return new Result(e,affected,changed,failed);
    }

    private static final class Pending {
        final Request request; final Itinerary prefix; final List<Integer> floors; final int pos, ready;
        Pending(Request r, Itinerary p,List<Integer> f,int pos,int ready) {
            this.request=r;this.prefix=p;this.floors=f;this.pos=pos;this.ready=ready;
        }
    }
    private Pending prepare(Booking b, Itinerary old, Times previous, Leg redirect) {
        List<Leg> prefix=new ArrayList<>();
        List<Integer> floors=new ArrayList<>();
        if (old!=null) {
            for (int i=0;i<old.legs.size();i++) {
                // An interrupted booking already retains only started legs.
                if (b.isServed() && previous.starts.get(i)>=now) break;
                Leg leg=old.legs.get(i);
                if (redirect!=null && leg.isRide() && leg.trip==redirect.trip &&
                        leg.boardIdx==redirect.boardIdx && previous.starts.get(i)<now &&
                        previous.ends.get(i)>=now) {
                    prefix.add(redirect); floors.add(-1); break;
                }
                prefix.add(leg);
                floors.add(leg.isRide()?-1:previous.starts.get(i));
            }
            reservations.release(old);
        }
        Itinerary kept=prefix.isEmpty()?null:new Itinerary(prefix);
        if (kept!=null && !reservations.reserve(kept)) throw new IllegalStateException("Không thể giữ lại các đoạn đã đi");
        replace(Booking.unserved(b.request,b.isServed()?Reason.DISRUPTED:b.reason),kept,floors);
        int pos=b.request.origin, ready=Math.max(now,b.request.earliestDep);
        if (kept!=null) {
            Times t=timeline(b.request,kept,floors,now);
            Leg last=prefix.get(prefix.size()-1);
            pos=last.toStop();
            ready=Math.max(ready,t.ends.get(t.ends.size()-1)+(last.isRide()?net.minTransfer:0));
        }
        return new Pending(b.request,kept,floors,pos,ready);
    }

    private Booking routeNew(Request original,int ready) {
        if (net.stop(original.origin).closedAt(ready)) return Booking.unserved(original,Reason.STOP_CLOSED);
        CsaRouter router=new CsaRouter(net);
        Itinerary it=router.route(original.origin,original.dest,ready,ledger(),null);
        if (it!=null && reservations.reserve(it)) return Booking.served(original,it);
        Reason reason=router.route(original.origin,original.dest,ready,null,null)!=null
            ? Reason.NO_SEAT : net.stop(original.dest).hasClosure()?Reason.STOP_CLOSED:Reason.NO_ROUTE;
        return Booking.unserved(original,reason);
    }

    private boolean replan(Pending p) {
        List<Leg> legs=new ArrayList<>();
        if (p.prefix!=null) legs.addAll(p.prefix.legs);
        List<Integer> floors=new ArrayList<>(p.floors);
        boolean hasRide=legs.stream().anyMatch(Leg::isRide);
        Itinerary suffix=null;
        if (p.pos!=p.request.dest && !net.stop(p.pos).closedAt(p.ready)) {
            suffix=new CsaRouter(net).route(p.pos,p.request.dest,p.ready,ledger(),null);
            // CSA intentionally requires a bus. A direct final walk is valid
            // if the passenger already used a bus in the preserved prefix.
            int walk=net.walkSeconds(p.pos,p.request.dest);
            if (hasRide && walk>=0 && !net.stop(p.request.dest).closedAt(p.ready+walk)
                    && (suffix==null || p.ready+walk<suffix.arrivalTime()))
                suffix=new Itinerary(List.of(Leg.walk(p.pos,p.request.dest,walk)));
        }
        if (p.pos!=p.request.dest && suffix==null) return false;
        if (suffix!=null) {
            boolean first=true;
            for (Leg l:suffix.legs) { legs.add(l); floors.add(first&&!l.isRide()?p.ready:-1); first=false; }
        }
        if (legs.isEmpty() || legs.stream().noneMatch(Leg::isRide)) return false;
        Itinerary full=new Itinerary(legs);
        if (!timeline(p.request,full,floors,now).valid) return false;
        if (p.prefix!=null) reservations.release(p.prefix);
        if (reservations.reserve(full)) {
            replace(Booking.served(p.request,full),full,floors);
            return true;
        }
        if (p.prefix!=null && !reservations.reserve(p.prefix)) throw new IllegalStateException("Không thể khôi phục ghế cũ");
        return false;
    }
}
