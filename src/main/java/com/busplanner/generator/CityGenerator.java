package com.busplanner.generator;
import com.busplanner.ds.LinkedQueue;
import com.busplanner.ds.UnionFind;
import com.busplanner.model.*;
import java.util.*;

public class CityGenerator {
    private static final int SPACING = 3;   

    private final GenParams p;

    public CityGenerator(GenParams p) { this.p = p; }

    private static class LinePlan {
        String name;
        List<int[]> stops = new ArrayList<>();
        List<Integer> path = new ArrayList<>();      
        List<Integer> offsets = new ArrayList<>();   
    }

    public Network generate() {
        Random rng = new Random(p.seed);

        int g = p.gridSize();
        List<LinePlan> lines = planLines(g);
        while (countStops(lines) < p.targetStops) {
            g++;
            lines = planLines(g);
        }

        int size = (g - 1) * SPACING + 1;
        int[] mask = new int[size * size];
        for (LinePlan lp : lines) buildPath(lp, size, mask);
        CityMap map = new CityMap(size, size, mask);

        Network net = new Network();
        net.map = map;
        net.minTransfer = p.minTransferSec;
        TreeSet<Integer> keys = new TreeSet<>();
        for (LinePlan lp : lines)
            for (int[] s : lp.stops) keys.add(s[1] * g + s[0]);
        Map<Integer, Integer> keyToStop = new HashMap<>();
        for (int key : keys) {
            int id = net.stops.size();
            net.addStop(String.format("S%02d", id + 1), (key % g) * SPACING, (key / g) * SPACING);
            keyToStop.put(key, id);
        }

        for (LinePlan lp : lines) {
            int k = lp.stops.size();
            int[] stopIds = new int[k];
            int[] gapCells = new int[k - 1];
            for (int i = 0; i < k; i++) stopIds[i] = keyToStop.get(lp.stops.get(i)[1] * g + lp.stops.get(i)[0]);
            for (int i = 0; i + 1 < k; i++) gapCells[i] = lp.offsets.get(i + 1) - lp.offsets.get(i);

            int[] pathArr = new int[lp.path.size()];
            for (int i = 0; i < pathArr.length; i++) pathArr[i] = lp.path.get(i);
            net.linePaths.put(lp.name, pathArr);

            addTrips(net, lp.name, ">", stopIds, gapCells, rng);
            addTrips(net, lp.name, "<", reverse(stopIds), reverse(gapCells), rng);
        }

        double radiusCells = p.walkRadiusMeters / (double) Network.CELL_METERS;
        for (int i = 0; i < net.stops.size(); i++)
            for (int j = i + 1; j < net.stops.size(); j++) {
                Stop a = net.stop(i), b = net.stop(j);
                double dist = Math.hypot(a.x - b.x, a.y - b.y);
                if (dist > radiusCells) continue;
                int sec = (int) Math.round(dist * Network.CELL_METERS / p.walkSpeedMps);
                net.addFootpath(i, j, sec);
                net.addFootpath(j, i, sec);
            }

        net.rebuildConnections();

        if (!isConnectedBfs(net) || !isConnectedUnionFind(net))
            throw new IllegalStateException("generated network is not connected");
        return net;
    }

    // Lines
    private List<LinePlan> planLines(int g) {
        List<LinePlan> lines = new ArrayList<>();

        for (int r = 1; r < g; r += 3) {             
            LinePlan lp = new LinePlan();
            for (int c = 0; c < g; c++) lp.stops.add(new int[]{c, r});
            lines.add(lp);
        }
        for (int c = 1; c < g; c += 3) {             
            LinePlan lp = new LinePlan();
            for (int r = 0; r < g; r++) lp.stops.add(new int[]{c, r});
            lines.add(lp);
        }

        LinePlan diag = new LinePlan();              
        for (int i = 0; i < g; i++) diag.stops.add(new int[]{i, i});
        lines.add(diag);

        LinePlan ring = new LinePlan();              
        for (int c = 0; c < g; c++) ring.stops.add(new int[]{c, 0});
        for (int r = 1; r < g; r++) ring.stops.add(new int[]{g - 1, r});
        for (int c = g - 2; c >= 0; c--) ring.stops.add(new int[]{c, g - 1});
        for (int r = g - 2; r >= 1; r--) ring.stops.add(new int[]{0, r});
        lines.add(ring);

        for (int i = 0; i < lines.size(); i++) lines.get(i).name = "L" + (i + 1);
        return lines;
    }

    private int countStops(List<LinePlan> lines) {
        Set<Integer> seen = new HashSet<>();
        for (LinePlan lp : lines)
            for (int[] s : lp.stops) seen.add(s[1] * 100000 + s[0]);
        return seen.size();
    }

