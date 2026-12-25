package com.busplanner.ds;

/**
 * Cây phân đoạn (segment tree) có lazy propagation: cộng trên đoạn và lấy max trên đoạn, O(log n).
 * max[node] là max của đoạn mà node quản lý (đã tính lazy của chính nó);
 * lazy[node] là phần còn nợ các con, chỉ đẩy xuống khi cần.
 */
public class SegmentTree {
    private final int n;
    private final int[] max;
    private final int[] lazy;

    public SegmentTree(int n) {
        if (n <= 0) throw new IllegalArgumentException("n phải > 0");
        this.n = n;
        max = new int[4 * n];
        lazy = new int[4 * n];
    }

    /** Cộng delta vào mọi phần tử from..to (kể cả hai đầu). */
    public void add(int from, int to, int delta) {
        checkRange(from, to);
        add(1, 0, n - 1, from, to, delta);
    }

    /** Max của các phần tử from..to (kể cả hai đầu). */
    public int max(int from, int to) {
        checkRange(from, to);
        return max(1, 0, n - 1, from, to);
    }

    private void checkRange(int from, int to) {
        if (from < 0 || to >= n || from > to)
            throw new IndexOutOfBoundsException("Đoạn không hợp lệ: " + from + ".." + to);
    }

    private void apply(int node, int delta) {
        max[node] += delta;
        lazy[node] += delta;
    }

    private void push(int node) {
        if (lazy[node] == 0) return;
        apply(2 * node, lazy[node]);
        apply(2 * node + 1, lazy[node]);
        lazy[node] = 0;
    }

    private void add(int node, int lo, int hi, int from, int to, int delta) {
        if (to < lo || hi < from) return;
        if (from <= lo && hi <= to) {
            apply(node, delta);
            return;
        }
        push(node);
        int mid = (lo + hi) / 2;
        add(2 * node, lo, mid, from, to, delta);
        add(2 * node + 1, mid + 1, hi, from, to, delta);
        max[node] = Math.max(max[2 * node], max[2 * node + 1]);
    }

    private int max(int node, int lo, int hi, int from, int to) {
        if (to < lo || hi < from) return Integer.MIN_VALUE;
        if (from <= lo && hi <= to) return max[node];
        push(node);
        int mid = (lo + hi) / 2;
        return Math.max(max(2 * node, lo, mid, from, to), max(2 * node + 1, mid + 1, hi, from, to));
    }
}
