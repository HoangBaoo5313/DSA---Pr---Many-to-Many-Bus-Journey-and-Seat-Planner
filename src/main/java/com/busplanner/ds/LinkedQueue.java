package com.busplanner.ds;

public class LinkedQueue<T> {
    private static class Node<T> {
        T value;
        Node<T> next;
        Node(T value) { this.value = value; }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size = 0;

    public void enqueue(T value) {
        Node<T> node = new Node<>(value);
        if (tail == null) {
            head = node;
            tail = node;
        } else {
            tail.next = node;
            tail = node;
        }
        size++;
    }

    public T dequeue() {
        if (size == 0) throw new RuntimeException("Queue is empty");
        T value = head.value;
        head = head.next;
        if (head == null) tail = null;
        size--;
        return value;
    }

    public T peek() {
        if (size == 0) throw new RuntimeException("Queue is empty");
        return head.value;
    }

    public boolean isEmpty() { return size == 0; }
    public int size() { return size; }

    public static void main(String[] args) {
        LinkedQueue<Integer> q = new LinkedQueue<>();
        for (int i = 1; i <= 5; i++) q.enqueue(i);
        while (!q.isEmpty()) System.out.print(q.dequeue() + " ");
        System.out.println();
        q.enqueue(9);
        System.out.println(q.dequeue());
    }
}