    private void buildPath(LinePlan lp, int size, int[] mask) {
        int x = lp.stops.get(0)[0] * SPACING, y = lp.stops.get(0)[1] * SPACING;
        lp.path.add(y * size + x);
        lp.offsets.add(0);
        for (int i = 1; i < lp.stops.size(); i++) {
            int tx = lp.stops.get(i)[0] * SPACING, ty = lp.stops.get(i)[1] * SPACING;
            while (x != tx || y != ty) {
                int d;
                if (x < tx) d = 1;          // east
                else if (x > tx) d = 3;     // west
                else if (y < ty) d = 2;     // south
                else d = 0;                 // north
                int nx = x + CityMap.DX[d], ny = y + CityMap.DY[d];
                mask[y * size + x] |= CityMap.DIR_BIT[d];
                mask[ny * size + nx] |= CityMap.DIR_BIT[(d + 2) % 4];
                x = nx;
                y = ny;
                lp.path.add(y * size + x);
            }
            lp.offsets.add(lp.path.size() - 1);
        }
    }

    // Timetable
    private void addTrips(Network net, String line, String dir, int[] stopIds, int[] gapCells, Random rng) {
        int t0 = p.serviceStart + rng.nextInt(p.headwayPeakSec);
        int n = stopIds.length;
        while (t0 < p.serviceEnd) {
            int[] arr = new int[n];
            int[] dep = new int[n];
            int t = t0;
            for (int i = 0; i < n; i++) {
                arr[i] = t;
                dep[i] = (i == 0 || i == n - 1) ? t : t + p.dwellSec;
                if (i + 1 < n) {
                    boolean peak = dep[i] >= p.peakStart && dep[i] < p.peakEnd;
                    double speedMps = (peak ? p.speedPeakKmh : p.speedOffPeakKmh) / 3.6;
                    double jitter = 0.9 + 0.2 * rng.nextDouble();
                    t = dep[i] + (int) Math.round(gapCells[i] * Network.CELL_METERS / speedMps * jitter);
                }
            }
            net.addTrip(line + dir + Time.fmt(t0), line, p.capacity, stopIds, arr, dep);
            boolean peak = t0 >= p.peakStart && t0 < p.peakEnd;
            t0 += peak ? p.headwayPeakSec : p.headwayOffPeakSec;
        }
    }

    private static int[] reverse(int[] a) {
        int[] r = new int[a.length];
        for (int i = 0; i < a.length; i++) r[i] = a[a.length - 1 - i];
        return r;
    }

    // Connectivity
    private static List<List<Integer>> adjacency(Network net) {
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < net.stops.size(); i++) adj.add(new ArrayList<>());
        for (Trip t : net.trips)
            for (int i = 0; i + 1 < t.stopCount(); i++) {
                adj.get(t.stops[i]).add(t.stops[i + 1]);
                adj.get(t.stops[i + 1]).add(t.stops[i]);
            }
        return adj;
    }

    public static boolean isConnectedBfs(Network net) {
        int n = net.stops.size();
        if (n == 0) return true;
        List<List<Integer>> adj = adjacency(net);
        boolean[] seen = new boolean[n];
        LinkedQueue<Integer> q = new LinkedQueue<>();
        seen[0] = true;
        q.enqueue(0);
        int count = 1;
        while (!q.isEmpty()) {
            int u = q.dequeue();
            for (int v : adj.get(u))
                if (!seen[v]) {
                    seen[v] = true;
                    count++;
                    q.enqueue(v);
                }
        }
        return count == n;
    }

    public static boolean isConnectedUnionFind(Network net) {
        int n = net.stops.size();
        if (n == 0) return true;
        UnionFind uf = new UnionFind(n);
        for (Trip t : net.trips)
            for (int i = 0; i + 1 < t.stopCount(); i++) uf.union(t.stops[i], t.stops[i + 1]);
        return uf.componentSize(0) == n;
    }

    public static void main(String[] args) {
        GenParams p = new GenParams();
        Network a = new CityGenerator(p).generate();
        Network b = new CityGenerator(p).generate();
        System.out.println("stops: " + a.stops.size() + ", lines: " + a.linePaths.size()
                + ", trips: " + a.trips.size() + ", connections: " + a.connections().size());
        System.out.println("same seed -> same data: " + (a.trips.size() == b.trips.size()
                && a.connections().size() == b.connections().size()));
        p.seed = 7;
        Network c = new CityGenerator(p).generate();
        System.out.println("other seed -> trips: " + c.trips.size() + ", connections: " + c.connections().size());
        System.out.println("connected (BFS): " + isConnectedBfs(a) + ", (Union-Find): " + isConnectedUnionFind(a));
    }
}
