package com.busplanner.generator;

import com.busplanner.model.Network;
import com.busplanner.model.Request;
import com.busplanner.model.Time;
import com.busplanner.model.Trip;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RequestGenerator {
    private final Network net;
    private final Random rng;
    public int windowStart = Time.parse("07:00");
    public int windowEnd = Time.parse("08:00");
    public double hotShare = 0.5;        
    public double transferShare = 0.2;   

    public RequestGenerator(Network net, long seed) {
        this.net = net;
        this.rng = new Random(seed);
    }

    public List<Request> generate(int count) {
        List<Request> out = new ArrayList<>();
        Trip hot = pickHotTrip();
        List<Trip> pool = tripsInWindow();
        int guard = 0;

        while (out.size() < count && guard++ < count * 200) {
            int o, d, t;
            double roll = rng.nextDouble();

            if (hot != null && roll < hotShare) {
                int n = hot.stopCount();
                int bi = rng.nextInt(Math.max(1, n / 2));
                int ai = n / 2 + rng.nextInt(n - n / 2);
                if (ai <= bi) continue;
                o = hot.stops[bi];
                d = hot.stops[ai];
                t = hot.dep[bi] - 60 * (2 + rng.nextInt(10));
            } else if (roll < hotShare + transferShare) {
                Trip a = pool.get(rng.nextInt(pool.size()));
                if (a.stopCount() < 3) continue;
                int bi = rng.nextInt(a.stopCount() - 1);
                int mi = bi + 1 + rng.nextInt(a.stopCount() - 1 - bi);
                int dest = -1;
                for (Trip b : net.trips) {
                    if (b == a) continue;
                    int j = b.indexOf(a.stops[mi]);
                    if (j < 0 || j >= b.stopCount() - 1) continue;
                    if (b.dep[j] < a.arr[mi] + net.minTransfer || b.dep[j] > a.arr[mi] + 20 * 60) continue;
                    int k = j + 1 + rng.nextInt(b.stopCount() - 1 - j);
                    dest = b.stops[k];
                    break;
                }
                if (dest < 0 || dest == a.stops[bi] || dest == a.stops[mi]) continue;
                o = a.stops[bi];
                d = dest;
                t = a.dep[bi] - 60 * (1 + rng.nextInt(10));
            } else {
                Trip a = pool.get(rng.nextInt(pool.size()));
                int bi = rng.nextInt(a.stopCount() - 1);
                int ai = bi + 1 + rng.nextInt(a.stopCount() - 1 - bi);
                o = a.stops[bi];
                d = a.stops[ai];
                t = a.dep[bi] - 60 * (1 + rng.nextInt(10));
            }

            if (o == d || t < 0) continue;
            t = t / 60 * 60;
            int id = out.size();
            out.add(new Request(id, "R" + (id + 1), o, d, t));
        }
        return out;
    }

    private Trip pickHotTrip() {
        Trip best = null;
        for (Trip tr : net.trips) {
            if (tr.dep[0] < windowStart || tr.dep[0] > windowEnd) continue;
            if (best == null || tr.stopCount() > best.stopCount()
                    || (tr.stopCount() == best.stopCount() && rng.nextBoolean())) best = tr;
        }
        return best;
    }

    private List<Trip> tripsInWindow() {
        List<Trip> pool = new ArrayList<>();
        for (Trip tr : net.trips)
            if (tr.dep[0] >= windowStart && tr.dep[0] <= windowEnd + 15 * 60) pool.add(tr);
        if (pool.isEmpty()) pool.addAll(net.trips);
        return pool;
    }

    public static void main(String[] args) {
        Network net = new CityGenerator(new GenParams()).generate();
        List<Request> reqs = new RequestGenerator(net, 1).generate(10);
        for (Request r : reqs)
            System.out.println(r.name + ": " + net.stop(r.origin).name + " -> " + net.stop(r.dest).name
                    + " from " + Time.fmt(r.earliestDep));
    }
}
