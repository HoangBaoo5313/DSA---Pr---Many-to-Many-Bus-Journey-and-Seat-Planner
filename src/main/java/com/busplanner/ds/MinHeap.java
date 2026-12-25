package com.busplanner.ds;
import java.util.Arrays;
import java.util.Comparator;

public class MinHeap<T> {
    private Object[] data = new Object[16];
    private int size = 0;
    private final Comparator<? super T> cmp;

    public MinHeap(Comparator<? super T> cmp) { this.cmp = cmp; }

    public void add(T value) {
        if (size == data.length) data = Arrays.copyOf(data, data.length * 2);
        data[size] = value;
        siftUp(size);
        size++;
    }

    @SuppressWarnings("Unchecked")
    public T poll() {
        if (size == 0) throw new RuntimeException("Heap is empty");
        T top = (T) data[0];
        size--;
        data[0] = data[size];
        data[size] = null;
        if (size > 0) siftDown(0);
        return top;
    }

    @SuppressWarnings("Unchecked")
    public T peek() {
        if (size == 0) throw new RuntimeException("Heap is empty");
        return (T) data[0];
    }

    public boolean isEmpty() { return size == 0; }
    public int size() { return size; }

    @SuppressWarnings("unchecked")
    private int compare(int i, int j) { return cmp.compare((T) data[i], (T) data[j]); }

    private void swap(int i, int j) {
        Object tmp = data[i];
        data[i] = data[j];
        data[j] = tmp;
    }

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (compare(i, parent) >= 0) break;
            swap(i, parent);
            i = parent;
        }
    }

    private void siftDown(int i) {
        while (true) {
            int left = 2 * i + 1, right = 2 * i + 2, smallest = i;
            if (left < size && compare(left, smallest) < 0) smallest = left;
            if (right < size && compare(right, smallest) < 0) smallest = right;
            if (smallest == i) break;
            swap(i, smallest);
            i = smallest;
        }
    }

    public static void main(String[] args) {
        MinHeap<Integer> h = new MinHeap<>(Integer::compare);
        for (int x : new int[]{5, 3, 8, 1, 4}) h.add(x);
        while (!h.isEmpty()) System.out.print(h.poll() + " ");   // 1 3 4 5 8
        System.out.println();
        java.util.Random r = new java.util.Random(1);
        for (int i = 0; i < 100; i++) h.add(r.nextInt(1000));
        int prev = -1;
        boolean ok = true;
        while (!h.isEmpty()) {
            int v = h.poll();
            if (v < prev) ok = false;
            prev = v;
        }
        System.out.println("sorted: " + ok);
    }
}
